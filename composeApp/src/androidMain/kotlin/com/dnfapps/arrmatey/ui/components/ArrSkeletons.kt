package com.dnfapps.arrmatey.ui.components

import androidx.compose.animation.animateColor
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.dnfapps.arrmatey.utils.rememberReducedMotion

@Composable
private fun rememberSkeletonTone(): Color {
    val base = MaterialTheme.colorScheme.surfaceContainerHigh
    val highlight = MaterialTheme.colorScheme.surfaceContainerHighest
    if (rememberReducedMotion()) return highlight

    val transition = rememberInfiniteTransition(label = "SkeletonPulse")
    val color by transition.animateColor(
        initialValue = base,
        targetValue = highlight,
        animationSpec =
        infiniteRepeatable(
            animation = tween(durationMillis = 900),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "SkeletonTone",
    )
    return color
}

@Composable
private fun SkeletonBlock(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.medium,
    color: Color = rememberSkeletonTone(),
) {
    Box(
        modifier =
        modifier
            .clip(shape)
            .background(color),
    )
}

/**
 * Geometry-matching skeleton for the main Combined Dashboard staggered grid.
 */
@Composable
fun DashboardSkeleton(
    isCompact: Boolean,
    modifier: Modifier = Modifier,
) {
    val pulseColor = rememberSkeletonTone()
    LazyVerticalStaggeredGrid(
        columns =
        if (isCompact) {
            StaggeredGridCells.Fixed(1)
        } else {
            StaggeredGridCells.Adaptive(minSize = 360.dp)
        },
        verticalItemSpacing = 16.dp,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(16.dp),
        userScrollEnabled = false,
        modifier = modifier.fillMaxSize(),
    ) {
        // Stat-grid overview placeholder (2x2 stat tiles)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                repeat(2) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        repeat(2) {
                            SkeletonBlock(
                                modifier =
                                Modifier
                                    .weight(1f)
                                    .height(84.dp),
                                shape = MaterialTheme.shapes.large,
                                color = pulseColor,
                            )
                        }
                    }
                }
            }
        }

        // Poster carousel card placeholder (Recently Added / Discover)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors =
                CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SkeletonBlock(
                        modifier = Modifier.width(140.dp).height(18.dp),
                        shape = MaterialTheme.shapes.small,
                        color = pulseColor,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        repeat(3) {
                            SkeletonBlock(
                                modifier =
                                Modifier
                                    .weight(1f)
                                    .aspectRatio(2f / 3f),
                                shape = MaterialTheme.shapes.medium,
                                color = pulseColor,
                            )
                        }
                    }
                }
            }
        }

        // List/activity card placeholders
        items(2) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors =
                CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SkeletonBlock(
                        modifier = Modifier.width(120.dp).height(18.dp),
                        shape = MaterialTheme.shapes.small,
                        color = pulseColor,
                    )
                    repeat(3) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            SkeletonBlock(
                                modifier = Modifier.size(36.dp),
                                shape = CircleShape,
                                color = pulseColor,
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                SkeletonBlock(
                                    modifier = Modifier.fillMaxWidth(0.7f).height(14.dp),
                                    shape = MaterialTheme.shapes.extraSmall,
                                    color = pulseColor,
                                )
                                SkeletonBlock(
                                    modifier = Modifier.fillMaxWidth(0.45f).height(12.dp),
                                    shape = MaterialTheme.shapes.extraSmall,
                                    color = pulseColor,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Geometry-matching skeleton for Arr and Unified library grids.
 */
@Composable
fun LibraryGridSkeleton(modifier: Modifier = Modifier) {
    val pulseColor = rememberSkeletonTone()
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 110.dp),
        contentPadding = PaddingValues(12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        userScrollEnabled = false,
        modifier = modifier.fillMaxSize(),
    ) {
        items(15) {
            SkeletonBlock(
                modifier =
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(2f / 3f),
                shape = MaterialTheme.shapes.medium,
                color = pulseColor,
            )
        }
    }
}

/**
 * Geometry-matching skeleton for UnifiedMediaDetailsScreen (backdrop, poster + meta, actions, overview).
 */
@Composable
fun MediaDetailsSkeleton(modifier: Modifier = Modifier) {
    val pulseColor = rememberSkeletonTone()
    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            SkeletonBlock(
                modifier =
                Modifier
                    .fillMaxWidth()
                    .height(220.dp),
                shape = MaterialTheme.shapes.extraSmall,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            )
            Row(
                modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(top = 120.dp, start = 16.dp, end = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                SkeletonBlock(
                    modifier =
                    Modifier
                        .width(136.dp)
                        .aspectRatio(2f / 3f),
                    shape = MaterialTheme.shapes.medium,
                    color = pulseColor,
                )
                Column(
                    modifier = Modifier.weight(1f).padding(bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SkeletonBlock(
                        modifier = Modifier.fillMaxWidth(0.85f).height(24.dp),
                        shape = MaterialTheme.shapes.small,
                        color = pulseColor,
                    )
                    SkeletonBlock(
                        modifier = Modifier.fillMaxWidth(0.55f).height(14.dp),
                        shape = MaterialTheme.shapes.extraSmall,
                        color = pulseColor,
                    )
                    SkeletonBlock(
                        modifier = Modifier.fillMaxWidth(0.4f).height(14.dp),
                        shape = MaterialTheme.shapes.extraSmall,
                        color = pulseColor,
                    )
                }
            }
        }

        // Action row placeholder
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SkeletonBlock(
                modifier = Modifier.weight(1f).height(44.dp),
                shape = CircleShape,
                color = pulseColor,
            )
            SkeletonBlock(
                modifier = Modifier.weight(1f).height(44.dp),
                shape = CircleShape,
                color = pulseColor,
            )
        }

        // Overview & specs card placeholders
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SkeletonBlock(
                modifier = Modifier.fillMaxWidth().height(14.dp),
                shape = MaterialTheme.shapes.extraSmall,
                color = pulseColor,
            )
            SkeletonBlock(
                modifier = Modifier.fillMaxWidth(0.92f).height(14.dp),
                shape = MaterialTheme.shapes.extraSmall,
                color = pulseColor,
            )
            SkeletonBlock(
                modifier = Modifier.fillMaxWidth(0.68f).height(14.dp),
                shape = MaterialTheme.shapes.extraSmall,
                color = pulseColor,
            )
            Spacer(Modifier.height(8.dp))
            SkeletonBlock(
                modifier = Modifier.fillMaxWidth().height(120.dp),
                shape = MaterialTheme.shapes.large,
                color = pulseColor,
            )
        }
    }
}
