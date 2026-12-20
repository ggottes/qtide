package com.qtide.app.ui.home

import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.qtide.app.R
import com.qtide.app.data.TargetApp
import com.qtide.app.service.ServerState
import com.qtide.app.ui.AccountUiState
import com.qtide.app.ui.components.BatterySetupCard
import com.qtide.app.ui.components.BrandGlyph
import com.qtide.app.ui.components.BrandTile
import com.qtide.app.ui.components.ButtonVariant
import com.qtide.app.ui.components.CenteredContent
import com.qtide.app.ui.components.EmphasizedCard
import com.qtide.app.ui.components.EmphasizedTone
import com.qtide.app.ui.components.ExpressiveTopBar
import com.qtide.app.ui.components.PillButton
import com.qtide.app.ui.components.QtideDivider
import com.qtide.app.ui.components.QtideScaffold
import com.qtide.app.ui.components.QtideSnackbarHost
import com.qtide.app.ui.components.RootTopBarActions
import com.qtide.app.ui.components.SectionHeader
import com.qtide.app.ui.components.ServiceUiOrder
import com.qtide.app.ui.components.StaggeredAppear
import com.qtide.app.ui.components.StatTile
import com.qtide.app.ui.components.StatusPill
import com.qtide.app.ui.components.StatusTone
import com.qtide.app.ui.components.TextActionButton
import com.qtide.app.ui.components.accountStatusLabel
import com.qtide.app.ui.components.accountTone
import com.qtide.app.ui.components.formatBytes
import com.qtide.app.ui.components.formatUptimeClock
import com.qtide.app.ui.components.rememberCopyAction
import com.qtide.app.ui.components.rememberNow
import com.qtide.app.ui.navigation.FloatingNavBar
import com.qtide.app.ui.navigation.RootTab
import com.qtide.app.util.CommunityLinks
import com.qtide.app.util.LinkFactory
import com.qtide.core.model.Service
import com.qtide.core.server.ServerStatsSnapshot
import com.qtide.core.util.LocalHosts

private const val DASH = "\u2014"

