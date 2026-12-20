package com.qtide.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/**
 * Tonal status capsule: a colored dot (or a small wavy spinner while [loading]) and a short
 * state label. Colors follow [StatusTone] and animate when the state changes; the label is
 * announced politely to accessibility services. Pass [small] for the compact 12 sp pill used
 * inside list rows (mockup `.pill.sm`).
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun StatusPill(
    text: String,
    tone: StatusTone,
    modifier: Modifier = Modifier,
    loading: Boolean = false,
    small: Boolean = false,
) {
    val colors = statusColors(tone)
    val container by animateColorAsState(
        targetValue = colors.container,
        animationSpec = tween(250),
        label = "statusPillContainer",
    )
    val content by animateColorAsState(
        targetValue = colors.content,
        animationSpec = tween(250),
        label = "statusPillContent",
    )
    val dot by animateColorAsState(
        targetValue = colors.dot,
        animationSpec = tween(250),
        label = "statusPillDot",
    )
    Surface(
        modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite },
        shape = CircleShape,
        color = container,
        contentColor = content,
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (small) 10.dp else 12.dp,
                vertical = if (small) 5.dp else 6.dp,
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (small) 6.dp else 8.dp),
        ) {
            if (loading) {
                CircularWavyProgressIndicator(
                    modifier = Modifier.size(if (small) 12.dp else 14.dp),
                    color = dot,
                    trackColor = dot.copy(alpha = 0.24f),
                )
            } else {
                val halo = colors.halo
                Box(
                    modifier = Modifier
                        .size(if (small) 7.dp else 8.dp)
                        .drawBehind {
                            if (halo > 0f) {
                                drawCircle(
                                    color = dot,
                                    radius = size.minDimension / 2f + 3.dp.toPx(),
                                    alpha = halo,
                                )
                            }
                            drawCircle(color = dot)
                        },
                )
            }
            AnimatedContent(
                targetState = text,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "statusPillText",
            ) { value ->
                Text(
                    text = value,
                    style = if (small) {
                        MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                    } else {
                        MaterialTheme.typography.labelLarge
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
