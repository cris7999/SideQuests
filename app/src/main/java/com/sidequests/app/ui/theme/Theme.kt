package com.sidequests.app.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

/** Whether the selected theme is dark. Glass effects read it instead of guessing from colors. */
val LocalIsDarkTheme = staticCompositionLocalOf { false }

@Composable
fun SideQuestsTheme(
    appTheme: AppThemeId = AppThemeId.IOS_LIQUID,
    content: @Composable () -> Unit
) {
    val colorScheme = appTheme.toColorScheme()
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !appTheme.isDark
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !appTheme.isDark
            }
        }
    }

    CompositionLocalProvider(LocalIsDarkTheme provides appTheme.isDark) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SideQuestsTypography,
            content = content
        )
    }
}
