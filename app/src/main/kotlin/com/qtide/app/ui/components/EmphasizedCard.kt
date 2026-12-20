package com.qtide.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** Semantic tones for the single emphasized surface on a page. */
enum class EmphasizedTone { HERO, PRIMARY, SUCCESS, ERROR }

/** Theme-role container/content pair for an [EmphasizedTone]. */
@Immutable
data class EmphasizedColors(val container: Color, val content: Color)

/** Resolves the theme roles of [tone]; also used to animate the tone of a state card. */
@Composable
@ReadOnlyComposable
fun emphasizedColors(tone: EmphasizedTone): EmphasizedColors {
    val scheme = MaterialTheme.colorScheme
    return when (tone) {
        EmphasizedTone.HERO -> EmphasizedColors(scheme.surfaceContainerHigh, scheme.onSurface)
        EmphasizedTone.PRIMARY -> EmphasizedColors(scheme.primaryContainer, scheme.onPrimaryContainer)
        EmphasizedTone.SUCCESS -> EmphasizedColors(scheme.secondaryContainer, scheme.onSecondaryContainer)
        EmphasizedTone.ERROR -> EmphasizedColors(scheme.errorContainer, scheme.onErrorContainer)
    }
}

/**
 * The one emphasized surface allowed per page: `extraLarge` (28 dp) corners, 20 dp inner
 * padding and a theme-role container. Never nest another card inside. [containerColor] and
 * [contentColor] override the [tone] roles when a page animates between tones.
 */
@Composable
fun EmphasizedCard(
    modifier: Modifier = Modifier,
    tone: EmphasizedTone = EmphasizedTone.HERO,
    onClick: (() -> Unit)? = null,
    containerColor: Color = Color.Unspecified,
    contentColor: Color = Color.Unspecified,
    contentPadding: PaddingValues = PaddingValues(20.dp),
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(12.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = emphasizedColors(tone)
    val resolvedContainer = if (containerColor != Color.Unspecified) containerColor else colors.container
    val resolvedContent = if (contentColor != Color.Unspecified) contentColor else colors.content
    val shape = MaterialTheme.shapes.extraLarge
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier.fillMaxWidth(),
            shape = shape,
            color = resolvedContainer,
            contentColor = resolvedContent,
        ) {
            CardColumn(contentPadding, verticalArrangement, content = content)
        }
    } else {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = shape,
            color = resolvedContainer,
            contentColor = resolvedContent,
        ) {
            CardColumn(contentPadding, verticalArrangement, content = content)
        }
    }
}

@Composable
private fun CardColumn(
    contentPadding: PaddingValues,
    verticalArrangement: Arrangement.Vertical,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = Modifier.padding(contentPadding),
        verticalArrangement = verticalArrangement,
        content = content,
    )
}