/**
 * The Home root tab (Mockup 1, phones 1-2): one server hero card with status pill, copyable
 * IP chip, target logos, three live stats and a fixed Start/Stop + Run-all-tests action row;
 * below it the connected services as flat rows and the Support Qtide card. Signed-out,
 * needs-reauth and error services are not listed here (they live in the Services tab).
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HomeScreen(
    onOpenService: (Service) -> Unit,
    onOpenDiagnostics: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenDonate: () -> Unit,
    onOpenUpdates: () -> Unit,
    onRunAllTests: () -> Unit,
    onSelectTab: (RootTab) -> Unit,
    viewModel: HomeViewModel = viewModel(),
) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsStateWithLifecycle()
    val stats by viewModel.stats.collectAsStateWithLifecycle()
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
    val settingsRevision by viewModel.settings.revision.collectAsStateWithLifecycle()
    val topBarState = rememberTopAppBarState()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(topBarState)
    val snackbarHostState = remember { SnackbarHostState() }
    val copyAction = rememberCopyAction(snackbarHostState)

    val verifyOkMsg = stringResource(R.string.verify_all_done_ok)
    val installFailedMsg = stringResource(R.string.updates_installer_failed)
    val authoritative = context.applicationContext

    val dismissedVersion = remember(settingsRevision) { viewModel.settings.updateDismissedVersion }
    val updateCard = HomeUpdateCards.model(updateState, dismissedVersion)
    var canInstall by remember { mutableStateOf(viewModel.canInstallUpdate()) }

    LaunchedEffect(Unit) {
        viewModel.refresh()
        viewModel.autoCheckUpdatesIfDue()
    }

    LifecycleResumeEffect(Unit) {
        canInstall = viewModel.canInstallUpdate()
        viewModel.autoCheckUpdatesIfDue()
        onPauseOrDispose { }
    }

    fun openDiscord() {
        val opened = runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, CommunityLinks.DISCORD_URL.toUri()))
        }.isSuccess
        if (!opened) copyAction.showMessage(CommunityLinks.DISCORD_URL)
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

    val server = state.server
    val lanEnabled = remember(settingsRevision) { viewModel.settings.lanSharingEnabled }
    val lanIp = remember(settingsRevision, lanEnabled) { if (lanEnabled) LocalHosts.lanIpv4() else null }
    val configuredPort = remember(settingsRevision) { viewModel.settings.port }
    val port = (server as? ServerState.Running)?.port ?: configuredPort
    val address = if (lanIp != null) "$lanIp:$port" else "127.0.0.1:$port"
    val lanNotice = when {
        !lanEnabled -> null
        lanIp == null -> stringResource(R.string.home_lan_no_network)
        else -> stringResource(R.string.home_lan_warning, address)
    }
    val selectedTargets = TargetApp.entries.filter { it in state.selectedTargets }
    val connected = ServiceUiOrder.filter {
        val account = state.accounts[it]
        account is AccountUiState.SignedIn || account is AccountUiState.Checking
    }
    val verifyingAny = state.verifying.isNotEmpty()
    val canVerify = connected.isNotEmpty() && !verifyingAny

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
        bottomBar = { FloatingNavBar(RootTab.HOME, onSelectTab) },
        snackbarHost = { QtideSnackbarHost(snackbarHostState) },
    ) { padding ->
        CenteredContent(
            modifier = Modifier
                .padding(padding)
                .consumeWindowInsets(padding),
        ) {
            StaggeredAppear(index = 0) {
                DiscordBadge(
                    onClick = { openDiscord() },
                    modifier = Modifier.padding(bottom = 10.dp),
                )
            }

            if (updateCard != null) {
                val card = updateCard
                StaggeredAppear(index = 0) {
                    HomeUpdateCardView(
                        model = card,
                        canInstall = canInstall,
                        onDownload = { viewModel.downloadUpdate() },
                        onCancel = { viewModel.cancelUpdate() },
                        onInstall = { if (!viewModel.installUpdate()) copyAction.showMessage(installFailedMsg) },
                        onOpenSettings = { viewModel.openInstallSettings() },
                        onLater = { viewModel.dismissUpdate(card.version) },
                        onDetails = onOpenUpdates,
                    )
                }
            }

            StaggeredAppear(index = 0) {
                ServerHero(
                    server = server,
                    address = address,
                    lanNotice = lanNotice,
                    selectedTargets = selectedTargets,
                    stats = stats,
                    onCopyAddress = { copyAction.copy(address, address) },
                    onStart = { viewModel.startServer() },
                    onStop = { viewModel.stopServer() },
                    onRetry = { viewModel.startServer() },
                    onRunAllTests = onRunAllTests,
                )
            }

            StaggeredAppear(index = 1) {
                BatterySetupCard(modifier = Modifier.padding(top = 10.dp))
            }

            StaggeredAppear(index = 1) {
                SectionHeader(
                    title = stringResource(R.string.home_services_section),
                    action = {
                        TextActionButton(
                            text = stringResource(R.string.home_verify_all),
                            onClick = { runVerifyAll() },
                            iconRes = R.drawable.ic_symbol_verified,
                            enabled = canVerify,
                            loading = verifyingAny,
                        )
                    },
                )
                connected.forEachIndexed { index, service ->
                    ConnectedServiceRow(
                        service = service,
                        account = state.accounts[service] ?: AccountUiState.SignedOut,
                        verifying = service in state.verifying,
                        onClick = { onOpenService(service) },
                    )
                    if (index < connected.lastIndex) {
                        QtideDivider()
                    }
                }
            }

            StaggeredAppear(index = 2) {
                SupportCard(
                    onClick = onOpenDonate,
                    modifier = Modifier.padding(top = 10.dp),
                )
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

/**
 * Material 3 Expressive Discord badge at the very top of Home: a tonal pill with the Discord
 * mark, "Join Discord" and an open-in-new glyph. It dips slightly while pressed and opens
 * the community invite.
 */
