package com.qtide.app.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Semantic "success / running" roles that Material 3 does not define (Qtide 1.3.2 mockup
 * `--success*` tokens): green capsule, its content and the status dot with its halo.
 */
@Immutable
data class SuccessRoles(
    val success: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val successDot: Color,
)

internal val QtideLightSuccess = SuccessRoles(
    success = Color(0xFF1B7A4B),
    successContainer = Color(0xFFC2F2D9),
    onSuccessContainer = Color(0xFF00311C),
    successDot = Color(0xFF1B8A52),
)

internal val QtideDarkSuccess = SuccessRoles(
    success = Color(0xFF86DBAE),
    successContainer = Color(0xFF0B3D26),
    onSuccessContainer = Color(0xFFB7F5D2),
    successDot = Color(0xFF5FD394),
)

/**
 * Qtide brand palette in the Material 3 Expressive spirit: a violet primary, a teal
 * secondary and an amber tertiary, with every M3 role explicitly assigned so expressive
 * components (ButtonGroup, SplitButton, LoadingIndicator, wavy progress...) never fall back
 * to baseline purple. Dynamic color (API 31+) replaces these when enabled.
 */
internal val QtideLightColors: ColorScheme = lightColorScheme(
    primary = Color(0xFF5B45C9),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE7DEFF),
    onPrimaryContainer = Color(0xFF1C0E5E),
    inversePrimary = Color(0xFFC9BCFF),
    secondary = Color(0xFF006A62),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFF9DF2E6),
    onSecondaryContainer = Color(0xFF00201D),
    tertiary = Color(0xFF8F4C00),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFDCC0),
    onTertiaryContainer = Color(0xFF2E1500),
    background = Color(0xFFFDF8FF),
    onBackground = Color(0xFF1C1B21),
    surface = Color(0xFFFDF8FF),
    onSurface = Color(0xFF1C1B21),
    surfaceVariant = Color(0xFFE7E0EC),
    onSurfaceVariant = Color(0xFF49454F),
    surfaceTint = Color(0xFF5B45C9),
    inverseSurface = Color(0xFF312F36),
    inverseOnSurface = Color(0xFFF4EFF7),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    outline = Color(0xFF79747E),
    outlineVariant = Color(0xFFCAC4D0),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFFDF8FF),
    surfaceContainer = Color(0xFFF2EDF7),
    surfaceContainerHigh = Color(0xFFECE7F2),
    surfaceContainerHighest = Color(0xFFE6E1EC),
    surfaceContainerLow = Color(0xFFF8F3FC),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFDDD8E3),
    primaryFixed = Color(0xFFE7DEFF),
    primaryFixedDim = Color(0xFFC9BCFF),
    onPrimaryFixed = Color(0xFF1C0E5E),
    onPrimaryFixedVariant = Color(0xFF4229A8),
    secondaryFixed = Color(0xFF9DF2E6),
    secondaryFixedDim = Color(0xFF81D5CA),
    onSecondaryFixed = Color(0xFF00201D),
    onSecondaryFixedVariant = Color(0xFF00504A),
    tertiaryFixed = Color(0xFFFFDCC0),
    tertiaryFixedDim = Color(0xFFFFB77C),
    onTertiaryFixed = Color(0xFF2E1500),
    onTertiaryFixedVariant = Color(0xFF6D3900),
)

internal val QtideDarkColors: ColorScheme = darkColorScheme(
    primary = Color(0xFFC9BCFF),
    onPrimary = Color(0xFF2C1A85),
    primaryContainer = Color(0xFF4229A8),
    onPrimaryContainer = Color(0xFFE7DEFF),
    inversePrimary = Color(0xFF5B45C9),
    secondary = Color(0xFF81D5CA),
    onSecondary = Color(0xFF003732),
    secondaryContainer = Color(0xFF00504A),
    onSecondaryContainer = Color(0xFF9DF2E6),
    tertiary = Color(0xFFFFB77C),
    onTertiary = Color(0xFF4A2800),
    tertiaryContainer = Color(0xFF6D3900),
    onTertiaryContainer = Color(0xFFFFDCC0),
    background = Color(0xFF131318),
    onBackground = Color(0xFFE6E1E9),
    surface = Color(0xFF131318),
    onSurface = Color(0xFFE6E1E9),
    surfaceVariant = Color(0xFF49454F),
    onSurfaceVariant = Color(0xFFCAC4D0),
    surfaceTint = Color(0xFFC9BCFF),
    inverseSurface = Color(0xFFE6E1E9),
    inverseOnSurface = Color(0xFF312F36),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    outline = Color(0xFF948F99),
    outlineVariant = Color(0xFF49454F),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF3A383F),
    surfaceContainer = Color(0xFF1F1E24),
    surfaceContainerHigh = Color(0xFF2A2930),
    surfaceContainerHighest = Color(0xFF35343B),
    surfaceContainerLow = Color(0xFF1B1A20),
    surfaceContainerLowest = Color(0xFF0E0D13),
    surfaceDim = Color(0xFF131318),
    primaryFixed = Color(0xFFE7DEFF),
    primaryFixedDim = Color(0xFFC9BCFF),
    onPrimaryFixed = Color(0xFF1C0E5E),
    onPrimaryFixedVariant = Color(0xFF4229A8),
    secondaryFixed = Color(0xFF9DF2E6),
    secondaryFixedDim = Color(0xFF81D5CA),
    onSecondaryFixed = Color(0xFF00201D),
    onSecondaryFixedVariant = Color(0xFF00504A),
    tertiaryFixed = Color(0xFFFFDCC0),
    tertiaryFixedDim = Color(0xFFFFB77C),
    onTertiaryFixed = Color(0xFF2E1500),
    onTertiaryFixedVariant = Color(0xFF6D3900),
)
