package com.dnfapps.arrmatey.ui.components.unifiedmedia.tabs

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.dnfapps.arrmatey.seerr.api.model.Video
import com.dnfapps.arrmatey.shared.MR
import com.dnfapps.arrmatey.shared.posters
import com.dnfapps.arrmatey.shared.trailers_and_videos
import com.dnfapps.arrmatey.shared.wallpapers_and_backdrops
import com.dnfapps.arrmatey.tmdb.api.model.TmdbImageItem
import com.dnfapps.arrmatey.tmdb.api.model.TmdbImages
import com.dnfapps.arrmatey.ui.components.FullScreenImageGalleryDialog
import com.dnfapps.arrmatey.utils.mokoString

@Composable
fun PhotosTabContent(
    images: TmdbImages?,
    videos: List<Video>,
    modifier: Modifier = Modifier,
) {
    val uriHandler = LocalUriHandler.current
    var galleryState by remember { mutableStateOf<Pair<List<TmdbImageItem>, Int>?>(null) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        if (videos.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = mokoString(MR.strings.trailers_and_videos),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 24.dp),
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(videos, key = { it.id }) { video ->
                        Card(
                            modifier = Modifier
                                .width(220.dp)
                                .clickable {
                                    video.youtubeUrl?.let { url ->
                                        runCatching { uriHandler.openUri(url) }
                                    }
                                },
                        ) {
                            Column {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(16f / 9f),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    video.youtubeThumbnailUrl?.let { thumbUrl ->
                                        AsyncImage(
                                            model = thumbUrl,
                                            contentDescription = video.name,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = "Play",
                                        modifier = Modifier.size(48.dp),
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                Text(
                                    text = video.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(12.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        if (images != null && images.backdrops.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = mokoString(MR.strings.wallpapers_and_backdrops),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 24.dp),
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    itemsIndexed(images.backdrops) { index, backdrop ->
                        Card(
                            modifier = Modifier
                                .width(260.dp)
                                .aspectRatio(16f / 9f)
                                .clickable { galleryState = images.backdrops to index },
                        ) {
                            AsyncImage(
                                model = backdrop.fullUrl,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }

        if (images != null && images.posters.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = mokoString(MR.strings.posters),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 24.dp),
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    itemsIndexed(images.posters) { index, poster ->
                        Card(
                            modifier = Modifier
                                .width(140.dp)
                                .aspectRatio(2f / 3f)
                                .clickable { galleryState = images.posters to index },
                        ) {
                            AsyncImage(
                                model = poster.previewUrl,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }
    }

    galleryState?.let { (galleryImages, initialIndex) ->
        FullScreenImageGalleryDialog(
            images = galleryImages,
            initialIndex = initialIndex,
            onDismiss = { galleryState = null },
        )
    }
}