@Composable
private fun DiscordBadge(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(50)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = tween(150),
        label = "discordBadgeScale",
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .heightIn(min = 56.dp)
            .clip(shape)
            .background(scheme.primaryContainer)
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .background(scheme.onPrimaryContainer.copy(alpha = 0.12f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_brand_discord),
                contentDescription = null,
                tint = scheme.onPrimaryContainer,
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(Modifier.width(10.dp))
        Text(
            text = stringResource(R.string.home_discord_join),
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 20.sp,
            ),
            color = scheme.onPrimaryContainer,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.width(8.dp))
        Icon(
            painter = painterResource(R.drawable.ic_symbol_open_in_new),
            contentDescription = null,
            tint = scheme.onPrimaryContainer,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun ServerHero(
    server: ServerState,
    address: String,
    lanNotice: String?,
    selectedTargets: List<TargetApp>,
    stats: ServerStatsSnapshot,
    onCopyAddress: () -> Unit,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onRetry: () -> Unit,
    onRunAllTests: () -> Unit,
) {
    val running = server is ServerState.Running
    EmphasizedCard(tone = EmphasizedTone.HERO) {
        Column(
            modifier = Modifier.fillMaxWidth(),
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
                StatusPill(
                    text = heroPillText(current),
                    tone = heroPillTone(current),
                    loading = current is ServerState.Starting,
                )
            }
            val detail = when (server) {
                is ServerState.PortBusy -> stringResource(R.string.notification_text_port_busy, server.port)
                is ServerState.Error -> server.message
                else -> null
            }
            if (detail != null) {
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        IpChip(address = address, running = running, onClick = onCopyAddress)

        if (lanNotice != null) {
            Text(
                text = lanNotice,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 2.dp),
            )
        }

        if (selectedTargets.isNotEmpty()) {
            TargetTiles(targets = selectedTargets, running = running)
        }

        QtideDivider(modifier = Modifier.padding(vertical = 2.dp))

        HeroStats(stats = stats, running = running)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            HeroPrimaryAction(
                server = server,
                onStart = onStart,
                onStop = onStop,
                onRetry = onRetry,
            )
            PillButton(
                text = stringResource(R.string.home_run_all_tests),
                onClick = onRunAllTests,
                modifier = Modifier.weight(1f),
                variant = ButtonVariant.OUTLINE,
                iconRes = R.drawable.ic_symbol_science,
                enabled = running,
            )
        }
    }
}

@Composable
private fun HeroPrimaryAction(
    server: ServerState,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onRetry: () -> Unit,
) {
    val modifier = Modifier.widthIn(min = 104.dp)
    when (server) {
        is ServerState.Running -> PillButton(
            text = stringResource(R.string.stop),
            onClick = onStop,
            modifier = modifier,
            iconRes = R.drawable.ic_symbol_stop,
        )
        ServerState.Stopped -> PillButton(
            text = stringResource(R.string.start),
            onClick = onStart,
            modifier = modifier,
            iconRes = R.drawable.ic_symbol_play_arrow,
        )
        ServerState.Starting -> PillButton(
            text = stringResource(R.string.start),
            onClick = onStart,
            modifier = modifier,
            iconRes = R.drawable.ic_symbol_play_arrow,
            enabled = false,
            loading = true,
        )
        is ServerState.PortBusy, is ServerState.Error -> PillButton(
            text = stringResource(R.string.home_retry),
            onClick = onRetry,
            modifier = modifier,
        )
    }
}

@Composable
private fun IpChip(
    address: String,
    running: Boolean,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(16.dp)
    val textColor by animateColorAsState(
        targetValue = if (running) scheme.onSurface else scheme.onSurfaceVariant,
        animationSpec = tween(250),
        label = "ipChipText",
    )
    val glyphContainer by animateColorAsState(
        targetValue = if (running) scheme.primaryContainer else scheme.surfaceContainerHighest,
        animationSpec = tween(250),
        label = "ipChipGlyphContainer",
    )
    val glyphContent by animateColorAsState(
        targetValue = if (running) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
        animationSpec = tween(250),
        label = "ipChipGlyphContent",
    )
    val copyLabel = stringResource(R.string.home_copy_address)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(scheme.surfaceContainerLowest)
            .border(1.dp, scheme.outlineVariant, shape)
            .clickable(onClickLabel = copyLabel, role = Role.Button, onClick = onClick)
            .padding(start = 16.dp, top = 4.dp, end = 5.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = address,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = FontFamily.Monospace,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.2.sp,
                fontFeatureSettings = "tnum",
            ),
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Box(
            modifier = Modifier
                .size(38.dp)
                .background(glyphContainer, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_symbol_content_copy),
                contentDescription = null,
                tint = glyphContent,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun TargetTiles(
    targets: List<TargetApp>,
    running: Boolean,
) {
    val dim by animateFloatAsState(
        targetValue = if (running) 1f else 0.55f,
        animationSpec = tween(250),
        label = "targetTilesAlpha",
    )
    val names = targets.joinToString(", ") { it.label }
    Row(
        modifier = Modifier
            .alpha(dim)
            .semantics { contentDescription = names },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        targets.forEach { target ->
            BrandTile(glyph = BrandGlyph.of(target), size = 36.dp)
        }
    }
}

@Composable
private fun HeroStats(
    stats: ServerStatsSnapshot,
    running: Boolean,
) {
    // The one-second tick lives in this leaf so only the three stats recompose each second.
    val now = rememberNow(1_000L, enabled = running)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        StatTile(
            label = stringResource(R.string.home_stat_uptime),
            value = if (running) formatUptimeClock(stats.uptimeMs(now)) else DASH,
            modifier = Modifier.weight(1.3f),
            dimmed = !running,
        )
        StatTile(
            label = stringResource(R.string.home_stat_requests),
            value = if (running) stats.totalRequests.toString() else DASH,
            modifier = Modifier.weight(1f),
            dimmed = !running,
        )
        StatTile(
            label = stringResource(R.string.home_stat_sent),
            value = if (running) formatBytes(stats.bytesSent) else DASH,
            modifier = Modifier.weight(1f),
            dimmed = !running,
        )
    }
}

@Composable
private fun ConnectedServiceRow(
    service: Service,
    account: AccountUiState,
    verifying: Boolean,
    onClick: () -> Unit,
) {
    val checking = account is AccountUiState.Checking
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        BrandTile(glyph = BrandGlyph.of(service), size = 40.dp)
        Text(
            text = service.brandName,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
            ),
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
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
    }
}

@Composable
private fun HomeUpdateCardView(
    model: HomeUpdateCardModel,
    canInstall: Boolean,
    onDownload: () -> Unit,
    onCancel: () -> Unit,
    onInstall: () -> Unit,
    onOpenSettings: () -> Unit,
    onLater: () -> Unit,
    onDetails: () -> Unit,
) {
    val title = when (model.kind) {
        HomeUpdateKind.AVAILABLE -> stringResource(R.string.home_update_available_title, model.version)
        HomeUpdateKind.DOWNLOADING -> stringResource(R.string.home_update_downloading_title, model.version)
        HomeUpdateKind.DOWNLOADED -> stringResource(R.string.home_update_downloaded_title, model.version)
        HomeUpdateKind.FAILED -> stringResource(R.string.home_update_failed_title, model.version)
    }
    EmphasizedCard(
        modifier = Modifier.padding(top = 8.dp),
        tone = if (model.kind == HomeUpdateKind.FAILED) EmphasizedTone.ERROR else EmphasizedTone.PRIMARY,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 16.sp,
                fontWeight = FontWeight(650),
                lineHeight = 20.sp,
            ),
        )
        when (model.kind) {
            HomeUpdateKind.DOWNLOADING -> {
                val fraction = if (model.totalBytes > 0L) {
                    (model.bytesRead.toFloat() / model.totalBytes.toFloat()).coerceIn(0f, 1f)
                } else {
                    0f
                }
                LinearProgressIndicator(
                    progress = { fraction },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = if (model.totalBytes > 0L) {
                        stringResource(R.string.updates_progress_bytes, formatBytes(model.bytesRead), formatBytes(model.totalBytes))
                    } else {
                        stringResource(R.string.updates_progress_downloaded, formatBytes(model.bytesRead))
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                )
            }
            HomeUpdateKind.DOWNLOADED -> Text(
                text = stringResource(if (canInstall) R.string.updates_ready else R.string.updates_install_permission),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
            )
            HomeUpdateKind.FAILED -> Text(
                text = stringResource(R.string.updates_status_download_failed),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.8f),
            )
            HomeUpdateKind.AVAILABLE -> Unit
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            when (model.kind) {
                HomeUpdateKind.AVAILABLE -> PillButton(
                    text = stringResource(R.string.updates_action_download),
                    onClick = onDownload,
                    iconRes = R.drawable.ic_symbol_download,
                )
                HomeUpdateKind.DOWNLOADING -> PillButton(
                    text = stringResource(R.string.updates_action_cancel),
                    onClick = onCancel,
                    variant = ButtonVariant.OUTLINE,
                )
                HomeUpdateKind.DOWNLOADED -> PillButton(
                    text = stringResource(R.string.updates_action_install),
                    onClick = onInstall,
                    iconRes = R.drawable.ic_symbol_download,
                )
                HomeUpdateKind.FAILED -> PillButton(
                    text = stringResource(R.string.updates_action_retry),
                    onClick = onDownload,
                )
            }
            TextActionButton(
                text = stringResource(R.string.home_update_details),
                onClick = onDetails,
            )
            if (model.kind == HomeUpdateKind.AVAILABLE || model.kind == HomeUpdateKind.FAILED) {
                TextActionButton(
                    text = stringResource(R.string.home_update_later),
                    onClick = onLater,
                )
            }
            if (model.kind == HomeUpdateKind.DOWNLOADED && !canInstall) {
                TextActionButton(
                    text = stringResource(R.string.updates_open_settings),
                    onClick = onOpenSettings,
                )
            }
        }
    }
}

