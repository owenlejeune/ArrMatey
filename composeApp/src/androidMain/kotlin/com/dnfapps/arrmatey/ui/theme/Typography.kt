package com.dnfapps.arrmatey.ui.theme

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.dnfapps.arrmatey.R

private val GoogleSansFontFamily =
    FontFamily(
        Font(R.font.google_sans_regular, FontWeight.Normal),
        Font(R.font.google_sans_medium, FontWeight.Medium),
        Font(R.font.google_sans_bold, FontWeight.Bold),
    )

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
val ArrTypography: Typography =
    Typography().run {
        val fontFamily = GoogleSansFontFamily
        copy(
            displayLarge = displayLarge.copy(fontFamily = fontFamily),
            displayMedium = displayMedium.copy(fontFamily = fontFamily),
            displaySmall = displaySmall.copy(fontFamily = fontFamily),
            headlineLarge = headlineLarge.copy(fontFamily = fontFamily),
            headlineMedium = headlineMedium.copy(fontFamily = fontFamily),
            headlineSmall = headlineSmall.copy(fontFamily = fontFamily),
            titleLarge = titleLarge.copy(fontFamily = fontFamily),
            titleMedium = titleMedium.copy(fontFamily = fontFamily),
            titleSmall = titleSmall.copy(fontFamily = fontFamily),
            bodyLarge = bodyLarge.copy(fontFamily = fontFamily),
            bodyMedium = bodyMedium.copy(fontFamily = fontFamily),
            bodySmall = bodySmall.copy(fontFamily = fontFamily),
            labelLarge = labelLarge.copy(fontFamily = fontFamily),
            labelMedium = labelMedium.copy(fontFamily = fontFamily),
            labelSmall = labelSmall.copy(fontFamily = fontFamily),
            displayLargeEmphasized = displayLargeEmphasized.copy(fontFamily = fontFamily),
            displayMediumEmphasized = displayMediumEmphasized.copy(fontFamily = fontFamily),
            displaySmallEmphasized = displaySmallEmphasized.copy(fontFamily = fontFamily),
            headlineLargeEmphasized = headlineLargeEmphasized.copy(fontFamily = fontFamily),
            headlineMediumEmphasized = headlineMediumEmphasized.copy(fontFamily = fontFamily),
            headlineSmallEmphasized = headlineSmallEmphasized.copy(fontFamily = fontFamily),
            titleLargeEmphasized = titleLargeEmphasized.copy(fontFamily = fontFamily),
            titleMediumEmphasized = titleMediumEmphasized.copy(fontFamily = fontFamily),
            titleSmallEmphasized = titleSmallEmphasized.copy(fontFamily = fontFamily),
            bodyLargeEmphasized = bodyLargeEmphasized.copy(fontFamily = fontFamily),
            bodyMediumEmphasized = bodyMediumEmphasized.copy(fontFamily = fontFamily),
            bodySmallEmphasized = bodySmallEmphasized.copy(fontFamily = fontFamily),
            labelLargeEmphasized = labelLargeEmphasized.copy(fontFamily = fontFamily),
            labelMediumEmphasized = labelMediumEmphasized.copy(fontFamily = fontFamily),
            labelSmallEmphasized = labelSmallEmphasized.copy(fontFamily = fontFamily),
        )
    }

fun typography(): Typography = ArrTypography
