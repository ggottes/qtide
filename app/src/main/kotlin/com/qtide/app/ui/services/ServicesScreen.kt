package com.qtide.app.ui.services

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.qtide.app.R
import com.qtide.app.ui.AccountUiState
import com.qtide.app.ui.components.BrandGlyph
import com.qtide.app.ui.components.BrandTile
import com.qtide.app.ui.components.CenteredContent
import com.qtide.app.ui.components.EmphasizedCard
import com.qtide.app.ui.components.EmphasizedTone
import com.qtide.app.ui.components.ExpressiveTopBar
import com.qtide.app.ui.components.QtideScaffold
import com.qtide.app.ui.components.QtideSnackbarHost
import com.qtide.app.ui.components.RootTopBarActions
import com.qtide.app.ui.components.ServiceRow
import com.qtide.app.ui.components.StaggeredAppear
import com.qtide.app.ui.components.StatusPill
import com.qtide.app.ui.components.StatusTone
import com.qtide.app.ui.components.needsSignIn as accountNeedsSignIn
import com.qtide.app.ui.components.relativeTimeLabel
import com.qtide.app.ui.components.rememberCopyAction
import com.qtide.app.ui.components.rememberNow
import com.qtide.app.ui.navigation.QtideBottomBar
import com.qtide.app.ui.navigation.RootTab
import com.qtide.core.model.Service

/**
 * The Services root tab: connected accounts as flat rows with "Last check", then accounts
 * that need a sign-in — the first one as the single emphasized card, any further ones as flat
 * rows. "Verify all" checks every connected account sequentially and updates pills live.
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

    val accounts = Service.entries.map { it to (state.accounts[it] ?: AccountUiState.SignedOut) }
    val connectedRows = accounts.filter { (_, account) ->
        account is AccountUiState.SignedIn || account is AccountUiState.Checking
    }
    val attentionRows = accounts.filter { (_, account) ->
        account is AccountUiState.SignedOut || accountNeedsSignIn(account)
    }
    val hasConnected = connectedRows.isNotEmpty()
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
        bottomBar = { QtideBottomBar(RootTab.SERVICES, onSelectTab) },
        snackbarHost = { QtideSnackbarHost(snackbarHostState) },
    ) { padding ->
        CenteredContent(
            modifier = Modifier
                .padding(padding)
                .consumeWindowInsets(padding),
        ) {
            StaggeredAppear(index = 0) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(
                            R.string.services_summary,
                            connectedRows.size,
                            Service.entries.size,
                        ),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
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
                        enabled = hasConnected && !verifyingAny,
                    ) {
                        if (verifyingAny) {
                            CircularWavyProgressIndicator(modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(stringResource(R.string.home_verify_all))
                    }
                }
                HorizontalDivider()
            }

            var itemIndex = 1
            connectedRows.forEach { (service, account) ->
                StaggeredAppear(index = itemIndex++) {
                    ServiceRow(
                        service = service,
                        account = account,
                        onClick = { onOpenService(service) },
                        onSignIn = { onSignIn(service) },
                        supporting = stringResource(
                            R.string.services_last_check,
                            relativeTimeLabel(state.lastCheckAt[service], now),
                        ),
                        trailingText = (account as? AccountUiState.SignedIn)?.let { signedIn ->
                            signedIn.plan?.takeIf { it.isNotBlank() }
                                ?: signedIn.qualitySummary?.takeIf { it.isNotBlank() }
                        },
                        verifying = service in state.verifying,
                    )
                    HorizontalDivider()
                }
            }

            attentionRows.forEachIndexed { index, (service, account) ->
                StaggeredAppear(index = itemIndex++) {
                    if (index == 0) {
                        SignInNeededCard(
                            service = service,
                            account = account,
                            onOpen = { onOpenService(service) },
                            onSignIn = { onSignIn(service) },
                            modifier = Modifier.padding(vertical = 8.dp),
                        )
                    } else {
                        val message = when (account) {
                            is AccountUiState.NeedsReauth -> account.message
                            is AccountUiState.Error -> stringResource(R.string.account_error, account.message)
                            else -> null
                        }
                        ServiceRow(
                            service = service,
                            account = account,
                            onClick = { onOpenService(service) },
                            onSignIn = { onSignIn(service) },
                            supporting = message,
                            verifying = service in state.verifying,
                        )
                        HorizontalDivider()
                    }
                }
            }
            Spacer(Modifier.height(32.dp))
        }
    }
}

/** The single `primaryContainer` emphasized surface on Services: the first sign-in-needed account. */
@Composable
private fun SignInNeededCard(
    service: Service,
    account: AccountUiState,
    onOpen: () -> Unit,
    onSignIn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    EmphasizedCard(
        modifier = modifier,
        tone = EmphasizedTone.PRIMARY,
        onClick = onOpen,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            BrandTile(glyph = BrandGlyph.of(service), size = 44.dp)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = service.displayName,
                    style = MaterialTheme.typography.titleMedium,
                )
                StatusPill(
                    text = stringResource(R.string.services_needs_sign_in),
                    tone = if (account is AccountUiState.Error) StatusTone.ERROR else StatusTone.WARNING,
                )
            }
        }
        Text(
            text = stringResource(R.string.sign_in_to_use, service.displayName),
            style = MaterialTheme.typography.bodyMedium,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Button(onClick = onSignIn) {
                Text(stringResource(R.string.home_sign_in))
            }
            Spacer(Modifier.weight(1f))
            Icon(
                painter = painterResource(R.drawable.ic_symbol_chevron_right),
                contentDescription = null,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}
