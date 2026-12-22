package com.dnfapps.arrmatey.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ExpandCircleDown
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dnfapps.arrmatey.bazarr.api.model.BazarrEpisode
import com.dnfapps.arrmatey.bazarr.api.model.BazarrMediaType
import com.dnfapps.arrmatey.bazarr.api.model.BazarrMovie
import com.dnfapps.arrmatey.bazarr.api.model.BazarrSeries
import com.dnfapps.arrmatey.bazarr.api.model.BazarrSubtitle
import com.dnfapps.arrmatey.bazarr.api.model.BazarrSubtitleLanguage
import com.dnfapps.arrmatey.bazarr.state.BazarrMediaTarget
import com.dnfapps.arrmatey.bazarr.viewmodel.BazarrDetailsViewModel
import com.dnfapps.arrmatey.entensions.copy
import com.dnfapps.arrmatey.entensions.headerBarColors
import com.dnfapps.arrmatey.model.OperationStatus
import com.dnfapps.arrmatey.model.toInfoList
import com.dnfapps.arrmatey.shared.*
import com.dnfapps.arrmatey.shared.MR
import com.dnfapps.arrmatey.ui.components.BasePosterItem
import com.dnfapps.arrmatey.ui.components.ContainerCard
import com.dnfapps.arrmatey.ui.components.DetailHeaderBanner
import com.dnfapps.arrmatey.ui.components.InfoArea
import com.dnfapps.arrmatey.ui.components.ItemDescriptionCard
import com.dnfapps.arrmatey.ui.components.OverlayTopAppBar
import com.dnfapps.arrmatey.ui.components.bazarr.BazarrMediaSubtitlesSheet
import com.dnfapps.arrmatey.ui.components.bazarr.BazarrSubtitleSearchSheet
import com.dnfapps.arrmatey.ui.helpers.LocalIsInTwoPane
import com.dnfapps.arrmatey.ui.helpers.rememberRemoteImageData
import com.dnfapps.arrmatey.ui.helpers.topSafeDrawing
import com.dnfapps.arrmatey.utils.AspectRatio
import com.dnfapps.arrmatey.utils.effectiveBottomInset
import com.dnfapps.arrmatey.utils.mokoPlural
import com.dnfapps.arrmatey.utils.mokoString
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun BazarrDetailsScreen(
    id: Long,
    type: BazarrMediaType,
    isExpanded: Boolean = false,
    wideRailIsVisible: Boolean = false,
    viewModel: BazarrDetailsViewModel = koinViewModel(key = "${id}_$type", parameters = { parametersOf(id, type) }),
    onBack: () -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val operationState by viewModel.operationState.collectAsStateWithLifecycle()
    val scrollState = rememberScrollState()
    val context = LocalContext.current

    var selectedMediaTarget by remember { mutableStateOf<BazarrMediaTarget?>(null) }
    var searchTarget by remember { mutableStateOf<BazarrMediaTarget?>(null) }

    val searchQueuedMessage = mokoString(MR.strings.search_queued)
    val searchErrorMessage = mokoString(MR.strings.search_error)

    var pendingSubtitle by remember { mutableStateOf<BazarrSubtitle?>(null) }
    val createDocumentLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.CreateDocument("*/*"),
        ) { uri ->
            uri?.let {
                pendingSubtitle?.let { subtitle ->
                    viewModel.downloadToDevice(subtitle) { bytes ->
                        if (bytes != null) {
                            context.contentResolver.openOutputStream(it)?.use { outputStream ->
                                outputStream.write(bytes)
                            }
                            Toast.makeText(context, "Subtitle downloaded", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, "Failed to download subtitle", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
        }

    LaunchedEffect(operationState) {
        when (operationState) {
            is OperationStatus.Success -> {
                Toast.makeText(context, searchQueuedMessage, Toast.LENGTH_SHORT).show()
                viewModel.clearOperation()
            }
            is OperationStatus.Error -> {
                Toast.makeText(context, searchErrorMessage, Toast.LENGTH_SHORT).show()
                viewModel.clearOperation()
            }
            else -> {}
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.topSafeDrawing,
        topBar = {
            OverlayTopAppBar(
                scrollState = scrollState,
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        colors = IconButtonDefaults.headerBarColors(),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Default.ArrowBack,
                            contentDescription = mokoString(MR.strings.back),
                        )
                    }
                },
                actions = {
                    if (type == BazarrMediaType.Movie && uiState.details?.serviceId != null) {
                        IconButton(
                            onClick = {
                                searchTarget = BazarrMediaTarget.Movie(uiState.details!!.serviceId)
                            },
                            colors = IconButtonDefaults.headerBarColors(),
                        ) {
                            Icon(Icons.Default.Person, mokoString(MR.strings.interactive_search))
                        }
                    }
                    IconButton(
                        onClick = {
                            viewModel.performSearch()
                        },
                        colors = IconButtonDefaults.headerBarColors(),
                        enabled = operationState !is OperationStatus.InProgress,
                    ) {
                        if (operationState is OperationStatus.InProgress) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                color = MaterialTheme.colorScheme.onSurface,
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Icon(Icons.Default.Search, mokoString(MR.strings.automatic_search))
                        }
                    }
                },
            )
        },
    ) { paddingValues ->
        Column(
            modifier =
            Modifier
                .padding(paddingValues.copy(top = 0.dp, bottom = 0.dp))
                .fillMaxSize()
                .verticalScroll(scrollState),
        ) {
            BazarrDetailsHeader(
                poster = uiState.details?.poster,
                fanart = uiState.details?.fanart,
                topPadding = paddingValues.calculateTopPadding(),
                isExpanded = isExpanded,
                wideRailIsVisible = wideRailIsVisible,
            )

            Column(
                modifier =
                Modifier
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 24.dp)
                    .padding(top = 12.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                Text(
                    text = uiState.details?.title ?: "",
                    style = MaterialTheme.typography.headlineMedium,
                )

                uiState.details?.overview?.let { overview ->
                    ItemDescriptionCard(overview)
                }

                when (val details = uiState.details) {
                    is BazarrMovie -> {
                        SubtitlesSection(
                            subtitles = details.subtitles,
                            missingSubtitles = details.missingSubtitles,
                            onSearch = {
                                searchTarget = BazarrMediaTarget.Movie(details.serviceId)
                            },
                            onDownload = { subtitle ->
                                pendingSubtitle = subtitle
                                val fileName = subtitle.path?.substringAfterLast('/') ?: subtitle.name
                                createDocumentLauncher.launch(fileName)
                            },
                        )
                    }
                    is BazarrSeries -> {
                        BazarrEpisodesSection(uiState.episodes, onEpisodeClick = { seriesId, epId ->
                            selectedMediaTarget = BazarrMediaTarget.Episode(seriesId, epId)
                        })
                    }
                    null -> {}
                }

                val infoItems =
                    when (val details = uiState.details) {
                        is BazarrMovie ->
                            buildMap {
                                put(mokoString(MR.strings.path), details.path)
                                put(mokoString(MR.strings.language), details.audioLanguage.joinToString { lang -> lang.name })
                            }

                        is BazarrSeries ->
                            buildMap {
                                put(mokoString(MR.strings.path), details.path)
                                put(mokoString(MR.strings.files), mokoPlural(MR.plurals.bazarr_files_count, details.episodeFileCount))
                                put(
                                    mokoString(MR.strings.missing),
                                    mokoPlural(MR.plurals.bazarr_missing_count, details.episodeMissingCount),
                                )
                                put(
                                    mokoString(MR.strings.status),
                                    mokoString(if (details.ended) MR.strings.ended else MR.strings.continuing),
                                )
                                details.lastAired?.let { lastAired ->
                                    put(mokoString(MR.strings.previous_airing), lastAired)
                                }
                                put(mokoString(MR.strings.series_type), details.seriesType)
                            }

                        else -> mapOf()
                    }.toInfoList()
                InfoArea(infoItems)
            }

            Spacer(modifier = Modifier.height(effectiveBottomInset()))
        }

        searchTarget?.let { target ->
            BazarrSubtitleSearchSheet(
                target = target,
                onDismiss = { searchTarget = null },
            )
        }

        selectedMediaTarget?.let { target ->
            BazarrMediaSubtitlesSheet(
                target = target,
                onDismiss = { selectedMediaTarget = null },
            )
        }
    }
}

@Composable
private fun BazarrDetailsHeader(
    poster: String?,
    fanart: String?,
    topPadding: Dp,
    isExpanded: Boolean = false,
    wideRailIsVisible: Boolean = false,
) {
    val isInTwoPane = LocalIsInTwoPane.current
    Box(
        modifier = Modifier.fillMaxWidth(),
    ) {
        DetailHeaderBanner(
            bannerUrl = fanart ?: poster,
            gradientHeight = 150.dp,
            startGradient = isExpanded && (wideRailIsVisible || isInTwoPane),
        )

        Row(
            modifier =
            Modifier
                .fillMaxWidth()
                .padding(top = topPadding)
                .padding(horizontal = 12.dp)
                .align(Alignment.BottomCenter),
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            BasePosterItem(
                model = rememberRemoteImageData(poster),
                modifier = Modifier.width(150.dp),
                aspectRatio = AspectRatio.Poster,
            )
        }
    }
}

@Composable
private fun SubtitlesSection(
    subtitles: List<BazarrSubtitle>,
    missingSubtitles: List<BazarrSubtitleLanguage>,
    onSearch: () -> Unit,
    onDownload: (BazarrSubtitle) -> Unit,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = mokoString(MR.strings.subtitle),
            style = MaterialTheme.typography.titleLarge,
        )
        subtitles.forEach { subtitle ->
            SubtitleItem(subtitle, onDownload)
        }

        missingSubtitles.forEach { missing ->
            MissingSubtitleItem(missing, onSearch)
        }
    }
}

