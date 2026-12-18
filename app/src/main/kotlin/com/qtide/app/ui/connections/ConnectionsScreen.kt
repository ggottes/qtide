package com.qtide.app.ui.connections

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.qtide.app.R
import com.qtide.app.data.TargetApp
import com.qtide.app.data.TargetApps
import com.qtide.app.service.ServerController
import com.qtide.app.service.ServerState
import com.qtide.app.ui.AccountUiState
import com.qtide.app.ui.components.BannerTone
import com.qtide.app.ui.components.BrandGlyph
import com.qtide.app.ui.components.BrandTile
import com.qtide.app.ui.components.CenteredContent
import com.qtide.app.ui.components.CopyAction
import com.qtide.app.ui.components.ExpandableRow
import com.qtide.app.ui.components.ExpressiveTopBar
import com.qtide.app.ui.components.InfoBanner
import com.qtide.app.ui.components.LinkCodeRow
import com.qtide.app.ui.components.QtideScaffold
import com.qtide.app.ui.components.QtideSnackbarHost
import com.qtide.app.ui.components.RootTopBarActions
import com.qtide.app.ui.components.SectionHeader
import com.qtide.app.ui.components.StaggeredAppear
import com.qtide.app.ui.components.StatusPill
import com.qtide.app.ui.components.TargetPickerSheet
import com.qtide.app.ui.components.accountStatusLabel
import com.qtide.app.ui.components.accountTone
import com.qtide.app.ui.components.rememberCopyAction
import com.qtide.app.ui.home.HomeViewModel
import com.qtide.app.ui.navigation.QtideBottomBar
import com.qtide.app.ui.navigation.RootTab
import com.qtide.app.util.LinkFactory
import com.qtide.core.model.Service

