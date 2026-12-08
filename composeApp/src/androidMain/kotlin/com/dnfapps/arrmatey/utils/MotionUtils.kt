package com.dnfapps.arrmatey.utils

import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/**
 * Returns true when system animations are disabled (`ANIMATOR_DURATION_SCALE == 0f`).
 * Use to pause decorative looping animations and auto-advancing carousels.
 */
@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        val scale =
            try {
                Settings.Global.getFloat(
                    context.contentResolver,
                    Settings.Global.ANIMATOR_DURATION_SCALE,
                    1f,
                )
            } catch (_: Exception) {
                1f
            }
        scale == 0f
    }
}
