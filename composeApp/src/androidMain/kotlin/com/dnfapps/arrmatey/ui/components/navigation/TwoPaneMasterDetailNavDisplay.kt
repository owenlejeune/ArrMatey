package com.dnfapps.arrmatey.ui.components.navigation

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.ui.NavDisplay
import com.dnfapps.arrmatey.datastore.PreferencesStore
import com.dnfapps.arrmatey.navigation.ArrScreen
import com.dnfapps.arrmatey.navigation.MediaScreen
import com.dnfapps.arrmatey.navigation.Navigator
import com.dnfapps.arrmatey.ui.helpers.FoldablePosture
import com.dnfapps.arrmatey.ui.helpers.LocalFoldablePosture
import com.dnfapps.arrmatey.ui.helpers.LocalIsInTwoPane
import com.dnfapps.arrmatey.ui.helpers.topSafeDrawing
import kotlinx.coroutines.CancellationException
import org.koin.compose.koinInject
import kotlin.math.roundToInt

private val DEFAULT_WIDE_RAIL_WIDTH = 80.dp

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TwoPaneMasterDetailNavDisplay(
    navigation: Navigator<NavKey>,
    isExpanded: Boolean,
    wideRailIsVisible: Boolean,
    entryProvider: (NavKey) -> NavEntry<NavKey>,
    modifier: Modifier = Modifier,
    isMasterScreen: (NavKey) -> Boolean = { it is ArrScreen.Library || it is MediaScreen.Search },
    preferencesStore: PreferencesStore = koinInject(),
) {
    val dualPanelSupport by preferencesStore.dualPanelSupport.collectAsStateWithLifecycle(true)
    val isTwoPaneEnabled = isExpanded && dualPanelSupport

    val baseIndex = navigation.backStack.indexOfLast(isMasterScreen).coerceAtLeast(0)
    val detailBackStack = navigation.backStack.filterIndexed { index, _ -> index > baseIndex }
    val showDetails = isTwoPaneEnabled && detailBackStack.isNotEmpty()
    var predictiveDismissProgress by remember { mutableFloatStateOf(0f) }

    // Only intercept back when closing the last detail screen; deeper detail screens let
    // the detail NavDisplay handle predictive back natively.
    PredictiveBackHandler(enabled = showDetails && detailBackStack.size == 1) { progress ->
        try {
            progress.collect { backEvent ->
                predictiveDismissProgress = backEvent.progress.coerceIn(0f, 1f)
            }
            predictiveDismissProgress = 0f
            navigation.popBackStack()
        } catch (_: CancellationException) {
            predictiveDismissProgress = 0f
        }
    }

    val targetDetailProgress =
        if (showDetails) {
            (1f - predictiveDismissProgress * 0.35f).coerceIn(0f, 1f)
        } else {
            0f
        }
    val detailProgressState =
        animateFloatAsState(
            targetValue = targetDetailProgress,
            animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
            label = "DetailPaneProgress",
        )
    val isRightPaneAnimating by remember { derivedStateOf { detailProgressState.value > 0f } }

    val lastValidDetailBackStack = remember { mutableStateOf<List<NavKey>>(emptyList()) }
    if (detailBackStack.isNotEmpty()) {
        lastValidDetailBackStack.value = detailBackStack
    }
    LaunchedEffect(showDetails, isRightPaneAnimating) {
        if (!showDetails && !isRightPaneAnimating) {
            lastValidDetailBackStack.value = emptyList()
        }
    }

    val foldablePosture = LocalFoldablePosture.current
    val dividerThickness = if (foldablePosture is FoldablePosture.Book) 16.dp else 1.dp
    val windowWidthPx = LocalWindowInfo.current.containerSize.width
    val showRightPane =
        isTwoPaneEnabled && (showDetails || isRightPaneAnimating) && lastValidDetailBackStack.value.isNotEmpty()

    val masterBackStack by remember(navigation, isTwoPaneEnabled, isMasterScreen) {
        derivedStateOf {
            if (isTwoPaneEnabled) {
                val idx = navigation.backStack.indexOfLast(isMasterScreen).coerceAtLeast(0)
                navigation.backStack.take(idx + 1)
            } else {
                navigation.backStack.toList()
            }
        }
    }

    Layout(
        modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface).clipToBounds(),
        content = {
            Box(
                modifier =
                Modifier.layout { measurable, constraints ->
                    val totalWidth = constraints.maxWidth
                    val totalHeight = constraints.maxHeight
                    val progress = if (isTwoPaneEnabled) detailProgressState.value.coerceIn(0f, 1f) else 0f
                    val masterWidth =
                        if (progress > 0f) {
                            val (_, fullRightWidth) =
                                calculateRightPaneWidths(
                                    totalWidth = totalWidth,
                                    windowWidthPx = windowWidthPx,
                                    wideRailIsVisible = wideRailIsVisible,
                                    dividerThickness = dividerThickness,
                                )
                            val visibleRightWidth = (fullRightWidth * progress).roundToInt()
                            (totalWidth - visibleRightWidth).coerceAtLeast(0)
                        } else {
                            totalWidth
                        }
                    val placeable = measurable.measure(Constraints.fixed(masterWidth, totalHeight))
                    layout(totalWidth, totalHeight) {
                        placeable.placeRelative(0, 0)
                    }
                }.then(
                    if (showRightPane) {
                        Modifier.consumeWindowInsets(
                            WindowInsets.topSafeDrawing.only(WindowInsetsSides.End),
                        )
                    } else {
                        Modifier
                    },
                ),
            ) {
                CompositionLocalProvider(LocalIsInTwoPane provides showRightPane) {
                    NavDisplay(
                        backStack = masterBackStack,
                        onBack = { navigation.popBackStack() },
                        transitionSpec = { forwardSlideTransform() },
                        popTransitionSpec = { popSlideTransform() },
                        predictivePopTransitionSpec = { _ -> predictivePopSlideTransform() },
                        entryProvider = entryProvider,
                    )
                }
            }

            if (showRightPane) {
                VerticalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant,
                    thickness = dividerThickness,
                )

                Box(
                    modifier =
                    Modifier
                        .background(MaterialTheme.colorScheme.surface)
                        .consumeWindowInsets(
                            WindowInsets.topSafeDrawing.only(WindowInsetsSides.Start),
                        ),
                ) {
                    CompositionLocalProvider(LocalIsInTwoPane provides true) {
                        NavDisplay(
                            backStack = lastValidDetailBackStack.value,
                            onBack = { navigation.popBackStack() },
                            transitionSpec = { forwardSlideTransform() },
                            popTransitionSpec = { popSlideTransform() },
                            predictivePopTransitionSpec = { _ -> predictivePopSlideTransform() },
                            entryProvider = entryProvider,
                        )
                    }
                }
            }
        },
    ) { measurables, constraints ->
        val totalWidth = constraints.maxWidth
        val totalHeight = constraints.maxHeight

        if (measurables.size == 1) {
            val masterPlaceable = measurables[0].measure(Constraints.fixed(totalWidth, totalHeight))
            layout(totalWidth, totalHeight) {
                masterPlaceable.placeRelative(0, 0)
            }
        } else {
            val (dividerPx, fullRightWidth) =
                calculateRightPaneWidths(
                    totalWidth = totalWidth,
                    windowWidthPx = windowWidthPx,
                    wideRailIsVisible = wideRailIsVisible,
                    dividerThickness = dividerThickness,
                )
            val fullDetailWidth = (fullRightWidth - dividerPx).coerceAtLeast(0)
            val splitMasterWidth = (totalWidth - fullRightWidth).coerceAtLeast(0)
            val directionSign = if (layoutDirection == LayoutDirection.Rtl) -1f else 1f

            val masterPlaceable = measurables[0].measure(Constraints.fixed(totalWidth, totalHeight))
            val dividerPlaceable = measurables[1].measure(Constraints.fixed(dividerPx, totalHeight))
            val detailPlaceable = measurables[2].measure(Constraints.fixed(fullDetailWidth, totalHeight))

            layout(totalWidth, totalHeight) {
                masterPlaceable.placeRelative(0, 0)
                dividerPlaceable.placeRelativeWithLayer(splitMasterWidth, 0) {
                    val progress = detailProgressState.value.coerceIn(0f, 1f)
                    val visibleRightWidth = (fullRightWidth * progress).roundToInt()
                    translationX = directionSign * (fullRightWidth - visibleRightWidth)
                }
                detailPlaceable.placeRelativeWithLayer(splitMasterWidth + dividerPx, 0) {
                    val progress = detailProgressState.value.coerceIn(0f, 1f)
                    val visibleRightWidth = (fullRightWidth * progress).roundToInt()
                    translationX = directionSign * (fullRightWidth - visibleRightWidth)
                }
            }
        }
    }
}

private fun Density.calculateRightPaneWidths(
    totalWidth: Int,
    windowWidthPx: Int,
    wideRailIsVisible: Boolean,
    dividerThickness: Dp,
): Pair<Int, Int> {
    val dividerPx = dividerThickness.roundToPx().coerceAtMost(totalWidth)
    val fullDetailWidth =
        if (wideRailIsVisible) {
            val screenWidth =
                if (windowWidthPx > totalWidth) {
                    windowWidthPx
                } else {
                    totalWidth + DEFAULT_WIDE_RAIL_WIDTH.roundToPx()
                }
            ((screenWidth - dividerPx) / 2f)
                .roundToInt()
                .coerceIn(0, (totalWidth - dividerPx).coerceAtLeast(0))
        } else {
            ((totalWidth - dividerPx) / 2f).roundToInt().coerceAtLeast(0)
        }
    return dividerPx to (fullDetailWidth + dividerPx)
}
