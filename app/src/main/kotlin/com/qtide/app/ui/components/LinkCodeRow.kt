package com.qtide.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qtide.app.R
import kotlinx.coroutines.delay

/**
 * Full-width tappable link box (mockup `.link-box`): optional leading brand tile, one monospace
 * URL line with middle ellipsis and a round copy glyph that morphs to a check for 1.5 s after
 * copying. The whole box is the button; [onCopy] performs the clipboard write and Snackbar.
 * Pass [flat] = true inside a shared container (the BitChord group), where the background and
 * the rounded corners come from the parent.
 */
@Composable
fun LinkCodeRow(
    value: String,
    onCopy: () -> Unit,
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null,
    onClickLabel: String? = null,
    flat: Boolean = false,
) {
    CopyableRow(
        value = value,
        onCopy = onCopy,
        modifier = modifier,
        leading = leading,
        onClickLabel = onClickLabel,
        background = if (flat) null else MaterialTheme.colorScheme.surfaceContainer,
        shape = if (flat) null else RoundedCornerShape(14.dp),
        contentPadding = PaddingValues(start = 8.dp, end = 5.dp, top = 4.dp, bottom = 4.dp),
        minHeight = 48.dp,
        copySize = 34.dp,
        copyIconSize = 16.dp,
    )
}

/** Compact code box inside the BitChord group (mockup `.code-row`): share code + copy glyph. */
@Composable
fun CodeRow(
    value: String,
    onCopy: () -> Unit,
    modifier: Modifier = Modifier,
    onClickLabel: String? = null,
) {
    CopyableRow(
        value = value,
        onCopy = onCopy,
        modifier = modifier,
        leading = null,
        onClickLabel = onClickLabel,
        background = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(10.dp),
        contentPadding = PaddingValues(start = 12.dp, end = 3.dp, top = 2.dp, bottom = 2.dp),
        minHeight = 48.dp,
        copySize = 32.dp,
        copyIconSize = 15.dp,
    )
}

@Composable
private fun CopyableRow(
    value: String,
    onCopy: () -> Unit,
    modifier: Modifier,
    leading: (@Composable () -> Unit)?,
    onClickLabel: String?,
    background: Color?,
    shape: Shape?,
    contentPadding: PaddingValues,
    minHeight: Dp,
    copySize: Dp,
    copyIconSize: Dp,
) {
    var copied by remember { mutableStateOf(false) }
    LaunchedEffect(value) { copied = false }
    LaunchedEffect(copied) {
        if (copied) {
            delay(1500)
            copied = false
        }
    }
    val scheme = MaterialTheme.colorScheme
    val copiedState = stringResource(R.string.link_code_copied)
    val copyState = stringResource(R.string.link_code_copy)
    val copyContainer by animateColorAsState(
        targetValue = if (copied) scheme.primary else scheme.primaryContainer,
        animationSpec = tween(180),
        label = "copyGlyphContainer",
    )
    val copyTint by animateColorAsState(
        targetValue = if (copied) scheme.onPrimary else scheme.onPrimaryContainer,
        animationSpec = tween(180),
        label = "copyGlyphTint",
    )
    var rowModifier = modifier
        .fillMaxWidth()
        .defaultMinSize(minHeight = minHeight)
    if (shape != null) rowModifier = rowModifier.clip(shape)
    if (background != null) rowModifier = rowModifier.background(background)
    Row(
        modifier = rowModifier
            .semantics { stateDescription = if (copied) copiedState else copyState }
            .clickable(onClickLabel = onClickLabel, role = Role.Button) {
                onCopy()
                copied = true
            }
            .padding(contentPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        leading?.invoke()
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(
                fontFamily = FontFamily.Monospace,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                lineHeight = 15.sp,
                letterSpacing = 0.sp,
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.MiddleEllipsis,
            modifier = Modifier.weight(1f),
        )
        Box(
            modifier = Modifier
                .size(copySize)
                .background(copyContainer, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedContent(
                targetState = copied,
                transitionSpec = {
                    (fadeIn(tween(180)) + scaleIn(tween(180), initialScale = 0.8f)) togetherWith
                        fadeOut(tween(140))
                },
                label = "linkCopyIcon",
            ) { isCopied ->
                Icon(
                    painter = painterResource(
                        if (isCopied) R.drawable.ic_symbol_check else R.drawable.ic_symbol_content_copy,
                    ),
                    contentDescription = null,
                    modifier = Modifier.size(copyIconSize),
                    tint = copyTint,
                )
            }
        }
    }
}
