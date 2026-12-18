package com.qtide.app.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Visual variants of the pill buttons from the Qtide 1.3.2 mockups (`.btn-*`). */
enum class ButtonVariant { FILLED, OUTLINE, TONAL }

/**
 * 48 dp pill button (mockup `.btn`): [ButtonVariant.FILLED] uses `primary`, [ButtonVariant.TONAL]
 * `secondaryContainer` and [ButtonVariant.OUTLINE] a transparent background with an `outline`
 * border. Disabled buttons dim to 38 % like the mockup; [loading] swaps the optional leading
 * icon for a small wavy spinner and blocks clicks. The button wraps its content, so callers can
 * give it a weight, a minimum width or let [FullWidthButton] stretch it.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: ButtonVariant = ButtonVariant.FILLED,
    @DrawableRes iconRes: Int? = null,
    enabled: Boolean = true,
    loading: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    val container = when (variant) {
        ButtonVariant.FILLED -> scheme.primary
        ButtonVariant.TONAL -> scheme.secondaryContainer
        ButtonVariant.OUTLINE -> Color.Transparent
    }
    val content = when (variant) {
        ButtonVariant.FILLED -> scheme.onPrimary
        ButtonVariant.TONAL -> scheme.onSecondaryContainer
        ButtonVariant.OUTLINE -> scheme.onSurface
    }
    val colors = ButtonDefaults.buttonColors(
        containerColor = container,
        contentColor = content,
        disabledContainerColor = container,
        disabledContentColor = content,
    )
    val border = if (variant == ButtonVariant.OUTLINE) {
        BorderStroke(1.dp, if (enabled) scheme.outline else scheme.outlineVariant)
    } else {
        null
    }
    Button(
        onClick = { if (!loading) onClick() },
        enabled = enabled,
        modifier = modifier
            .heightIn(min = 48.dp)
            .alpha(if (enabled) 1f else 0.38f),
        shape = CircleShape,
        colors = colors,
        border = border,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
    ) {
        if (loading) {
            CircularWavyProgressIndicator(
                modifier = Modifier.size(17.dp),
                color = LocalContentColor.current,
                trackColor = LocalContentColor.current.copy(alpha = 0.24f),
            )
            Spacer(Modifier.width(6.dp))
        } else if (iconRes != null) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                modifier = Modifier.size(17.dp),
            )
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 13.5.sp,
                lineHeight = 16.sp,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** [PillButton] stretched to the full width of its container (mockup `.btn.full`). */
@Composable
fun FullWidthButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: ButtonVariant = ButtonVariant.FILLED,
    @DrawableRes iconRes: Int? = null,
    enabled: Boolean = true,
    loading: Boolean = false,
) {
    PillButton(
        text = text,
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        variant = variant,
        iconRes = iconRes,
        enabled = enabled,
        loading = loading,
    )
}

/**
 * Inline pill text action (mockup `.text-btn`): 13 sp SemiBold `primary` label with an optional
 * leading icon (or a small wavy spinner while [loading]), 40 dp tall inside the Material 3
 * 48 dp touch target. Disabled actions dim to 38 %; [danger] paints the label `error`.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TextActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes iconRes: Int? = null,
    enabled: Boolean = true,
    loading: Boolean = false,
    danger: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    val content = if (danger) scheme.error else scheme.primary
    TextButton(
        onClick = { if (!loading) onClick() },
        enabled = enabled,
        modifier = modifier.heightIn(min = 40.dp),
        shape = CircleShape,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
        colors = ButtonDefaults.textButtonColors(
            contentColor = content,
            disabledContentColor = content.copy(alpha = 0.38f),
        ),
    ) {
        if (loading) {
            CircularWavyProgressIndicator(
                modifier = Modifier.size(16.dp),
                color = LocalContentColor.current,
                trackColor = LocalContentColor.current.copy(alpha = 0.24f),
            )
            Spacer(Modifier.width(6.dp))
        } else if (iconRes != null) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = text,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            lineHeight = 16.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