@Composable
private fun SupportCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.985f else 1f,
        animationSpec = tween(150),
        label = "supportCardScale",
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(24.dp))
            .background(scheme.tertiaryContainer)
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(start = 16.dp, top = 14.dp, end = 14.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .background(scheme.onTertiaryContainer.copy(alpha = 0.12f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_symbol_favorite),
                contentDescription = null,
                tint = scheme.onTertiaryContainer,
                modifier = Modifier.size(24.dp),
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = stringResource(R.string.home_support_title),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight(650),
                    lineHeight = 19.5.sp,
                ),
                color = scheme.onTertiaryContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(R.string.home_support_sub),
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 12.5.sp,
                    lineHeight = 17.sp,
                ),
                color = scheme.onTertiaryContainer.copy(alpha = 0.85f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Box(
            modifier = Modifier
                .height(40.dp)
                .clip(CircleShape)
                .background(scheme.onTertiaryContainer)
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.home_support_cta),
                fontSize = 13.sp,
                fontWeight = FontWeight(650),
                lineHeight = 16.sp,
                color = scheme.tertiaryContainer,
                maxLines = 1,
            )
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

private fun heroPillTone(state: ServerState): StatusTone = when (state) {
    is ServerState.Running -> StatusTone.RUNNING
    ServerState.Starting -> StatusTone.STARTING
    ServerState.Stopped, is ServerState.PortBusy, is ServerState.Error -> StatusTone.ERROR
}
