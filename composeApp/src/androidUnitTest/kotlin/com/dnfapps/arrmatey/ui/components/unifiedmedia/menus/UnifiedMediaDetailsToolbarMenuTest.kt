package com.dnfapps.arrmatey.ui.components.unifiedmedia.menus

import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import kotlin.test.Test
import kotlin.test.assertEquals

class UnifiedMediaDetailsToolbarMenuTest {
    @Test
    fun positionsFlushToEndEdgeInLtrWithHorizontalPadding() {
        val offset =
            calculateEndAlignedMenuOffset(
                anchorBounds = IntRect(left = 400, top = 80, right = 448, bottom = 128),
                windowSize = IntSize(width = 500, height = 1000),
                layoutDirection = LayoutDirection.Ltr,
                popupContentSize = IntSize(width = 220, height = 300),
                horizontalPaddingPx = 12,
                verticalMarginPx = 48,
            )

        assertEquals(500 - 220 - 12, offset.x)
        assertEquals(128, offset.y)
    }

    @Test
    fun positionsFlushToEndEdgeInRtlWithHorizontalPadding() {
        val offset =
            calculateEndAlignedMenuOffset(
                anchorBounds = IntRect(left = 52, top = 80, right = 100, bottom = 128),
                windowSize = IntSize(width = 500, height = 1000),
                layoutDirection = LayoutDirection.Rtl,
                popupContentSize = IntSize(width = 220, height = 300),
                horizontalPaddingPx = 12,
                verticalMarginPx = 48,
            )

        assertEquals(12, offset.x)
        assertEquals(128, offset.y)
    }

    @Test
    fun flipsAboveAnchorWhenInsufficientSpaceBelow() {
        val offset =
            calculateEndAlignedMenuOffset(
                anchorBounds = IntRect(left = 400, top = 750, right = 448, bottom = 798),
                windowSize = IntSize(width = 500, height = 900),
                layoutDirection = LayoutDirection.Ltr,
                popupContentSize = IntSize(width = 220, height = 300),
                horizontalPaddingPx = 12,
                verticalMarginPx = 48,
            )

        assertEquals(500 - 220 - 12, offset.x)
        assertEquals(450, offset.y)
    }
}
