package com.qtide.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qtide.app.R
import com.qtide.core.model.QualitySummary
import java.util.Locale

/** Glyph drawn left of a quality word, as BitChord draws it next to the player badge. */
enum class QualityGlyph { HI_RES, LOSSLESS, DOLBY_ATMOS, NONE }

/** One quality word with the glyph that belongs to it. */
data class QualityTag(val label: String, val glyph: QualityGlyph)

private val GLYPH_ORDER = listOf(QualityGlyph.HI_RES, QualityGlyph.LOSSLESS, QualityGlyph.DOLBY_ATMOS, QualityGlyph.NONE)
private val WORD_SPLIT = Regex("[^a-z0-9-]+")
private val HI_RES_WORDS = setOf("hi-res", "hires", "hi_res", "uhd", "24-bit", "24bit")
private val LOSSLESS_WORDS = setOf("lossless", "flac", "alac", "hifi", "hi-fi", "hd", "cd", "16-bit", "16bit")

/**
 * Reduces an account quality summary to the words the app shows: "Hi-Res", "Lossless" and
 * "Dolby Atmos" (a lossy-only plan keeps its plain "MP3" / "MP3 320"). Summaries cached by
 * older versions ("HiFi (FLAC)", "Hi-Res (up to 24-bit/192 kHz) · Lossless (CD 16-bit)",
 * "UHD/HD FLAC · Dolby Atmos") are folded into the same words. Order is always Hi-Res,
 * Lossless, Dolby Atmos.
 */
fun qualityTags(summary: String?): List<QualityTag> {
    if (summary.isNullOrBlank()) return emptyList()
    val tags = LinkedHashMap<String, QualityTag>()
    for (raw in summary.split('·')) {
        val token = raw.trim()
        if (token.isEmpty()) continue
        val words = token.lowercase(Locale.US).split(WORD_SPLIT).filter { it.isNotEmpty() }
        var matched = false
        if ("dolby" in words || "atmos" in words) {
            tags[QualitySummary.DOLBY_ATMOS] = QualityTag(QualitySummary.DOLBY_ATMOS, QualityGlyph.DOLBY_ATMOS)
            matched = true
        }
        if (words.any { it in HI_RES_WORDS }) {
            tags[QualitySummary.HI_RES] = QualityTag(QualitySummary.HI_RES, QualityGlyph.HI_RES)
            matched = true
        }
        if (words.any { it in LOSSLESS_WORDS }) {
            tags[QualitySummary.LOSSLESS] = QualityTag(QualitySummary.LOSSLESS, QualityGlyph.LOSSLESS)
            matched = true
        }
        if (!matched) tags[token] = QualityTag(token, QualityGlyph.NONE)
    }
    return tags.values.sortedBy { GLYPH_ORDER.indexOf(it.glyph) }
}

/**
 * The quality summary as a wrapped row of glyph + word pairs: the lossless wave left of
 * "Hi-Res" and "Lossless", the Dolby double-D left of "Dolby Atmos". Renders nothing when
 * [summary] has no parts.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QualityTags(
    summary: String?,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    style: TextStyle = MaterialTheme.typography.bodyLarge.copy(
        fontSize = 15.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Medium,
    ),
    horizontalArrangement: Arrangement.Horizontal = Arrangement.spacedBy(10.dp, Alignment.End),
) {
    val tags = qualityTags(summary)
    if (tags.isEmpty()) return
    FlowRow(
        modifier = modifier,
        horizontalArrangement = horizontalArrangement,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        tags.forEach { tag -> QualityTagItem(tag = tag, color = color, style = style) }
    }
}

@Composable
private fun QualityTagItem(
    tag: QualityTag,
    color: Color,
    style: TextStyle,
) {
    val iconRes = when (tag.glyph) {
        QualityGlyph.HI_RES, QualityGlyph.LOSSLESS -> R.drawable.ic_quality_lossless
        QualityGlyph.DOLBY_ATMOS -> R.drawable.ic_quality_atmos
        QualityGlyph.NONE -> null
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (iconRes != null) {
            // The drawables keep BitChord's own sizes: the wave is wide and short, the
            // double-D nearly square.
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = color,
            )
            Spacer(Modifier.width(4.dp))
        }
        Text(
            text = tag.label,
            style = style,
            color = color,
            maxLines = 1,
            softWrap = false,
        )
    }
}
