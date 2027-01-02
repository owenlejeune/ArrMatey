package com.dnfapps.arrmatey.discover.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dnfapps.arrmatey.arr.api.model.ArrMedia
import com.dnfapps.arrmatey.arr.api.model.ArrMovie
import com.dnfapps.arrmatey.arr.api.model.CalendarItem
import com.dnfapps.arrmatey.arr.api.model.hasDownloadedFiles
import com.dnfapps.arrmatey.client.paging.PagedData
import com.dnfapps.arrmatey.client.paging.PagingController
import com.dnfapps.arrmatey.compose.utils.SortOrder
import com.dnfapps.arrmatey.database.InstanceRepository
import com.dnfapps.arrmatey.datastore.DiscoverSectionPreferences
import com.dnfapps.arrmatey.datastore.PreferencesStore
import com.dnfapps.arrmatey.datastore.SeeMoreFilterSerializer
import com.dnfapps.arrmatey.discover.model.CLEAN_TITLE_REGEX
import com.dnfapps.arrmatey.discover.model.DiscoverCategory
import com.dnfapps.arrmatey.discover.model.DiscoverFilterState
import com.dnfapps.arrmatey.discover.model.DiscoverLibraryIndex
import com.dnfapps.arrmatey.discover.model.DiscoverMediaServerIndex
import com.dnfapps.arrmatey.discover.model.DiscoverSortBy
import com.dnfapps.arrmatey.discover.model.SearchResult
import com.dnfapps.arrmatey.discover.usecase.GlobalSearchUseCase
import com.dnfapps.arrmatey.extensions.mergeWithLibrary
import com.dnfapps.arrmatey.instances.model.Instance
import com.dnfapps.arrmatey.instances.model.InstanceType
import com.dnfapps.arrmatey.instances.repository.InstanceManager
import com.dnfapps.arrmatey.instances.repository.SeerrInstanceRepository
import com.dnfapps.arrmatey.mediaserver.model.MediaType
import com.dnfapps.arrmatey.mediaserver.model.UnifiedMediaItem
import com.dnfapps.arrmatey.mediaserver.repository.MediaServerManager
import com.dnfapps.arrmatey.newest.NewestDownloadableItem
import com.dnfapps.arrmatey.newest.NewestDownloadableState
import com.dnfapps.arrmatey.seerr.api.model.DiscoverResult
import com.dnfapps.arrmatey.seerr.api.model.Genre
import com.dnfapps.arrmatey.seerr.api.model.RequestType
import com.dnfapps.arrmatey.seerr.usecase.GetDiscoverMoviesUseCase
import com.dnfapps.arrmatey.seerr.usecase.GetDiscoverTvUseCase
import com.dnfapps.arrmatey.seerr.usecase.GetGenresUseCase
import com.dnfapps.arrmatey.seerr.usecase.GetTrendingUseCase
import com.dnfapps.arrmatey.seerr.usecase.GetUpcomingMoviesUseCase
import com.dnfapps.arrmatey.seerr.usecase.GetUpcomingTvUseCase
import com.dnfapps.arrmatey.tmdb.repository.TmdbRepository
import com.dnfapps.networking.asSuccess
import com.dnfapps.networking.onSuccess
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class DiscoverViewModel(
    private val instanceManager: InstanceManager,
    private val instanceRepository: InstanceRepository,
    private val getTrendingUseCase: GetTrendingUseCase,
    private val getDiscoverMoviesUseCase: GetDiscoverMoviesUseCase,
    private val getDiscoverTvUseCase: GetDiscoverTvUseCase,
    private val getUpcomingMoviesUseCase: GetUpcomingMoviesUseCase,
    private val getUpcomingTvUseCase: GetUpcomingTvUseCase,
    private val getGenresUseCase: GetGenresUseCase,
    private val globalSearchUseCase: GlobalSearchUseCase,
    private val preferencesStore: PreferencesStore,
    private val tmdbRepository: TmdbRepository,
    private val mediaServerManager: MediaServerManager? = null,
) : ViewModel() {
    private val seerrRepository: StateFlow<SeerrInstanceRepository?> =
        instanceManager
            .getSelectedSeerrRepository()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = null,
            )

    val instances: StateFlow<List<Instance>> =
        instanceRepository.allInstancesFlow
            .map { all -> all.filter { it.type == InstanceType.Seerr } }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyList(),
            )

    val selectedInstance: StateFlow<Instance?> =
        seerrRepository
            .map { it?.instance }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = null,
            )

    private val tmdbApiKeyFlow =
        preferencesStore.tmdbApiKey
            .map { it?.trim()?.takeIf { key -> key.isNotBlank() } }
            .distinctUntilChanged()

    val isDiscoverConfigured: StateFlow<Boolean> =
        combine(selectedInstance, tmdbApiKeyFlow) { instance, tmdbKey ->
            instance != null || tmdbKey != null
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = false,
        )

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private var trendingPagingController: PagingController<DiscoverResult>? = null
    private var moviesPagingController: PagingController<DiscoverResult>? = null
    private var tvPagingController: PagingController<DiscoverResult>? = null
    private var upcomingMoviesPagingController: PagingController<DiscoverResult>? = null
    private var upcomingTvPagingController: PagingController<DiscoverResult>? = null
    private var searchPagingController: PagingController<DiscoverResult>? = null
    private var searchJob: Job? = null

    private val allLibraries: StateFlow<List<ArrMedia>> =
        instanceManager
            .observeAllArrLibraries()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyList(),
            )

    val allMediaServerItems: StateFlow<List<UnifiedMediaItem>> =
        mediaServerManager?.allMediaServerItems ?: MutableStateFlow(emptyList())

    val discoverSectionPreferences: StateFlow<DiscoverSectionPreferences> =
        preferencesStore.discoverSectionPreferences
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DiscoverSectionPreferences())

    private val categoryFilterStates = DiscoverCategory.entries.associateWith {
        MutableStateFlow(DiscoverFilterState())
    }

    private val _movieGenres = MutableStateFlow<List<Genre>>(emptyList())
    val movieGenres: StateFlow<List<Genre>> = _movieGenres.asStateFlow()

    private val _tvGenres = MutableStateFlow<List<Genre>>(emptyList())
    val tvGenres: StateFlow<List<Genre>> = _tvGenres.asStateFlow()

    fun getGenresForCategory(category: DiscoverCategory): StateFlow<List<Genre>> = when (category) {
        DiscoverCategory.POPULAR_MOVIES, DiscoverCategory.UPCOMING_MOVIES -> movieGenres
        DiscoverCategory.POPULAR_SERIES, DiscoverCategory.UPCOMING_SERIES -> tvGenres
        DiscoverCategory.PROWLARR_MOVIES -> movieGenres
        DiscoverCategory.PROWLARR_SERIES -> tvGenres
        DiscoverCategory.TRENDING -> combine(movieGenres, tvGenres) { movies, tvs ->
            (movies + tvs).distinctBy { it.id }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList(),
        )
    }

    fun getFilterStateForCategory(category: DiscoverCategory): StateFlow<DiscoverFilterState> = categoryFilterStates[category]?.asStateFlow() ?: MutableStateFlow(DiscoverFilterState()).asStateFlow()

    fun updateFilterStateForCategory(category: DiscoverCategory, state: DiscoverFilterState) {
        categoryFilterStates[category]?.value = state
        preferencesStore.saveSeeMoreFilter(SeeMoreFilterSerializer.discoverKey(category.name), state)
    }

    fun resetFilterStateForCategory(category: DiscoverCategory) {
        categoryFilterStates[category]?.value = DiscoverFilterState()
        preferencesStore.saveSeeMoreFilter(SeeMoreFilterSerializer.discoverKey(category.name), null)
    }

    /** Restores each See More screen's saved filter and sort. */
    private fun restoreFilterStates() {
        viewModelScope.launch {
            val saved = preferencesStore.seeMoreFilters.first()
            categoryFilterStates.forEach { (category, state) ->
                saved[SeeMoreFilterSerializer.discoverKey(category.name)]?.let { state.value = it }
            }
        }
    }

    private fun enrichItems(
        items: List<DiscoverResult>,
        mediaServerItems: List<UnifiedMediaItem>,
        arrLibraries: List<ArrMedia>,
    ): List<DiscoverResult> {
        val libraryIndex = DiscoverLibraryIndex(arrLibraries)
        val serverIndex = DiscoverMediaServerIndex(mediaServerItems)
        return items.map { item ->
            val expectedMediaType = when (item.mediaType) {
                RequestType.Movie -> MediaType.MOVIE
                RequestType.Tv -> MediaType.SHOW
                RequestType.Person -> MediaType.UNKNOWN
            }
            val year = (item.releaseDate ?: item.firstAirDate)?.take(4)?.toIntOrNull()
            val mediaServerMatch = serverIndex.findMatch(
                tmdbId = item.id,
                tvdbId = item.mediaInfo?.tvdbId,
                title = item.title ?: item.name,
                year = year,
                mediaType = expectedMediaType,
            )

            val cleanTitle = (item.title ?: item.name)?.replace(CLEAN_TITLE_REGEX, "")?.lowercase()
            val arrMatch = when (item.mediaType) {
                RequestType.Movie -> {
                    libraryIndex.findMovie(
                        tmdbId = item.id,
                        mediaInfoTmdbId = item.mediaInfo?.tmdbId,
                        cleanTitle = cleanTitle,
                    )
                }
                RequestType.Tv -> {
                    libraryIndex.findSeries(
                        tmdbId = item.id,
                        tvdbId = item.mediaInfo?.tvdbId,
                        mediaInfoTmdbId = item.mediaInfo?.tmdbId,
                        mediaInfoTvdbId = item.mediaInfo?.tvdbId,
                        cleanTitle = cleanTitle,
                    )
                }
                RequestType.Person -> null
            }

            item.copy(
                mediaServerItem = mediaServerMatch,
                inArrLibrary = arrMatch != null,
                hasArrFiles = arrMatch?.hasDownloadedFiles == true,
            )
        }
    }

    private fun sortDiscoverItems(
        items: List<DiscoverResult>,
        sortBy: DiscoverSortBy,
        sortOrder: SortOrder,
    ): List<DiscoverResult> {
        val comparator: Comparator<DiscoverResult> = when (sortBy) {
            DiscoverSortBy.POPULARITY -> compareBy { it.popularity }
            DiscoverSortBy.RATING -> compareBy<DiscoverResult> { it.voteAverage }.thenBy { it.voteCount }
            DiscoverSortBy.RELEASE_DATE -> compareBy { it.releaseDate ?: it.firstAirDate ?: "" }
            DiscoverSortBy.TITLE -> compareBy { it.title }
        }

        return if (sortOrder == SortOrder.Desc) {
            items.sortedWith(comparator.reversed())
        } else {
            items.sortedWith(comparator)
        }
    }

    private fun enrichAndFilter(
        sourceFlow: StateFlow<PagedData<DiscoverResult>>,
        category: DiscoverCategory,
    ): StateFlow<PagedData<DiscoverResult>> = combine(
        sourceFlow,
        allMediaServerItems,
        allLibraries,
        discoverSectionPreferences,
        getFilterStateForCategory(category),
    ) { pagedData, mediaServerItems, arrLibraries, prefs, categoryFilter ->
        val enrichedItems = enrichItems(pagedData.items, mediaServerItems, arrLibraries)

        var filteredItems = enrichedItems.filter { item ->
            val shouldHide = prefs.hideInLibraryContent || categoryFilter.hideInLibrary
            if (shouldHide && item.isAvailableInLibrary) return@filter false
            true
        }

        filteredItems = filteredItems.filter { item ->
            categoryFilter.matchesGenres(item.genreIds) && categoryFilter.matchesLanguage(item.originalLanguage)
        }

        // Prowlarr rows keep their newest-first feed order until another sort is chosen.
        val keepFeedOrder = category.isProwlarr && categoryFilter.sortBy == DiscoverFilterState().sortBy && categoryFilter.sortOrder == DiscoverFilterState().sortOrder
        if (!keepFeedOrder) {
            filteredItems = sortDiscoverItems(filteredItems, categoryFilter.sortBy, categoryFilter.sortOrder)
        }

        pagedData.copy(items = filteredItems)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = PagedData(),
    )

    fun getRawItemsForCategory(category: DiscoverCategory): StateFlow<List<DiscoverResult>> {
        val rawFlow = when (category) {
            DiscoverCategory.TRENDING -> _trendingState
            DiscoverCategory.POPULAR_MOVIES -> _moviesState
            DiscoverCategory.POPULAR_SERIES -> _tvState
            DiscoverCategory.UPCOMING_MOVIES -> _upcomingMoviesState
            DiscoverCategory.UPCOMING_SERIES -> _upcomingTvState
            // Prowlarr rows are filtered in NewestDownloadableViewModel.
            DiscoverCategory.PROWLARR_MOVIES -> _prowlarrMoviesState
            DiscoverCategory.PROWLARR_SERIES -> _prowlarrTvState
        }
        return combine(
            rawFlow,
            allMediaServerItems,
            allLibraries,
        ) { pagedData, mediaServerItems, arrLibraries ->
            enrichItems(pagedData.items, mediaServerItems, arrLibraries)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList(),
        )
    }

    private val _trendingState = MutableStateFlow(PagedData<DiscoverResult>())
    val trendingState: StateFlow<PagedData<DiscoverResult>> = enrichAndFilter(_trendingState, DiscoverCategory.TRENDING)

    private val _moviesState = MutableStateFlow(PagedData<DiscoverResult>())
    val moviesState: StateFlow<PagedData<DiscoverResult>> = enrichAndFilter(_moviesState, DiscoverCategory.POPULAR_MOVIES)

    private val _tvState = MutableStateFlow(PagedData<DiscoverResult>())
    val tvState: StateFlow<PagedData<DiscoverResult>> = enrichAndFilter(_tvState, DiscoverCategory.POPULAR_SERIES)

    private val _upcomingMoviesState = MutableStateFlow(PagedData<DiscoverResult>())
    val upcomingMoviesState: StateFlow<PagedData<DiscoverResult>> = enrichAndFilter(_upcomingMoviesState, DiscoverCategory.UPCOMING_MOVIES)

    private val _upcomingTvState = MutableStateFlow(PagedData<DiscoverResult>())
    val upcomingTvState: StateFlow<PagedData<DiscoverResult>> = enrichAndFilter(_upcomingTvState, DiscoverCategory.UPCOMING_SERIES)

    private val _prowlarrMoviesState = MutableStateFlow(PagedData<DiscoverResult>())
    val prowlarrMoviesState: StateFlow<PagedData<DiscoverResult>> = enrichAndFilter(_prowlarrMoviesState, DiscoverCategory.PROWLARR_MOVIES)

    private val _prowlarrTvState = MutableStateFlow(PagedData<DiscoverResult>())
    val prowlarrTvState: StateFlow<PagedData<DiscoverResult>> = enrichAndFilter(_prowlarrTvState, DiscoverCategory.PROWLARR_SERIES)

    /**
     * Feeds Prowlarr's newest releases into the Prowlarr Discover rows and their See More
     * screens, as Seerr titles, so they use the same cards, filters and details as the
     * other rows. Releases Seerr could not match are not shown there.
     */
    fun updateProwlarrItems(
        category: DiscoverCategory,
        feed: NewestDownloadableState,
    ) {
        val items = (feed as? NewestDownloadableState.Success)
            ?.let { NewestDownloadableItem.asDiscoverResults(it.items, includeUnmatched = false) }
            .orEmpty()
        val state = PagedData(
            items = items,
            totalItemCount = items.size,
            isLoading = feed is NewestDownloadableState.Loading,
            error = (feed as? NewestDownloadableState.Error)?.message,
        )
        when (category) {
            DiscoverCategory.PROWLARR_MOVIES -> _prowlarrMoviesState.value = state
            DiscoverCategory.PROWLARR_SERIES -> _prowlarrTvState.value = state
            else -> Unit
        }
    }

    val isInitialLoading: StateFlow<Boolean> =
        combine(
            _trendingState,
            _moviesState,
            _tvState,
            _upcomingMoviesState,
            _upcomingTvState,
            discoverSectionPreferences,
        ) { flows ->
            @Suppress("UNCHECKED_CAST")
            val trending = flows[0] as PagedData<DiscoverResult>

            @Suppress("UNCHECKED_CAST")
            val movies = flows[1] as PagedData<DiscoverResult>

            @Suppress("UNCHECKED_CAST")
            val tv = flows[2] as PagedData<DiscoverResult>

            @Suppress("UNCHECKED_CAST")
            val upcomingMovies = flows[3] as PagedData<DiscoverResult>

            @Suppress("UNCHECKED_CAST")
            val upcomingTv = flows[4] as PagedData<DiscoverResult>
            val prefs = flows[5] as DiscoverSectionPreferences

            val visible = prefs.visibleCategories.toSet()
            val statesMap =
                mapOf(
                    DiscoverCategory.TRENDING to trending,
                    DiscoverCategory.POPULAR_MOVIES to movies,
                    DiscoverCategory.POPULAR_SERIES to tv,
                    DiscoverCategory.UPCOMING_MOVIES to upcomingMovies,
                    DiscoverCategory.UPCOMING_SERIES to upcomingTv,
                )
            visible.any { category ->
                val state = statesMap[category]
                state != null && state.isLoading && state.items.isEmpty()
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = false,
        )

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchState = MutableStateFlow<List<SearchResult>>(emptyList())

    val searchState: StateFlow<List<SearchResult>> =
        combine(_searchState, allLibraries) { results, libraries ->
            val libraryIndex = DiscoverLibraryIndex(libraries)
            results.map { result ->
                when (result) {
                    is SearchResult.ArrMediaResult -> {
                        val merged = listOf(result.media).mergeWithLibrary(libraries).first()
                        result.copy(media = merged)
                    }

                    is SearchResult.SeerrMediaResult -> {
                        val tmdbId = result.result.id
                        val cleanTitle = (result.result.title ?: result.result.name)?.replace(CLEAN_TITLE_REGEX, "")?.lowercase()
                        val match =
                            if (result.result.mediaType == RequestType.Movie) {
                                libraryIndex.findMovie(tmdbId = tmdbId, cleanTitle = cleanTitle)
                            } else if (result.result.mediaType == RequestType.Tv) {
                                libraryIndex.findSeries(tmdbId = tmdbId, cleanTitle = cleanTitle)
                            } else {
                                null
                            }

                        if (match != null) {
                            val instanceId =
                                (match as? ArrMovie)?.instanceId
                                    ?: (match as? CalendarItem)?.instanceId
                                    ?: instanceManager
                                        .getAllArrRepositories()
                                        .firstOrNull { repo ->
                                            repo.library.value
                                                ?.asSuccess()
                                                ?.data
                                                ?.any { it.id == match.id } == true
                                        }?.instance
                                        ?.id
                            SearchResult.ArrMediaResult(
                                media = match,
                                instanceId = instanceId,
                                originalRank = result.originalRank,
                            )
                        } else {
                            result
                        }
                    }

                    is SearchResult.SeerrPersonResult -> result
                    is SearchResult.MediaServerResult -> result
                }
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList(),
        )

    private val _isSearching = MutableStateFlow(false)
    val isSearching: StateFlow<Boolean> = _isSearching.asStateFlow()

    val searchShowBanners: StateFlow<Boolean> =
        preferencesStore.searchShowBanners
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = false,
            )

    init {
        restoreFilterStates()
        observeRepository()
        observeSearchQuery()
    }

    private fun observeRepository() {
        viewModelScope.launch {
            combine(seerrRepository, tmdbApiKeyFlow) { repo, tmdbKey ->
                repo to (if (repo == null) tmdbKey else null)
            }.distinctUntilChanged { old, new ->
                old.first?.instance?.id == new.first?.instance?.id && old.second == new.second
            }.collectLatest { (repo, _) ->
                this@launch.launch {
                    getGenresUseCase.getMovieGenres(repo, tmdbRepository).onSuccess { genres ->
                        _movieGenres.value = genres
                    }
                    getGenresUseCase.getTvGenres(repo, tmdbRepository).onSuccess { genres ->
                        _tvGenres.value = genres
                    }
                }
                this@launch.launch {
                    val controller =
                        getTrendingUseCase.createPagingController(repo, tmdbRepository, viewModelScope)
                    trendingPagingController = controller
                    controller.loadInitialPage()
                    controller.state.collect {
                        _trendingState.value = it
                    }
                }
                this@launch.launch {
                    val controller =
                        getDiscoverMoviesUseCase.createPagingController(repo, tmdbRepository, viewModelScope)
                    moviesPagingController = controller
                    controller.loadInitialPage()
                    controller.state.collect {
                        _moviesState.value = it
                    }
                }
                this@launch.launch {
                    val controller =
                        getDiscoverTvUseCase.createPagingController(repo, tmdbRepository, viewModelScope)
                    tvPagingController = controller
                    controller.loadInitialPage()
                    controller.state.collect {
                        _tvState.value = it
                    }
                }
                this@launch.launch {
                    val controller =
                        getUpcomingMoviesUseCase.createPagingController(repo, tmdbRepository, viewModelScope)
                    upcomingMoviesPagingController = controller
                    controller.loadInitialPage()
                    controller.state.collect {
                        _upcomingMoviesState.value = it
                    }
                }
                this@launch.launch {
                    val controller =
                        getUpcomingTvUseCase.createPagingController(repo, tmdbRepository, viewModelScope)
                    upcomingTvPagingController = controller
                    controller.loadInitialPage()
                    controller.state.collect {
                        _upcomingTvState.value = it
                    }
                }
            }
        }
    }

    private fun observeSearchQuery() {
        viewModelScope.launch {
            searchQuery
                .debounce(500.milliseconds)
                .distinctUntilChanged()
                .collectLatest { query ->
                    if (query.isNotEmpty()) {
                        performSearch(query)
                    } else {
                        searchJob?.cancel()
                        _searchState.value = emptyList()
                        _isSearching.value = false
                    }
                }
        }
    }

    private fun performSearch(query: String) {
        searchJob?.cancel()
        searchJob =
            viewModelScope.launch {
                _isSearching.value = true
                _searchState.value = emptyList()
                globalSearchUseCase(query).collect { results ->
                    _searchState.value = results
                }
                _isSearching.value = false
            }
    }

    fun updateSearchQuery(query: String) {
        if (_searchQuery.value != query) {
            searchJob?.cancel()
            _isSearching.value = false
            _searchQuery.value = query
            if (query.isEmpty()) {
                _searchState.value = emptyList()
            }
        }
    }

    fun loadNextTrendingPage() {
        trendingPagingController?.loadNextPage()
    }

    fun loadNextMoviesPage() {
        moviesPagingController?.loadNextPage()
    }

    fun loadNextTvPage() {
        tvPagingController?.loadNextPage()
    }

    fun loadNextUpcomingMoviesPage() {
        upcomingMoviesPagingController?.loadNextPage()
    }

    fun loadNextUpcomingTvPage() {
        upcomingTvPagingController?.loadNextPage()
    }

    fun getStateForCategory(category: DiscoverCategory): StateFlow<PagedData<DiscoverResult>> = when (category) {
        DiscoverCategory.TRENDING -> trendingState
        DiscoverCategory.POPULAR_MOVIES -> moviesState
        DiscoverCategory.POPULAR_SERIES -> tvState
        DiscoverCategory.UPCOMING_MOVIES -> upcomingMoviesState
        DiscoverCategory.UPCOMING_SERIES -> upcomingTvState
        // Prowlarr rows are drawn from NewestDownloadableViewModel.
        DiscoverCategory.PROWLARR_MOVIES -> prowlarrMoviesState
        DiscoverCategory.PROWLARR_SERIES -> prowlarrTvState
    }

    fun loadNextPageForCategory(category: DiscoverCategory) {
        when (category) {
            DiscoverCategory.TRENDING -> loadNextTrendingPage()
            DiscoverCategory.POPULAR_MOVIES -> loadNextMoviesPage()
            DiscoverCategory.POPULAR_SERIES -> loadNextTvPage()
            DiscoverCategory.UPCOMING_MOVIES -> loadNextUpcomingMoviesPage()
            DiscoverCategory.UPCOMING_SERIES -> loadNextUpcomingTvPage()
            DiscoverCategory.PROWLARR_MOVIES, DiscoverCategory.PROWLARR_SERIES -> Unit
        }
    }

    fun updateDiscoverSectionPreferences(prefs: DiscoverSectionPreferences) {
        preferencesStore.saveDiscoverSectionPreferences(prefs)
    }

    fun resetDiscoverSectionPreferences() {
        preferencesStore.resetDiscoverSectionPreferences()
    }

    fun refresh() {
        viewModelScope.launch {
            _isRefreshing.value = true
            mediaServerManager?.refreshAllMediaServerItems()
            trendingPagingController?.refresh()
            moviesPagingController?.refresh()
            tvPagingController?.refresh()
            upcomingMoviesPagingController?.refresh()
            upcomingTvPagingController?.refresh()
            _isRefreshing.value = false
        }
    }
}
