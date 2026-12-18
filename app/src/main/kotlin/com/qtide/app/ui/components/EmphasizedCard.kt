package com.qtide.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Semantic tones for the single emphasized surface on a page. */
enum class EmphasizedTone { HERO, PRIMARY, SUCCESS, ERROR }

/**
 * The one emphasized surface allowed per page: `extraLarge` (28 dp) corners, 20 dp inner
 * padding and a theme-role container. Never nest another card inside.
 */
@Composable
fun EmphasizedCard(
    modifier: Modifier = Modifier,
    tone: EmphasizedTone = EmphasizedTone.HERO,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val container = when (tone) {
        EmphasizedTone.HERO -> scheme.surfaceContainerHigh
        EmphasizedTone.PRIMARY -> scheme.primaryContainer
        EmphasizedTone.SUCCESS -> scheme.secondaryContainer
        EmphasizedTone.ERROR -> scheme.errorContainer
    }
    val contentColor = when (tone) {
        EmphasizedTone.HERO -> scheme.onSurface
        EmphasizedTone.PRIMARY -> scheme.onPrimaryContainer
        EmphasizedTone.SUCCESS -> scheme.onSecondaryContainer
        EmphasizedTone.ERROR -> scheme.onErrorContainer
    }
    val shape = MaterialTheme.shapes.extraLarge
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier.fillMaxWidth(),
            shape = shape,
            color = container,
            contentColor = contentColor,
        ) {
            CardColumn(content)
        }
    } else {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = shape,
            color = container,
            contentColor = contentColor,
        ) {
            CardColumn(content)
        }
    }
}

@Composable
private fun CardColumn(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier.padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content,
    )
}
