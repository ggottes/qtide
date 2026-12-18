package com.qtide.app.ui.donate

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.qtide.app.R
import com.qtide.app.ui.components.CenteredContent
import com.qtide.app.ui.components.EmphasizedCard
import com.qtide.app.ui.components.EmphasizedTone
import com.qtide.app.ui.components.ExpressiveTopBar
import com.qtide.app.ui.components.FlatRow
import com.qtide.app.ui.components.LinkCodeRow
import com.qtide.app.ui.components.QtideScaffold
import com.qtide.app.ui.components.QtideSnackbarHost
import com.qtide.app.ui.components.SectionHeader
import com.qtide.app.ui.components.StaggeredAppear
import com.qtide.app.ui.components.SymbolIcon
import com.qtide.app.ui.components.rememberCopyAction

/**
 * Support Qtide: the single emphasized HERO card, the flat list of crypto donation addresses
 * from [DonationConfig] (each a flat row plus a full-width copy box), a plain warning strip
 * and a small footnote. No payments happen in the app and nothing is tracked.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DonateScreen(onBack: () -> Unit) {
    val assets = remember { DonationConfig.visibleAssets() }
    val snackbarHostState = remember { SnackbarHostState() }
    val copyAction = rememberCopyAction(snackbarHostState)
    val copiedMsg = stringResource(R.string.help_link_copied)
    val scrollState = rememberScrollState()
    val topBarState = rememberTopAppBarState()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(topBarState)

    QtideScaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            ExpressiveTopBar(
                title = stringResource(R.string.donate_title),
                onBack = onBack,
                scrollBehavior = scrollBehavior,
            )
        },
        snackbarHost = { QtideSnackbarHost(snackbarHostState) },
    ) { padding ->
        CenteredContent(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding),
            scrollState = scrollState,
        ) {
            StaggeredAppear(index = 0) {
                EmphasizedCard(
                    modifier = Modifier.padding(top = 8.dp),
                    tone = EmphasizedTone.HERO,
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        ) {
                            Box(
                                modifier = Modifier.size(64.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                SymbolIcon(
                                    iconRes = R.drawable.ic_symbol_favorite,
                                    contentDescription = null,
                                    size = 32.dp,
                                )
                            }
                        }
                        Text(
                            text = stringResource(R.string.donate_hero_title),
                            style = MaterialTheme.typography.titleLarge,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = stringResource(R.string.donate_hero_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }

            StaggeredAppear(index = 1) {
                SectionHeader(title = stringResource(R.string.donate_section))
            }

            if (assets.isEmpty()) {
                Text(
                    text = stringResource(R.string.donate_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
            } else {
                assets.forEachIndexed { index, asset ->
                    StaggeredAppear(index = index + 1) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            FlatRow(
                                title = "${asset.name} (${asset.ticker})",
                                supporting = stringResource(R.string.donate_network, asset.network),
                                iconRes = assetIcon(asset),
                            )
                            LinkCodeRow(
                                value = asset.address,
                                onCopy = { copyAction.copyWithMessage(asset.address, copiedMsg) },
                                modifier = Modifier.padding(bottom = 12.dp),
                            )
                            if (index != assets.lastIndex) {
                                HorizontalDivider(modifier = Modifier.padding(bottom = 8.dp))
                            }
                        }
                    }
                }
            }

            StaggeredAppear(index = assets.size.coerceAtMost(4) + 1) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SymbolIcon(
                            iconRes = R.drawable.ic_symbol_warning,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            size = 20.dp,
                        )
                        Text(
                            text = stringResource(R.string.donate_warning),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Text(
                        text = stringResource(R.string.donate_footnote),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
}

/** Bitcoin uses the currency icon; every other coin uses the generic wallet icon. */
@DrawableRes
private fun assetIcon(asset: DonationAsset): Int =
    if (asset.ticker.equals("BTC", ignoreCase = true) || asset.id.equals("btc", ignoreCase = true)) {
        R.drawable.ic_symbol_currency_bitcoin
    } else {
        R.drawable.ic_symbol_account_balance_wallet
    }
