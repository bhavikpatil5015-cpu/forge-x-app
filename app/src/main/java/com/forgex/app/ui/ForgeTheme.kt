package com.forgex.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

enum class ThemePreference {
    SYSTEM,
    DARK,
    LIGHT,
}

private val ForgeDark = darkColorScheme(
    primary = Color(0xFFB6C5FF),
    onPrimary = Color(0xFF14234A),
    secondary = Color(0xFFC3C6D4),
    background = Color(0xFF101114),
    surface = Color(0xFF17191E),
    surfaceVariant = Color(0xFF24262D),
    onBackground = Color(0xFFE5E1E9),
    onSurface = Color(0xFFE5E1E9),
    onSurfaceVariant = Color(0xFFC4C6D0),
    outline = Color(0xFF41434B),
)

private val ForgeLight = lightColorScheme(
    primary = Color(0xFF405A9A),
    onPrimary = Color.White,
    secondary = Color(0xFF535D73),
    background = Color(0xFFFAF9FF),
    surface = Color(0xFFFAF9FF),
    surfaceVariant = Color(0xFFECEEF6),
    onBackground = Color(0xFF191B20),
    onSurface = Color(0xFF191B20),
    onSurfaceVariant = Color(0xFF444750),
    outline = Color(0xFF747782),
)

@Composable
fun ForgeTheme(theme: ThemePreference, content: @Composable () -> Unit) {
    val useDark = when (theme) {
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
        ThemePreference.DARK -> true
        ThemePreference.LIGHT -> false
    }
    MaterialTheme(
        colorScheme = if (useDark) ForgeDark else ForgeLight,
        content = content,
    )
}
