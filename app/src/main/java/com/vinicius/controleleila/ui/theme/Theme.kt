package com.vinicius.controleleila.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val DarkColorScheme = darkColorScheme(
    primary = LightGreenPrimary,
    secondary = LightGreenSecondary,
    tertiary = LightGreenTertiary,
    background = TextDark,
    surface = Color(0xFF1B1B1B),
    onPrimary = TextDark,
    onSecondary = TextDark,
    onTertiary = TextDark,
    onBackground = SoftGreen,
    onSurface = SoftGreen,
    secondaryContainer = Color(0xFF2E4D2F),
    onSecondaryContainer = LightGreenTertiary
)

private val LightColorScheme = lightColorScheme(
    primary = DeepGreen,
    secondary = LightGreenPrimary,
    tertiary = LightGreenSecondary,
    background = LightGreenBackground,
    surface = LightGreenSurface,
    secondaryContainer = LightGreenTertiary,
    onSecondaryContainer = DeepGreen,
    onPrimary = Color.White,
    onSecondary = TextDark,
    onTertiary = TextDark,
    onBackground = TextDark,
    onSurface = TextDark,
)

@Composable
fun ControleLeilaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.primary.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
