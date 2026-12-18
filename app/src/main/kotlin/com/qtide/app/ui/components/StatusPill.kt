package com.qtide.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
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
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/**
 * Tonal status capsule: a colored dot (or a small wavy spinner while [loading]) and a short
 * state label. Colors follow [StatusTone] and animate when the state changes; the label is
 * announced politely to accessibility services.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun StatusPill(
    text: String,
    tone: StatusTone,
    modifier: Modifier = Modifier,
    loading: Boolean = false,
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
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (loading) {
                CircularWavyProgressIndicator(
                    modifier = Modifier.size(14.dp),
                    color = dot,
                    trackColor = dot.copy(alpha = 0.24f),
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(dot, CircleShape),
                )
            }
            AnimatedContent(
                targetState = text,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "statusPillText",
            ) { value ->
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                )
            }
        }
    }
}
