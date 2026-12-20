package com.qtide.app.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.qtide.app.ui.components.BrandGlyph

/**
 * Brand Stage roles for one service or target app (v2 `tokens.css`): the stage wash, the ink
 * used for ghost letters and chips, the brand accent (tile shadow, gradients) and the
 * on-brand content colour.
 */
@Immutable
data class BrandRoles(
    val wash: Color,
    val ink: Color,
    val brand: Color,
    val onBrand: Color,
)

/** Resolved brand roles per glyph for the active theme (provided by [QtideTheme]). */
internal val LocalBrandRoles = staticCompositionLocalOf<Map<BrandGlyph, BrandRoles>> { emptyMap() }

/** True when [QtideTheme] resolved the dark palette (forced or system). */
internal val LocalQtideDark = staticCompositionLocalOf { false }

/** sRGB mix, like CSS `color-mix(in srgb, first fractionOfFirst, second)`. */
internal fun mixSrgb(first: Color, second: Color, fractionOfFirst: Float): Color {
    val f = fractionOfFirst.coerceIn(0f, 1f)
    val g = 1f - f
    return Color(
        red = first.red * f + second.red * g,
        green = first.green * f + second.green * g,
        blue = first.blue * f + second.blue * g,
        alpha = first.alpha * f + second.alpha * g,
    )
}

/** Brand Stage roles of [glyph] built from the resolved palette (v2 `tokens.css`). */
internal fun brandRolesFor(glyph: BrandGlyph, scheme: ColorScheme, dark: Boolean): BrandRoles = when (glyph) {
    BrandGlyph.QOBUZ -> BrandRoles(
        wash = if (dark) Color(0xFF1F2C4B) else Color(0xFFE9F0FF),
        ink = if (dark) Color(0xFF9DB8FF) else Color(0xFF1B4FD6),
        brand = Color(0xFF1E6BFF),
        onBrand = Color.White,
    )
    BrandGlyph.APPLE -> BrandRoles(
        wash = if (dark) Color(0xFF47232A) else Color(0xFFFFECEC),
        ink = if (dark) Color(0xFFFF9AA0) else Color(0xFFC41F2A),
        brand = Color(0xFFFC3C44),
        onBrand = Color.White,
    )
    BrandGlyph.DEEZER -> BrandRoles(
        wash = if (dark) Color(0xFF37234B) else Color(0xFFF6EBFF),
        ink = if (dark) Color(0xFFD6B0FF) else Color(0xFF7A1FD1),
        brand = Color(0xFFA238FF),
        onBrand = Color.White,
    )
    BrandGlyph.AMAZON -> BrandRoles(
        wash = if (dark) Color(0xFF253847) else Color(0xFFECF9FF),
        ink = if (dark) Color(0xFF8AD6F7) else Color(0xFF0A6FA3),
        brand = Color(0xFF46C3FF),
        onBrand = Color(0xFF0B0F14),
    )
    BrandGlyph.TIDAL -> BrandRoles(
        wash = if (dark) Color(0xFF2B3039) else Color(0xFFF0F1F1),
        ink = if (dark) Color(0xFFC7CED8) else Color(0xFF2B3038),
        brand = if (dark) Color(0xFF2A3442) else Color(0xFF0B0F14),
        onBrand = Color.White,
    )
    BrandGlyph.MOCHY -> BrandRoles(
        wash = mixSrgb(scheme.secondaryContainer, scheme.background, 0.18f),
        ink = scheme.onSecondaryContainer,
        brand = scheme.secondaryContainer,
        onBrand = scheme.onSecondaryContainer,
    )
    BrandGlyph.BITCHORD -> BrandRoles(
        wash = mixSrgb(scheme.tertiaryContainer, scheme.background, 0.18f),
        ink = scheme.onTertiaryContainer,
        brand = scheme.tertiaryContainer,
        onBrand = scheme.onTertiaryContainer,
    )
    BrandGlyph.LASTWAVE -> BrandRoles(
        wash = mixSrgb(scheme.primaryFixed, scheme.background, 0.34f),
        ink = scheme.onPrimaryFixed,
        brand = scheme.primaryFixed,
        onBrand = scheme.onPrimaryFixed,
    )
}

/** All brand roles for the resolved palette. */
internal fun brandRolesMap(scheme: ColorScheme, dark: Boolean): Map<BrandGlyph, BrandRoles> =
    BrandGlyph.entries.associateWith { brandRolesFor(it, scheme, dark) }
