package com.qtide.app.ui.connections

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.qtide.app.R
import com.qtide.app.data.SettingsStore
import com.qtide.app.data.TargetApp
import com.qtide.app.data.TargetApps
import com.qtide.app.service.ServerController
import com.qtide.app.service.ServerState
import com.qtide.app.ui.AccountUiState
import com.qtide.app.ui.components.BrandGlyph
import com.qtide.app.ui.components.BrandTile
import com.qtide.app.ui.components.ExpressiveTopBar
import com.qtide.app.ui.components.QtideScaffold
import com.qtide.app.ui.components.QtideSnackbarHost
import com.qtide.app.ui.components.StatusDot
import com.qtide.app.ui.components.accountStatusColor
import com.qtide.app.ui.components.accountStatusLabel
import com.qtide.app.ui.components.rememberCopyAction
import com.qtide.app.ui.navigation.QtideBottomBar
import com.qtide.app.ui.navigation.RootTab
import com.qtide.app.util.LinkFactory
import com.qtide.core.model.Service

/** Middle-ellipsized single-line preview of a long loopback link; copy always copies [full]. */
internal fun shortLink(full: String, max: Int = 44): String {
    if (full.length <= max) return full
    val head = max / 2
    val tail = max - head - 1
    return full.take(head) + "…" + full.takeLast(tail)
}

internal fun glyphFor(target: TargetApp): BrandGlyph = when (target) {
    TargetApp.MOCHY -> BrandGlyph.MOCHY
    TargetApp.BITCHORD -> BrandGlyph.BITCHORD
}

/** Default tab target: the first stored target (Mochy wins when both are selected). */
internal fun defaultTarget(settings: SettingsStore): TargetApp = when {
    settings.targetMochy -> TargetApp.MOCHY
    settings.targetBitchord -> TargetApp.BITCHORD
    else -> TargetApp.MOCHY
}

