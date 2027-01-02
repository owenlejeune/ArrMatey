package com.dnfapps.arrmatey.utils

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dnfapps.arrmatey.ui.helpers.LocalFloatingBarBottomPadding
import com.dnfapps.arrmatey.ui.helpers.bottomSafeDrawing

@Composable
fun navigationBarBottomInset() = WindowInsets.bottomSafeDrawing.getBottom(LocalDensity.current).dp()

@Composable
fun effectiveBottomInset(): Dp = maxOf(LocalFloatingBarBottomPadding.current, navigationBarBottomInset())

@Composable
fun Int.dp(): Dp {
    val density = LocalDensity.current.density
    return (this / density).dp
}
