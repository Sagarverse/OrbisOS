package com.sagar.orbis.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val OrbisColorScheme = darkColorScheme(
    primary = OrbisMatrixGreen,
    secondary = OrbisMatrixAccent,
    tertiary = OrbisMatrixGreen,
    background = OrbisBlack,
    surface = OrbisGraphite,
    onPrimary = OrbisBlack,
    onSecondary = OrbisTextPrimary,
    onTertiary = OrbisTextPrimary,
    onBackground = OrbisTextPrimary,
    onSurface = OrbisTextPrimary
)

@Composable
fun OrbisTheme(
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = OrbisBlack.toArgb()
            window.navigationBarColor = OrbisBlack.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
            WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = false
        }
    }

    MaterialTheme(
        colorScheme = OrbisColorScheme,
        typography = Typography,
        content = content
    )
}