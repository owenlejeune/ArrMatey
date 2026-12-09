package com.dnfapps.arrmatey.ui.theme

import android.app.Activity
import android.app.UiModeManager
import android.content.Context
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dnfapps.arrmatey.datastore.PreferencesStore
import com.dnfapps.arrmatey.model.AppColor
import com.dnfapps.arrmatey.model.AppTheme
import kotlinx.coroutines.flow.combine
import org.koin.compose.koinInject

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ArrMateyTheme(content: @Composable () -> Unit) {
    val isPreview = LocalInspectionMode.current
    val isSystemDark = isSystemInDarkTheme()

    if (isPreview) {
        val colorScheme = if (isSystemDark) DarkColorPalette else LightColorPalette
        val semanticColors = if (isSystemDark) DarkArrSemanticColors else LightArrSemanticColors
        CompositionLocalProvider(LocalArrSemanticColors provides semanticColors) {
            MaterialExpressiveTheme(
                colorScheme = colorScheme,
                typography = ArrTypography,
                shapes = ArrShapes,
                content = {
                    Surface(
                        color = colorScheme.background,
                        content = content,
                    )
                },
            )
        }
        return
    }

    val preferences = koinInject<PreferencesStore>()

    val themeSettings by remember(preferences) {
        combine(preferences.appTheme, preferences.appColor) { theme, color ->
            theme to color
        }
    }.collectAsStateWithLifecycle(null)

    val (appTheme, appColor) = themeSettings ?: (AppTheme.System to AppColor.ArrMatey)

    val isDarkTheme =
        when (appTheme) {
            AppTheme.System -> isSystemDark
            AppTheme.Light -> false
            AppTheme.Dark -> true
        }
    val effectiveDarkTheme = isDarkTheme || appColor == AppColor.Amoled

    val context = LocalContext.current
    val dynamicColor = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val systemContrast =
        remember(context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                (context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager)?.contrast ?: 0f
            } else {
                0f
            }
        }

    fun arrMateyPalette(dark: Boolean) = when {
        systemContrast >= 0.67f -> if (dark) DarkHighContrastColorPalette else LightHighContrastColorPalette
        systemContrast >= 0.34f -> if (dark) DarkMediumContrastColorPalette else LightMediumContrastColorPalette
        else -> if (dark) DarkColorPalette else LightColorPalette
    }

    val colorScheme =
        when (appColor) {
            AppColor.Dynamic -> {
                if (dynamicColor) {
                    if (isDarkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
                } else {
                    arrMateyPalette(isDarkTheme)
                }
            }
            AppColor.ArrMatey -> arrMateyPalette(isDarkTheme)
            AppColor.Amoled -> AmoledDarkColorPalette
        }

    val semanticColors = if (effectiveDarkTheme) DarkArrSemanticColors else LightArrSemanticColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !effectiveDarkTheme
            insetsController.isAppearanceLightNavigationBars = !effectiveDarkTheme
        }
    }

    CompositionLocalProvider(LocalArrSemanticColors provides semanticColors) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            typography = ArrTypography,
            shapes = ArrShapes,
            content = {
                Surface(
                    color = colorScheme.background,
                    content = content,
                )
            },
        )
    }
}
