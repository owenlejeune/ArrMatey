package com.dnfapps.arrmatey.arr.api.model

import com.dnfapps.arrmatey.instances.model.Instance
import com.dnfapps.arrmatey.instances.model.InstanceType
import kotlinx.serialization.Serializable

@Serializable
data class ArrImage(
    val coverType: CoverType = CoverType.Undefined,
    val url: String? = null,
    val remoteUrl: String? = null,
) {
    fun rebuildWithLocalUrls(
        instance: Instance,
        apiBase: String? = null,
    ): ArrImage {
        val effectiveBase = instance.getEffectiveBaseUrl()
        val localUrl = url?.takeIf { it.startsWith("/") }
        val publicUrl = remoteUrl?.takeIf { it.startsWith("http", ignoreCase = true) }
        val resolvedApiBase =
            apiBase
                ?: extractApiVersionBase(localUrl)
                ?: publicUrl
                    ?.takeIf { it.startsWith(effectiveBase.trimEnd('/'), ignoreCase = true) }
                    ?.let { extractApiVersionBase(it) }
                ?: instance.type.apiBase
        val apiUrl = localUrl?.let { mediaCoverApiUrl(instance, it, resolvedApiBase) }
        return when {
            apiUrl != null -> copy(remoteUrl = apiUrl)
            publicUrl != null -> this
            localUrl != null -> copy(remoteUrl = joinInstanceUrl(effectiveBase, localUrl))
            remoteUrl?.startsWith("/") == true -> copy(remoteUrl = joinInstanceUrl(effectiveBase, remoteUrl))
            else -> this
        }
    }
}

private val mediaCoverPath = Regex("""(?:/[^/]+)*/MediaCover/(?:(Albums|Books)/)?(\d+)/([^/?]+)(?:\?(.*))?$""", RegexOption.IGNORE_CASE)
private val apiVersionMediaCoverRegex = Regex("""/(api/v\d+)/mediacover/""", RegexOption.IGNORE_CASE)

private fun extractApiVersionBase(urlOrPath: String?): String? = urlOrPath
    ?.let { apiVersionMediaCoverRegex.find(it)?.groupValues?.getOrNull(1) }
    ?.lowercase()

// /MediaCover/ only accepts a UI login session; the API mediacover route accepts the API key header.
private fun mediaCoverApiUrl(
    instance: Instance,
    localUrl: String,
    apiBase: String,
): String? {
    val (subFolder, id, file, query) = mediaCoverPath.find(localUrl)?.destructured ?: return null
    val entity =
        when (instance.type) {
            InstanceType.Sonarr, InstanceType.Radarr -> if (subFolder.isEmpty()) "" else return null
            InstanceType.Lidarr ->
                when {
                    subFolder.isEmpty() -> "artist/"
                    subFolder.equals("Albums", ignoreCase = true) -> "album/"
                    else -> return null
                }
            InstanceType.Bookshelf, InstanceType.Chaptarr ->
                when {
                    subFolder.isEmpty() -> "author/"
                    subFolder.equals("Books", ignoreCase = true) -> "book/"
                    else -> return null
                }
            else -> return null
        }
    val baseUrl = instance.getEffectiveBaseUrl().trimEnd('/')
    val path = "$baseUrl/${apiBase.trim('/')}/mediacover/$entity$id/$file"
    return if (query.isEmpty()) path else "$path?$query"
}

// Local paths from Arr/Bazarr already include the server's URL base (e.g. /sonarr/MediaCover/...).
internal fun joinInstanceUrl(
    instanceUrl: String,
    path: String,
): String {
    val base = instanceUrl.trimEnd('/')
    val basePath = base.substringAfter("://").substringAfter('/', "").let { if (it.isEmpty()) "" else "/$it" }
    val pathIncludesBase =
        basePath.isNotEmpty() &&
            (path.equals(basePath, ignoreCase = true) || path.startsWith("$basePath/", ignoreCase = true))
    return if (pathIncludesBase) base.dropLast(basePath.length) + path else base + path
}
