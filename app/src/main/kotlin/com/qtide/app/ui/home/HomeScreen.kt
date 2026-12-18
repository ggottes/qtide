package com.qtide.app.ui.home

import android.content.Intent
import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.qtide.app.R
import com.qtide.app.data.TargetApp
import com.qtide.app.data.TargetApps
import com.qtide.app.service.ServerState
import com.qtide.app.ui.AccountUiState
import com.qtide.app.update.UpdateState
import com.qtide.app.ui.components.ActionTile
import com.qtide.app.ui.components.CenteredContent
import com.qtide.app.ui.components.EmphasizedCard
import com.qtide.app.ui.components.EmphasizedTone
import com.qtide.app.ui.components.ExpressiveTopBar
import com.qtide.app.ui.components.FlatRow
import com.qtide.app.ui.components.InfoBanner
import com.qtide.app.ui.components.QtideScaffold
import com.qtide.app.ui.components.QtideSnackbarHost
import com.qtide.app.ui.components.RootTopBarActions
import com.qtide.app.ui.components.SectionHeader
import com.qtide.app.ui.components.ServiceRow
import com.qtide.app.ui.components.StaggeredAppear
import com.qtide.app.ui.components.StatTile
import com.qtide.app.ui.components.StatusPill
import com.qtide.app.ui.components.TargetPickerSheet
import com.qtide.app.ui.components.formatBytes
import com.qtide.app.ui.components.formatUptimeMinutes
import com.qtide.app.ui.components.rememberCopyAction
import com.qtide.app.ui.components.rememberNow
import com.qtide.app.ui.components.serverTone
import com.qtide.app.ui.navigation.QtideBottomBar
import com.qtide.app.ui.navigation.RootTab
import com.qtide.app.util.LinkFactory
import com.qtide.core.model.Service
import kotlin.math.roundToInt
import kotlin.math.roundToLong

private const val DASH = "\u2014"

