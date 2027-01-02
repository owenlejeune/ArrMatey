package com.dnfapps.arrmatey.ui.components.unifiedmedia.tabs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.dnfapps.arrmatey.arr.api.model.QualityProfile
import com.dnfapps.arrmatey.arr.api.model.Tag
import com.dnfapps.arrmatey.client.paging.PagedData
import com.dnfapps.arrmatey.instances.model.Instance
import com.dnfapps.arrmatey.mediaserver.model.MediaServerMediaDetails
import com.dnfapps.arrmatey.mediaserver.model.MediaServerType
import com.dnfapps.arrmatey.model.UnifiedMediaDetailsUiState
import com.dnfapps.arrmatey.seerr.api.model.DiscoverResult
import com.dnfapps.arrmatey.seerr.api.model.RequestType
import com.dnfapps.arrmatey.seerr.state.MediaProvider
import com.dnfapps.arrmatey.shared.*
import com.dnfapps.arrmatey.shared.MR
import com.dnfapps.arrmatey.ui.components.DiscoverSection
import com.dnfapps.arrmatey.ui.components.InfoArea
import com.dnfapps.arrmatey.ui.components.InfoCardData
import com.dnfapps.arrmatey.ui.components.InfoCardInstanceFooter
import com.dnfapps.arrmatey.ui.components.InfoCardTmdbFooter
import com.dnfapps.arrmatey.ui.components.ItemDescriptionCard
import com.dnfapps.arrmatey.ui.components.SeerrCreditsSection
import com.dnfapps.arrmatey.ui.components.buildArrInfoItems
import com.dnfapps.arrmatey.ui.components.buildSeerrInfoItems
import com.dnfapps.arrmatey.utils.mokoString

@Composable
fun OverviewTabContent(
    state: UnifiedMediaDetailsUiState.Success,
    qualityProfiles: List<QualityProfile>,
    tags: List<Tag>,
    activeInstance: Instance?,
    activeSeerrInstance: Instance?,
    recommendationsState: PagedData<DiscoverResult>,
    similarState: PagedData<DiscoverResult>,
    isExpanded: Boolean,
    isDualPanel: Boolean,
    onEditPath: () -> Unit,
    onPersonClick: (Long) -> Unit,
    onMediaClick: (Long, RequestType) -> Unit,
    onLoadMoreRecommendations: () -> Unit,
    onLoadMoreSimilar: () -> Unit,
    mediaServerDetails: List<MediaServerMediaDetails> = emptyList(),
    onMediaServerWatchClick: ((String, MediaProvider, String?) -> Unit)? = null,
    onMediaServerToggleWatched: ((MediaServerType, String, Boolean) -> Unit)? = null,
    onMediaServerRefreshItem: ((MediaServerType, String) -> Unit)? = null,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        state.overview?.takeIf { it.isNotBlank() }?.let { overview ->
            ItemDescriptionCard(
                overview = overview,
                modifier = Modifier.padding(horizontal = 24.dp),
            )
        }

        state.credits?.let { credits ->
            SeerrCreditsSection(
                credits = credits,
                isPersonDetailsAvailable = state.isPersonDetailsAvailable,
                onPersonClick = { onPersonClick(it) },
            )
        }

        if (recommendationsState.items.isNotEmpty() || recommendationsState.isLoading) {
            DiscoverSection(
                title = MR.strings.recommended,
                data = recommendationsState,
                onItemClick = { onMediaClick(it.id, it.mediaType) },
                onLoadMore = onLoadMoreRecommendations,
            )
        }

        if (similarState.items.isNotEmpty() || similarState.isLoading) {
            DiscoverSection(
                title = MR.strings.similar,
                data = similarState,
                onItemClick = { onMediaClick(it.id, it.mediaType) },
                onLoadMore = onLoadMoreSimilar,
            )
        }

        state.tmdbCollection?.let { collection ->
            Column(
                modifier = Modifier.padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = mokoString(MR.strings.franchise_collection),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = collection.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        collection.overview?.let {
                            Text(
                                text = it,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
            }
        }

        val arrInfoItems = buildArrInfoItems(state, qualityProfiles, tags, onEditPath = onEditPath)
        val seerrInfoItems = buildSeerrInfoItems(state)
        val watchProviders = state.tmdbWatchProviders?.results?.get(state.tmdbRegion)
            ?.let { region -> (region.flatrate + region.rent + region.buy).distinctBy { it.providerId } }
            .orEmpty()
        val showBothCards = arrInfoItems.isNotEmpty() && (seerrInfoItems.isNotEmpty() || watchProviders.isNotEmpty() || state.keywords.isNotEmpty())

        val selectedArrInstance =
            state.availableInstances.firstOrNull { it.id == state.selectedInstanceId } ?: activeInstance
        val selectedSeerrInstance = activeSeerrInstance

        if (arrInfoItems.isNotEmpty() || seerrInfoItems.isNotEmpty() || state.keywords.isNotEmpty() || watchProviders.isNotEmpty()) {
            InfoArea(
                cards =
                listOf(
                    InfoCardData(
                        items = arrInfoItems,
                        footer =
                        if (showBothCards && selectedArrInstance != null) {
                            { InfoCardInstanceFooter(selectedArrInstance) }
                        } else {
                            null
                        },
                    ),
                    InfoCardData(
                        items = seerrInfoItems,
                        content =
                        if (watchProviders.isNotEmpty() || state.keywords.isNotEmpty()) {
                            {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    verticalArrangement = Arrangement.spacedBy(16.dp),
                                ) {
                                    if (watchProviders.isNotEmpty()) {
                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Text(
                                                text = mokoString(MR.strings.where_to_watch),
                                                style = MaterialTheme.typography.bodyMedium,
                                            )
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                            ) {
                                                watchProviders.take(8).forEach { provider ->
                                                    AsyncImage(
                                                        model = provider.fullLogoPath,
                                                        contentDescription = provider.providerName,
                                                        modifier = Modifier
                                                            .size(36.dp)
                                                            .clip(MaterialTheme.shapes.small),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    if (state.keywords.isNotEmpty()) {
                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Text(
                                                text = mokoString(MR.strings.tags),
                                                style = MaterialTheme.typography.bodyMedium,
                                            )
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                state.keywords.forEach { keyword ->
                                                    Surface(
                                                        shape = MaterialTheme.shapes.small,
                                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                                    ) {
                                                        Text(
                                                            text = keyword.name,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                            fontWeight = FontWeight.SemiBold,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            null
                        },
                        footer =
                        if (showBothCards && selectedSeerrInstance != null && state.seerrMedia != null) {
                            { InfoCardInstanceFooter(selectedSeerrInstance) }
                        } else if (showBothCards && state.seerrMedia == null && (state.tmdbMediaDetails != null || watchProviders.isNotEmpty())) {
                            { InfoCardTmdbFooter() }
                        } else {
                            null
                        },
                    ),
                ),
                modifier = Modifier.padding(horizontal = 24.dp).fillMaxWidth(),
                useDualColumn = isExpanded && !isDualPanel,
            )
        }
    }
}
