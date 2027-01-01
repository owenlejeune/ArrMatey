package com.dnfapps.arrmatey.ui.screens.dashboard

import kotlin.test.Test
import kotlin.test.assertEquals

class CombinedDashboardTest {
    @Test
    fun compactScreenAlwaysUsesSingleColumn() {
        assertEquals(1, resolveDashboardColumnCount(isCompact = true, isInTwoPane = false))
        assertEquals(1, resolveDashboardColumnCount(isCompact = true, isInTwoPane = true))
    }

    @Test
    fun nonCompactScreenUsesDualColumnWhenDetailPaneClosed() {
        assertEquals(2, resolveDashboardColumnCount(isCompact = false, isInTwoPane = false))
    }

    @Test
    fun nonCompactScreenConvertsToSingleColumnWhenDetailPaneOpen() {
        assertEquals(1, resolveDashboardColumnCount(isCompact = false, isInTwoPane = true))
    }
}
