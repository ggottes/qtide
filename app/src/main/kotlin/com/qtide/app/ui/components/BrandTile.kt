package com.qtide.app.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.qtide.app.R
import com.qtide.app.data.TargetApp
import com.qtide.core.model.Service

/** Built-in glyphs for the services and the target apps (Mochy, BitChord, LastWave). */
enum class BrandGlyph(@param:DrawableRes val iconRes: Int) {
    MOCHY(R.drawable.ic_brand_mochy),
    BITCHORD(R.drawable.ic_brand_bitchord),
    LASTWAVE(R.drawable.ic_brand_lastwave),
    DEEZER(R.drawable.ic_brand_deezer),
    QOBUZ(R.drawable.ic_brand_qobuz),
    TIDAL(R.drawable.ic_brand_tidal),
    APPLE(R.drawable.ic_brand_apple),
    AMAZON(R.drawable.ic_brand_amazon),
    ;

    companion object {
        fun of(service: Service): BrandGlyph = when (service) {
            Service.DEEZER -> DEEZER
            Service.QOBUZ -> QOBUZ
            Service.TIDAL -> TIDAL
            Service.APPLE -> APPLE
            Service.AMAZON -> AMAZON
        }

        fun of(target: TargetApp): BrandGlyph = when (target) {
            TargetApp.MOCHY -> MOCHY
            TargetApp.BITCHORD -> BITCHORD
            TargetApp.LASTWAVE -> LASTWAVE
        }
    }
}

/**
 * Tonal rounded tile holding a tinted brand glyph (services, target apps, sign-in rows).
 * Corner radius and glyph size follow the mockup tile scale: 28 dp → 9 dp / 16 dp glyph,
 * 32 dp → 10 dp / 18 dp, 36 dp → 11 dp / 20 dp, 40 dp → 12 dp / 22 dp, 44 dp → 14 dp / 24 dp,
 * 56 dp → 17 dp / 30 dp.
 */
@Composable
fun BrandTile(
    glyph: BrandGlyph,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
) {
    val scheme = MaterialTheme.colorScheme
    val shape: Shape = when {
        size <= 28.dp -> RoundedCornerShape(9.dp)
        size <= 32.dp -> RoundedCornerShape(10.dp)
        size <= 36.dp -> RoundedCornerShape(11.dp)
        size <= 40.dp -> RoundedCornerShape(12.dp)
        size <= 44.dp -> RoundedCornerShape(14.dp)
        size >= 56.dp -> RoundedCornerShape(17.dp)
        else -> MaterialTheme.shapes.medium
    }
    val glyphSize: Dp = when {
        size <= 28.dp -> 16.dp
        size <= 32.dp -> 18.dp
        size <= 36.dp -> 20.dp
        size <= 40.dp -> 22.dp
        size <= 44.dp -> 24.dp
        size >= 56.dp -> 30.dp
        else -> size * 0.55f
    }
    val container: Color
    val content: Color
    when (glyph) {
        BrandGlyph.MOCHY -> {
            container = scheme.secondaryContainer
            content = scheme.onSecondaryContainer
        }
        BrandGlyph.BITCHORD -> {
            container = scheme.tertiaryContainer
            content = scheme.onTertiaryContainer
        }
        BrandGlyph.LASTWAVE -> {
            container = scheme.primaryFixed
            content = scheme.onPrimaryFixed
        }
        BrandGlyph.DEEZER -> {
            container = scheme.primaryContainer
            content = scheme.onPrimaryContainer
        }
        BrandGlyph.QOBUZ -> {
            container = scheme.secondaryFixed
            content = scheme.onSecondaryFixed
        }
        BrandGlyph.TIDAL -> {
            container = scheme.tertiaryFixed
            content = scheme.onTertiaryFixed
        }
        BrandGlyph.APPLE -> {
            container = scheme.primaryFixedDim
            content = scheme.onPrimaryFixed
        }
        BrandGlyph.AMAZON -> {
            container = scheme.tertiaryContainer
            content = scheme.onTertiaryContainer
        }
    }
    Surface(
        modifier = modifier.size(size),
        shape = shape,
        color = container,
        contentColor = content,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(glyph.iconRes),
                contentDescription = null,
                modifier = Modifier.size(glyphSize),
            )
        }
    }
}
