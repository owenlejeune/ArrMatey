package com.dnfapps.arrmatey.di

import com.dnfapps.arrmatey.arr.api.client.GenericClient
import com.dnfapps.arrmatey.arr.api.client.HttpClientFactory
import com.dnfapps.arrmatey.arr.api.client.ListenarrInstantSerializer
import com.dnfapps.arrmatey.arr.api.client.logging.DynamicLogger
import com.dnfapps.arrmatey.arr.api.model.ArrMedia
import com.dnfapps.arrmatey.arr.api.model.ArrSeries
import com.dnfapps.arrmatey.arr.api.model.Book
import com.dnfapps.arrmatey.arr.api.model.Episode
import com.dnfapps.arrmatey.arr.api.model.QueueItem
import com.dnfapps.arrmatey.arr.service.ActivityQueueService
import com.dnfapps.arrmatey.arr.service.CalendarService
import com.dnfapps.arrmatey.arr.usecase.AddMediaItemUseCase
import com.dnfapps.arrmatey.arr.usecase.ApplyCustomFilterItemUseCase
import com.dnfapps.arrmatey.arr.usecase.DeleteAlbumFilesUseCase
import com.dnfapps.arrmatey.arr.usecase.DeleteAlbumUseCase
import com.dnfapps.arrmatey.arr.usecase.DeleteAudiobookFileUseCase
import com.dnfapps.arrmatey.arr.usecase.DeleteBookFilesUseCase
import com.dnfapps.arrmatey.arr.usecase.DeleteEpisodeFileUseCase
import com.dnfapps.arrmatey.arr.usecase.DeleteMediaUseCase
import com.dnfapps.arrmatey.arr.usecase.DeleteMovieFileUseCase
import com.dnfapps.arrmatey.arr.usecase.DeleteQueueItemUseCase
import com.dnfapps.arrmatey.arr.usecase.DeleteSeasonFilesUseCase
import com.dnfapps.arrmatey.arr.usecase.DownloadReleaseUseCase
import com.dnfapps.arrmatey.arr.usecase.ExecuteArrCommandUseCase
import com.dnfapps.arrmatey.arr.usecase.GetActivityTasksUseCase
import com.dnfapps.arrmatey.arr.usecase.GetAudiobookFilesUseCase
import com.dnfapps.arrmatey.arr.usecase.GetAudiobookMetadataUseCase
import com.dnfapps.arrmatey.arr.usecase.GetAudiobookPreviewPathUseCase
import com.dnfapps.arrmatey.arr.usecase.GetAuthorFilesUseCase
import com.dnfapps.arrmatey.arr.usecase.GetBookEditionUseCase
import com.dnfapps.arrmatey.arr.usecase.GetBookHistoryUseCase
import com.dnfapps.arrmatey.arr.usecase.GetCalendarUseCase
import com.dnfapps.arrmatey.arr.usecase.GetEpisodeHistoryUseCase
import com.dnfapps.arrmatey.arr.usecase.GetInstancePresencesUseCase
import com.dnfapps.arrmatey.arr.usecase.GetLibraryUseCase
import com.dnfapps.arrmatey.arr.usecase.GetLookupResultsUseCase
import com.dnfapps.arrmatey.arr.usecase.GetMediaDetailsUseCase
import com.dnfapps.arrmatey.arr.usecase.GetMovieFilesUseCase
import com.dnfapps.arrmatey.arr.usecase.GetProwlarrIndexersStatusUseCase
import com.dnfapps.arrmatey.arr.usecase.GetProwlarrIndexersUseCase
import com.dnfapps.arrmatey.arr.usecase.GetReleasesUseCase
import com.dnfapps.arrmatey.arr.usecase.GetUnifiedMediaDetailsUseCase
import com.dnfapps.arrmatey.arr.usecase.GrabProwlarrReleaseUseCase
import com.dnfapps.arrmatey.arr.usecase.ManualImportUseCase
import com.dnfapps.arrmatey.arr.usecase.PerformAutomaticSearchUseCase
import com.dnfapps.arrmatey.arr.usecase.PerformLookupUseCase
import com.dnfapps.arrmatey.arr.usecase.PerformProwlarrSearchUseCase
import com.dnfapps.arrmatey.arr.usecase.PerformRefreshUseCase
import com.dnfapps.arrmatey.arr.usecase.SmartAddMediaUseCase
import com.dnfapps.arrmatey.arr.usecase.ToggleMonitorUseCase
import com.dnfapps.arrmatey.arr.usecase.UpdateMediaUseCase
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
import com.dnfapps.arrmatey.backup.AesTransportEncryptor
import com.dnfapps.arrmatey.backup.TransportEncryptor
import com.dnfapps.arrmatey.backup.usecase.ExportDataUseCase
import com.dnfapps.arrmatey.backup.usecase.ImportDataUseCase
import com.dnfapps.arrmatey.backup.viewmodel.BackupViewModel
import com.dnfapps.arrmatey.bazarr.api.model.BazarrMediaType
import com.dnfapps.arrmatey.bazarr.state.BazarrMediaTarget
import com.dnfapps.arrmatey.bazarr.usecase.DownloadBazarrSubtitleToDeviceUseCase
import com.dnfapps.arrmatey.bazarr.usecase.GetBazarrEpisodesUseCase
import com.dnfapps.arrmatey.bazarr.usecase.GetBazarrLibraryUseCase
import com.dnfapps.arrmatey.bazarr.usecase.GetBazarrMediaDetailsUseCase
import com.dnfapps.arrmatey.bazarr.usecase.PerformBazarrAutomaticSearchUseCase
import com.dnfapps.arrmatey.bazarr.usecase.RefreshBazarrBadgesUseCase
import com.dnfapps.arrmatey.bazarr.usecase.ResetBazarrProvidersUseCase
import com.dnfapps.arrmatey.bazarr.viewmodel.BazarrDetailsViewModel
import com.dnfapps.arrmatey.bazarr.viewmodel.BazarrMediaSubtitlesViewModel
import com.dnfapps.arrmatey.bazarr.viewmodel.BazarrSubtitleSearchViewModel
import com.dnfapps.arrmatey.bazarr.viewmodel.BazarrViewModel
import com.dnfapps.arrmatey.compose.DashboardManager
import com.dnfapps.arrmatey.compose.TabManager
import com.dnfapps.arrmatey.compose.utils.ReleaseFilterBy
import com.dnfapps.arrmatey.database.ArrMateyDatabase
import com.dnfapps.arrmatey.database.CredentialMigrationUseCase
import com.dnfapps.arrmatey.database.InstanceRepository
import com.dnfapps.arrmatey.database.getRoomDatabase
import com.dnfapps.arrmatey.datastore.DataStoreFactory
import com.dnfapps.arrmatey.datastore.InstancePreferenceStoreRepository
import com.dnfapps.arrmatey.datastore.PreferencesStore
import com.dnfapps.arrmatey.discover.usecase.GlobalSearchUseCase
import com.dnfapps.arrmatey.discover.viewmodel.DiscoverViewModel
import com.dnfapps.arrmatey.discover.viewmodel.UnifiedSearchViewModel
import com.dnfapps.arrmatey.downloadclient.model.DownloadItem
import com.dnfapps.arrmatey.downloadclient.repository.DownloadClientManager
import com.dnfapps.arrmatey.downloadclient.repository.DownloadClientRepository
import com.dnfapps.arrmatey.downloadclient.service.DownloadQueueService
import com.dnfapps.arrmatey.downloadclient.usecase.AddDownloadUseCase
import com.dnfapps.arrmatey.downloadclient.usecase.CreateDownloadClientUseCase
import com.dnfapps.arrmatey.downloadclient.usecase.DeleteDownloadClientUseCase
import com.dnfapps.arrmatey.downloadclient.usecase.DeleteDownloadUseCase
import com.dnfapps.arrmatey.downloadclient.usecase.ForceStartDownloadUseCase
import com.dnfapps.arrmatey.downloadclient.usecase.GetDownloadClientByIdUseCase
import com.dnfapps.arrmatey.downloadclient.usecase.ObserveDownloadClientsUseCase
import com.dnfapps.arrmatey.downloadclient.usecase.ObserveDownloadQueueUseCase
import com.dnfapps.arrmatey.downloadclient.usecase.ObserveSelectedDownloadClientsUseCase
import com.dnfapps.arrmatey.downloadclient.usecase.PauseDownloadUseCase
import com.dnfapps.arrmatey.downloadclient.usecase.ReannounceDownloadUseCase
import com.dnfapps.arrmatey.downloadclient.usecase.RecheckDownloadUseCase
import com.dnfapps.arrmatey.downloadclient.usecase.RefreshDownloadQueueUseCase
import com.dnfapps.arrmatey.downloadclient.usecase.ResumeDownloadUseCase
import com.dnfapps.arrmatey.downloadclient.usecase.SetDownloadClientActiveUseCase
import com.dnfapps.arrmatey.downloadclient.usecase.SetDownloadQueuePriorityUseCase
import com.dnfapps.arrmatey.downloadclient.usecase.TestDownloadClientConnectionUseCase
import com.dnfapps.arrmatey.downloadclient.usecase.UpdateDownloadClientPreferencesUseCase
import com.dnfapps.arrmatey.downloadclient.usecase.UpdateDownloadClientUseCase
import com.dnfapps.arrmatey.downloadclient.viewmodel.DownloadClientDashboardViewModel
import com.dnfapps.arrmatey.downloadclient.viewmodel.DownloadClientSettingsViewModel
import com.dnfapps.arrmatey.downloadclient.viewmodel.DownloadClientsViewModel
import com.dnfapps.arrmatey.downloadclient.viewmodel.DownloadDetailsViewModel
import com.dnfapps.arrmatey.downloadclient.viewmodel.DownloadQueueViewModel
import com.dnfapps.arrmatey.instances.model.InstanceType
import com.dnfapps.arrmatey.instances.repository.InstanceManager
import com.dnfapps.arrmatey.instances.usecase.CreateInstanceUseCase
import com.dnfapps.arrmatey.instances.usecase.DeleteInstanceUseCase
import com.dnfapps.arrmatey.instances.usecase.DismissInfoCardUseCase
import com.dnfapps.arrmatey.instances.usecase.GetArrInstanceRepositoryUseCase
import com.dnfapps.arrmatey.instances.usecase.GetBazarrInstanceRepositoryUseCase
import com.dnfapps.arrmatey.instances.usecase.GetInstanceByIdUseCase
import com.dnfapps.arrmatey.instances.usecase.GetPlaybackMonitoringRepositoryUseCase
import com.dnfapps.arrmatey.instances.usecase.GetProwlarrInstanceRepositoryUseCase
import com.dnfapps.arrmatey.instances.usecase.GetSeerrInstanceRepositoryUseCase
import com.dnfapps.arrmatey.instances.usecase.GetTautulliInstanceRepositoryUseCase
import com.dnfapps.arrmatey.instances.usecase.GetTracearrInstanceRepositoryUseCase
import com.dnfapps.arrmatey.instances.usecase.ObserveAllInstancesByTypeUseCase
import com.dnfapps.arrmatey.instances.usecase.ObserveAllInstancesUseCase
import com.dnfapps.arrmatey.instances.usecase.ObserveDownloadClientPreferencesUseCase
import com.dnfapps.arrmatey.instances.usecase.ObserveInstancePreferencesUseCase
import com.dnfapps.arrmatey.instances.usecase.ObserveScopedReposByTypeUseCase
import com.dnfapps.arrmatey.instances.usecase.ObserveSelectedInstanceScopedRepoUseCase
import com.dnfapps.arrmatey.instances.usecase.ObserveSelectedInstanceUseCase
import com.dnfapps.arrmatey.instances.usecase.PlexAuthUseCase
import com.dnfapps.arrmatey.instances.usecase.SeerrAuthUseCase
import com.dnfapps.arrmatey.instances.usecase.SetInstanceActiveUseCase
import com.dnfapps.arrmatey.instances.usecase.TestInstanceConnectionUseCase
import com.dnfapps.arrmatey.instances.usecase.TestNewInstanceConnectionUseCase
import com.dnfapps.arrmatey.instances.usecase.UpdateAllPreferencesUseCase
import com.dnfapps.arrmatey.instances.usecase.UpdateCalendarFilterPreferenceUseCase
import com.dnfapps.arrmatey.instances.usecase.UpdateInstancePreferencesUseCase
import com.dnfapps.arrmatey.instances.usecase.UpdateInstanceUseCase
import com.dnfapps.arrmatey.logging.FileSink
import com.dnfapps.arrmatey.mediaserver.repository.MediaServerManager
import com.dnfapps.arrmatey.mediaserver.usecase.JellyfinQuickConnectUseCase
import com.dnfapps.arrmatey.mediaserver.usecase.ResolveSonarrEpisodeUseCase
import com.dnfapps.arrmatey.mediaserver.viewmodel.MediaServerLibraryViewModel
import com.dnfapps.arrmatey.mediaserver.viewmodel.MediaServerSettingsViewModel
import com.dnfapps.arrmatey.monitoring.usecase.GetPlaybackStreamsUseCase
import com.dnfapps.arrmatey.monitoring.usecase.TerminatePlaybackStreamUseCase
import com.dnfapps.arrmatey.monitoring.viewmodel.MonitoringHistoryViewModel
import com.dnfapps.arrmatey.monitoring.viewmodel.MonitoringViewModel
import com.dnfapps.arrmatey.newest.GetNewestDownloadableUseCase
import com.dnfapps.arrmatey.newest.NewestDownloadableViewModel
import com.dnfapps.arrmatey.notifications.NotificationCleanupUseCase
import com.dnfapps.arrmatey.notifications.ScheduleNotificationUseCase
import com.dnfapps.arrmatey.seerr.api.model.MediaIssuePackage
import com.dnfapps.arrmatey.seerr.api.model.RequestType
import com.dnfapps.arrmatey.seerr.usecase.CancelRequestUseCase
import com.dnfapps.arrmatey.seerr.usecase.ClearSeerrMediaDataUseCase
import com.dnfapps.arrmatey.seerr.usecase.CloseIssueUseCase
import com.dnfapps.arrmatey.seerr.usecase.GetCurrentSeerrUserUseCase
import com.dnfapps.arrmatey.seerr.usecase.GetDiscoverMoviesUseCase
import com.dnfapps.arrmatey.seerr.usecase.GetDiscoverTvUseCase
import com.dnfapps.arrmatey.seerr.usecase.GetGenresUseCase
import com.dnfapps.arrmatey.seerr.usecase.GetIssueDetailsUseCase
import com.dnfapps.arrmatey.seerr.usecase.GetIssuesUseCase
import com.dnfapps.arrmatey.seerr.usecase.GetPersonCreditsUseCase
import com.dnfapps.arrmatey.seerr.usecase.GetRecommendationsUseCase
import com.dnfapps.arrmatey.seerr.usecase.GetRequestsUseCase
import com.dnfapps.arrmatey.seerr.usecase.GetSeerrMediaDetailsUseCase
import com.dnfapps.arrmatey.seerr.usecase.GetSeerrMovieRatingsUseCase
import com.dnfapps.arrmatey.seerr.usecase.GetSeerrTvRatingsUseCase
import com.dnfapps.arrmatey.seerr.usecase.GetSimilarUseCase
import com.dnfapps.arrmatey.seerr.usecase.GetTrendingUseCase
import com.dnfapps.arrmatey.seerr.usecase.GetUpcomingMoviesUseCase
import com.dnfapps.arrmatey.seerr.usecase.GetUpcomingTvUseCase
import com.dnfapps.arrmatey.seerr.usecase.MarkSeerrMediaAsAvailableUseCase
import com.dnfapps.arrmatey.seerr.usecase.RemoveSeerrMediaFileUseCase
import com.dnfapps.arrmatey.seerr.usecase.SearchSeerrUseCase
import com.dnfapps.arrmatey.seerr.usecase.SetRequestApprovalStatusUseCase
import com.dnfapps.arrmatey.seerr.usecase.SubmitIssueCommentUseCase
import com.dnfapps.arrmatey.seerr.usecase.SubmitIssueUseCase
import com.dnfapps.arrmatey.seerr.usecase.SubmitRequestUseCase
import com.dnfapps.arrmatey.seerr.viewmodel.IssueDetailsViewModel
import com.dnfapps.arrmatey.seerr.viewmodel.RequestsViewModel
import com.dnfapps.arrmatey.seerr.viewmodel.SeerrMediaDetailsViewModel
import com.dnfapps.arrmatey.tautulli.viewmodel.TautulliStatsViewModel
import com.dnfapps.arrmatey.tautulli.viewmodel.TautulliUsersViewModel
import com.dnfapps.arrmatey.tmdb.api.client.TmdbClient
import com.dnfapps.arrmatey.tmdb.api.client.TmdbClientImpl
import com.dnfapps.arrmatey.tmdb.repository.TmdbRepository
import com.dnfapps.arrmatey.tmdb.repository.TmdbRepositoryImpl
import com.dnfapps.arrmatey.tracearr.usecase.GetTracearrActivityUseCase
import com.dnfapps.arrmatey.tracearr.usecase.GetTracearrHistoryUseCase
import com.dnfapps.arrmatey.tracearr.usecase.GetTracearrStatsTodayUseCase
import com.dnfapps.arrmatey.tracearr.usecase.GetTracearrStreamsUseCase
import com.dnfapps.arrmatey.tracearr.usecase.GetTracearrUsersUseCase
import com.dnfapps.arrmatey.tracearr.usecase.GetTracearrViolationsUseCase
import com.dnfapps.arrmatey.tracearr.usecase.GetUserDetailUseCase
import com.dnfapps.arrmatey.tracearr.usecase.GetUserHistoryUseCase
import com.dnfapps.arrmatey.tracearr.usecase.GetUserStatsUseCase
import com.dnfapps.arrmatey.tracearr.viewmodel.TracearrActivityViewModel
import com.dnfapps.arrmatey.tracearr.viewmodel.TracearrHistoryViewModel
import com.dnfapps.arrmatey.tracearr.viewmodel.TracearrUserViewModel
import com.dnfapps.arrmatey.tracearr.viewmodel.TracearrUsersViewModel
import com.dnfapps.arrmatey.tracearr.viewmodel.TracearrViewModel
import com.dnfapps.arrmatey.tracearr.viewmodel.TracearrViolationsViewModel
import com.dnfapps.arrmatey.utils.MokoStrings
import com.dnfapps.arrmatey.utils.NetworkConnectivityObserverFactory
import com.dnfapps.arrmatey.utils.NetworkConnectivityRepository
import com.dnfapps.arrmatey.viewmodel.UnifiedMediaDetailsViewModel
import com.dnfapps.arrmatey.webpage.repository.CustomWebpageRepository
import com.dnfapps.arrmatey.webpage.usecase.AddCustomWebpageUseCase
import com.dnfapps.arrmatey.webpage.usecase.DeleteCustomWebpageUseCase
import com.dnfapps.arrmatey.webpage.usecase.GetCustomWebpageUseCase
import com.dnfapps.arrmatey.webpage.usecase.UpdateCustomWebpageUseCase
import com.dnfapps.arrmatey.webpage.viewmodel.CustomWebpageConfigurationViewModel
import com.dnfapps.arrmatey.webpage.viewmodel.CustomWebpageViewerViewModel
import com.dnfapps.arrmatey.wol.repository.WolDeviceRepository
import com.dnfapps.arrmatey.wol.usecase.AddWolDeviceUseCase
import com.dnfapps.arrmatey.wol.usecase.DeleteWolDeviceUseCase
import com.dnfapps.arrmatey.wol.usecase.GetWolDeviceUseCase
import com.dnfapps.arrmatey.wol.usecase.UpdateWolDeviceUseCase
import com.dnfapps.arrmatey.wol.viewmodel.WolDeviceConfigurationViewModel
import dev.shivathapaa.logger.api.LogLevel
import dev.shivathapaa.logger.api.LoggerFactory
import dev.shivathapaa.logger.core.LoggerConfig
import dev.shivathapaa.logger.sink.DefaultLogSink
import io.ktor.client.plugins.logging.Logger
import kotlinx.serialization.json.Json
import kotlinx.serialization.modules.SerializersModule
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import kotlin.time.Instant
import dev.shivathapaa.logger.api.Logger as FLogger

