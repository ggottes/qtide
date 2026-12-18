package com.qtide.app.ui.services

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.qtide.app.R
import com.qtide.app.ui.AccountUiState
import com.qtide.app.ui.components.BrandGlyph
import com.qtide.app.ui.components.BrandTile
import com.qtide.app.ui.components.CenteredContent
import com.qtide.app.ui.components.ExpressiveTopBar
import com.qtide.app.ui.components.QtideDivider
import com.qtide.app.ui.components.QtideScaffold
import com.qtide.app.ui.components.QtideSnackbarHost
import com.qtide.app.ui.components.RootTopBarActions
import com.qtide.app.ui.components.ServiceUiOrder
import com.qtide.app.ui.components.StaggeredAppear
import com.qtide.app.ui.components.StatusPill
import com.qtide.app.ui.components.StatusTone
import com.qtide.app.ui.components.TextActionButton
import com.qtide.app.ui.components.accountStatusLabel
import com.qtide.app.ui.components.accountTone
import com.qtide.app.ui.components.relativeTimeLabel
import com.qtide.app.ui.components.rememberCopyAction
import com.qtide.app.ui.components.rememberNow
import com.qtide.app.ui.navigation.FloatingNavBar
import com.qtide.app.ui.navigation.RootTab
import com.qtide.core.model.Service

/**
 * The Services root tab (Mockup 1, phone 3): a summary line with "Verify all", then every
 * service as a flat row. Connected accounts show "Last check" and a pill that updates live
 * while verifying; signed-out or sign-in-needed accounts show a muted "Not signed in" pill
 * and a "Sign in" action. There is no separate sign-in card.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ServicesScreen(
    onOpenService: (Service) -> Unit,
    onSignIn: (Service) -> Unit,
    onOpenDiagnostics: () -> Unit,
    onOpenSettings: () -> Unit,
    onSelectTab: (RootTab) -> Unit,
    viewModel: ServicesViewModel = viewModel(),
) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsStateWithLifecycle()
    val topBarState = rememberTopAppBarState()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(topBarState)
    val snackbarHostState = remember { SnackbarHostState() }
    val copyAction = rememberCopyAction(snackbarHostState)
    val verifyOkMsg = stringResource(R.string.verify_all_done_ok)
    val now = rememberNow()
    val authoritative = context.applicationContext

    val accounts = ServiceUiOrder.map { it to (state.accounts[it] ?: AccountUiState.SignedOut) }
    val connectedCount = accounts.count { (_, account) ->
        account is AccountUiState.SignedIn || account is AccountUiState.Checking
    }
    val hasConnected = connectedCount > 0
    val verifyingAny = state.verifying.isNotEmpty()

    QtideScaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            ExpressiveTopBar(
                title = stringResource(R.string.tab_services),
                actions = {
                    RootTopBarActions(
                        onOpenDiagnostics = onOpenDiagnostics,
                        onOpenSettings = onOpenSettings,
                    )
                },
                scrollBehavior = scrollBehavior,
                large = true,
            )
        },
        bottomBar = { FloatingNavBar(RootTab.SERVICES, onSelectTab) },
        snackbarHost = { QtideSnackbarHost(snackbarHostState) },
    ) { padding ->
        CenteredContent(
            modifier = Modifier
                .padding(padding)
                .consumeWindowInsets(padding),
        ) {
            StaggeredAppear(index = 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, start = 4.dp, end = 2.dp)
                        .defaultMinSize(minHeight = 44.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(
                            R.string.services_summary,
                            connectedCount,
                            Service.entries.size,
                        ),
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    TextActionButton(
                        text = stringResource(R.string.services_verify_all),
                        onClick = {
                            viewModel.verifyAll { _, failed ->
                                val message = if (failed == 0) {
                                    verifyOkMsg
                                } else {
                                    authoritative.resources.getQuantityString(
                                        R.plurals.verify_all_done_attention,
                                        failed,
                                        failed,
                                    )
                                }
                                copyAction.showMessage(message)
                            }
                        },
                        iconRes = R.drawable.ic_symbol_verified,
                        enabled = hasConnected && !verifyingAny,
                        loading = verifyingAny,
                    )
                }
                QtideDivider()
            }

            accounts.forEachIndexed { index, (service, account) ->
                StaggeredAppear(index = index + 1) {
                    ServiceListRow(
                        service = service,
                        account = account,
                        lastCheckAt = state.lastCheckAt[service],
                        verifying = service in state.verifying,
                        now = now,
                        onClick = { onOpenService(service) },
                        onSignIn = { onSignIn(service) },
                    )
                    QtideDivider()
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun ServiceListRow(
    service: Service,
    account: AccountUiState,
    lastCheckAt: Long?,
    verifying: Boolean,
    now: Long,
    onClick: () -> Unit,
    onSignIn: () -> Unit,
) {
    val connected = account is AccountUiState.SignedIn || account is AccountUiState.Checking
    val checking = account is AccountUiState.Checking
    val base = Modifier
        .fillMaxWidth()
        .defaultMinSize(minHeight = 56.dp)
    val rowModifier = if (connected) {
        base.clickable(role = Role.Button, onClick = onClick)
    } else {
        base
    }
    Row(
        modifier = rowModifier.padding(horizontal = 4.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        BrandTile(glyph = BrandGlyph.of(service), size = 40.dp)
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = service.brandName,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.Medium,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (connected) {
                Text(
                    text = stringResource(
                        R.string.services_last_check,
                        relativeTimeLabel(lastCheckAt, now),
                    ),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (connected) {
            StatusPill(
                text = accountStatusLabel(account),
                tone = accountTone(account),
                loading = checking || verifying,
                small = true,
            )
            Icon(
                painter = painterResource(R.drawable.ic_symbol_chevron_right),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
        } else {
            StatusPill(
                text = stringResource(R.string.services_not_signed_in),
                tone = StatusTone.STOPPED,
                small = true,
            )
            TextActionButton(
                text = stringResource(R.string.services_sign_in),
                onClick = onSignIn,
            )
        }
    }
}
