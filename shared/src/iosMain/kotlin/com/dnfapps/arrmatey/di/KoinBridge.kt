package com.dnfapps.arrmatey.di

import com.dnfapps.arrmatey.arr.api.client.GenericClient
import com.dnfapps.arrmatey.arr.api.model.ArrMedia
import com.dnfapps.arrmatey.arr.api.model.Book
import com.dnfapps.arrmatey.arr.api.model.Episode
import com.dnfapps.arrmatey.arr.api.model.QueueItem
import com.dnfapps.arrmatey.arr.viewmodel.ActivityQueueViewModel
import com.dnfapps.arrmatey.arr.viewmodel.AddInstanceViewModel
import com.dnfapps.arrmatey.arr.viewmodel.ArrInstanceDashboardViewModel
import com.dnfapps.arrmatey.arr.viewmodel.ArrMediaViewModel
import com.dnfapps.arrmatey.arr.viewmodel.ArrSearchViewModel
import com.dnfapps.arrmatey.arr.viewmodel.BookDetailsViewModel
import com.dnfapps.arrmatey.arr.viewmodel.CalendarViewModel
import com.dnfapps.arrmatey.arr.viewmodel.CombinedDashboardViewModel
import com.dnfapps.arrmatey.arr.viewmodel.EditInstanceViewModel
import com.dnfapps.arrmatey.arr.viewmodel.EpisodeDetailsViewModel
import com.dnfapps.arrmatey.arr.viewmodel.InstancesViewModel
import com.dnfapps.arrmatey.arr.viewmodel.InteractiveSearchViewModel
import com.dnfapps.arrmatey.arr.viewmodel.ManualImportViewModel
import com.dnfapps.arrmatey.arr.viewmodel.MediaPreviewViewModel
import com.dnfapps.arrmatey.arr.viewmodel.MoreScreenViewModel
import com.dnfapps.arrmatey.arr.viewmodel.ProwlarrIndexersViewModel
import com.dnfapps.arrmatey.arr.viewmodel.ProwlarrSearchViewModel
import com.dnfapps.arrmatey.arr.viewmodel.UnifiedLibraryViewModel
import com.dnfapps.arrmatey.backup.viewmodel.BackupViewModel
import com.dnfapps.arrmatey.bazarr.api.model.BazarrMediaType
import com.dnfapps.arrmatey.bazarr.state.BazarrMediaTarget
import com.dnfapps.arrmatey.bazarr.viewmodel.BazarrDetailsViewModel
import com.dnfapps.arrmatey.bazarr.viewmodel.BazarrMediaSubtitlesViewModel
import com.dnfapps.arrmatey.bazarr.viewmodel.BazarrSubtitleSearchViewModel
import com.dnfapps.arrmatey.bazarr.viewmodel.BazarrViewModel
import com.dnfapps.arrmatey.compose.TabManager
import com.dnfapps.arrmatey.compose.utils.ReleaseFilterBy
import com.dnfapps.arrmatey.database.InstanceRepository
import com.dnfapps.arrmatey.datastore.PreferencesStore
import com.dnfapps.arrmatey.discover.viewmodel.DiscoverViewModel
import com.dnfapps.arrmatey.discover.viewmodel.UnifiedSearchViewModel
import com.dnfapps.arrmatey.downloadclient.model.DownloadItem
import com.dnfapps.arrmatey.downloadclient.viewmodel.DownloadClientDashboardViewModel
import com.dnfapps.arrmatey.downloadclient.viewmodel.DownloadClientSettingsViewModel
import com.dnfapps.arrmatey.downloadclient.viewmodel.DownloadClientsViewModel
import com.dnfapps.arrmatey.downloadclient.viewmodel.DownloadDetailsViewModel
import com.dnfapps.arrmatey.downloadclient.viewmodel.DownloadQueueViewModel
import com.dnfapps.arrmatey.instances.model.InstanceType
import com.dnfapps.arrmatey.instances.repository.InstanceManager
import com.dnfapps.arrmatey.mediaserver.model.MediaServerType
import com.dnfapps.arrmatey.mediaserver.repository.MediaServerManager
import com.dnfapps.arrmatey.mediaserver.usecase.ResolveSonarrEpisodeUseCase
import com.dnfapps.arrmatey.mediaserver.viewmodel.MediaServerLibraryViewModel
import com.dnfapps.arrmatey.mediaserver.viewmodel.MediaServerSettingsViewModel
import com.dnfapps.arrmatey.monitoring.viewmodel.MonitoringHistoryViewModel
import com.dnfapps.arrmatey.monitoring.viewmodel.MonitoringViewModel
import com.dnfapps.arrmatey.seerr.api.model.MediaIssuePackage
import com.dnfapps.arrmatey.seerr.api.model.RequestType
import com.dnfapps.arrmatey.seerr.viewmodel.IssueDetailsViewModel
import com.dnfapps.arrmatey.seerr.viewmodel.RequestsViewModel
import com.dnfapps.arrmatey.seerr.viewmodel.SeerrMediaDetailsViewModel
import com.dnfapps.arrmatey.tautulli.viewmodel.TautulliStatsViewModel
import com.dnfapps.arrmatey.tautulli.viewmodel.TautulliUsersViewModel
import com.dnfapps.arrmatey.tracearr.viewmodel.TracearrActivityViewModel
import com.dnfapps.arrmatey.tracearr.viewmodel.TracearrHistoryViewModel
import com.dnfapps.arrmatey.tracearr.viewmodel.TracearrUserViewModel
import com.dnfapps.arrmatey.tracearr.viewmodel.TracearrUsersViewModel
import com.dnfapps.arrmatey.tracearr.viewmodel.TracearrViewModel
import com.dnfapps.arrmatey.tracearr.viewmodel.TracearrViolationsViewModel
import com.dnfapps.arrmatey.utils.MokoStrings
import com.dnfapps.arrmatey.viewmodel.UnifiedMediaDetailsViewModel
import com.dnfapps.arrmatey.webpage.viewmodel.CustomWebpageConfigurationViewModel
import com.dnfapps.arrmatey.webpage.viewmodel.CustomWebpageViewerViewModel
import com.dnfapps.arrmatey.wol.viewmodel.WolDeviceConfigurationViewModel
import org.koin.core.component.KoinComponent
import org.koin.core.parameter.parametersOf

