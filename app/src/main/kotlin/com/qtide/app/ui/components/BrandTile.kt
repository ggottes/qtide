package com.qtide.app.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qtide.app.R
import com.qtide.app.data.TargetApp
import com.qtide.core.model.Service

/**
 * Glyphs for the services and the target apps (Mochy, BitChord, LastWave). Target apps keep
 * their own mark; each service is an original letter tile: the alias's first letter on a tile
 * in that service's accent colour (no service logo is bundled).
 */
enum class BrandGlyph(
    @param:DrawableRes val iconRes: Int? = null,
    val letter: Char? = null,
) {
    MOCHY(R.drawable.ic_brand_mochy),
    BITCHORD(R.drawable.ic_brand_bitchord),
    LASTWAVE(R.drawable.ic_brand_lastwave),
    DEEZER(letter = 'D'),
    QOBUZ(letter = 'K'),
    TIDAL(letter = 'T'),
    APPLE(letter = 'A'),
    AMAZON(letter = 'A'),
    ;

    /** Letter shown on the stage (ghost letter, mini tile): the tile letter or the name's first. */
    val stageLetter: Char
        get() = letter ?: when (this) {
            MOCHY -> 'M'
            BITCHORD -> 'B'
            LASTWAVE -> 'L'
            else -> 'Q'
        }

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

/** Accent colour of a service's letter tile (matches the service tile SVGs and Mochy module icons). */
private val ServiceLetterColors: Map<BrandGlyph, Pair<Color, Color>> = mapOf(
    BrandGlyph.DEEZER to (Color(0xFFA238FF) to Color.White),
    BrandGlyph.QOBUZ to (Color(0xFF1E6BFF) to Color.White),
    BrandGlyph.TIDAL to (Color(0xFF0B0F14) to Color.White),
    BrandGlyph.APPLE to (Color(0xFFFC3C44) to Color.White),
    BrandGlyph.AMAZON to (Color(0xFF46C3FF) to Color(0xFF0B0F14)),
)

/** Container and content colours of a [BrandTile]. */
@Composable
fun brandTileColors(glyph: BrandGlyph): Pair<Color, Color> {
    val scheme = MaterialTheme.colorScheme
    val letterColors = ServiceLetterColors[glyph]
    if (letterColors != null) return letterColors
    return when (glyph) {
        BrandGlyph.MOCHY -> scheme.secondaryContainer to scheme.onSecondaryContainer
        BrandGlyph.BITCHORD -> scheme.tertiaryContainer to scheme.onTertiaryContainer
        BrandGlyph.LASTWAVE -> scheme.primaryFixed to scheme.onPrimaryFixed
        else -> scheme.primaryContainer to scheme.onPrimaryContainer
    }
}

/**
 * Rounded tile holding a glyph: a tinted brand mark for the target apps, or the service's
 * letter on its accent colour for the services. Corner radius and glyph size follow the
 * mockup tile scale: 28 dp -> 9 dp / 16 dp glyph, 32 dp -> 10 dp / 18 dp, 36 dp -> 11 dp /
 * 20 dp, 40 dp -> 12 dp / 22 dp, 44 dp -> 14 dp / 24 dp, 56 dp -> 17 dp / 30 dp.
 * [cornerRadius] overrides the scale radius (Brand Stage tiles use 16 dp / 15 dp) and
 * [topHighlight] adds the thin white inset line along the top edge.
 */
@Composable
fun BrandTile(
    glyph: BrandGlyph,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    cornerRadius: Dp? = null,
    topHighlight: Boolean = false,
) {
    val shape: Shape = if (cornerRadius != null) {
        RoundedCornerShape(cornerRadius)
    } else {
        when {
            size <= 28.dp -> RoundedCornerShape(9.dp)
            size <= 32.dp -> RoundedCornerShape(10.dp)
            size <= 36.dp -> RoundedCornerShape(11.dp)
            size <= 40.dp -> RoundedCornerShape(12.dp)
            size <= 44.dp -> RoundedCornerShape(14.dp)
            size >= 56.dp -> RoundedCornerShape(17.dp)
            else -> MaterialTheme.shapes.medium
        }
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
    val (container, content) = brandTileColors(glyph)
    val radiusPx = cornerRadius ?: (size * 0.30f)
    Surface(
        modifier = modifier.size(size),
        shape = shape,
        color = container,
        contentColor = content,
    ) {
        Box(contentAlignment = Alignment.Center) {
            val letter = glyph.letter
            if (letter != null) {
                // sp is density-scaled but not font-scale-scaled, so the letter keeps its tile fit
                val fontSize = with(LocalDensity.current) { (glyphSize.value * 1.12f).sp }
                Text(
                    text = letter.toString(),
                    color = content,
                    fontWeight = FontWeight.Bold,
                    fontSize = fontSize,
                    lineHeight = fontSize,
                    maxLines = 1,
                    softWrap = false,
                )
            } else {
                Icon(
                    painter = painterResource(glyph.iconRes!!),
                    contentDescription = null,
                    modifier = Modifier.size(glyphSize),
                )
            }
            if (topHighlight) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .drawBehind {
                            val stroke = 1.dp.toPx()
                            val r = radiusPx.toPx().coerceAtMost(size.toPx() / 2f)
                            clipRect(bottom = stroke) {
                                drawRoundRect(
                                    color = Color.White.copy(alpha = 0.24f),
                                    cornerRadius = CornerRadius(r, r),
                                )
                            }
                        },
                )
            }
        }
    }
}

/**
 * Tiny brand tile used inside the live ticker (mockup `.mini`): 20 dp rounded square with the
 * letter at half size, or the target mark at 60 %.
 */
@Composable
fun MiniBrandTile(
    glyph: BrandGlyph,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
) {
    val (container, content) = brandTileColors(glyph)
    val shape = RoundedCornerShape(size * 0.30f)
    Surface(
        modifier = modifier.size(size),
        shape = shape,
        color = container,
        contentColor = content,
    ) {
        Box(contentAlignment = Alignment.Center) {
            val letter = glyph.letter
            if (letter != null) {
                val fontSize = with(LocalDensity.current) { (size.value * 0.50f).sp }
                Text(
                    text = letter.toString(),
                    color = content,
                    fontWeight = FontWeight(800),
                    fontSize = fontSize,
                    lineHeight = fontSize,
                    maxLines = 1,
                    softWrap = false,
                )
            } else {
                Icon(
                    painter = painterResource(glyph.iconRes!!),
                    contentDescription = null,
                    modifier = Modifier.size(size * 0.60f),
                )
            }
        }
    }
}
