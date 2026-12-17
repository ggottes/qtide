package com.qtide.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.qtide.app.R
import com.qtide.app.ui.AccountUiState
import com.qtide.core.model.Service

/**
 * Compact service row for the Home tab: brand tile, name, account state and one action
 * (sign in when signed out / needs re-auth, chevron otherwise). Links, diagnostics and
 * account removal intentionally live elsewhere (Connections tab / service detail).
 */
@Composable
fun ServiceRow(
    service: Service,
    account: AccountUiState,
    onClick: () -> Unit,
    onSignIn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val status = accountStatusLabel(account)
    val supporting = when (account) {
        is AccountUiState.SignedIn -> {
            val plan = account.plan?.takeIf { it.isNotBlank() }
            if (plan != null) "$status · $plan" else status
        }
        else -> status
    }
    ListItem(
        modifier = modifier.clickable(onClick = onClick),
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        leadingContent = {
            BrandTile(glyph = BrandGlyph.of(service), size = 44.dp)
        },
        headlineContent = {
            Text(
                text = service.displayName,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        supportingContent = {
            Text(
                text = supporting,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        trailingContent = {
            when (account) {
                is AccountUiState.SignedIn -> Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                AccountUiState.SignedOut -> FilledTonalButton(onClick = onSignIn) {
                    Text(stringResource(R.string.home_sign_in))
                }
                is AccountUiState.NeedsReauth -> FilledTonalButton(onClick = onSignIn) {
                    Text(stringResource(R.string.home_sign_in))
                }
                is AccountUiState.Error -> FilledTonalButton(onClick = onSignIn) {
                    Text(stringResource(R.string.home_sign_in))
                }
                AccountUiState.Checking -> LoadingIndicatorSmall()
            }
        },
    )
}

@Composable
private fun LoadingIndicatorSmall() {
    androidx.compose.material3.CircularProgressIndicator(
        modifier = Modifier.size(20.dp),
        strokeWidth = 2.dp,
    )
}
