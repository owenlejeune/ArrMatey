package com.dnfapps.arrmatey.instances.model

import androidx.compose.ui.graphics.Color
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.dnfapps.arrmatey.arr.api.model.MockMedia
import com.dnfapps.arrmatey.database.EncryptedString
import com.dnfapps.arrmatey.seerr.api.model.RequestType
import com.dnfapps.arrmatey.shared.*
import com.dnfapps.arrmatey.shared.MR
import com.dnfapps.arrmatey.ui.theme.ArrBazarr
import com.dnfapps.arrmatey.ui.theme.ArrBlue
import com.dnfapps.arrmatey.ui.theme.ArrGreen
import com.dnfapps.arrmatey.ui.theme.ArrLightPurple
import com.dnfapps.arrmatey.ui.theme.ArrOrange
import com.dnfapps.arrmatey.ui.theme.ArrPurple
import com.dnfapps.arrmatey.ui.theme.ArrRed
import com.dnfapps.arrmatey.ui.theme.ArrYellowDark
import com.dnfapps.arrmatey.ui.theme.ChaptarrRed
import com.dnfapps.arrmatey.ui.theme.TautulliOrange
import com.dnfapps.arrmatey.ui.theme.TracearrBlue
import com.dnfapps.arrmatey.utils.AspectRatio
import com.dnfapps.arrmatey.utils.getNetworkUtils
import dev.icerock.moko.resources.ImageResource
import dev.icerock.moko.resources.StringResource
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNames

@Entity(
    tableName = "instances",
    indices = [
        Index(value = ["url"], unique = true),
        Index(value = ["label"], unique = true),
    ],
)
data class Instance(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: InstanceType,
    val label: String,
    val url: String,
    val apiKey: EncryptedString,
    val noApiKeyRequired: Boolean = false,
    val enabled: Boolean = true,
    val slowInstance: Boolean = false,
    val customTimeout: Long? = null,
    val selected: Boolean = false,
    val notificationsEnabled: Boolean = false,
    val headers: List<InstanceHeader> = emptyList(),
    val localNetworkEnabled: Boolean = false,
    val localNetworkSsids: List<String> = emptyList(),
    val localNetworkEndpoint: String? = null,
    val seerrAuthType: SeerrAuthType = SeerrAuthType.ApiKey,
    val sessionToken: EncryptedString = EncryptedString(""),
    val tlsTrustMode: TlsTrustMode = TlsTrustMode.SystemDefault,
    val customCaCertificate: String? = null,
) {
    fun getEffectiveBaseUrl(): String = getEffectiveBaseUrlForNetwork(isUsingLocalNetwork())

    fun getEffectiveBaseUrlForNetwork(isLocalNetwork: Boolean): String = if (isLocalNetwork && !localNetworkEndpoint.isNullOrBlank()) {
        localNetworkEndpoint
    } else {
        url
    }

    fun isUsingLocalNetwork(): Boolean = isUsingLocalNetworkForSsid(safeCurrentWifiSsid())

    fun isUsingLocalNetworkForSsid(currentSsid: String?): Boolean = localNetworkEnabled &&
        !localNetworkEndpoint.isNullOrBlank() &&
        currentSsid != null &&
        localNetworkSsids.any { it.equals(currentSsid, ignoreCase = true) }

    fun getActiveHeaders(): List<InstanceHeader> {
        val currentSsid = safeCurrentWifiSsid()
        return getActiveHeadersForNetwork(isUsingLocalNetworkForSsid(currentSsid), currentSsid)
    }

    fun getActiveHeadersForNetwork(
        isLocalNetwork: Boolean,
        currentSsid: String?,
    ): List<InstanceHeader> = headers.filter { it.shouldSend(isLocalNetwork, currentSsid) }

    private fun safeCurrentWifiSsid(): String? = try {
        getNetworkUtils().getCurrentWifiSsid()
    } catch (e: Exception) {
        null
    }

    val supportsManualImport: Boolean
        get() = type.supportsManualImport
}