/**
 * The Connections root tab: every selected target app (Mochy / BitChord / LastWave) at once,
 * no hidden tabs. Each service appears once with its status pill and one labelled link box per
 * selected target (BitChord adds its share code box), so selecting all three apps never
 * repeats the same three-service list three times. The "Change" action opens the target picker
 * sheet, so the selection can be edited after onboarding; "Open <app>" buttons sit right under
 * the selection for each installed selected target.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
fun ConnectionsScreen(
    onOpenDiagnostics: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onSelectTab: (RootTab) -> Unit = {},
    viewModel: HomeViewModel = viewModel(),
) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val copyAction = rememberCopyAction(snackbarHostState)
    val topBarState = rememberTopAppBarState()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(topBarState)
    var guideExpanded by rememberSaveable { mutableStateOf(false) }
    var pickerOpen by rememberSaveable { mutableStateOf(false) }
    var scanTick by remember { mutableIntStateOf(0) }
    val installed = remember(scanTick) { TargetApps.scan(context.packageManager) }
    val selectedTargets = remember(state.selectedTargets) {
        TargetApp.entries.filter { it in state.selectedTargets }
    }
    val openFailedMsg = stringResource(R.string.connections_open_failed)

    LifecycleResumeEffect(Unit) {
        scanTick += 1
        onPauseOrDispose { }
    }

    if (pickerOpen) {
        TargetPickerSheet(
            installed = installed,
            initialSelected = state.selectedTargets,
            onRescan = { scanTick += 1 },
            onDismiss = { pickerOpen = false },
            onSave = { targets ->
                viewModel.setTargets(targets)
                pickerOpen = false
            },
        )
    }

    QtideScaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            ExpressiveTopBar(
                title = stringResource(R.string.connections_title),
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
        bottomBar = { QtideBottomBar(RootTab.CONNECTIONS, onSelectTab) },
        snackbarHost = { QtideSnackbarHost(snackbarHostState) },
    ) { padding ->
        CenteredContent(
            modifier = Modifier
                .padding(padding)
                .consumeWindowInsets(padding),
        ) {
            val server = state.server
            val showStopBanner = server !is ServerState.Running
            AnimatedVisibility(
                visible = showStopBanner,
                enter = expandVertically(tween(220)) + fadeIn(tween(220)),
                exit = shrinkVertically(tween(200)) + fadeOut(tween(160)),
            ) {
                InfoBanner(
                    text = if (server is ServerState.Starting) {
                        stringResource(R.string.server_state_starting)
                    } else {
                        stringResource(R.string.connections_server_stopped_short)
                    },
                    tone = if (server is ServerState.PortBusy || server is ServerState.Error) {
                        BannerTone.ERROR
                    } else {
                        BannerTone.WARNING
                    },
                    iconRes = if (server is ServerState.PortBusy || server is ServerState.Error) {
                        R.drawable.ic_symbol_error
                    } else {
                        R.drawable.ic_symbol_warning
                    },
                    actionLabel = if (server is ServerState.Starting) null else stringResource(R.string.start),
                    onAction = { ServerController.start(context) },
                    modifier = Modifier.padding(top = 8.dp),
                )
            }

            SectionHeader(
                title = stringResource(R.string.connections_target_section),
                action = {
                    TextButton(onClick = { pickerOpen = true }) {
                        Text(stringResource(R.string.connections_targets_change))
                    }
                },
            )

            if (selectedTargets.isEmpty()) {
                Text(
                    text = stringResource(R.string.connections_targets_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = { pickerOpen = true },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_symbol_apps),
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.connections_targets_choose))
                }
            } else {
                Text(
                    text = selectedTargets.joinToString(" · ") { it.label },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val installedTargets = selectedTargets.mapNotNull { target ->
                    TargetApps.opener(context.packageManager, target)?.let { target to it }
                }
                if (installedTargets.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        installedTargets.forEach { (target, intent) ->
                            OutlinedButton(
                                onClick = {
                                    val ok = runCatching { context.startActivity(intent) }.isSuccess
                                    if (!ok) copyAction.showMessage(openFailedMsg)
                                },
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_symbol_open_in_new),
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.connections_open_target, target.label))
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
                HorizontalDivider()

                StaggeredAppear(index = 0) {
                    Column {
                        Service.entries.forEachIndexed { index, service ->
                            ServiceLinkBlock(
                                service = service,
                                targets = selectedTargets,
                                account = state.accounts[service] ?: AccountUiState.SignedOut,
                                pathKey = state.pathKey,
                                onCopied = { viewModel.settings.connectionsOnboarded = true },
                                copyAction = copyAction,
                            )
                            if (index < Service.entries.lastIndex) {
                                HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))
                            }
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))
                HorizontalDivider()
                ExpandableRow(
                    title = stringResource(R.string.connections_guide_title),
                    expanded = guideExpanded,
                    onToggle = { guideExpanded = !guideExpanded },
                ) {
                    GuideSteps(targets = selectedTargets)
                }

                if (TargetApp.BITCHORD in selectedTargets && viewModel.settings.bitchordAuthEnabled) {
                    Text(
                        text = stringResource(R.string.connections_bitchord_auth_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }
            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun ServiceLinkBlock(
    service: Service,
    targets: List<TargetApp>,
    account: AccountUiState,
    pathKey: String,
    onCopied: () -> Unit,
    copyAction: CopyAction,
) {
    val links = LinkFactory.serviceLinks(pathKey, service)
    val serviceName = service.displayName
    val linkCopiedMsg = stringResource(R.string.connections_link_copied, serviceName)
    val shareCopiedMsg = stringResource(R.string.connections_share_code_copied, serviceName)
    val shareCodeLabel = stringResource(R.string.home_share_code)
    val multipleTargets = targets.size > 1
    Column(
        modifier = Modifier.padding(top = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            BrandTile(glyph = BrandGlyph.of(service), size = 40.dp)
            Text(
                text = serviceName,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            StatusPill(
                text = accountStatusLabel(account),
                tone = accountTone(account),
                loading = account is AccountUiState.Checking,
            )
        }
        targets.forEach { target ->
            val linkLabel = if (multipleTargets) target.label else null
            when (target) {
                TargetApp.MOCHY -> LinkCodeRow(
                    value = links.mochy,
                    onCopy = {
                        copyAction.copyWithMessage(links.mochy, linkCopiedMsg)
                        onCopied()
                    },
                    label = linkLabel,
                )
                TargetApp.BITCHORD -> {
                    LinkCodeRow(
                        value = links.bitchord,
                        onCopy = {
                            copyAction.copyWithMessage(links.bitchord, linkCopiedMsg)
                            onCopied()
                        },
                        label = linkLabel,
                    )
                    LinkCodeRow(
                        value = links.shareCode,
                        onCopy = {
                            copyAction.copyWithMessage(links.shareCode, shareCopiedMsg)
                            onCopied()
                        },
                        label = if (multipleTargets) {
                            stringResource(R.string.connections_target_share_code, target.label)
                        } else {
                            shareCodeLabel
                        },
                    )
                }
                TargetApp.LASTWAVE -> LinkCodeRow(
                    value = links.lastwave,
                    onCopy = {
                        copyAction.copyWithMessage(links.lastwave, linkCopiedMsg)
                        onCopied()
                    },
                    label = linkLabel,
                )
            }
        }
    }
}

@Composable
private fun GuideSteps(targets: List<TargetApp>) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        targets.forEach { target ->
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (targets.size > 1) {
                    Text(
                        text = target.label,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                stepsFor(target).forEachIndexed { index, res ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "${index + 1}.",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = stringResource(res),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        }
    }
}

private fun stepsFor(target: TargetApp): List<Int> = when (target) {
    TargetApp.MOCHY -> listOf(
        R.string.connections_guide_mochy_1,
        R.string.connections_guide_mochy_2,
    )
    TargetApp.BITCHORD -> listOf(
        R.string.connections_guide_bitchord_1,
        R.string.connections_guide_bitchord_2,
    )
    TargetApp.LASTWAVE -> listOf(
        R.string.connections_guide_lastwave_android,
        R.string.connections_guide_lastwave_desktop,
    )
}
