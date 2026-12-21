package com.dnfapps.networking

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.network.sockets.ConnectTimeoutException
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.ServerResponseException
import io.ktor.client.plugins.onDownload
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

suspend inline fun <reified T> HttpClient.safeGet(
    url: String,
    crossinline onProgress: (Float) -> Unit = {},
    crossinline builder: HttpRequestBuilder.() -> Unit = {},
): NetworkResult<T> = safeCall {
    get(url) {
        builder()
        onDownload { bytesSentTotal, contentLength ->
            if (contentLength != null && contentLength > 0) {
                onProgress(bytesSentTotal.toFloat() / contentLength)
            }
        }
    }.body()
}

suspend inline fun <reified T> HttpClient.safePost(
    url: String,
    crossinline builder: HttpRequestBuilder.() -> Unit = {},
): NetworkResult<T> = safeCall {
    post(url, builder).body()
}

suspend inline fun <reified T> HttpClient.safePut(
    url: String,
    crossinline builder: HttpRequestBuilder.() -> Unit = {},
): NetworkResult<T> = safeCall {
    put(url, builder).body()
}

suspend inline fun <reified T> HttpClient.safeDelete(
    url: String,
    crossinline builder: HttpRequestBuilder.() -> Unit = {},
): NetworkResult<T> = safeCall {
    delete(url, builder).body()
}

suspend inline fun <reified T> HttpClient.safePatch(
    url: String,
    crossinline builder: HttpRequestBuilder.() -> Unit = {},
): NetworkResult<T> = safeCall {
    patch(url, builder).body()
}

suspend inline fun <reified T> HttpClient.safeCall(crossinline block: suspend HttpClient.() -> T): NetworkResult<T> = withContext(Dispatchers.IO) {
    try {
        val data = block(this@safeCall)
        NetworkResult.Success(data)
    } catch (e: ClientRequestException) {
        // 4xx
        val status = e.response.status
        val responseText = try {
            e.response.bodyAsText().trim()
        } catch (_: Exception) {
            ""
        }
        val errorMessage = extractHttpErrorMessage(responseText, status.description)
        NetworkResult.Error(code = status.value, message = errorMessage, errorType = ErrorType.Http)
    } catch (e: ServerResponseException) {
        // 5xx
        val status = e.response.status
        NetworkResult.Error(code = status.value, message = status.description, errorType = ErrorType.Http)
    } catch (e: ResponseException) {
        // Any other non‑2xx mapped by Ktor into ResponseException
        val status = e.response.status
        NetworkResult.Error(code = status.value, message = status.description, errorType = ErrorType.Http)
    } catch (e: ConnectTimeoutException) {
        NetworkResult.Error(message = "Request timed out", cause = e, errorType = ErrorType.Timeout)
    } catch (e: HttpRequestTimeoutException) {
        NetworkResult.Error(message = "Request timed out", cause = e, errorType = ErrorType.Timeout)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Throwable) {
        if (e.isTimeoutError()) {
            NetworkResult.Error(message = "Request timed out", cause = e, errorType = ErrorType.Timeout)
        } else if (e.isNoConnectionError()) {
            NetworkResult.Error(message = e.cause?.message ?: e.message, cause = e, errorType = ErrorType.Network)
        } else {
            NetworkResult.Error(message = e.message, cause = e, errorType = ErrorType.Unexpected)
        }
    }
}

expect fun Throwable.isNoConnectionError(): Boolean

expect fun Throwable.isTimeoutError(): Boolean

@PublishedApi
internal fun extractHttpErrorMessage(
    responseText: String,
    fallback: String,
): String {
    if (responseText.isBlank()) return fallback
    if (responseText.startsWith("{") || responseText.startsWith("[")) {
        val parsed = runCatching { Json.parseToJsonElement(responseText) }.getOrNull()
        when (parsed) {
            is JsonArray -> {
                val messages = parsed.mapNotNull { item ->
                    val obj = item as? JsonObject ?: return@mapNotNull null
                    (obj["errorMessage"] as? JsonPrimitive)?.contentOrNull
                        ?: (obj["message"] as? JsonPrimitive)?.contentOrNull
                }.filter { it.isNotBlank() }
                if (messages.isNotEmpty()) {
                    return messages.joinToString("; ")
                }
            }
            is JsonObject -> {
                val errorsObj = parsed["errors"] as? JsonObject
                if (errorsObj != null) {
                    val fieldMessages = errorsObj.entries.flatMap { (field, value) ->
                        when (value) {
                            is JsonArray -> value.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }
                            is JsonPrimitive -> listOfNotNull(value.contentOrNull)
                            else -> emptyList()
                        }.map { msg -> if (field.isNotBlank()) "$field: $msg" else msg }
                    }.filter { it.isNotBlank() }
                    if (fieldMessages.isNotEmpty()) {
                        return fieldMessages.joinToString("; ")
                    }
                }
                val directMessage = (parsed["message"] as? JsonPrimitive)?.contentOrNull
                    ?: (parsed["errorMessage"] as? JsonPrimitive)?.contentOrNull
                    ?: (parsed["detail"] as? JsonPrimitive)?.contentOrNull
                    ?: (parsed["title"] as? JsonPrimitive)?.contentOrNull
                if (!directMessage.isNullOrBlank()) {
                    return directMessage
                }
            }
            else -> {}
        }
        return fallback
    }
    return if (responseText.length < 300) responseText else fallback
}