val logging =
    module {
        single<FLogger> {
            val config =
                LoggerConfig
                    .Builder()
                    .minLevel(LogLevel.DEBUG)
                    .addSink(DefaultLogSink())
                    .addSink(FileSink("arrmatey.log"))
                    .build()

            LoggerFactory.install(config)
            LoggerFactory.get("ArrMatey")
        }
    }

val databaseModule =
    module {
        single { getRoomDatabase(get()) }
        single { get<ArrMateyDatabase>().getInstanceDao() }
        single { get<ArrMateyDatabase>().getDownloadClientDao() }
        single { get<ArrMateyDatabase>().getCustomWebpageDao() }
        single { get<ArrMateyDatabase>().getWolDeviceDao() }
        single { get<ArrMateyDatabase>().getMediaServerIntegrationDao() }
    }

val networkModule =
    module {
        single {
            Json {
                isLenient = true
                ignoreUnknownKeys = true
                encodeDefaults = true
                explicitNulls = false
                // Coerce nulls/invalid values to declared defaults instead of throwing. Some APIs
                // (e.g. Bazarr's language fields, which can be null for unrecognised codes) return
                // null for properties our models treat as non-null with a default.
                coerceInputValues = true
                serializersModule = SerializersModule {
                    contextual(Instant::class, ListenarrInstantSerializer)
                }
            }
        }

        single<Logger> { DynamicLogger(get(), get()) }

        single { HttpClientFactory(get(), get(), get()) }
//        single { get<HttpClientFactory>().createGeneric() }
        single { GenericClient(get()) }

        single<TransportEncryptor> { AesTransportEncryptor() }

        single { NetworkConnectivityObserverFactory().create() }
        single { NetworkConnectivityRepository() }
    }

