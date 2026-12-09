package com.dnfapps.arrmatey.ui.helpers

import androidx.compose.material3.adaptive.Posture
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.window.core.layout.WindowSizeClass

/**
 * Represents the physical posture of a foldable device.
 */
@Immutable
sealed interface FoldablePosture {
    data object Normal : FoldablePosture

    data class Tabletop(val isHalfOpened: Boolean = true) : FoldablePosture

    data class Book(val isHalfOpened: Boolean = true) : FoldablePosture
}

/**
 * Local CompositionLocal providing the current [FoldablePosture] to composable subtrees.
 */
val LocalFoldablePosture = staticCompositionLocalOf<FoldablePosture> { FoldablePosture.Normal }

/**
 * Maps an adaptive [Posture] reported by WindowManager into a [FoldablePosture].
 */
fun Posture.toFoldablePosture(): FoldablePosture = when {
    isTabletop -> FoldablePosture.Tabletop(isHalfOpened = true)
    hingeList.any { it.isVertical && it.isSeparating } -> FoldablePosture.Book(isHalfOpened = true)
    else -> FoldablePosture.Normal
}

/**
 * Returns true if the window width is in the compact class (< 600dp).
 */
val WindowSizeClass.isCompactWidth: Boolean
    get() = !isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)

/**
 * Returns true if the current window width is Medium or larger (>= 600dp).
 */
val WindowSizeClass.isMultiPaneSupported: Boolean
    get() = isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)

/**
 * Returns true if the window width is Expanded or larger (>= 840dp).
 */
val WindowSizeClass.isExpandedWidth: Boolean
    get() = isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_EXPANDED_LOWER_BOUND)

private const val LARGE_WIDTH_BREAKPOINT_DP = 1200

/**
 * Returns true if the window width is Large or larger (>= 1200dp).
 */
val WindowSizeClass.isLargeWidth: Boolean
    get() = isWidthAtLeastBreakpoint(LARGE_WIDTH_BREAKPOINT_DP)

/**
 * Returns true if the window height is in the compact class (< 480dp, e.g., landscape phone).
 */
val WindowSizeClass.isCompactHeight: Boolean
    get() = !isHeightAtLeastBreakpoint(WindowSizeClass.HEIGHT_DP_MEDIUM_LOWER_BOUND)

/**
 * Returns true when M3 Adaptive navigation should use a navigation rail instead of a bottom bar
 * (Medium+ width >= 600dp or compact height < 480dp).
 */
val WindowSizeClass.shouldUseNavigationRail: Boolean
    get() = isMultiPaneSupported || isCompactHeight
