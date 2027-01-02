package com.dnfapps.arrmatey.ui.helpers

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.captionBar
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp

internal fun buildSafeSystemAndCutoutInsets(
    systemBars: WindowInsets,
    captionBar: WindowInsets,
    displayCutout: WindowInsets,
): WindowInsets = systemBars
    .union(captionBar)
    .union(displayCutout)

internal fun buildTopSafeDrawingInsets(
    safeDrawing: WindowInsets,
    captionBar: WindowInsets,
    displayCutout: WindowInsets,
): WindowInsets = safeDrawing
    .union(captionBar)
    .union(displayCutout)
    .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)

internal fun buildStartSafeDrawingInsets(
    systemBars: WindowInsets,
    captionBar: WindowInsets,
    displayCutout: WindowInsets,
): WindowInsets = buildSafeSystemAndCutoutInsets(
    systemBars = systemBars,
    captionBar = captionBar,
    displayCutout = displayCutout,
).only(WindowInsetsSides.Vertical + WindowInsetsSides.Start)

internal fun buildBottomSafeDrawingInsets(
    systemBars: WindowInsets,
    captionBar: WindowInsets,
    displayCutout: WindowInsets,
): WindowInsets = buildSafeSystemAndCutoutInsets(
    systemBars = systemBars,
    captionBar = captionBar,
    displayCutout = displayCutout,
).only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)

/**
 * Safe system-bar, caption-bar, and display-cutout insets across all sides (excluding IME).
 */
val WindowInsets.Companion.safeSystemAndCutout: WindowInsets
    @Composable
    get() =
        buildSafeSystemAndCutoutInsets(
            systemBars = systemBars,
            captionBar = captionBar,
            displayCutout = displayCutout,
        )

/**
 * Safe top and horizontal insets for top app bars, search bars, and edge-to-edge Scaffolds.
 * Combines [safeDrawing] (status bars, system overlays, tappable elements), [captionBar]
 * (split-screen and freeform app handles), and [displayCutout] (camera punch-holes/notches)
 * so UI never draws underneath camera cutouts or split-screen handles when Android 17 hides
 * the status bar on foldables.
 */
val WindowInsets.Companion.topSafeDrawing: WindowInsets
    @Composable
    get() =
        buildTopSafeDrawingInsets(
            safeDrawing = safeDrawing,
            captionBar = captionBar,
            displayCutout = displayCutout,
        )

/**
 * Safe vertical and start insets (excluding IME) for start-aligned navigation rails and drawers.
 */
val WindowInsets.Companion.startSafeDrawing: WindowInsets
    @Composable
    get() =
        buildStartSafeDrawingInsets(
            systemBars = systemBars,
            captionBar = captionBar,
            displayCutout = displayCutout,
        )

/**
 * Safe bottom and horizontal insets (excluding IME) for bottom navigation bars.
 */
val WindowInsets.Companion.bottomSafeDrawing: WindowInsets
    @Composable
    get() =
        buildBottomSafeDrawingInsets(
            systemBars = systemBars,
            captionBar = captionBar,
            displayCutout = displayCutout,
        )

@Composable
fun statusBarHeight(): Dp = WindowInsets.topSafeDrawing
    .asPaddingValues()
    .calculateTopPadding()
