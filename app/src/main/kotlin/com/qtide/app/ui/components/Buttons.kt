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
import androidx.compose.ui.unit.dp

/** Visual variants of the pill buttons from the Qtide 1.3.2 mockups (`.btn-*`). */
enum class ButtonVariant { FILLED, OUTLINE, TONAL }

/**
 * Full-width 48 dp pill button (mockup `.btn.full`): [ButtonVariant.FILLED] uses `primary`,
 * [ButtonVariant.TONAL] `secondaryContainer` and [ButtonVariant.OUTLINE] a transparent
 * background with an `outline` border. Disabled buttons dim to 38 % like the mockup; [loading]
 * swaps the optional leading icon for a small wavy spinner and blocks clicks.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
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
    val border = if (variant == ButtonVariant.OUTLINE) BorderStroke(1.dp, scheme.outline) else null
    Button(
        onClick = { if (!loading) onClick() },
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .alpha(if (enabled) 1f else 0.38f),
        shape = CircleShape,
        colors = colors,
        border = border,
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 0.dp),
    ) {
        if (loading) {
            CircularWavyProgressIndicator(
                modifier = Modifier.size(18.dp),
                color = LocalContentColor.current,
                trackColor = LocalContentColor.current.copy(alpha = 0.24f),
            )
            Spacer(Modifier.width(8.dp))
        } else if (iconRes != null) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(7.dp))
        }
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}

/**
 * Inline pill text action (mockup `.text-btn`): `primary` label, optional 17 dp leading icon,
 * at least 40 dp tall with the Material 3 48 dp touch expansion. [danger] paints it `error`.
 */
@Composable
fun TextActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes iconRes: Int? = null,
    enabled: Boolean = true,
    danger: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    TextButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 40.dp),
        shape = CircleShape,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
        colors = ButtonDefaults.textButtonColors(contentColor = if (danger) scheme.error else scheme.primary),
    ) {
        if (iconRes != null) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                modifier = Modifier.size(17.dp),
            )
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
        )
    }
}