val preferencesModule =
    module {
        single { DataStoreFactory() }
        single { PreferencesStore(get()) }
    }

val repositoryModule =
    module {
        single { InstanceRepository(get()) }
        single { InstancePreferenceStoreRepository(get()) }
        single { InstanceManager(get(), get(), get(), get(), get()) }

        single { DownloadClientRepository(get()) }
        single { DownloadClientManager(get(), get()) }

        single { MediaServerManager(get(), get()) }

        single { CustomWebpageRepository(get()) }
        single { WolDeviceRepository(get()) }

        single<TmdbClient> {
            val prefs = get<PreferencesStore>()
            TmdbClientImpl(get(), prefs.tmdbApiKey, prefs.tmdbLanguage, prefs.tmdbRegion)
        }
        single<TmdbRepository> { TmdbRepositoryImpl(get()) }

        single { TabManager(get(), get()) }
        single { DashboardManager(get()) }
    }

val serviceModule =
    module {
        single { ActivityQueueService(get()) }
        single { CalendarService(get(), get(), get()) }
        single { DownloadQueueService(get()) }
    }

val useCaseModule =
    module {
        factory { ApplyCustomFilterItemUseCase() }
        factory { GetArrInstanceRepositoryUseCase(get()) }
        factory { GetLibraryUseCase(get(), get(), get(), get()) }
        factory { GetMediaDetailsUseCase(get()) }
        factory { UpdateInstancePreferencesUseCase(get()) }
        factory { ObserveInstancePreferencesUseCase(get(), get()) }
        factory { AddMediaItemUseCase(get(), get()) }
        factory { GetActivityTasksUseCase(get()) }
        factory { ObserveAllInstancesByTypeUseCase(get()) }
        factory { ObserveAllInstancesUseCase(get()) }
        factory { ObserveScopedReposByTypeUseCase(get()) }
        factory { ObserveSelectedInstanceScopedRepoUseCase(get()) }
        factory { ObserveSelectedInstanceUseCase(get()) }
        factory { SetInstanceActiveUseCase(get()) }
        factory { GetLookupResultsUseCase(get()) }
        factory { PerformLookupUseCase(get()) }
        factory { AddMediaItemUseCase(get(), get()) }
        factory { GetReleasesUseCase(get()) }
        factory { DownloadReleaseUseCase(get()) }
        factory { GetMovieFilesUseCase(get()) }
        factory { TestInstanceConnectionUseCase(get()) }
        factory { TestNewInstanceConnectionUseCase(get()) }
        factory { SeerrAuthUseCase(get()) }
        factory { PlexAuthUseCase(get()) }
        factory { JellyfinQuickConnectUseCase(get()) }
        factory { ResolveSonarrEpisodeUseCase(get()) }
        factory { CreateInstanceUseCase(get(), get()) }
        factory { UpdateInstanceUseCase(get()) }
        factory { DismissInfoCardUseCase(get()) }
        factory { GetInstanceByIdUseCase(get()) }
        factory { DeleteInstanceUseCase(get()) }
        factory { DeleteSeasonFilesUseCase() }
        factory { ToggleMonitorUseCase() }
        factory { PerformAutomaticSearchUseCase() }
        factory { UpdateMediaUseCase() }
        factory { DeleteMediaUseCase() }
        factory { GetEpisodeHistoryUseCase() }
        factory { DeleteEpisodeFileUseCase() }
        factory { DeleteQueueItemUseCase(get()) }
        factory { ManualImportUseCase(get()) }
        factory { PerformRefreshUseCase() }
        factory { ExecuteArrCommandUseCase(get()) }
        factory { GetCalendarUseCase(get()) }
        factory { DeleteAlbumFilesUseCase() }
        factory { DeleteAlbumUseCase() }
        factory { GetProwlarrIndexersUseCase(get()) }
        factory { PerformProwlarrSearchUseCase(get()) }
        factory { GetNewestDownloadableUseCase() }
        factory { GrabProwlarrReleaseUseCase(get()) }
        factory { UpdateCalendarFilterPreferenceUseCase(get()) }
        factory { GetSeerrInstanceRepositoryUseCase(get()) }
        factory { SmartAddMediaUseCase(get()) }
        factory { GetUnifiedMediaDetailsUseCase(get(), get(), get(), get(), get(), get(), get(), get()) }
        factory { GetBazarrInstanceRepositoryUseCase(get()) }
        factory { GetTracearrInstanceRepositoryUseCase(get()) }
        factory { GetTautulliInstanceRepositoryUseCase(get()) }
        factory { GetPlaybackMonitoringRepositoryUseCase(get()) }
        factory { GetPlaybackStreamsUseCase(get()) }
        factory { TerminatePlaybackStreamUseCase(get()) }
        factory { GetTracearrStreamsUseCase() }
        factory { GetTracearrStatsTodayUseCase() }
        factory { GetTracearrHistoryUseCase() }
        factory { GetTracearrUsersUseCase() }
        factory { GetTracearrViolationsUseCase() }
        factory { GetTracearrActivityUseCase() }
        factory { GetUserDetailUseCase() }
        factory { GetUserStatsUseCase() }
        factory { GetUserHistoryUseCase() }
        factory { GetCurrentSeerrUserUseCase() }
        factory { GetRequestsUseCase() }
        factory { GetTrendingUseCase() }
        factory { GetDiscoverMoviesUseCase() }
        factory { GetDiscoverTvUseCase() }
        factory { GetUpcomingMoviesUseCase() }
        factory { GetUpcomingTvUseCase() }
        factory { GetGenresUseCase() }
        factory { GetRecommendationsUseCase() }
        factory { GetSimilarUseCase() }
        factory { SearchSeerrUseCase() }
        factory { GlobalSearchUseCase(get(), getOrNull(), get()) }
        factory { SubmitRequestUseCase() }
        factory { GetIssuesUseCase() }
        factory { GetPersonCreditsUseCase() }
        factory { GetIssueDetailsUseCase(get()) }
        factory { SubmitIssueUseCase(get()) }
        factory { SubmitIssueCommentUseCase(get()) }
        factory { CancelRequestUseCase() }
        factory { SetRequestApprovalStatusUseCase() }
        factory { RemoveSeerrMediaFileUseCase() }
        factory { ClearSeerrMediaDataUseCase() }
        factory { MarkSeerrMediaAsAvailableUseCase() }
        factory { GetSeerrMediaDetailsUseCase() }
        factory { GetSeerrMovieRatingsUseCase(get()) }
        factory { GetSeerrTvRatingsUseCase(get()) }
        factory { ObserveDownloadClientsUseCase(get()) }
        factory { ObserveDownloadQueueUseCase(get()) }
        factory { PauseDownloadUseCase(get(), get()) }
        factory { ResumeDownloadUseCase(get(), get()) }
        factory { ForceStartDownloadUseCase(get(), get()) }
        factory { RecheckDownloadUseCase(get(), get()) }
        factory { ReannounceDownloadUseCase(get(), get()) }
        factory { SetDownloadQueuePriorityUseCase(get(), get()) }
        factory { AddDownloadUseCase(get(), get()) }
        factory { DeleteDownloadUseCase(get(), get()) }
        factory { TestDownloadClientConnectionUseCase(get()) }
        factory { CreateDownloadClientUseCase(get()) }
        factory { DeleteDownloadClientUseCase(get()) }
        factory { UpdateDownloadClientUseCase(get()) }
        factory { GetDownloadClientByIdUseCase(get()) }
        factory { RefreshDownloadQueueUseCase(get()) }
        factory { ObserveSelectedDownloadClientsUseCase(get()) }
        factory { SetDownloadClientActiveUseCase(get()) }
        factory { GetProwlarrIndexersStatusUseCase(get()) }
        factory { GetProwlarrInstanceRepositoryUseCase(get()) }
        factory { AddCustomWebpageUseCase(get()) }
        factory { UpdateCustomWebpageUseCase(get()) }
        factory { DeleteCustomWebpageUseCase(get()) }
        factory { GetCustomWebpageUseCase(get()) }
        factory { AddWolDeviceUseCase(get()) }
        factory { UpdateWolDeviceUseCase(get()) }
        factory { DeleteWolDeviceUseCase(get()) }
        factory { GetWolDeviceUseCase(get()) }
        factory { CloseIssueUseCase(get()) }
        factory { NotificationCleanupUseCase(get()) }
        factory { ScheduleNotificationUseCase(get(), get()) }
        factory { DeleteBookFilesUseCase() }
        factory { DeleteMovieFileUseCase() }
        factory { DeleteAudiobookFileUseCase() }
        factory { GetAuthorFilesUseCase(get()) }
        factory { GetBookEditionUseCase() }
        factory { GetBookHistoryUseCase() }
        factory { UpdateDownloadClientPreferencesUseCase(get()) }
        factory { ObserveDownloadClientPreferencesUseCase(get()) }
        factory { GetAudiobookFilesUseCase(get()) }
        factory { GetAudiobookPreviewPathUseCase(get()) }
        factory { GetAudiobookMetadataUseCase() }
        factory { GetBazarrLibraryUseCase() }
        factory { RefreshBazarrBadgesUseCase() }
        factory { ResetBazarrProvidersUseCase() }
        factory { GetBazarrMediaDetailsUseCase(get()) }
        factory { GetBazarrEpisodesUseCase(get()) }
        factory { PerformBazarrAutomaticSearchUseCase() }
        factory { DownloadBazarrSubtitleToDeviceUseCase(get(), get(), get()) }
        factory { CredentialMigrationUseCase(get(), get(), get()) }
        factory { ExportDataUseCase(get(), get(), get(), get(), get(), get(), getOrNull()) }
        factory { ImportDataUseCase(get(), get(), get(), get(), get(), get(), get(), getOrNull()) }
        factory { GetInstancePresencesUseCase() }
        factory { UpdateAllPreferencesUseCase(get(), get(), getOrNull()) }
    }

