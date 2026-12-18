package com.qtide.app.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.qtide.app.R

/** Tonal strip tones for [InfoBanner]. */
enum class BannerTone { INFO, WARNING, ERROR }

/**
 * Single-line tonal info strip (`shapes.large`) with an icon, one short message and one
 * optional text action. It is not a card and is exempt from the single emphasized surface rule.
 */
@Composable
fun InfoBanner(
    text: String,
    modifier: Modifier = Modifier,
    tone: BannerTone = BannerTone.INFO,
    @DrawableRes iconRes: Int? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    onDismiss: (() -> Unit)? = null,
    dismissContentDescription: String? = null,
) {
    val statusTone = when (tone) {
        BannerTone.INFO -> StatusTone.INFO
        BannerTone.WARNING -> StatusTone.WARNING
        BannerTone.ERROR -> StatusTone.ERROR
    }
    val colors = statusColors(statusTone)
    val resolvedIcon = iconRes ?: when (tone) {
        BannerTone.INFO -> R.drawable.ic_symbol_info
        BannerTone.WARNING -> R.drawable.ic_symbol_warning
        BannerTone.ERROR -> R.drawable.ic_symbol_error
    }
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = colors.container,
        contentColor = colors.content,
    ) {
        androidx.compose.foundation.layout.Row(
            modifier = Modifier
                .defaultMinSize(minHeight = 48.dp)
                .padding(start = 16.dp, end = if (onDismiss != null) 0.dp else if (onAction != null && actionLabel != null) 4.dp else 16.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                painter = painterResource(resolvedIcon),
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (onAction != null && actionLabel != null) {
                TextButton(
                    onClick = onAction,
                    colors = ButtonDefaults.textButtonColors(contentColor = colors.content),
                ) {
                    Text(actionLabel)
                }
            }
            if (onDismiss != null && dismissContentDescription != null) {
                IconButton(onClick = onDismiss) {
                    Icon(
                        painter = painterResource(R.drawable.ic_symbol_close),
                        contentDescription = dismissContentDescription,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}
