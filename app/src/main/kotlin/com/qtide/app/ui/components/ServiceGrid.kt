package com.qtide.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qtide.app.R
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

/** Rounded Material 3 tonal card used by the service tiles. */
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

/** Status pill on a service card: the account state, or a primary "Sign in" call for the rest. */
@Composable
private fun ServiceStatusPill(
    account: AccountUiState,
    verifying: Boolean,
) {
    val connected = account is AccountUiState.SignedIn || account is AccountUiState.Checking
    if (connected) {
        StatusPill(
            text = accountStatusLabel(account),
            tone = accountTone(account),
            loading = account is AccountUiState.Checking || verifying,
            small = true,
        )
    } else {
        StatusPill(
            text = stringResource(R.string.services_sign_in),
            tone = StatusTone.INFO,
            small = true,
        )
    }
}

/**
 * Wide service card (the top card of an odd list): brand tile, name, optional supporting
 * line, status pill and a chevron. The whole card is the button.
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
) {
    ServiceCardSurface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = minHeight),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            BrandTile(glyph = glyph, size = 38.dp)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 20.sp,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (supporting != null) {
                    Text(
                        text = supporting,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 11.5.sp,
                            lineHeight = 15.sp,
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            ServiceStatusPill(account = account, verifying = verifying)
            Icon(
                painter = painterResource(R.drawable.ic_symbol_chevron_right),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/**
 * Compact two-column service card: brand tile and status pill on top, service name (and an
 * optional supporting line) below. The whole card is the button.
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
) {
    ServiceCardSurface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = minHeight),
        onClick = onClick,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                BrandTile(glyph = glyph, size = 30.dp)
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    ServiceStatusPill(account = account, verifying = verifying)
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 18.sp,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (supporting != null) {
                Text(
                    text = supporting,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 11.5.sp,
                        lineHeight = 15.sp,
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