val viewModelModule =
    module {
        viewModel {
            DiscoverViewModel(
                instanceManager = get(),
                instanceRepository = get(),
                getTrendingUseCase = get(),
                getDiscoverMoviesUseCase = get(),
                getDiscoverTvUseCase = get(),
                getUpcomingMoviesUseCase = get(),
                getUpcomingTvUseCase = get(),
                getGenresUseCase = get(),
                globalSearchUseCase = get(),
                preferencesStore = get(),
                tmdbRepository = get(),
                mediaServerManager = getOrNull(),
            )
        }
        viewModelOf(::ActivityQueueViewModel)
        viewModel { params ->
            val firstParam: Any = params[0]
            val types: List<InstanceType> = when (firstParam) {
                is List<*> -> firstParam.filterIsInstance<InstanceType>()
                is InstanceType -> listOf(firstParam)
                else -> emptyList()
            }
            ArrMediaViewModel(
                instanceTypes = types,
                getArrInstanceRepositoryUseCase = get(),
                getLibraryUseCase = get(),
                updatePreferencesUseCase = get(),
                updateAllPreferencesUseCase = get(),
                instancePreferenceStoreRepository = get(),
                toggleMonitorUseCase = get(),
                performAutomaticSearchUseCase = get(),
                updateMediaUseCase = get(),
                deleteMediaUseCase = get(),
                performRefreshUseCase = get(),
                getBazarrInstanceRepositoryUseCase = get(),
                executeArrCommandUseCase = get(),
                getActivityTasksUseCase = get(),
            )
        }
        viewModel { params ->
            UnifiedMediaDetailsViewModel(
                arrId = if (params.size() > 0) params[0] else null,
                tmdbId = if (params.size() > 1) params[1] else null,
                tvdbId = if (params.size() > 2) params[2] else null,
                instanceType = if (params.size() > 3) params[3] else null,
                requestType = if (params.size() > 4) params[4] else null,
                initialForcedInstanceId = if (params.size() > 5) params[5] else null,
                mediaServerItemId = if (params.size() > 6) params[6] else null,
                mediaServerType = if (params.size() > 7) params[7] else null,
                initialTitle = if (params.size() > 8) params[8] else null,
                initialYear = if (params.size() > 9) params[9] else null,
                getUnifiedMediaDetailsUseCase = get(),
                smartAddMediaUseCase = get(),
                getArrInstanceRepositoryUseCase = get(),
                getSeerrInstanceRepositoryUseCase = get(),
                getBazarrInstanceRepositoryUseCase = get(),
                getTracearrInstanceRepositoryUseCase = get(),
                getPlaybackMonitoringRepositoryUseCase = get(),
                toggleMonitorUseCase = get(),
                updateMediaUseCase = get(),
                deleteMediaUseCase = get(),
                performRefreshUseCase = get(),
                performAutomaticSearchUseCase = get(),
                submitRequestUseCase = get(),
                cancelRequestUseCase = get(),
                setRequestApprovalStatusUseCase = get(),
                deleteSeasonFilesUseCase = get(),
                deleteAlbumFilesUseCase = get(),
                deleteAlbumUseCase = get(),
                deleteMovieFileUseCase = get(),
                deleteAudiobookFileUseCase = get(),
                deleteEpisodeFileUseCase = get(),
                submitIssueUseCase = get(),
                observeInstancePreferencesUseCase = get(),
                updateInstancePreferencesUseCase = get(),
                observeScopedReposByTypeUseCase = get(),
                getInstancePresencesUseCase = get(),
                deleteQueueItemUseCase = get(),
                activityQueueService = get(),
                removeSeerrMediaFileUseCase = get(),
                clearSeerrMediaDataUseCase = get(),
                markSeerrMediaAsAvailableUseCase = get(),
                getRecommendationsUseCase = get(),
                getSimilarUseCase = get(),
                preferencesStore = get(),
                logger = get(),
                tmdbRepository = get(),
                mediaServerManager = getOrNull(),
            )
        }
        viewModel { params ->
            val firstParam: Any = params[0]
            val types: List<InstanceType> = when (firstParam) {
                is List<*> -> firstParam.filterIsInstance<InstanceType>()
                is InstanceType -> listOf(firstParam)
                else -> emptyList()
            }
            InstancesViewModel(types, get(), get(), get())
        }
        viewModel { (type: InstanceType, instanceId: Long?) ->
            ArrSearchViewModel(type, instanceId, get(), get(), get(), get(), get())
        }
        viewModel { (preview: ArrMedia, type: InstanceType) ->
            MediaPreviewViewModel(preview, type, get(), get(), get(), get(), get(), get(), get(), get())
        }
        viewModel { (type: InstanceType, defaultFilter: ReleaseFilterBy, instanceId: Long?) ->
            InteractiveSearchViewModel(type, defaultFilter, instanceId, get(), get(), get(), get())
        }

        viewModel { params ->
            val seriesId: Long = params[0]
            val episode: Episode = params[1]
            val series: ArrSeries? = if (params.size() > 2) params[2] else null
            EpisodeDetailsViewModel(
                seriesId = seriesId,
                episode = episode,
                getArrInstanceRepositoryUseCase = get(),
                toggleMonitorUseCase = get(),
                performAutomaticSearchUseCase = get(),
                getEpisodeHistoryUseCase = get(),
                deleteEpisodeUseCase = get(),
                getActivityTasksUseCase = get(),
                deleteQueueItemUseCase = get(),
                getTracearrInstanceRepositoryUseCase = get(),
                getPlaybackMonitoringRepositoryUseCase = getOrNull(),
                preferencesStore = get(),
                mediaServerManager = getOrNull(),
                initialSeries = series,
            )
        }
        viewModel {
            MoreScreenViewModel(
                instanceRepository = get(),
                downloadClientRepository = get(),
                customWebpageRepository = get(),
                wolDeviceRepository = get(),
                testInstanceConnectionUseCase = get(),
                testDownloadClientConnectionUseCase = get(),
                preferencesStore = get(),
                instancePreferenceStoreRepository = get(),
                updateInstancePreferencesUseCase = get(),
                updateAllPreferencesUseCase = get(),
                tmdbRepository = get(),
            )
        }
        viewModelOf(::AddInstanceViewModel)
        viewModel { (instanceId: Long) ->
            EditInstanceViewModel(instanceId, get(), get(), get(), get(), get(), get(), get())
        }
        viewModel { (instanceId: Long) ->
            ArrInstanceDashboardViewModel(instanceId, get(), get(), get(), get(), get())
        }
        viewModel { (clientId: Long) ->
            DownloadClientDashboardViewModel(clientId, get())
        }
        viewModelOf(::CalendarViewModel)
        viewModelOf(::RequestsViewModel)
        viewModel { (tmdbId: Long, mediaType: RequestType) ->
            SeerrMediaDetailsViewModel(tmdbId, mediaType, get(), get(), get(), get(), get(), get(), get(), get(), get(), getOrNull())
        }
        viewModelOf(::BazarrViewModel)
        viewModel { (target: BazarrMediaTarget) ->
            BazarrSubtitleSearchViewModel(target, get())
        }
        viewModel { (target: BazarrMediaTarget) ->
            BazarrMediaSubtitlesViewModel(target, get(), get())
        }
        viewModelOf(::ProwlarrIndexersViewModel)
        viewModelOf(::ProwlarrSearchViewModel)
        viewModelOf(::NewestDownloadableViewModel)
        viewModelOf(::DownloadQueueViewModel)
        viewModel { (item: DownloadItem) ->
            DownloadDetailsViewModel(item, get())
        }
        viewModel { (clientId: Long?) ->
            DownloadClientSettingsViewModel(clientId, get(), get(), get(), get(), get(), get())
        }
        viewModelOf(::DownloadClientsViewModel)
        viewModel { (webpageId: Long?) ->
            CustomWebpageConfigurationViewModel(webpageId, get(), get(), get(), get())
        }
        viewModel { (deviceId: Long?) ->
            WolDeviceConfigurationViewModel(deviceId, get(), get(), get(), get())
        }
        viewModel { (webpageId: Long) ->
            CustomWebpageViewerViewModel(webpageId, get(), get())
        }
        viewModel { (issuePackage: MediaIssuePackage) ->
            IssueDetailsViewModel(
                issuePackage,
                get(),
                get(),
                get(),
                get<GetSeerrInstanceRepositoryUseCase>(),
                get<GetCurrentSeerrUserUseCase>(),
            )
        }
        viewModel { (authorId: Long, book: Book) ->
            BookDetailsViewModel(authorId, book, get(), get(), get(), get(), get(), get())
        }

        viewModel { (id: Long, type: BazarrMediaType) ->
            BazarrDetailsViewModel(id, type, get(), get(), get(), get(), get())
        }
        viewModelOf(::CombinedDashboardViewModel)
        viewModelOf(::MonitoringViewModel)
        viewModelOf(::MonitoringHistoryViewModel)
        viewModelOf(::TracearrViewModel)
        viewModelOf(::TracearrHistoryViewModel)
        viewModelOf(::TracearrUsersViewModel)
        viewModelOf(::TautulliUsersViewModel)
        viewModelOf(::TautulliStatsViewModel)
        viewModelOf(::TracearrViolationsViewModel)
        viewModelOf(::TracearrActivityViewModel)
        viewModel { (userRef: String) ->
            TracearrUserViewModel(userRef, get(), get(), get(), get())
        }
        viewModel { BackupViewModel(get(), get(), get(), get(), get(), getOrNull()) }
        viewModel {
            UnifiedLibraryViewModel(
                get(),
                get(),
                get(),
                get(),
                get(),
                get(),
                get(),
                get(),
                get(),
                get(),
                get(),
                get(),
                get(),
                get(),
                get(),
                getOrNull(),
            )
        }
        viewModel { (item: QueueItem) ->
            ManualImportViewModel(item, get(), get())
        }
        viewModel { UnifiedSearchViewModel(get(), get(), get(), getOrNull()) }
        viewModelOf(::MediaServerSettingsViewModel)
        viewModelOf(::MediaServerLibraryViewModel)
    }

val resourcesModule =
    module {
        single { MokoStrings() }
    }

expect fun platformModules(): List<Module>

fun appModules() = listOf(
    logging,
    networkModule,
    databaseModule,
    preferencesModule,
    repositoryModule,
    serviceModule,
    useCaseModule,
    viewModelModule,
    resourcesModule,
) + platformModules()
