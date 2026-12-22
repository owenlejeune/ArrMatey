package com.dnfapps.arrmatey.ui.helpers

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlin.test.Test
import kotlin.test.assertEquals

class ScreenHelpersTest {
    private val density = Density(1f)

    @Test
    fun topSafeDrawingClearsCameraCutoutAndCaptionBarWhenStatusBarIsHidden() {
        // Android 17 foldable split-screen: statusBars top = 0, bottom nav + IME present in safeDrawing,
        // split-screen handle reported in captionBar, inner camera punch-hole reported in displayCutout.
        val safeDrawing = WindowInsets(left = 0, top = 0, right = 0, bottom = 320)
        val captionBar = WindowInsets(left = 0, top = 28, right = 0, bottom = 0)
        val displayCutout = WindowInsets(left = 0, top = 40, right = 18, bottom = 0)

        val insets =
            buildTopSafeDrawingInsets(
                safeDrawing = safeDrawing,
                captionBar = captionBar,
                displayCutout = displayCutout,
            )

        assertEquals(0, insets.getLeft(density, LayoutDirection.Ltr))
        assertEquals(40, insets.getTop(density))
        assertEquals(18, insets.getRight(density, LayoutDirection.Ltr))
        assertEquals(0, insets.getBottom(density))
    }

    @Test
    fun topSafeDrawingUsesCaptionBarWhenTallerThanCutout() {
        val safeDrawing = WindowInsets(left = 0, top = 0, right = 0, bottom = 48)
        val captionBar = WindowInsets(left = 0, top = 44, right = 0, bottom = 0)
        val displayCutout = WindowInsets(left = 12, top = 24, right = 0, bottom = 0)

        val insets =
            buildTopSafeDrawingInsets(
                safeDrawing = safeDrawing,
                captionBar = captionBar,
                displayCutout = displayCutout,
            )

        assertEquals(12, insets.getLeft(density, LayoutDirection.Ltr))
        assertEquals(44, insets.getTop(density))
        assertEquals(0, insets.getRight(density, LayoutDirection.Ltr))
        assertEquals(0, insets.getBottom(density))
    }

    @Test
    fun startSafeDrawingPreservesStartAndVerticalInsetsOnly() {
        val systemBars = WindowInsets(left = 0, top = 0, right = 0, bottom = 48)
        val captionBar = WindowInsets(left = 0, top = 28, right = 0, bottom = 0)
        val displayCutout = WindowInsets(left = 32, top = 36, right = 20, bottom = 0)

        val insets =
            buildStartSafeDrawingInsets(
                systemBars = systemBars,
                captionBar = captionBar,
                displayCutout = displayCutout,
            )

        assertEquals(32, insets.getLeft(density, LayoutDirection.Ltr))
        assertEquals(36, insets.getTop(density))
        assertEquals(0, insets.getRight(density, LayoutDirection.Ltr))
        assertEquals(48, insets.getBottom(density))
    }

    @Test
    fun bottomSafeDrawingExcludesTopInsets() {
        val systemBars = WindowInsets(left = 0, top = 0, right = 0, bottom = 48)
        val captionBar = WindowInsets(left = 0, top = 28, right = 0, bottom = 0)
        val displayCutout = WindowInsets(left = 16, top = 36, right = 20, bottom = 0)

        val insets =
            buildBottomSafeDrawingInsets(
                systemBars = systemBars,
                captionBar = captionBar,
                displayCutout = displayCutout,
            )

        assertEquals(16, insets.getLeft(density, LayoutDirection.Ltr))
        assertEquals(0, insets.getTop(density))
        assertEquals(20, insets.getRight(density, LayoutDirection.Ltr))
        assertEquals(48, insets.getBottom(density))
    }
}