/**
 * The Home root tab: server hero with uptime, info strips (account attention, notifications,
 * target setup), a 2×2 quick-action grid, flat service rows and the Support Qtide row.
 * Links, diagnostics and account removal live in Connections / service detail.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HomeScreen(
    onOpenService: (Service) -> Unit,
    onSignIn: (Service) -> Unit,
    onOpenDiagnostics: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenUpdates: () -> Unit,
    onOpenDonate: () -> Unit,
    onRunAllTests: () -> Unit,
    onSelectTab: (RootTab) -> Unit,
    viewModel: HomeViewModel = viewModel(),
) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsStateWithLifecycle()
    val updateState by viewModel.updates.collectAsStateWithLifecycle()
    val settingsRevision by viewModel.settings.revision.collectAsStateWithLifecycle()
    val dismissedUpdate = remember(settingsRevision) { viewModel.settings.updateDismissedVersion }
    val topBarState = rememberTopAppBarState()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(topBarState)
    val snackbarHostState = remember { SnackbarHostState() }
    val copyAction = rememberCopyAction(snackbarHostState)
    var pickerOpen by remember { mutableStateOf(false) }
    var scanTick by remember { mutableIntStateOf(0) }
    val installed = remember(scanTick) { TargetApps.scan(context.packageManager) }

    val linksCopiedMsg = stringResource(R.string.home_links_copied)
    val verifyOkMsg = stringResource(R.string.verify_all_done_ok)
    val openFailedMsg = stringResource(R.string.connections_open_failed)
    val authoritative = context.applicationContext

    LaunchedEffect(Unit) { viewModel.refresh() }
    LifecycleResumeEffect(Unit) {
        scanTick += 1
        // Recompute notification permission etc. after returning from system settings.
        viewModel.refresh()
        onPauseOrDispose { }
    }

    fun runVerifyAll() {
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
    }

    if (pickerOpen) {
        TargetPickerSheet(
            installed = installed,
            initialSelected = state.selectedTargets,
            onRescan = { scanTick += 1 },
            onDismiss = { pickerOpen = false },
            onSave = { selected ->
                viewModel.setTargets(selected)
                pickerOpen = false
            },
        )
    }

    val stats by viewModel.stats.collectAsStateWithLifecycle()
    val running = state.server is ServerState.Running
    val now = rememberNow(15_000L)
    val uptimeMinutes = if (running) (stats.uptimeMs(now) / 60_000L).toFloat() else 0f
    val animatedMinutes by animateFloatAsState(
        targetValue = uptimeMinutes,
        animationSpec = tween(400),
        label = "uptimeMinutes",
    )
    val animatedRequests by animateFloatAsState(
        targetValue = if (running) stats.totalRequests.toFloat() else 0f,
        animationSpec = tween(400),
        label = "requests",
    )
    val animatedBytes by animateFloatAsState(
        targetValue = if (running) stats.bytesSent.toFloat() else 0f,
        animationSpec = tween(400),
        label = "bytesSent",
    )
    val uptimeText = if (running) formatUptimeMinutes(animatedMinutes.roundToInt()) else DASH
    val requestsText = if (running) animatedRequests.roundToInt().toString() else DASH
    val sentText = if (running) formatBytes(animatedBytes.roundToLong()) else DASH

    val attention = Service.entries.filter {
        val account = state.accounts[it]
        account is AccountUiState.NeedsReauth || account is AccountUiState.Error
    }
    val attentionText = pluralStringResource(R.plurals.home_account_attention, attention.size, attention.size)
    val connectedCount = Service.entries.count {
        val account = state.accounts[it]
        account is AccountUiState.SignedIn || account is AccountUiState.Checking
    }
    val verifyingAny = state.verifying.isNotEmpty()

    val primaryInstalled: TargetApp? = remember(installed, state.selectedTargets) {
        val candidates = if (state.selectedTargets.isNotEmpty()) {
            TargetApp.entries.filter { it in state.selectedTargets }
        } else {
            TargetApp.entries
        }
        candidates.firstOrNull { installed[it] != null }
    }
    QtideScaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            ExpressiveTopBar(
                title = stringResource(R.string.app_name),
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
        bottomBar = { QtideBottomBar(RootTab.HOME, onSelectTab) },
        snackbarHost = { QtideSnackbarHost(snackbarHostState) },
    ) { padding ->
        CenteredContent(
            modifier = Modifier
                .padding(padding)
                .consumeWindowInsets(padding),
        ) {
            StaggeredAppear(index = 0) {
                ServerHero(
                    server = state.server,
                    selectedTargets = state.selectedTargets,
                    uptimeText = uptimeText,
                    requestsText = requestsText,
                    sentText = sentText,
                    onStart = { viewModel.startServer() },
                    onStop = { viewModel.stopServer() },
                    onRetry = { viewModel.startServer() },
                )
            }

            val updateVersion = when (val s = updateState) {
                is UpdateState.Available -> s.info.version
                is UpdateState.Downloading -> s.info.version
                is UpdateState.Downloaded -> s.info.version
                else -> null
            }
            AnimatedVisibility(
                visible = updateVersion != null && updateVersion != dismissedUpdate,
                enter = expandVertically(tween(220)) + fadeIn(tween(220)),
                exit = shrinkVertically(tween(200)) + fadeOut(tween(160)),
            ) {
                InfoBanner(
                    text = stringResource(R.string.home_update_banner, updateVersion.orEmpty()),
                    tone = com.qtide.app.ui.components.BannerTone.INFO,
                    iconRes = R.drawable.ic_symbol_download,
                    actionLabel = stringResource(R.string.updates_see),
                    onAction = onOpenUpdates,
                    onDismiss = { viewModel.settings.updateDismissedVersion = updateVersion },
                    dismissContentDescription = stringResource(R.string.updates_dismiss),
                    modifier = Modifier.padding(top = 8.dp),
                )
            }

            AnimatedVisibility(
                visible = attention.isNotEmpty(),
                enter = expandVertically(tween(220)) + fadeIn(tween(220)),
                exit = shrinkVertically(tween(200)) + fadeOut(tween(160)),
            ) {
                InfoBanner(
                    text = attentionText,
                    tone = com.qtide.app.ui.components.BannerTone.WARNING,
                    iconRes = R.drawable.ic_symbol_warning,
                    actionLabel = stringResource(R.string.home_verify_short),
                    onAction = { runVerifyAll() },
                    modifier = Modifier.padding(top = 8.dp),
                )
            }

            AnimatedVisibility(
                visible = !state.notificationsAllowed,
                enter = expandVertically(tween(220)) + fadeIn(tween(220)),
                exit = shrinkVertically(tween(200)) + fadeOut(tween(160)),
            ) {
                InfoBanner(
                    text = stringResource(R.string.home_notifications_off),
                    tone = com.qtide.app.ui.components.BannerTone.WARNING,
                    iconRes = R.drawable.ic_symbol_notifications,
                    actionLabel = stringResource(R.string.home_notifications_open_action),
                    onAction = {
                        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                        runCatching { context.startActivity(intent) }
                    },
                    modifier = Modifier.padding(top = 8.dp),
                )
            }

            AnimatedVisibility(
                visible = state.selectedTargets.isEmpty(),
                enter = expandVertically(tween(220)) + fadeIn(tween(220)),
                exit = shrinkVertically(tween(200)) + fadeOut(tween(160)),
            ) {
                InfoBanner(
                    text = stringResource(R.string.home_setup_strip_text),
                    tone = com.qtide.app.ui.components.BannerTone.INFO,
                    iconRes = R.drawable.ic_symbol_apps,
                    actionLabel = stringResource(R.string.home_setup_strip_action),
                    onAction = { pickerOpen = true },
                    modifier = Modifier.padding(top = 8.dp),
                )
            }

            StaggeredAppear(index = 1) {
                SectionHeader(title = stringResource(R.string.home_quick_actions))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ActionTile(
                        label = stringResource(R.string.home_copy_links),
                        iconRes = R.drawable.ic_symbol_link,
                        onClick = {
                            val targets = if (state.selectedTargets.isEmpty()) {
                                TargetApp.entries.toList()
                            } else {
                                TargetApp.entries.filter { it in state.selectedTargets }
                            }
                            val lines = buildList {
                                targets.forEachIndexed { targetIndex, target ->
                                    if (targetIndex > 0) add("")
                                    add(target.label)
                                    Service.entries.forEach { service ->
                                        val links = LinkFactory.serviceLinks(state.pathKey, service)
                                        when (target) {
                                            TargetApp.MOCHY -> add(links.mochy)
                                            TargetApp.BITCHORD -> {
                                                add(links.bitchord)
                                                add(links.shareCode)
                                            }
                                            TargetApp.LASTWAVE -> add(links.lastwave)
                                        }
                                    }
                                }
                            }
                            copyAction.copyWithMessage(lines.joinToString("\n"), linksCopiedMsg)
                        },
                        modifier = Modifier.weight(1f),
                    )
                    ActionTile(
                        label = primaryInstalled?.let {
                            stringResource(R.string.home_open_target, it.label)
                        } ?: stringResource(R.string.home_open_app),
                        iconRes = R.drawable.ic_symbol_open_in_new,
                        onClick = {
                            val target = primaryInstalled ?: return@ActionTile
                            val ok = runCatching {
                                val intent = TargetApps.opener(context.packageManager, target)
                                    ?: error("not installed")
                                context.startActivity(intent)
                            }.isSuccess
                            if (!ok) copyAction.showMessage(openFailedMsg)
                        },
                        enabled = primaryInstalled != null,
                        supporting = if (primaryInstalled == null) {
                            stringResource(R.string.home_no_target_installed)
                        } else {
                            null
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ActionTile(
                        label = stringResource(R.string.home_verify_all),
                        iconRes = R.drawable.ic_symbol_verified_user,
                        onClick = { runVerifyAll() },
                        enabled = connectedCount > 0 && !verifyingAny,
                        loading = verifyingAny,
                        modifier = Modifier.weight(1f),
                    )
                    ActionTile(
                        label = stringResource(R.string.home_run_all_tests),
                        iconRes = R.drawable.ic_symbol_science,
                        onClick = onRunAllTests,
                        enabled = running,
                        supporting = if (!running) stringResource(R.string.home_start_server_first) else null,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            StaggeredAppear(index = 2) {
                SectionHeader(title = stringResource(R.string.home_services_section))
                val services = Service.entries
                services.forEachIndexed { index, service ->
                    ServiceRow(
                        service = service,
                        account = state.accounts[service] ?: AccountUiState.SignedOut,
                        onClick = { onOpenService(service) },
                        onSignIn = { onSignIn(service) },
                        verifying = service in state.verifying,
                    )
                    if (index < services.lastIndex) {
                        HorizontalDivider()
                    }
                }
            }

            StaggeredAppear(index = 3) {
                HorizontalDivider(modifier = Modifier.padding(top = 8.dp))
                FlatRow(
                    title = stringResource(R.string.donate_title),
                    iconRes = R.drawable.ic_symbol_favorite,
                    trailingIconRes = R.drawable.ic_symbol_chevron_right,
                    onClick = onOpenDonate,
                )
                Spacer(Modifier.height(32.dp))
            }
        }
    }
}

@Composable
private fun ServerHero(
    server: ServerState,
    selectedTargets: Set<TargetApp>,
    uptimeText: String,
    requestsText: String,
    sentText: String,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onRetry: () -> Unit,
) {
    EmphasizedCard(tone = EmphasizedTone.HERO) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                AnimatedContent(
                    targetState = server,
                    transitionSpec = {
                        (fadeIn(tween(250)) + scaleIn(tween(250), initialScale = 0.96f)) togetherWith
                            (fadeOut(tween(180)) + scaleOut(tween(180), targetScale = 0.98f))
                    },
                    label = "serverState",
                ) { current ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        StatusPill(
                            text = heroPillText(current),
                            tone = serverTone(current),
                            loading = current is ServerState.Starting,
                        )
                        when (current) {
                            is ServerState.Running -> {
                                Text(
                                    text = "127.0.0.1:${current.port}",
                                    style = MaterialTheme.typography.bodyLarge,
                                )
                                Text(
                                    text = servingLine(selectedTargets),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            is ServerState.PortBusy -> Text(
                                text = stringResource(R.string.notification_text_port_busy, current.port),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            is ServerState.Error -> Text(
                                text = current.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            ServerState.Stopped, ServerState.Starting -> Unit
                        }
                    }
                }
            }
            when (server) {
                is ServerState.Running -> FilledTonalButton(
                    onClick = onStop,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_symbol_stop),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.stop))
                }
                is ServerState.PortBusy, is ServerState.Error -> FilledTonalButton(
                    onClick = onRetry,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    Text(stringResource(R.string.home_retry))
                }
                ServerState.Stopped, ServerState.Starting -> Unit
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            StatTile(
                label = stringResource(R.string.home_stat_uptime),
                value = uptimeText,
                modifier = Modifier.weight(1f),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                StatTile(label = stringResource(R.string.home_stat_requests), value = requestsText)
                StatTile(label = stringResource(R.string.home_stat_sent), value = sentText)
            }
        }

        if (server is ServerState.Stopped) {
            Button(
                onClick = onStart,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_symbol_play_arrow),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.home_server_start))
            }
        }
    }
}

@Composable
private fun heroPillText(state: ServerState): String = when (state) {
    is ServerState.Running -> stringResource(R.string.home_server_running)
    ServerState.Stopped -> stringResource(R.string.server_state_stopped)
    ServerState.Starting -> stringResource(R.string.server_state_starting)
    is ServerState.PortBusy, is ServerState.Error -> stringResource(R.string.home_server_error_pill)
}

@Composable
private fun servingLine(targets: Set<TargetApp>): String {
    if (targets.isEmpty()) return stringResource(R.string.home_serving_none)
    val names = TargetApp.entries.filter { it in targets }.map { it.label }
    if (names.isEmpty()) return stringResource(R.string.home_serving_none)
    val joined = when (names.size) {
        1 -> names[0]
        else -> names.dropLast(1).joinToString(", ") + " & " + names.last()
    }
    return stringResource(R.string.home_serving, joined)
}
