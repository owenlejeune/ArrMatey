package com.dnfapps.arrmatey.navigation

import androidx.navigation3.runtime.NavKey
import com.dnfapps.arrmatey.arr.api.model.ArrSeries
import com.dnfapps.arrmatey.arr.api.model.Author
import com.dnfapps.arrmatey.arr.api.model.Book
import com.dnfapps.arrmatey.arr.api.model.Episode
import com.dnfapps.arrmatey.bazarr.api.model.BazarrMediaType
import com.dnfapps.arrmatey.discover.model.DiscoverCategory
import com.dnfapps.arrmatey.instances.model.InstanceType
import com.dnfapps.arrmatey.mediaserver.model.MediaServerType
import com.dnfapps.arrmatey.newest.ReleaseKind
import com.dnfapps.arrmatey.seerr.api.model.RequestType

sealed interface MediaScreen : NavKey {
    data class Details(
        val id: Long? = null,
        val tmdbId: Long? = null,
        val tvdbId: Long? = null,
        val requestType: RequestType? = null,
        val type: InstanceType? = null,
        val instanceId: Long? = null,
        val episodeId: Long? = null,
        val mediaServerItemId: String? = null,
        val mediaServerType: MediaServerType? = null,
        val initialTitle: String? = null,
        val initialYear: Int? = null,
    ) : MediaScreen

    data class Preview<T>(
        val item: T,
        val type: InstanceType? = null,
    ) : MediaScreen

    data class Search(
        val query: String = "",
        val type: InstanceType? = null,
        val instanceId: Long? = null,
    ) : MediaScreen

    data class GlobalSearch(
        val query: String = "",
    ) : MediaScreen

    data class MovieReleases(
        val movieId: Long,
        val instanceId: Long? = null,
    ) : MediaScreen

    data class EpisodeDetails(
        val series: ArrSeries,
        val episode: Episode,
        val instanceId: Long? = null,
    ) : MediaScreen

    data class BookDetails(
        val author: Author,
        val book: Book,
        val instanceId: Long? = null,
    ) : MediaScreen

    data class SeriesRelease(
        val seriesId: Long? = null,
        val seasonNumber: Int? = null,
        val episodeId: Long? = null,
        val instanceId: Long? = null,
    ) : MediaScreen

    data class AlbumRelease(
        val albumId: Long,
        val artistId: Long? = null,
        val instanceId: Long? = null,
    ) : MediaScreen

    data class BookRelease(
        val bookId: Long,
        val instanceId: Long? = null,
    ) : MediaScreen

    data class ComicReleases(
        val mediaId: Long,
        val isVolume: Boolean = false,
        val instanceId: Long? = null,
    ) : MediaScreen

    data class AudiobookRelease(
        val audiobookId: Long?,
        val query: String,
        val instanceId: Long? = null,
    ) : MediaScreen

    data class PersonDetails(
        val personId: Long,
    ) : MediaScreen

    data class PersonWebView(
        val url: String,
    ) : MediaScreen

    data class TracearrUser(
        val userRef: String,
    ) : MediaScreen

    data class ManualImport(
        val initialInstanceId: Long? = null,
    ) : MediaScreen
}

sealed interface ArrScreen : NavKey {
    data object Library : ArrScreen
}

sealed interface SeerrScreen : NavKey {
    data object Home : SeerrScreen
}

sealed interface DiscoverScreen : NavKey {
    data object Home : DiscoverScreen

    data class Category(
        val category: DiscoverCategory,
    ) : DiscoverScreen

    data class Prowlarr(
        val kind: ReleaseKind,
    ) : DiscoverScreen
}

sealed interface CalendarScreen : NavKey {
    data object Home : CalendarScreen
}

sealed interface ActivityScreen : NavKey {
    data object Home : ActivityScreen
}

sealed interface SettingsScreen : NavKey {
    data object Landing : SettingsScreen

    data class AddInstance(
        val type: InstanceType = InstanceType.Sonarr,
    ) : SettingsScreen

    data class EditInstance(
        val id: Long,
    ) : SettingsScreen

    data object Dev : SettingsScreen

    data object Onboarding : SettingsScreen

    data object TabPreferences : SettingsScreen

    data object ShortcutPreferences : SettingsScreen

    data object Services : SettingsScreen

    data object NetworkSecurity : SettingsScreen

    data object UserInterface : SettingsScreen

    data object Integrations : SettingsScreen

    data object BackupRestore : SettingsScreen

    data class ArrDashboard(
        val id: Long,
    ) : SettingsScreen

    data class DownloadClientDashboard(
        val id: Long,
    ) : SettingsScreen

    data object AddDownloadClient : SettingsScreen

    data class EditDownloadClient(
        val id: Long,
    ) : SettingsScreen

    data object AddCustomWebpage : SettingsScreen

    data class EditCustomWebpage(
        val id: Long,
    ) : SettingsScreen

    data object AddWolDevice : SettingsScreen

    data class EditWolDevice(
        val id: Long,
    ) : SettingsScreen

    data class ConfigureMediaServer(
        val serverType: MediaServerType,
    ) : SettingsScreen

    data class ManualImport(
        val initialInstanceId: Long? = null,
    ) : SettingsScreen
}

sealed interface DashboardScreen : NavKey {
    data object Main : DashboardScreen

    data class ArrDashboard(
        val id: Long,
    ) : DashboardScreen

    data object Activity : DashboardScreen

    data object Downloads : DashboardScreen

    data object Calendar : DashboardScreen

    data object Prowlarr : DashboardScreen

    data object ProwlarrIndexers : DashboardScreen

    data object Bazarr : DashboardScreen
}

sealed interface ProwlarrScreen : NavKey {
    data object Home : ProwlarrScreen

    data object Indexers : ProwlarrScreen
}

sealed interface BazarrScreen : NavKey {
    data object Library : BazarrScreen

    data class Details(
        val id: Long,
        val type: BazarrMediaType,
    ) : BazarrScreen
}

sealed interface TracearrScreen : NavKey {
    data object Main : TracearrScreen

    data object History : TracearrScreen

    data class User(
        val ref: String,
    ) : TracearrScreen

    data object Users : TracearrScreen

    data object Violations : TracearrScreen

    data object Activity : TracearrScreen

    data object Stats : TracearrScreen
}

sealed interface MediaServerLibraryScreen : NavKey {
    data object Library : MediaServerLibraryScreen
}

sealed interface DownloadsScreen : NavKey {
    data object List : DownloadsScreen

    data class Details(
        val clientId: Long,
        val itemId: String,
    ) : DownloadsScreen
}
