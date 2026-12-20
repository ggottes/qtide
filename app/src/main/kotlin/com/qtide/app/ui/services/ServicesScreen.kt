package com.qtide.app.ui.services

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.qtide.app.R
import com.qtide.app.ui.AccountUiState
import com.qtide.app.ui.components.BrandGlyph
import com.qtide.app.ui.components.CenteredContent
import com.qtide.app.ui.components.ExpressiveTopBar
import com.qtide.app.ui.components.QtideScaffold
import com.qtide.app.ui.components.QtideSnackbarHost
import com.qtide.app.ui.components.RootTopBarActions
import com.qtide.app.ui.components.ServiceCardGrid
import com.qtide.app.ui.components.ServiceCompactCard
import com.qtide.app.ui.components.ServiceWideCard
import com.qtide.app.ui.components.StaggeredAppear
import com.qtide.app.ui.components.TextActionButton
import com.qtide.app.ui.components.accountStatusLabel
import com.qtide.app.ui.components.orderedServiceAccounts
import com.qtide.app.ui.components.relativeTimeLabel
import com.qtide.app.ui.components.rememberCopyAction
import com.qtide.app.ui.components.rememberNow
import com.qtide.app.ui.navigation.FloatingNavBar
import com.qtide.app.ui.navigation.RootTab
import com.qtide.core.model.Service

/**
 * The Services root tab: a summary line with "Verify all", then every service as a card in
 * the same wide-top + two-by-two grid as Home (five services = one wide card and two rows of
 * two, so the whole list fits on one screen). Connected accounts show their status pill and
 * "Last check" line; the rest show a primary "Sign in" pill and open sign-in when tapped.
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

    val accounts = remember(state.accounts) { orderedServiceAccounts(state.accounts) }
    val connectedCount = accounts.count { (_, account) -> account.isConnected() }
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
            }

            StaggeredAppear(index = 1) {
                ServiceCardGrid(
                    items = accounts,
                    modifier = Modifier.padding(top = 4.dp),
                    wideCard = { (service, account) ->
                        ServiceWideCard(
                            title = service.brandName,
                            glyph = BrandGlyph.of(service),
                            account = account,
                            supporting = serviceSupporting(
                                account = account,
                                lastCheckAt = state.lastCheckAt[service],
                                now = now,
                            ),
                            verifying = service in state.verifying,
                            minHeight = 64.dp,
                            onClick = {
                                if (account.isConnected()) onOpenService(service) else onSignIn(service)
                            },
                        )
                    },
                    compactCard = { (service, account) ->
                        ServiceCompactCard(
                            title = service.brandName,
                            glyph = BrandGlyph.of(service),
                            account = account,
                            supporting = serviceSupporting(
                                account = account,
                                lastCheckAt = state.lastCheckAt[service],
                                now = now,
                            ),
                            verifying = service in state.verifying,
                            minHeight = 92.dp,
                            onClick = {
                                if (account.isConnected()) onOpenService(service) else onSignIn(service)
                            },
                        )
                    },
                )
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

private fun AccountUiState.isConnected(): Boolean =
    this is AccountUiState.SignedIn || this is AccountUiState.Checking

/** Supporting line of a service card: last check for connected accounts, state for the rest. */
@Composable
private fun serviceSupporting(account: AccountUiState, lastCheckAt: Long?, now: Long): String = when {
    account.isConnected() -> stringResource(
        R.string.services_last_check,
        relativeTimeLabel(lastCheckAt, now),
    )
    account is AccountUiState.NeedsReauth || account is AccountUiState.Error ->
        accountStatusLabel(account)
    else -> stringResource(R.string.services_not_signed_in)
}
