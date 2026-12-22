package com.dnfapps.arrmatey.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.dnfapps.arrmatey.client.paging.PagedData
import com.dnfapps.arrmatey.discover.model.SearchResult
import com.dnfapps.arrmatey.instances.model.InstanceType
import com.dnfapps.arrmatey.newest.NewestDownloadableItem
import com.dnfapps.arrmatey.newest.NewestDownloadableState
import com.dnfapps.arrmatey.seerr.api.model.DiscoverResult
import com.dnfapps.arrmatey.shared.*
import com.dnfapps.arrmatey.shared.MR
import com.dnfapps.arrmatey.ui.helpers.LocalFloatingBarBottomPadding
import com.dnfapps.arrmatey.utils.mokoString
import dev.icerock.moko.resources.StringResource

/**
 * A Discover row of Prowlarr's newest releases. Once titles have loaded it is the same
 * [DiscoverSection] as the Seerr rows. Before then, or when loading failed or found nothing,
 * it keeps the row's header and See More over a loading indicator or a message, so the row
 * does not seem to be missing.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun NewestDownloadableRow(
    title: StringResource,
    icon: ImageVector,
    data: PagedData<DiscoverResult>,
    feedState: NewestDownloadableState,
    onItemClick: (DiscoverResult) -> Unit,
    onSeeMore: () -> Unit,
) {
    if (data.items.isNotEmpty()) {
        DiscoverSection(
            title = title,
            icon = icon,
            data = data,
            onItemClick = onItemClick,
            onLoadMore = {},
            onSeeMore = onSeeMore,
        )
        return
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = mokoString(title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onSeeMore) {
                Text(
                    text = mokoString(MR.strings.see_more),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }

        when (feedState) {
            is NewestDownloadableState.Error -> RowMessage(feedState.message, isError = true)
            is NewestDownloadableState.Success -> RowMessage(mokoString(MR.strings.newest_downloadable_empty), isError = false)
            else -> Box(
                modifier = Modifier.fillMaxWidth().height(180.dp),
                contentAlignment = Alignment.Center,
            ) {
                LoadingIndicator()
            }
        }
    }
}

@Composable
private fun RowMessage(
    text: String,
    isError: Boolean,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 16.dp),
    )
}

/**
 * The Prowlarr tab's All, Movies and TV lists, in the search-result card layout
 * ([SeerrMediaItem]) with Prowlarr's colour on the leading edge. Tapping a title opens its
 * details. With Seerr configured, only titles Seerr matched are listed, so every row has a
 * poster and opens; without Seerr, releases show by name and year and cannot be opened.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun NewestDownloadableList(
    state: NewestDownloadableState,
    hasSeerr: Boolean,
    onItemClick: (DiscoverResult) -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isRefreshing by remember { mutableStateOf(false) }
    if (state !is NewestDownloadableState.Loading) isRefreshing = false
    val results = remember(state, hasSeerr) {
        (state as? NewestDownloadableState.Success)
            ?.let { NewestDownloadableItem.asDiscoverResults(it.items, includeUnmatched = !hasSeerr) }
            .orEmpty()
    }
    val stillMatching = (state as? NewestDownloadableState.Success)?.isMatching == true

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        when {
            state is NewestDownloadableState.Error -> {
                Text(text = state.message, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(16.dp))
            }
            state !is NewestDownloadableState.Success || (results.isEmpty() && stillMatching) -> {
                LoadingIndicator(modifier = Modifier.size(96.dp))
            }
            else -> {
                PullToRefreshBox(
                    isRefreshing = isRefreshing,
                    onRefresh = {
                        isRefreshing = true
                        onRefresh()
                    },
                    modifier = Modifier.fillMaxSize(),
                ) {
                    if (results.isEmpty()) {
                        Text(
                            text = mokoString(MR.strings.newest_downloadable_empty),
                            modifier = Modifier.align(Alignment.Center).padding(16.dp),
                        )
                    } else {
                        val bottomPadding = LocalFloatingBarBottomPadding.current
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(18.dp),
                            contentPadding = PaddingValues(top = 12.dp, bottom = bottomPadding + 16.dp, start = 18.dp, end = 18.dp),
                        ) {
                            items(items = results, key = { "${it.mediaType}_${it.id}" }) { result ->
                                NewestResultCard(result = result, onItemClick = onItemClick)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** One title in the search-result card layout, with Prowlarr's edge colour and the type shown once, on the poster. */
@Composable
fun NewestResultCard(
    result: DiscoverResult,
    onItemClick: (DiscoverResult) -> Unit,
) {
    SeerrMediaItem(
        result = SearchResult.SeerrMediaResult(result),
        onItemClick = { if (!NewestDownloadableItem.isUnmatched(result)) onItemClick(result) },
        edgeColor = InstanceType.Prowlarr.associatedColor,
        showMediaTypeLabel = false,
    )
}