@Serializable
enum class InstanceType(
    val resource: StringResource,
    val icon: ImageResource,
    val tabIcon: ImageResource,
    val github: String,
    val website: String,
    val defaultPort: Int,
    val supportsActivityQueue: Boolean,
    val apiBase: String,
    val testEndpoint: String,
    val includeTopLevelAutomaticSearchOption: Boolean,
    val aspectRatio: AspectRatio,
    val supportsNotifications: Boolean,
    val getApiKeyEndpoint: String? = null,
    val mockCover: ImageResource? = null,
    val mockMedia: MockMedia = MockMedia.Default,
    val associatedColor: Color,
    val associatedRequestType: RequestType? = null,
) {
    Sonarr(
        resource = MR.strings.sonarr_description,
        github = "https://github.com/Sonarr/Sonarr",
        website = "https://sonarr.tv/",
        icon = MR.images.sonarr,
        tabIcon = MR.images.sonarr_tab,
        defaultPort = 8989,
        supportsActivityQueue = true,
        apiBase = "api/v3",
        testEndpoint = "system/status",
        getApiKeyEndpoint = "settings/general",
        includeTopLevelAutomaticSearchOption = true,
        aspectRatio = AspectRatio.Poster,
        supportsNotifications = true,
        mockCover = MR.images.sonarr_mock_poster,
        mockMedia = MockMedia.Sonarr,
        associatedColor = ArrBlue,
        associatedRequestType = RequestType.Tv,
    ),
    Radarr(
        resource = MR.strings.radarr_description,
        github = "https://github.com/Radarr/Radarr",
        website = "https://radarr.video/",
        icon = MR.images.radarr,
        tabIcon = MR.images.radarr_tab,
        defaultPort = 7878,
        supportsActivityQueue = true,
        apiBase = "api/v3",
        testEndpoint = "system/status",
        getApiKeyEndpoint = "settings/general",
        includeTopLevelAutomaticSearchOption = false,
        aspectRatio = AspectRatio.Poster,
        supportsNotifications = true,
        mockCover = MR.images.radarr_mock_poster,
        mockMedia = MockMedia.Radarr,
        associatedColor = ArrOrange,
        associatedRequestType = RequestType.Movie,
    ),
    Lidarr(
        resource = MR.strings.lidarr_description,
        github = "https://github.com/Lidarr/Lidarr",
        website = "https://lidarr.audio/",
        icon = MR.images.lidarr,
        tabIcon = MR.images.lidarr_tab,
        defaultPort = 8686,
        supportsActivityQueue = true,
        apiBase = "api/v1",
        testEndpoint = "system/status",
        getApiKeyEndpoint = "settings/general",
        includeTopLevelAutomaticSearchOption = true,
        aspectRatio = AspectRatio.Cover,
        supportsNotifications = true,
        mockCover = MR.images.lidarr_mock_cover,
        mockMedia = MockMedia.Lidarr,
        associatedColor = ArrGreen,
    ),
    Chaptarr(
        resource = MR.strings.chaptarr_description,
        github = "https://github.com/Chaptarr/chaptarr",
        website = "https://wiki.chaptarr.com/",
        icon = MR.images.chaptarr,
        tabIcon = MR.images.chaptarr_tab,
        defaultPort = 8789,
        supportsActivityQueue = true,
        apiBase = "api/v1",
        testEndpoint = "system/status",
        getApiKeyEndpoint = "settings/general",
        includeTopLevelAutomaticSearchOption = true,
        aspectRatio = AspectRatio.Cover,
        supportsNotifications = true,
        mockCover = MR.images.readarr_mock_cover,
        mockMedia = MockMedia.Chaptarr,
        associatedColor = ChaptarrRed,
    ),

    @OptIn(ExperimentalSerializationApi::class)
    @JsonNames("Booksehlf", "Booksehelf", "Bookshelf")
    Bookshelf(
        resource = MR.strings.bookshelf_description,
        github = "https://github.com/pennydreadful/bookshelf",
        website = "https://github.com/pennydreadful/bookshelf",
        icon = MR.images.bookshelf,
        tabIcon = MR.images.bookshelf_tab,
        defaultPort = 8787,
        supportsActivityQueue = true,
        apiBase = "api/v1",
        testEndpoint = "system/status",
        getApiKeyEndpoint = "settings/general",
        includeTopLevelAutomaticSearchOption = true,
        aspectRatio = AspectRatio.Cover,
        supportsNotifications = true,
        mockCover = MR.images.readarr_mock_cover,
        mockMedia = MockMedia.Readarr,
        associatedColor = ArrRed,
    ),
    Listenarr(
        resource = MR.strings.lidarr_description,
        github = "https://github.com/Listenarrs/Listenarr",
        website = "getlistenarr.com",
        icon = MR.images.listenarr,
        tabIcon = MR.images.listenarr_tab,
        defaultPort = 4545,
        supportsActivityQueue = true,
        apiBase = "api/v1",
        testEndpoint = "system/info",
        getApiKeyEndpoint = "settings#general",
        includeTopLevelAutomaticSearchOption = false,
        aspectRatio = AspectRatio.Cover,
        supportsNotifications = true,
        mockCover = MR.images.readarr_mock_cover,
        mockMedia = MockMedia.Listenarr,
        associatedColor = ArrLightPurple,
    ),
    Kapowarr(
        resource = MR.strings.kapowarr_description,
        github = "https://github.com/Casvt/Kapowarr",
        website = "https://github.com/Casvt/Kapowarr",
        icon = MR.images.kapowarr,
        tabIcon = MR.images.kapowarr_tab,
        defaultPort = 5656,
        supportsActivityQueue = true,
        apiBase = "api",
        testEndpoint = "system/status",
        getApiKeyEndpoint = "settings/general",
        includeTopLevelAutomaticSearchOption = true,
        aspectRatio = AspectRatio.Poster,
        supportsNotifications = true,
        mockCover = MR.images.kapowarr_mock_poster,
        mockMedia = MockMedia.Kapowarr,
        associatedColor = ArrYellowDark,
    ),
    Seerr(
        resource = MR.strings.seerr_description,
        github = "https://github.com/seerr-team/seerr",
        website = "https://docs.seerr.dev/",
        icon = MR.images.seerr,
        tabIcon = MR.images.seerr_tab,
        defaultPort = 5055,
        supportsActivityQueue = false,
        apiBase = "api/v1",
        testEndpoint = "auth/me",
        getApiKeyEndpoint = "settings/main",
        includeTopLevelAutomaticSearchOption = false,
        aspectRatio = AspectRatio.Poster,
        supportsNotifications = false,
        associatedColor = ArrPurple,
    ),
    Prowlarr(
        resource = MR.strings.prowlarr_description,
        github = "https://github.com/Prowlarr/Prowlarr",
        website = "https://prowlarr.com/",
        icon = MR.images.prowlarr,
        tabIcon = MR.images.prowlarr_tab,
        defaultPort = 9696,
        supportsActivityQueue = false,
        apiBase = "api/v1",
        testEndpoint = "system/status",
        getApiKeyEndpoint = "settings/general",
        includeTopLevelAutomaticSearchOption = false,
        aspectRatio = AspectRatio.Cover,
        supportsNotifications = false,
        associatedColor = ArrOrange,
    ),
    Bazarr(
        resource = MR.strings.bazarr_description,
        github = "https://github.com/morpheus65535/bazarr",
        website = "https://www.bazarr.media/",
        icon = MR.images.bazarr,
        tabIcon = MR.images.bazarr_tab,
        defaultPort = 6767,
        supportsActivityQueue = false,
        apiBase = "api",
        testEndpoint = "system/status",
        getApiKeyEndpoint = "settings/general",
        includeTopLevelAutomaticSearchOption = false,
        aspectRatio = AspectRatio.Poster,
        supportsNotifications = false,
        associatedColor = ArrBazarr,
    ),
    Tracearr(
        resource = MR.strings.tracearr_description,
        github = "https://github.com/connorgallopo/tracearr",
        website = "https://www.tracearr.com/",
        icon = MR.images.tracearr,
        tabIcon = MR.images.tracearr_tab,
        defaultPort = 3000,
        supportsActivityQueue = false,
        apiBase = "api",
        testEndpoint = "v2/public/docs",
        getApiKeyEndpoint = "settings",
        includeTopLevelAutomaticSearchOption = false,
        aspectRatio = AspectRatio.Poster,
        supportsNotifications = false,
        associatedColor = TracearrBlue,
    ),
    Tautulli(
        resource = MR.strings.tautulli_description,
        github = "https://github.com/Tautulli/Tautulli",
        website = "https://tautulli.com/",
        icon = MR.images.tautulli,
        tabIcon = MR.images.tautulli_tab,
        defaultPort = 8181,
        supportsActivityQueue = false,
        apiBase = "api/v2",
        testEndpoint = "?cmd=server_status",
        getApiKeyEndpoint = "settings#tab_tabs-web_interface",
        includeTopLevelAutomaticSearchOption = false,
        aspectRatio = AspectRatio.Poster,
        supportsNotifications = false,
        associatedColor = TautulliOrange,
    ),
    ;

    companion object {
        fun arrs() = listOf(Sonarr, Radarr, Lidarr, Chaptarr, Bookshelf, Listenarr, Kapowarr)
    }

    val isBookshelfOrChaptarr: Boolean
        get() = this == Bookshelf || this == Chaptarr

    val isReadarrFamily: Boolean
        get() = this == Bookshelf || this == Listenarr || this == Chaptarr

    val supportsManualImport: Boolean
        get() = when (this) {
            Sonarr, Radarr, Lidarr, Chaptarr, Bookshelf -> true
            else -> false
        }
}
