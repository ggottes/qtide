package com.qtide.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val QtideDarkColors = darkColorScheme(
    primary = Color(0xFFA796FF),
    onPrimary = Color(0xFF1B1147),
    primaryContainer = Color(0xFF3A2D73),
    onPrimaryContainer = Color(0xFFE7E0FF),
    secondary = Color(0xFF74D6C9),
    onSecondary = Color(0xFF04322D),
    tertiary = Color(0xFFFFB86B),
    background = Color(0xFF101014),
    onBackground = Color(0xFFE6E2EC),
    surface = Color(0xFF17171D),
    onSurface = Color(0xFFE6E2EC),
    surfaceVariant = Color(0xFF24242D),
    onSurfaceVariant = Color(0xFFB9B5C6),
    error = Color(0xFFFF8A80),
)

private val QtideLightColors = lightColorScheme(
    primary = Color(0xFF5B45C9),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE7E0FF),
    onPrimaryContainer = Color(0xFF1B1147),
    secondary = Color(0xFF0F7A6E),
    onSecondary = Color.White,
    tertiary = Color(0xFF9A5B00),
    background = Color(0xFFFBF8FF),
    onBackground = Color(0xFF1C1B20),
    surface = Color(0xFFF3F0F8),
    onSurface = Color(0xFF1C1B20),
    surfaceVariant = Color(0xFFE7E1EE),
    onSurfaceVariant = Color(0xFF4A4658),
    error = Color(0xFFBA1A1A),
)

@Composable
fun QtideTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) QtideDarkColors else QtideLightColors,
        content = content,
    )
}
