package com.dnfapps.arrmatey.arr.api.client

import com.dnfapps.arrmatey.database.EncryptedString
import com.dnfapps.arrmatey.instances.model.Instance
import com.dnfapps.arrmatey.instances.model.InstanceHeader
import com.dnfapps.arrmatey.instances.model.InstanceType
import com.dnfapps.arrmatey.instances.model.SeerrAuthType
import com.dnfapps.arrmatey.instances.model.TlsTrustMode
import com.dnfapps.networking.NetworkResult
import com.dnfapps.networking.safeGet
import io.ktor.client.HttpClient
import io.ktor.client.request.header

class GenericClient(
    private val httpClientFactory: HttpClientFactory,
) {
    suspend fun test(
        endpoint: String,
        apiKey: String,
        type: InstanceType,
        headers: List<InstanceHeader> = emptyList(),
        noApiKeyRequired: Boolean = false,
        sessionToken: String = "",
        tlsTrustMode: TlsTrustMode = TlsTrustMode.SystemDefault,
        customCaCertificate: String? = null,
    ): Boolean {
        try {
            val cleanEndpoint = endpoint.trim().trimEnd('/')
            val cleanApiBase = type.apiBase.trim().trim('/')
            val testEndpoint = type.testEndpoint.trim()
            val fullUrl = if (testEndpoint.startsWith("?")) {
                "$cleanEndpoint/$cleanApiBase$testEndpoint"
            } else {
                "$cleanEndpoint/$cleanApiBase/${testEndpoint.trimStart('/')}"
            }
            val tempInstance = Instance(
                type = type,
                label = "Test",
                url = cleanEndpoint,
                apiKey = EncryptedString(apiKey),
                noApiKeyRequired = noApiKeyRequired,
                headers = headers,
                seerrAuthType = if (sessionToken.isNotEmpty()) SeerrAuthType.Local else SeerrAuthType.ApiKey,
                sessionToken = EncryptedString(sessionToken),
                tlsTrustMode = tlsTrustMode,
                customCaCertificate = customCaCertificate,
            )
            val client = httpClientFactory.create(tempInstance)
            val response =
                client.safeGet<Any>(fullUrl) {
                    if (type == InstanceType.Seerr && sessionToken.isNotEmpty()) {
                        header("Cookie", "connect.sid=$sessionToken")
                    } else if (!noApiKeyRequired && apiKey.isNotEmpty()) {
                        when (type) {
                            InstanceType.Tracearr ->
                                header("Authorization", "Bearer $apiKey")
                            InstanceType.Kapowarr ->
                                url.parameters.append("api_key", apiKey)
                            else ->
                                header("X-Api-Key", apiKey)
                        }
                    }
                    headers.forEach { h ->
                        header(h.key, h.value)
                    }
                }
            return response is NetworkResult.Success
        } catch (e: Exception) {
            return false
        }
    }
}