/**
 * The "Bağlantılar" root tab: one target at a time (Mochy | BitChord) with the copyable
 * link(s) of each service, a short setup guide and (when installed) an "open app" button.
 * Links are the only place in the app where full loopback URLs and BitChord share codes live
 * outside Diagnostics.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ConnectionsScreen(
    initialTarget: TargetApp? = null,
    onSelectTab: (RootTab) -> Unit = {},
    viewModel: ConnectionsViewModel = viewModel(),
) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val copyAction = rememberCopyAction(snackbarHostState)
    val scrollState = rememberScrollState()
    val topBarState = rememberTopAppBarState()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(topBarState)
    var selected by rememberSaveable { mutableStateOf(initialTarget ?: defaultTarget(viewModel.settings)) }
    var guideExpanded by rememberSaveable { mutableStateOf(false) }
    var scanTick by remember { mutableIntStateOf(0) }
    val installed = remember(scanTick) { TargetApps.scan(context.packageManager) }

    LaunchedEffect(initialTarget) {
        if (initialTarget != null) selected = initialTarget
    }
    LifecycleResumeEffect(Unit) {
        scanTick += 1
        onPauseOrDispose { }
    }

    QtideScaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            ExpressiveTopBar(
                title = stringResource(R.string.connections_title),
                scrollBehavior = scrollBehavior,
            )
        },
        bottomBar = { QtideBottomBar(RootTab.CONNECTIONS, onSelectTab) },
        snackbarHost = { QtideSnackbarHost(snackbarHostState) },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (state.server !is ServerState.Running) {
                ServerStoppedBanner(
                    state = state.server,
                    onStart = { ServerController.start(context) },
                )
            }

            ButtonGroup(modifier = Modifier.fillMaxWidth()) {
                for (target in TargetApp.entries) {
                    val glyph = glyphFor(target)
                    toggleableItem(
                        checked = selected == target,
                        label = target.label,
                        onCheckedChange = { checked -> if (checked) selected = target },
                        icon = {
                            Icon(
                                painter = painterResource(glyph.iconRes),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                    )
                }
            }

            if (installed[selected] == null) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    Text(
                        text = stringResource(R.string.connections_target_not_installed),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    )
                }
            }

            for (service in Service.entries) {
                ServiceLinkCard(
                    service = service,
                    target = selected,
                    account = state.accounts[service] ?: AccountUiState.SignedOut,
                    links = LinkFactory.serviceLinks(state.pathKey, service),
                    copyAction = copyAction,
                    onCopied = { viewModel.settings.connectionsOnboarded = true },
                )
            }

            OutlinedButton(
                onClick = { guideExpanded = !guideExpanded },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.connections_guide_title), modifier = Modifier.weight(1f))
                Icon(
                    imageVector = if (guideExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                )
            }
            AnimatedVisibility(visible = guideExpanded) {
                GuideCard(target = selected)
            }

            if (selected == TargetApp.BITCHORD && viewModel.settings.bitchordAuthEnabled) {
                Text(
                    text = stringResource(R.string.connections_bitchord_auth_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            val openIntent = remember(selected, scanTick) { TargetApps.opener(context.packageManager, selected) }
            val openFailedMsg = stringResource(R.string.connections_open_failed)
            if (openIntent != null) {
                FilledTonalButton(
                    onClick = {
                        val ok = runCatching { context.startActivity(openIntent) }.isSuccess
                        if (!ok) copyAction.showMessage(openFailedMsg)
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        stringResource(
                            if (selected == TargetApp.MOCHY) R.string.connections_open_mochy
                            else R.string.connections_open_bitchord,
                        ),
                    )
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun ServerStoppedBanner(state: ServerState, onStart: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = if (state is ServerState.PortBusy || state is ServerState.Error) {
            MaterialTheme.colorScheme.errorContainer
        } else {
            MaterialTheme.colorScheme.tertiaryContainer
        },
        contentColor = if (state is ServerState.PortBusy || state is ServerState.Error) {
            MaterialTheme.colorScheme.onErrorContainer
        } else {
            MaterialTheme.colorScheme.onTertiaryContainer
        },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.connections_server_stopped),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            Button(
                onClick = onStart,
                enabled = state !is ServerState.Starting,
            ) {
                Text(
                    stringResource(
                        if (state is ServerState.Starting) R.string.server_state_starting
                        else R.string.start,
                    ),
                )
            }
        }
    }
}

@Composable
private fun ServiceLinkCard(
    service: Service,
    target: TargetApp,
    account: AccountUiState,
    links: com.qtide.app.util.ServiceLinks,
    copyAction: com.qtide.app.ui.components.CopyAction,
    onCopied: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                BrandTile(glyph = BrandGlyph.of(service), size = 40.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = service.displayName,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StatusDot(accountStatusColor(account), size = 8.dp)
                        Spacer(Modifier.width(6.dp))
                        val status = accountStatusLabel(account)
                        val plan = (account as? AccountUiState.SignedIn)?.plan?.takeIf { it.isNotBlank() }
                        Text(
                            text = if (plan != null) "$status · $plan" else status,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            if (target == TargetApp.MOCHY) {
                LinkCopyBlock(
                    label = stringResource(R.string.home_mochy_link),
                    value = links.mochy,
                    copyAction = copyAction,
                    onCopied = onCopied,
                )
            } else {
                LinkCopyBlock(
                    label = stringResource(R.string.home_bitchord_link),
                    value = links.bitchord,
                    copyAction = copyAction,
                    onCopied = onCopied,
                )
                LinkCopyBlock(
                    label = stringResource(R.string.home_share_code),
                    value = links.shareCode,
                    copyAction = copyAction,
                    onCopied = onCopied,
                )
            }
        }
    }
}

@Composable
private fun LinkCopyBlock(
    label: String,
    value: String,
    copyAction: com.qtide.app.ui.components.CopyAction,
    onCopied: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SelectionContainer(modifier = Modifier.weight(1f)) {
                Text(
                    text = shortLink(value),
                    fontFamily = FontFamily.Monospace,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Button(
                onClick = {
                    copyAction.copy(label, value)
                    onCopied()
                },
            ) {
                Text(stringResource(R.string.copy))
            }
        }
    }
}

@Composable
private fun GuideCard(target: TargetApp) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val steps = if (target == TargetApp.MOCHY) {
                listOf(
                    R.string.connections_guide_mochy_1,
                    R.string.connections_guide_mochy_2,
                    R.string.connections_guide_mochy_3,
                )
            } else {
                listOf(
                    R.string.connections_guide_bitchord_1,
                    R.string.connections_guide_bitchord_2,
                )
            }
            steps.forEachIndexed { index, res ->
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