@Composable
private fun MissingSubtitleItem(
    subtitle: BazarrSubtitleLanguage,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        onClick = onClick,
    ) {
        Row(
            modifier =
            Modifier
                .padding(12.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = mokoString(MR.strings.missing),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.secondary,
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LanguageTag(text = subtitle.name.uppercase())

                IconButton(onClick = onClick) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = mokoString(MR.strings.bazarr_search_subtitles),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SubtitleItem(
    subtitle: BazarrSubtitle,
    onDownload: (BazarrSubtitle) -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Row(
            modifier =
            Modifier
                .padding(12.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = subtitle.path ?: mokoString(MR.strings.unknown),
                    style = MaterialTheme.typography.bodySmall,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (subtitle.isExternal) {
                    IconButton(onClick = { onDownload(subtitle) }) {
                        Icon(
                            imageVector = Icons.Default.Download,
                            contentDescription = mokoString(MR.strings.bazarr_download_subtitle),
                            modifier = Modifier.size(20.dp),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                Box(
                    modifier =
                    Modifier
                        .background(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = MaterialTheme.shapes.extraSmall,
                        ).padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text(
                        text =
                        buildString {
                            append(
                                subtitle.code2
                                    .orEmpty()
                                    .uppercase()
                                    .ifBlank { subtitle.name },
                            )
                            if (subtitle.hi) append(":HI")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun BazarrEpisodesSection(
    episodes: List<BazarrEpisode>,
    onEpisodeClick: (Long, Long) -> Unit,
) {
    val seasons = episodes.groupBy { it.season }.toSortedMap(compareByDescending { it })

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = mokoString(MR.strings.seasons_header),
            style = MaterialTheme.typography.titleLarge,
        )

        seasons.forEach { (seasonNumber, seasonEpisodes) ->
            var expanded by rememberSaveable { mutableStateOf(false) }
            val iconRotation by animateFloatAsState(
                targetValue = if (expanded) 180f else 0f,
                animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                label = "iconRotation",
            )

            Column {
                ContainerCard(
                    modifier = Modifier.clickable { expanded = !expanded },
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text =
                            if (seasonNumber == 0) {
                                mokoString(MR.strings.specials)
                            } else {
                                mokoString(MR.strings.season_label, seasonNumber)
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )

                        Icon(
                            imageVector = Icons.Default.ExpandCircleDown,
                            contentDescription = null,
                            modifier = Modifier.graphicsLayer { rotationZ = iconRotation },
                        )
                    }
                }

                AnimatedVisibility(
                    visible = expanded,
                    enter = expandVertically(),
                    exit = shrinkVertically(),
                ) {
                    Column(
                        modifier = Modifier.padding(top = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        seasonEpisodes.sortedBy { it.episode }.forEachIndexed { index, episode ->
                            BazarrEpisodeItem(episode, onClick = {
                                onEpisodeClick(episode.sonarrSeriesId, episode.sonarrEpisodeId)
                            })
                            if (index < seasonEpisodes.size - 1) {
                                HorizontalDivider(modifier = Modifier.padding(horizontal = 8.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BazarrEpisodeItem(
    episode: BazarrEpisode,
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier =
        Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp, horizontal = 4.dp)
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            val primaryColor = MaterialTheme.colorScheme.primary
            val missingStyle =
                MaterialTheme.typography.bodyMedium.toSpanStyle().copy(
                    color = MaterialTheme.colorScheme.error,
                    fontStyle = FontStyle.Italic,
                )
            val titleString =
                buildAnnotatedString {
                    withStyle(SpanStyle(color = primaryColor)) {
                        append("${episode.episode}. ")
                    }
                    withStyle(SpanStyle(fontWeight = FontWeight.Medium)) {
                        append(episode.title)
                    }

                    withStyle(missingStyle) {
                        append(" ")
                        append(mokoString(MR.strings.missing))
                    }
                }
            Text(
                text = titleString,
                style = MaterialTheme.typography.titleMedium,
                lineHeight = 1.5.em,
                overflow = TextOverflow.Ellipsis,
                maxLines = 1,
            )

            FlowRow(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxWidth(),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                episode.audioLanguages.forEach { lang ->
                    LanguageTag(
                        text = lang.name.uppercase(),
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                    )
                }

                episode.subtitles
                    .distinctBy { it.code2.orEmpty() to it.hi }
                    .forEach { sub ->
                        LanguageTag(
                            text =
                            buildString {
                                append(
                                    sub.code2
                                        .orEmpty()
                                        .uppercase()
                                        .ifBlank { sub.name },
                                )
                                if (sub.hi) append(":HI")
                            },
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
            }
        }
    }
}

@Composable
private fun LanguageTag(
    text: String,
    containerColor: Color = MaterialTheme.colorScheme.tertiaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onTertiaryContainer,
) {
    Box(
        modifier =
        Modifier
            .background(containerColor, MaterialTheme.shapes.extraSmall)
            .padding(horizontal = 6.dp, vertical = 2.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            fontWeight = FontWeight.Bold,
        )
    }
}