object KoinBridge : KoinComponent {
    fun getActivityQueueViewModel(): ActivityQueueViewModel = getKoin().get()

    fun getManualImportViewModel(item: QueueItem): ManualImportViewModel = getKoin().get { parametersOf(item) }

    fun getArrMediaViewModel(type: InstanceType): ArrMediaViewModel = getKoin().get { parametersOf(type) }

    fun getArrMediaViewModel(types: List<InstanceType>): ArrMediaViewModel = getKoin().get { parametersOf(types) }

    fun getInstancesViewModel(type: InstanceType): InstancesViewModel = getKoin().get { parametersOf(type) }

    fun getInstancesViewModel(types: List<InstanceType>): InstancesViewModel = getKoin().get { parametersOf(types) }

    fun getArrSearchViewModel(
        type: InstanceType,
        instanceId: Long?,
    ): ArrSearchViewModel = getKoin().get { parametersOf(type, instanceId) }

    fun getMediaPreviewViewModel(
        preview: ArrMedia,
        type: InstanceType,
    ): MediaPreviewViewModel = getKoin().get { parametersOf(preview, type) }

    fun getInteractiveSearchViewModel(
        type: InstanceType,
        defaultFilter: ReleaseFilterBy,
        instanceId: Long? = null,
    ): InteractiveSearchViewModel = getKoin().get { parametersOf(type, defaultFilter, instanceId) }

    fun getEpisodeDetailsViewModel(
        seriesId: Long,
        episode: Episode,
    ): EpisodeDetailsViewModel = getKoin().get { parametersOf(seriesId, episode) }

    fun getMoreScreenViewModel(): MoreScreenViewModel = getKoin().get()

    fun getAddInstanceViewModel(): AddInstanceViewModel = getKoin().get()

    fun getEditInstanceViewModel(instanceId: Long): EditInstanceViewModel = getKoin().get { parametersOf(instanceId) }

    fun getCalendarViewModel(): CalendarViewModel = getKoin().get()

    fun getArrInstanceDashboardViewModel(instanceId: Long): ArrInstanceDashboardViewModel = getKoin().get { parametersOf(instanceId) }

    fun getDownloadClientDashboardViewModel(clientId: Long): DownloadClientDashboardViewModel = getKoin().get { parametersOf(clientId) }

    fun getRequestsViewModel(): RequestsViewModel = getKoin().get()

    fun getDiscoverViewModel(): DiscoverViewModel = getKoin().get()

    fun getSeerrMediaDetailsViewModel(
        tmdbId: Long,
        mediaType: RequestType,
    ): SeerrMediaDetailsViewModel = getKoin().get { parametersOf(tmdbId, mediaType) }

