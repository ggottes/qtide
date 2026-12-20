package com.qtide.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.qtide.app.ui.AccountUiState

/**
 * Card grid for the services. With an odd count the first item becomes a full-width wide
 * card and the rest sit two by two (five services = one wide card on top + two rows of two);
 * an even count is laid out two by two from the start.
 */
@Composable
fun <T> ServiceCardGrid(
    items: List<T>,
    modifier: Modifier = Modifier,
    wideCard: @Composable (T) -> Unit,
    compactCard: @Composable (T) -> Unit,
) {
    if (items.isEmpty()) return
    val hasWide = items.size % 2 == 1
    val rest = if (hasWide) items.drop(1) else items
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (hasWide) {
            wideCard(items.first())
        }
        rest.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                pair.forEach { item ->
                    Box(Modifier.weight(1f)) {
                        compactCard(item)
                    }
                }
            }
        }
    }
}

/** Rounded Material 3 tonal card used by the remaining list surfaces. */
@Composable
fun ServiceCardSurface(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = MaterialTheme.shapes.large
    val body: @Composable () -> Unit = {
        Column(modifier = Modifier.fillMaxWidth(), content = content)
    }
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier,
            shape = shape,
            color = containerColor,
            content = body,
        )
    } else {
        Surface(
            modifier = modifier,
            shape = shape,
            color = containerColor,
            content = body,
        )
    }
}

/**
 * Wide Brand Stage service card (the top card of an odd list): brand stage, service name,
 * optional supporting (account) line, status pill and quality chips. The whole card is the
 * button; tap opens the service and long press opens the quick menu.
 */
@Composable
fun ServiceWideCard(
    title: String,
    glyph: BrandGlyph,
    account: AccountUiState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    supporting: String? = null,
    verifying: Boolean = false,
    minHeight: Dp = 58.dp,
    ago: String? = null,
    qualitySummary: String? = null,
    verifiedFlash: Boolean = false,
    onLongClick: (() -> Unit)? = null,
) {
    BrandStageWideCard(
        title = title,
        glyph = glyph,
        account = account,
        onClick = onClick,
        modifier = modifier,
        supporting = supporting,
        ago = ago,
        qualitySummary = qualitySummary,
        verifying = verifying,
        verifiedFlash = verifiedFlash,
        onLongClick = onLongClick,
    )
}

/**
 * Compact two-column Brand Stage service card: stage with the tile on top, service name,
 * quality chips and the status pill in the foot. The whole card is the button.
 */
@Composable
fun ServiceCompactCard(
    title: String,
    glyph: BrandGlyph,
    account: AccountUiState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    supporting: String? = null,
    verifying: Boolean = false,
    minHeight: Dp = 72.dp,
    ago: String? = null,
    qualitySummary: String? = null,
    verifiedFlash: Boolean = false,
    onLongClick: (() -> Unit)? = null,
) {
    BrandStageCompactCard(
        title = title,
        glyph = glyph,
        account = account,
        onClick = onClick,
        modifier = modifier,
        qualitySummary = qualitySummary,
        ago = ago,
        verifying = verifying,
        verifiedFlash = verifiedFlash,
        onLongClick = onLongClick,
    )
}