    fun getUnifiedMediaDetailsViewModel(
        arrId: Long?,
        tmdbId: Long?,
        tvdbId: Long?,
        instanceType: InstanceType?,
        requestType: RequestType?,
        instanceId: Long?,
        mediaServerItemId: String? = null,
        mediaServerType: MediaServerType? = null,
        initialTitle: String? = null,
        initialYear: Int? = null,
    ): UnifiedMediaDetailsViewModel = getKoin().get {
        parametersOf(
            arrId,
            tmdbId,
            tvdbId,
            instanceType,
            requestType,
            instanceId,
            mediaServerItemId,
            mediaServerType,
            initialTitle,
            initialYear,
        )
    }

    fun getIssueDetailsViewModel(issuePackage: MediaIssuePackage): IssueDetailsViewModel = getKoin().get { parametersOf(issuePackage) }

    fun getDownloadQueueViewModel(): DownloadQueueViewModel = getKoin().get()

    fun getDownloadDetailsViewModel(item: DownloadItem): DownloadDetailsViewModel = getKoin().get { parametersOf(item) }

    fun getDownloadClientSettingsViewModel(clientId: Long?): DownloadClientSettingsViewModel = getKoin().get { parametersOf(clientId) }

    fun getDownloadClientsViewModel(): DownloadClientsViewModel = getKoin().get()

    fun getProwlarrIndexersViewModel(): ProwlarrIndexersViewModel = getKoin().get()

    fun getProwlarrSearchViewModel(): ProwlarrSearchViewModel = getKoin().get()

    fun getBazarrViewModel(): BazarrViewModel = getKoin().get()

    fun getBazarrDetailsViewModel(
        id: Long,
        type: BazarrMediaType,
    ): BazarrDetailsViewModel = getKoin().get { parametersOf(id, type) }

    fun getBazarrSubtitleSearchViewModel(target: BazarrMediaTarget): BazarrSubtitleSearchViewModel = getKoin().get { parametersOf(target) }

    fun getBazarrMediaSubtitlesViewModel(target: BazarrMediaTarget): BazarrMediaSubtitlesViewModel = getKoin().get { parametersOf(target) }

    fun getCustomWebpageConfigurationViewModel(webpageId: Long?): CustomWebpageConfigurationViewModel = getKoin().get { parametersOf(webpageId) }

    fun getWolDeviceConfigurationViewModel(deviceId: Long?): WolDeviceConfigurationViewModel = getKoin().get { parametersOf(deviceId) }

    fun getCustomWebpageViewerViewModel(webpageId: Long): CustomWebpageViewerViewModel = getKoin().get { parametersOf(webpageId) }

    fun getBookDetailsViewModel(
        authorId: Long,
        book: Book,
    ): BookDetailsViewModel = getKoin().get { parametersOf(authorId, book) }

    fun getDashboardViewModel(): CombinedDashboardViewModel = getKoin().get()

    fun getTracearrViewModel(): TracearrViewModel = getKoin().get()

    fun getMonitoringViewModel(): MonitoringViewModel = getKoin().get()

    fun getMonitoringHistoryViewModel(): MonitoringHistoryViewModel = getKoin().get()

    fun getTracearrHistoryViewModel(): TracearrHistoryViewModel = getKoin().get()

    fun getTracearrUsersViewModel(): TracearrUsersViewModel = getKoin().get()

    fun getTautulliUsersViewModel(): TautulliUsersViewModel = getKoin().get()

    fun getTautulliStatsViewModel(): TautulliStatsViewModel = getKoin().get()

    fun getTracearrViolationsViewModel(): TracearrViolationsViewModel = getKoin().get()

    fun getTracearrActivityViewModel(): TracearrActivityViewModel = getKoin().get()

    fun getTracearrUserViewModel(userRef: String): TracearrUserViewModel = getKoin().get { parametersOf(userRef) }

    fun getBackupViewModel(): BackupViewModel = getKoin().get()

    fun getGenericClient(): GenericClient = getKoin().get()

    fun getTabManager(): TabManager = getKoin().get()

    fun getPreferencesStore(): PreferencesStore = getKoin().get()

    fun getMokoStrings(): MokoStrings = getKoin().get()

    fun getUnifiedLibraryViewModel(): UnifiedLibraryViewModel = getKoin().get()

    fun getUnifiedSearchViewModel(): UnifiedSearchViewModel = getKoin().get()

    fun getInstanceRepository(): InstanceRepository = getKoin().get()

    fun getInstanceManager(): InstanceManager = getKoin().get()

    fun getMediaServerManager(): MediaServerManager = getKoin().get()

    fun getMediaServerSettingsViewModel(): MediaServerSettingsViewModel = getKoin().get()

    fun getMediaServerLibraryViewModel(): MediaServerLibraryViewModel = getKoin().get()
    fun getResolveSonarrEpisodeUseCase(): ResolveSonarrEpisodeUseCase = getKoin().get()
}
