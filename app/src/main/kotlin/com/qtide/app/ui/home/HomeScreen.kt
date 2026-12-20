package com.qtide.app.ui.home

import android.content.Intent
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.qtide.app.R
import com.qtide.app.data.TargetApp
import com.qtide.app.data.TargetApps
import com.qtide.app.service.ServerState
import com.qtide.app.ui.AccountUiState
import com.qtide.app.ui.components.BatterySetupCard
import com.qtide.app.ui.components.BrandGlyph
import com.qtide.app.ui.components.BrandPressEasing
import com.qtide.app.ui.components.BrandTile
import com.qtide.app.ui.components.CenteredContent
import com.qtide.app.ui.components.ExpressiveTopBar
import com.qtide.app.ui.components.GhostLetter
import com.qtide.app.ui.components.MiniBrandTile
import com.qtide.app.ui.components.QualityGlyph
import com.qtide.app.ui.components.QualityQTag
import com.qtide.app.ui.components.QualityTag
import com.qtide.app.ui.components.QtideAppIcon
import com.qtide.app.ui.components.QtideScaffold
import com.qtide.app.ui.components.QtideSnackbarHost
import com.qtide.app.ui.components.RootTopBarActions
import com.qtide.app.ui.components.StaggeredAppear
import com.qtide.app.ui.components.formatBytes
import com.qtide.app.ui.components.formatUptimeClock
import com.qtide.app.ui.components.pressSquish
import com.qtide.app.ui.components.qualityTags
import com.qtide.app.ui.components.rememberCopyAction
import com.qtide.app.ui.components.rememberNow
import com.qtide.app.ui.components.relativeTimeLabel
import com.qtide.app.ui.navigation.FloatingNavBar
import com.qtide.app.ui.navigation.RootTab
import com.qtide.app.ui.theme.LocalSuccessRoles
import com.qtide.app.ui.theme.mixSrgb
import com.qtide.app.update.UpdateState
import com.qtide.app.util.CommunityLinks
import com.qtide.core.model.Service
import com.qtide.core.server.ServerStatsSnapshot
import com.qtide.core.util.LocalHosts
import com.qtide.core.util.QtideVersion
import kotlinx.coroutines.delay
import kotlin.math.max
import kotlin.math.roundToInt

private const val DASH = "\u2014"

private val QUALITY_RANK = listOf(
    QualityGlyph.HI_RES,
    QualityGlyph.LOSSLESS,
    QualityGlyph.DOLBY_ATMOS,
    QualityGlyph.NONE,
)

/** Hero plate states of the Ink Plate (running, stopped, starting, error). */
private enum class HeroState { RUNNING, STOPPED, STARTING, ERROR }

private fun heroStateOf(server: ServerState): HeroState = when (server) {
    is ServerState.Running -> HeroState.RUNNING
    ServerState.Stopped -> HeroState.STOPPED
    ServerState.Starting -> HeroState.STARTING
    is ServerState.PortBusy, is ServerState.Error -> HeroState.ERROR
}

/**
 * The Home root tab (v2 "Ink Plate"): the Discord / Support Qtide chips on top, then one
 * server card whose plate colour and corners follow the server state (status pill, copyable
 * address, target plates) over a console sheet with uptime, the request/sent well, the live
 * last-request ticker and the Start/Stop + Run-all-tests actions. Services live in the
 * Services tab. When an update is available it appears as a bottom sheet instead of an
 * inline card.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HomeScreen(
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

    val installFailedMsg = stringResource(R.string.updates_installer_failed)
    val openFailedMsg = stringResource(R.string.connections_open_failed)

    val dismissedVersion = remember(settingsRevision) { viewModel.settings.updateDismissedVersion }
    val updateCard = HomeUpdateCards.model(updateState, dismissedVersion)
    var canInstall by remember { mutableStateOf(viewModel.canInstallUpdate()) }
    // Bottom sheet dismissal per update state: "Later", a swipe or the details action hide
    // the sheet for that version/state; a state change (e.g. download finished) shows it again.
    var hiddenUpdateKey by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        viewModel.refresh()
        viewModel.autoCheckUpdatesIfDue()
    }

    LifecycleResumeEffect(Unit) {
        canInstall = viewModel.canInstallUpdate()
        viewModel.autoCheckUpdatesIfDue()
        onPauseOrDispose { }
    }

    fun openExternal(url: String) {
        val opened = runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
        }.isSuccess
        if (!opened) copyAction.showMessage(url)
    }

    fun openTarget(target: TargetApp) {
        val intent = TargetApps.opener(context.packageManager, target)
        val opened = intent != null && runCatching { context.startActivity(intent) }.isSuccess
        if (!opened) copyAction.showMessage(openFailedMsg)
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
                HomeTopChips(
                    onDiscord = { openExternal(CommunityLinks.DISCORD_URL) },
                    onSupport = onOpenDonate,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }

            StaggeredAppear(index = 1) {
                ServerHero(
                    server = server,
                    address = address,
                    lanNotice = lanNotice,
                    selectedTargets = selectedTargets,
                    stats = stats,
                    accounts = state.accounts,
                    onCopyAddress = { copyAction.copy(address, address) },
                    onStart = { viewModel.startServer() },
                    onStop = { viewModel.stopServer() },
                    onRetry = { viewModel.startServer() },
                    onRunAllTests = onRunAllTests,
                    onOpenTarget = { openTarget(it) },
                )
            }

            StaggeredAppear(index = 2) {
                BatterySetupCard(modifier = Modifier.padding(top = 8.dp))
            }

            Spacer(Modifier.height(16.dp))
        }
    }

    val card = updateCard
    val cardKey = card?.let { "${it.version}:${it.kind}" }
    if (card != null && cardKey != hiddenUpdateKey) {
        val hideSheet: (Boolean) -> Unit = { persistLater ->
            hiddenUpdateKey = cardKey
            if (persistLater && (card.kind == HomeUpdateKind.AVAILABLE || card.kind == HomeUpdateKind.FAILED)) {
                viewModel.dismissUpdate(card.version)
            }
        }
        val info = when (val s = updateState) {
            is UpdateState.Available -> s.info
            is UpdateState.Downloading -> s.info
            is UpdateState.Downloaded -> s.info
            is UpdateState.DownloadFailed -> s.info
            else -> null
        }
        HomeUpdateSheet(
            model = card,
            notes = info?.notes.orEmpty(),
            htmlUrl = info?.htmlUrl,
            canInstall = canInstall,
            onDownload = { viewModel.downloadUpdate() },
            onCancel = { viewModel.cancelUpdate() },
            onInstall = { if (!viewModel.installUpdate()) copyAction.showMessage(installFailedMsg) },
            onOpenSettings = { viewModel.openInstallSettings() },
            onOpenLink = { url -> openExternal(url) },
            onLater = { hideSheet(true) },
            onDismiss = { hideSheet(true) },
            onDetails = {
                hideSheet(false)
                onOpenUpdates()
            },
        )
    }
}

/** The two small tonal chips above the hero (Discord + Support Qtide), 34 dp pills. */
@Composable
private fun HomeTopChips(
    onDiscord: () -> Unit,
    onSupport: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HomeChip(
            iconRes = R.drawable.ic_brand_discord,
            label = stringResource(R.string.home_discord_join),
            container = scheme.primaryContainer,
            content = scheme.onPrimaryContainer,
            onClick = onDiscord,
        )
        HomeChip(
            iconRes = R.drawable.ic_symbol_favorite,
            label = stringResource(R.string.home_support_title),
            container = scheme.tertiaryContainer,
            content = scheme.onTertiaryContainer,
            onClick = onSupport,
        )
    }
}

@Composable
private fun HomeChip(
    @DrawableRes iconRes: Int,
    label: String,
    container: Color,
    content: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .pressSquish(interaction)
            .height(34.dp)
            .clip(CircleShape)
            .background(container)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(start = 9.dp, end = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = content,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = label,
            color = content,
            fontSize = 12.sp,
            lineHeight = 12.sp,
            fontWeight = FontWeight(650),
            letterSpacing = (-0.01f).em,
            maxLines = 1,
            softWrap = false,
        )
    }
}

private val HeroPingEasing = CubicBezierEasing(0.2f, 0.7f, 0.3f, 1f)

/**
 * The Ink Plate hero: one card whose plate colour and corners follow the server state, with
 * the status pill + address chip + target plates on the plate and the console sheet (stats,
 * ticker, actions) below. Error detail and the LAN notice are shown small inside the plate.
 */
@Composable
private fun ServerHero(
    server: ServerState,
    address: String,
    lanNotice: String?,
    selectedTargets: List<TargetApp>,
    stats: ServerStatsSnapshot,
    accounts: Map<Service, AccountUiState>,
    onCopyAddress: () -> Unit,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onRetry: () -> Unit,
    onRunAllTests: () -> Unit,
    onOpenTarget: (TargetApp) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val state = heroStateOf(server)
    val running = state == HeroState.RUNNING
    val active = running || state == HeroState.STARTING

    val plateTarget = when (state) {
        HeroState.RUNNING -> scheme.primary to scheme.onPrimary
        HeroState.STOPPED -> scheme.surfaceContainerHigh to scheme.onSurface
        HeroState.STARTING -> scheme.tertiaryContainer to scheme.onTertiaryContainer
        HeroState.ERROR -> scheme.errorContainer to scheme.onErrorContainer
    }
    val plate by animateColorAsState(plateTarget.first, tween(350), label = "heroPlate")
    val ink by animateColorAsState(plateTarget.second, tween(350), label = "heroInk")

    val radiusSpec = tween<Dp>(500, easing = BrandPressEasing)
    val topStart by animateDpAsState(
        when (state) {
            HeroState.RUNNING -> 44.dp
            HeroState.STOPPED -> 20.dp
            HeroState.STARTING -> 36.dp
            HeroState.ERROR -> 16.dp
        },
        radiusSpec,
        label = "heroTopStart",
    )
    val topEnd by animateDpAsState(
        when (state) {
            HeroState.RUNNING -> 20.dp
            HeroState.STOPPED -> 44.dp
            HeroState.STARTING -> 36.dp
            HeroState.ERROR -> 16.dp
        },
        radiusSpec,
        label = "heroTopEnd",
    )
    val bottomEnd by animateDpAsState(
        when (state) {
            HeroState.RUNNING -> 44.dp
            HeroState.STOPPED -> 20.dp
            HeroState.STARTING -> 36.dp
            HeroState.ERROR -> 16.dp
        },
        radiusSpec,
        label = "heroBottomEnd",
    )
    val bottomStart by animateDpAsState(
        when (state) {
            HeroState.RUNNING -> 20.dp
            HeroState.STOPPED -> 44.dp
            HeroState.STARTING -> 36.dp
            HeroState.ERROR -> 16.dp
        },
        radiusSpec,
        label = "heroBottomStart",
    )
    val heroShape = RoundedCornerShape(topStart = topStart, topEnd = topEnd, bottomEnd = bottomEnd, bottomStart = bottomStart)

    val consoleTopStart by animateDpAsState(
        when (state) {
            HeroState.RUNNING -> 40.dp
            HeroState.STOPPED -> 16.dp
            HeroState.STARTING -> 32.dp
            HeroState.ERROR -> 12.dp
        },
        radiusSpec,
        label = "consoleTopStart",
    )
    val consoleTopEnd by animateDpAsState(
        when (state) {
            HeroState.RUNNING -> 16.dp
            HeroState.STOPPED -> 40.dp
            HeroState.STARTING -> 32.dp
            HeroState.ERROR -> 12.dp
        },
        radiusSpec,
        label = "consoleTopEnd",
    )
    val consoleShape = RoundedCornerShape(topStart = consoleTopStart, topEnd = consoleTopEnd)

    val detail = when (server) {
        is ServerState.PortBusy -> stringResource(R.string.notification_text_port_busy, server.port)
        is ServerState.Error -> server.message
        else -> null
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(heroShape)
            .background(plate)
            .drawBehind {
                val overlayRadius = max(size.width * 1.3f, size.height * 1.1f)
                drawRect(
                    Brush.radialGradient(
                        0f to ink.copy(alpha = 0.10f),
                        0.56f to Color.Transparent,
                        center = Offset.Zero,
                        radius = overlayRadius,
                    ),
                )
            },
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            HeroDeco(
                ink = ink,
                starting = state == HeroState.STARTING,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 14.dp, y = 29.dp)
                    .size(124.dp),
            )
            GhostLetter(
                letter = 'Q',
                color = ink,
                fontSize = 176.dp,
                alpha = 0.075f,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 10.dp, y = 18.dp),
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 14.dp, top = 13.dp, bottom = 15.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 34.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    HeroPill(state = state, plate = plate, ink = ink)
                    IpCopyChip(address = address, ink = ink, onCopy = onCopyAddress)
                }
                if (detail != null) {
                    Text(
                        text = detail,
                        color = ink.copy(alpha = 0.82f),
                        fontSize = 11.5.sp,
                        lineHeight = 15.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(top = 8.dp),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (selectedTargets.isNotEmpty()) {
                    HeroTargetPlates(
                        targets = selectedTargets,
                        ink = ink,
                        enabled = running || state == HeroState.STARTING,
                        onOpen = onOpenTarget,
                        modifier = Modifier.padding(top = 12.dp),
                    )
                }
                if (lanNotice != null) {
                    Text(
                        text = lanNotice,
                        color = ink.copy(alpha = 0.82f),
                        fontSize = 11.5.sp,
                        lineHeight = 15.5.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(top = 8.dp),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(consoleShape)
                .background(scheme.surfaceContainerLowest)
                .padding(start = 14.dp, end = 14.dp, top = 15.dp, bottom = 14.dp),
        ) {
            HeroStats(stats = stats, active = active, modifier = Modifier.fillMaxWidth())
            HeroTicker(
                stats = stats,
                accounts = accounts,
                running = running,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 11.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                when (state) {
                    HeroState.RUNNING, HeroState.STARTING -> {
                        HeroActionButton(
                            text = stringResource(R.string.stop),
                            iconRes = R.drawable.ic_symbol_stop,
                            container = scheme.errorContainer,
                            content = scheme.onErrorContainer,
                            onClick = onStop,
                            modifier = Modifier.widthIn(min = 104.dp),
                            startPadding = 15.dp,
                            endPadding = 18.dp,
                        )
                        HeroActionButton(
                            text = stringResource(R.string.home_run_all_tests),
                            iconRes = R.drawable.ic_symbol_science,
                            container = scheme.primary.copy(alpha = 0.13f),
                            content = scheme.primary,
                            ring = scheme.primary.copy(alpha = 0.24f),
                            onClick = onRunAllTests,
                            enabled = running,
                            fontSize = 13.sp,
                            horizontalPadding = 10.dp,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    HeroState.STOPPED, HeroState.ERROR -> {
                        HeroActionButton(
                            text = stringResource(R.string.start),
                            iconRes = R.drawable.ic_symbol_play_arrow,
                            container = scheme.primary,
                            content = scheme.onPrimary,
                            onClick = onStart,
                            modifier = Modifier.weight(1f),
                        )
                        HeroActionButton(
                            text = stringResource(R.string.home_run_all_tests),
                            iconRes = R.drawable.ic_symbol_science,
                            container = scheme.surfaceContainerHighest,
                            content = scheme.onSurfaceVariant,
                            onClick = {},
                            enabled = false,
                            fontSize = 13.sp,
                            horizontalPadding = 10.dp,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

/** Status pill on the plate: colors follow the hero state; spinner while starting. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun HeroPill(
    state: HeroState,
    plate: Color,
    ink: Color,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val success = LocalSuccessRoles.current
    val isError = state == HeroState.ERROR
    val bg by animateColorAsState(
        targetValue = if (isError) mixSrgb(plate, ink, 0.12f) else scheme.surfaceContainerLowest,
        animationSpec = tween(300),
        label = "heroPillBg",
    )
    val fg by animateColorAsState(
        targetValue = when (state) {
            HeroState.ERROR -> ink
            HeroState.STOPPED -> scheme.onSurfaceVariant
            else -> scheme.onSurface
        },
        animationSpec = tween(300),
        label = "heroPillFg",
    )
    val ring by animateColorAsState(
        targetValue = if (isError) ink.copy(alpha = 0.18f) else ink.copy(alpha = 0.08f),
        animationSpec = tween(300),
        label = "heroPillRing",
    )
    val text = when (state) {
        HeroState.RUNNING -> stringResource(R.string.home_server_running)
        HeroState.STOPPED -> stringResource(R.string.server_state_stopped)
        HeroState.STARTING -> stringResource(R.string.server_state_starting)
        HeroState.ERROR -> stringResource(R.string.home_server_error_pill)
    }
    Row(
        modifier = modifier
            .height(34.dp)
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, ring, CircleShape)
            .padding(start = 11.dp, end = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Box(modifier = Modifier.size(9.dp), contentAlignment = Alignment.Center) {
            when (state) {
                HeroState.RUNNING -> Box(
                    modifier = Modifier
                        .size(8.dp)
                        .drawBehind {
                            drawCircle(
                                color = success.successDot,
                                radius = size.minDimension / 2f + 3.dp.toPx(),
                                alpha = 0.24f,
                            )
                            drawCircle(color = success.successDot)
                        },
                )
                HeroState.STOPPED -> Box(
                    modifier = Modifier
                        .size(8.dp)
                        .border(1.8.dp, scheme.outline, CircleShape),
                )
                HeroState.STARTING -> CircularWavyProgressIndicator(
                    modifier = Modifier.size(9.dp),
                    color = scheme.onSurface,
                    trackColor = scheme.onSurface.copy(alpha = 0.22f),
                )
                HeroState.ERROR -> Box(
                    modifier = Modifier
                        .size(8.dp)
                        .drawBehind {
                            drawCircle(
                                color = scheme.error,
                                radius = size.minDimension / 2f + 3.dp.toPx(),
                                alpha = 0.22f,
                            )
                            drawCircle(color = scheme.error)
                        },
                )
            }
        }
        Text(
            text = text,
            color = fg,
            fontSize = 12.5.sp,
            lineHeight = 12.5.sp,
            fontWeight = FontWeight(640),
            letterSpacing = (-0.01f).em,
            maxLines = 1,
            softWrap = false,
        )
    }
}

/** Copyable address chip on the plate; flips to the success state for 1.7 s after copying. */
@Composable
private fun IpCopyChip(
    address: String,
    ink: Color,
    onCopy: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val success = LocalSuccessRoles.current
    val interaction = remember { MutableInteractionSource() }
    var copies by remember { mutableIntStateOf(0) }
    var copied by remember { mutableStateOf(false) }
    LaunchedEffect(copies) {
        if (copies > 0) {
            copied = true
            delay(1700L)
            copied = false
        }
    }
    val copyLabel = stringResource(R.string.home_copy_address)
    val bg by animateColorAsState(
        targetValue = if (copied) success.successContainer else ink.copy(alpha = 0.10f),
        animationSpec = tween(250),
        label = "ipChipBg",
    )
    val fg by animateColorAsState(
        targetValue = if (copied) success.onSuccessContainer else ink,
        animationSpec = tween(250),
        label = "ipChipFg",
    )
    val ring by animateColorAsState(
        targetValue = if (copied) success.successDot.copy(alpha = 0.55f) else ink.copy(alpha = 0.16f),
        animationSpec = tween(250),
        label = "ipChipRing",
    )
    val circleBg by animateColorAsState(
        targetValue = if (copied) success.successDot else ink.copy(alpha = 0.16f),
        animationSpec = tween(250),
        label = "ipChipCircleBg",
    )
    val circleFg by animateColorAsState(
        targetValue = if (copied) scheme.surfaceContainerLowest else ink,
        animationSpec = tween(250),
        label = "ipChipCircleFg",
    )
    val circleScale by animateFloatAsState(
        targetValue = if (copied) 1.06f else 1f,
        animationSpec = tween(200),
        label = "ipChipCircleScale",
    )
    Row(
        modifier = modifier
            .pressSquish(interaction)
            .height(34.dp)
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, ring, CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClickLabel = copyLabel,
                role = Role.Button,
                onClick = {
                    copies++
                    onCopy()
                },
            )
            .padding(start = 11.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(
            text = address,
            color = fg,
            style = MaterialTheme.typography.bodySmall.copy(
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                lineHeight = 11.sp,
                fontWeight = FontWeight(650),
                letterSpacing = 0.01.em,
                fontFeatureSettings = "tnum",
            ),
            maxLines = 1,
            softWrap = false,
        )
        Box(
            modifier = Modifier
                .graphicsLayer {
                    scaleX = circleScale
                    scaleY = circleScale
                }
                .size(26.dp)
                .clip(CircleShape)
                .background(circleBg),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(if (copied) R.drawable.ic_symbol_check else R.drawable.ic_symbol_content_copy),
                contentDescription = null,
                tint = circleFg,
                modifier = Modifier.size(13.dp),
            )
        }
    }
}

/** Three concentric rings + center dot of the plate; they ping outward while starting. */
@Composable
private fun HeroDeco(
    ink: Color,
    starting: Boolean,
    modifier: Modifier = Modifier,
) {
    if (starting) {
        val transition = rememberInfiniteTransition(label = "heroPing")
        val progress = List(3) { index ->
            transition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(1900, easing = HeroPingEasing),
                    repeatMode = RepeatMode.Restart,
                    initialStartOffset = StartOffset(index * 280),
                ),
                label = "heroPing$index",
            )
        }
        Canvas(modifier = modifier) {
            val stroke = 1.6.dp.toPx()
            val base = size.minDimension / 2f - stroke / 2f
            val insets = floatArrayOf(0f, 21.dp.toPx(), 42.dp.toPx())
            for (i in 0 until 3) {
                val t = progress[i].value
                val scale = 0.7f + (1.24f - 0.7f) * t
                val radius = (base - insets[i]) * scale
                if (radius > 0f) {
                    drawCircle(color = ink.copy(alpha = 0.42f * (1f - t)), radius = radius, style = Stroke(width = stroke))
                }
            }
            drawCircle(color = ink.copy(alpha = 0.24f), radius = 4.dp.toPx())
        }
    } else {
        Canvas(modifier = modifier) {
            val stroke = 1.6.dp.toPx()
            val base = size.minDimension / 2f - stroke / 2f
            val insets = floatArrayOf(0f, 21.dp.toPx(), 42.dp.toPx())
            val alphas = floatArrayOf(0.22f, 0.12f, 0.07f)
            for (i in 0 until 3) {
                drawCircle(color = ink.copy(alpha = alphas[i]), radius = base - insets[i], style = Stroke(width = stroke))
            }
            drawCircle(color = ink.copy(alpha = 0.24f), radius = 4.dp.toPx())
        }
    }
}

/** The 64 dp lowest plates holding the 54 dp brand tiles; dimmed and inert when stopped/error. */
@Composable
private fun HeroTargetPlates(
    targets: List<TargetApp>,
    ink: Color,
    enabled: Boolean,
    onOpen: (TargetApp) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val dim by animateFloatAsState(
        targetValue = if (enabled) 1f else 0.6f,
        animationSpec = tween(300),
        label = "heroTilesAlpha",
    )
    val plateShape = RoundedCornerShape(20.dp)
    Row(
        modifier = modifier.graphicsLayer { alpha = dim },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        targets.forEach { target ->
            val interaction = remember(target) { MutableInteractionSource() }
            val label = stringResource(targetOpenLabel(target))
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .pressSquish(interaction)
                    .shadow(
                        elevation = 10.dp,
                        shape = plateShape,
                        ambientColor = Color.Black.copy(alpha = 0.45f),
                        spotColor = Color.Black.copy(alpha = 0.45f),
                    )
                    .clip(plateShape)
                    .background(scheme.surfaceContainerLowest)
                    .border(1.dp, ink.copy(alpha = 0.08f), plateShape)
                    .clickable(
                        interactionSource = interaction,
                        indication = null,
                        enabled = enabled,
                        role = Role.Button,
                        onClick = { onOpen(target) },
                    )
                    .semantics { contentDescription = label },
                contentAlignment = Alignment.Center,
            ) {
                BrandTile(
                    glyph = BrandGlyph.of(target),
                    size = 54.dp,
                    cornerRadius = 16.dp,
                    topHighlight = true,
                )
            }
        }
    }
}

@StringRes
private fun targetOpenLabel(target: TargetApp): Int = when (target) {
    TargetApp.MOCHY -> R.string.target_open_mochy
    TargetApp.BITCHORD -> R.string.target_open_bitchord
    TargetApp.LASTWAVE -> R.string.target_open_lastwave
}

/** Uptime column + the request/sent well; values follow the 1 s clock while the server runs. */
@Composable
private fun HeroStats(
    stats: ServerStatsSnapshot,
    active: Boolean,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val now = rememberNow(1_000L, enabled = active)
    val uptimeStyle = MaterialTheme.typography.bodyLarge.copy(
        fontSize = 38.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.02f).em,
        fontFeatureSettings = "tnum",
    )
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
            Text(
                text = stringResource(R.string.home_stat_uptime),
                color = scheme.onSurfaceVariant,
                fontSize = 11.5.sp,
                lineHeight = 15.sp,
                fontWeight = FontWeight(560),
                maxLines = 1,
                softWrap = false,
            )
            if (active) {
                Text(
                    text = formatUptimeClock(stats.uptimeMs(now)),
                    color = scheme.onSurface,
                    style = uptimeStyle.copy(fontWeight = FontWeight(720)),
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(top = 2.dp),
                )
            } else {
                Text(
                    text = DASH,
                    color = scheme.onSurfaceVariant,
                    style = uptimeStyle.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
        Box(modifier = Modifier.weight(1f)) {
            Column(
                modifier = Modifier
                    .widthIn(max = 150.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(scheme.surfaceContainerLow)
                    .padding(horizontal = 11.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                StatWellRow(
                    label = stringResource(R.string.home_stat_requests),
                    value = if (active) stats.totalRequests.toString() else null,
                )
                StatWellRow(
                    label = stringResource(R.string.home_stat_sent),
                    value = if (active) formatBytes(stats.bytesSent) else null,
                )
            }
        }
    }
}

@Composable
private fun StatWellRow(
    label: String,
    value: String?,
) {
    val scheme = MaterialTheme.colorScheme
    val valueStyle = MaterialTheme.typography.bodyLarge.copy(
        fontSize = 20.sp,
        lineHeight = 23.sp,
        letterSpacing = (-0.015f).em,
        fontFeatureSettings = "tnum",
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            color = scheme.onSurfaceVariant,
            fontSize = 11.5.sp,
            lineHeight = 13.8.sp,
            fontWeight = FontWeight(560),
            maxLines = 1,
            softWrap = false,
            modifier = Modifier
                .weight(1f)
                .padding(end = 6.dp),
        )
        if (value != null) {
            Text(
                text = value,
                color = scheme.onSurface,
                style = valueStyle.copy(fontWeight = FontWeight(680)),
                maxLines = 1,
                softWrap = false,
            )
        } else {
            Text(
                text = DASH,
                color = scheme.onSurfaceVariant,
                style = valueStyle.copy(fontWeight = FontWeight.SemiBold),
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

/** Live "last request" ticker: pulse + label + age, then service tile, name and quality tag. */
@Composable
private fun HeroTicker(
    stats: ServerStatsSnapshot,
    accounts: Map<Service, AccountUiState>,
    running: Boolean,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val success = LocalSuccessRoles.current
    val now = rememberNow(1_000L, enabled = running)
    val last = stats.lastRequest
    val service = last?.serviceSlug?.let { Service.fromSlug(it) }
    val pulseOn = running && last != null
    val metaStyle = MaterialTheme.typography.bodySmall.copy(
        fontSize = 11.5.sp,
        lineHeight = 13.8.sp,
        fontFeatureSettings = "tnum",
    )
    Column(
        modifier = modifier
            .heightIn(min = 60.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(scheme.surfaceContainerLow)
            .padding(start = 12.dp, end = 12.dp, top = 9.dp, bottom = 10.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            TickerPulse(on = pulseOn, dot = success.successDot, off = scheme.outline)
            Text(
                text = lastRequestLabel(),
                color = scheme.onSurfaceVariant,
                fontSize = 11.5.sp,
                lineHeight = 13.8.sp,
                fontWeight = FontWeight(600),
                maxLines = 1,
                softWrap = false,
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = if (last != null) {
                    relativeTimeLabel(last.at, now)
                } else {
                    stringResource(R.string.service_detail_no_activity)
                },
                color = scheme.onSurfaceVariant.copy(alpha = 0.9f),
                style = metaStyle.copy(fontWeight = FontWeight(520)),
                maxLines = 1,
                softWrap = false,
            )
        }
        if (service != null) {
            val delivered = stats.lastDelivered[service]
            val qtag = bestQualityTag(
                delivered?.label(),
                (accounts[service] as? AccountUiState.SignedIn)?.qualitySummary,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                MiniBrandTile(glyph = BrandGlyph.of(service), size = 20.dp)
                Text(
                    text = service.brandName,
                    color = scheme.onSurface,
                    fontSize = 13.sp,
                    lineHeight = 15.6.sp,
                    fontWeight = FontWeight(700),
                    letterSpacing = (-0.015f).em,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (qtag != null) {
                    Text(
                        text = "\u00b7",
                        color = scheme.onSurface.copy(alpha = 0.45f),
                        fontSize = 13.sp,
                        lineHeight = 15.6.sp,
                        fontWeight = FontWeight(700),
                    )
                    QualityQTag(
                        tag = qtag,
                        color = scheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        waveWidth = 14.dp,
                        waveHeight = 8.dp,
                        atmosWidth = 12.5.dp,
                        atmosHeight = 8.5.dp,
                        gap = 3.dp,
                        fontWeight = 560,
                    )
                }
            }
        }
    }
}

/** Row-1 label of the ticker, derived from the existing "Last request: …" diagnostics string. */
@Composable
private fun lastRequestLabel(): String =
    stringResource(R.string.diagnostics_stats_last_request, "", "", 0).substringBefore(':').trim()

/** Best quality tag among the given summaries (Hi-Res > Lossless > Dolby Atmos > other). */
private fun bestQualityTag(vararg summaries: String?): QualityTag? {
    for (summary in summaries) {
        val tags = qualityTags(summary)
        if (tags.isNotEmpty()) return tags.minByOrNull { QUALITY_RANK.indexOf(it.glyph) }
    }
    return null
}

/** 6 dp ticker pulse dot: pulsing green while active, flat outline dot otherwise. */
@Composable
private fun TickerPulse(
    on: Boolean,
    dot: Color,
    off: Color,
) {
    if (on) {
        val transition = rememberInfiniteTransition(label = "tickerPulse")
        val t by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(2000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "tickerPulseT",
        )
        Canvas(modifier = Modifier.size(6.dp)) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val ramp = (t / 0.7f).coerceAtMost(1f)
            val spread = 5.dp.toPx() * ramp
            drawCircle(
                color = dot,
                radius = 3.dp.toPx() + spread,
                center = center,
                alpha = 0.55f * (1f - ramp),
            )
            drawCircle(color = dot, radius = 3.dp.toPx(), center = center)
        }
    } else {
        Canvas(modifier = Modifier.size(6.dp)) {
            drawCircle(color = off, radius = 3.dp.toPx())
        }
    }
}

/** 52 dp pill action of the hero console (Stop/Start primary or tonal test button). */
@Composable
private fun HeroActionButton(
    text: String,
    @DrawableRes iconRes: Int,
    container: Color,
    content: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    ring: Color? = null,
    enabled: Boolean = true,
    fontSize: TextUnit = 13.5.sp,
    horizontalPadding: Dp = 14.dp,
    startPadding: Dp = horizontalPadding,
    endPadding: Dp = horizontalPadding,
) {
    val interaction = remember { MutableInteractionSource() }
    val base = modifier
        .pressSquish(interaction)
        .graphicsLayer { alpha = if (enabled) 1f else 0.38f }
        .height(52.dp)
        .clip(CircleShape)
        .background(container)
    val shaped = if (ring != null) base.border(1.dp, ring, CircleShape) else base
    Row(
        modifier = shaped
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(start = startPadding, end = endPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = content,
            modifier = Modifier.size(17.dp),
        )
        Text(
            text = text,
            color = content,
            fontSize = fontSize,
            lineHeight = fontSize,
            fontWeight = FontWeight(660),
            letterSpacing = (-0.01f).em,
            maxLines = 1,
            softWrap = false,
        )
    }
}

private val NOTE_PREFIX = Regex("^(#{1,6}\\s+|[-*\\u2022]\\s+|\\d+[.)]\\s+)")
private val NOTE_MARKUP = Regex("\\*\\*|__|`")

/** First three release-note lines, stripped of markdown headings, bullets and bold markers. */
private fun updateNoteLines(notes: String): List<String> =
    notes.lineSequence()
        .map { it.trim() }
        .filter { it.isNotEmpty() && !it.startsWith("#") }
        .map { it.replace(NOTE_PREFIX, "").replace(NOTE_MARKUP, "").trim() }
        .filter { it.isNotEmpty() }
        .take(3)
        .toList()

/**
 * Two-tone update sheet (H7): the header plate colour follows the update state, below it the
 * release-notes card with the "What's new" link, the striped progress block while downloading,
 * the ready/failed description and the 56 dp main action over the 48 dp tonal sub buttons.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeUpdateSheet(
    model: HomeUpdateCardModel,
    notes: String,
    htmlUrl: String?,
    canInstall: Boolean,
    onDownload: () -> Unit,
    onCancel: () -> Unit,
    onInstall: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenLink: (String) -> Unit,
    onLater: () -> Unit,
    onDetails: () -> Unit,
    onDismiss: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val kind = model.kind
    val title = when (kind) {
        HomeUpdateKind.AVAILABLE -> stringResource(R.string.home_update_available_title, model.version)
        HomeUpdateKind.DOWNLOADING -> stringResource(R.string.home_update_downloading_title, model.version)
        HomeUpdateKind.DOWNLOADED -> stringResource(R.string.home_update_downloaded_title, model.version)
        HomeUpdateKind.FAILED -> stringResource(R.string.home_update_failed_title, model.version)
    }
    val subtitle = if (model.sizeBytes > 0L) {
        stringResource(
            R.string.updates_version_transition,
            QtideVersion.MANIFEST,
            model.version,
            formatBytes(model.sizeBytes),
        )
    } else {
        stringResource(
            R.string.updates_available_support_no_size,
            QtideVersion.MANIFEST,
            model.version,
        )
    }
    val headBg by animateColorAsState(
        targetValue = when (kind) {
            HomeUpdateKind.AVAILABLE, HomeUpdateKind.FAILED -> scheme.primaryContainer
            HomeUpdateKind.DOWNLOADING -> scheme.surfaceContainerHighest
            HomeUpdateKind.DOWNLOADED -> scheme.secondaryContainer
        },
        animationSpec = tween(320),
        label = "updateHeadBg",
    )
    val headContent by animateColorAsState(
        targetValue = when (kind) {
            HomeUpdateKind.AVAILABLE, HomeUpdateKind.FAILED -> scheme.onPrimaryContainer
            HomeUpdateKind.DOWNLOADING -> scheme.onSurface
            HomeUpdateKind.DOWNLOADED -> scheme.onSecondaryContainer
        },
        animationSpec = tween(320),
        label = "updateHeadContent",
    )
    val headElevation by animateDpAsState(
        targetValue = if (kind == HomeUpdateKind.DOWNLOADING) 12.dp else 0.dp,
        animationSpec = tween(320),
        label = "updateHeadElevation",
    )
    val headShape = RoundedCornerShape(topStart = 36.dp, topEnd = 36.dp, bottomEnd = 24.dp, bottomStart = 8.dp)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = scheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 36.dp, topEnd = 36.dp),
        dragHandle = null,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(
                        elevation = headElevation,
                        shape = headShape,
                        clip = false,
                        ambientColor = Color.Black.copy(alpha = 0.5f),
                        spotColor = Color.Black.copy(alpha = 0.5f),
                    )
                    .clip(headShape)
                    .background(headBg),
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_quality_lossless),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(headContent.copy(alpha = 0.1f)),
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .offset(x = 6.dp)
                        .size(width = 138.dp, height = 64.dp),
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 18.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .size(width = 32.dp, height = 4.dp)
                            .clip(RoundedCornerShape(99.dp))
                            .background(headContent.copy(alpha = 0.30f)),
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        QtideAppIcon(size = 56.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = title,
                                color = headContent,
                                fontSize = 21.sp,
                                lineHeight = 24.sp,
                                fontWeight = FontWeight(720),
                                letterSpacing = (-0.02f).em,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = subtitle,
                                color = headContent.copy(alpha = 0.78f),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 12.5.sp,
                                    lineHeight = 16.3.sp,
                                    fontWeight = FontWeight(500),
                                    fontFeatureSettings = "tnum",
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 2.dp),
                            )
                        }
                    }
                }
            }

            if (kind == HomeUpdateKind.AVAILABLE || kind == HomeUpdateKind.FAILED) {
                UpdateNotesCard(
                    notes = notes,
                    onOpenLink = { if (!htmlUrl.isNullOrBlank()) onOpenLink(htmlUrl) else onDetails() },
                )
            }

            if (kind == HomeUpdateKind.DOWNLOADING) {
                val fraction = if (model.totalBytes > 0L) {
                    (model.bytesRead.toFloat() / model.totalBytes.toFloat()).coerceIn(0f, 1f)
                } else {
                    0f
                }
                val percent = (fraction * 100f).roundToInt()
                val bytesText = if (model.totalBytes > 0L) {
                    stringResource(R.string.updates_progress_bytes, formatBytes(model.bytesRead), formatBytes(model.totalBytes))
                } else {
                    stringResource(R.string.updates_progress_downloaded, formatBytes(model.bytesRead))
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 14.dp),
                ) {
                    val trackShape = RoundedCornerShape(99.dp)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp)
                            .clip(trackShape)
                            .background(scheme.surfaceContainerHighest)
                            .border(1.dp, scheme.onSurface.copy(alpha = 0.05f), trackShape),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fraction)
                                .fillMaxHeight()
                                .clip(trackShape),
                        ) {
                            StripedProgressFill(modifier = Modifier.matchParentSize())
                        }
                    }
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = scheme.onSurface, fontWeight = FontWeight(650))) {
                                append(stringResource(R.string.updates_progress_percent, percent))
                            }
                            append(" \u00b7 ")
                            append(bytesText)
                        },
                        color = scheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.sp,
                            lineHeight = 16.2.sp,
                            fontWeight = FontWeight(500),
                            fontFeatureSettings = "tnum",
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 7.dp),
                    )
                }
            }

            val descRes = when (kind) {
                HomeUpdateKind.DOWNLOADED -> if (canInstall) R.string.updates_ready else R.string.updates_install_permission
                HomeUpdateKind.FAILED -> R.string.updates_status_download_failed
                else -> null
            }
            if (descRes != null) {
                Text(
                    text = stringResource(descRes),
                    color = if (kind == HomeUpdateKind.FAILED) scheme.error else scheme.onSurfaceVariant,
                    fontSize = 12.5.sp,
                    lineHeight = 19.4.sp,
                    modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 14.dp),
                )
            }

            val mainText: String
            val mainIcon: Int
            val mainAction: () -> Unit
            when (kind) {
                HomeUpdateKind.AVAILABLE -> {
                    mainText = stringResource(R.string.updates_action_download)
                    mainIcon = R.drawable.ic_symbol_download
                    mainAction = onDownload
                }
                HomeUpdateKind.DOWNLOADING -> {
                    mainText = stringResource(R.string.updates_action_cancel)
                    mainIcon = R.drawable.ic_symbol_close
                    mainAction = onCancel
                }
                HomeUpdateKind.DOWNLOADED -> if (canInstall) {
                    mainText = stringResource(R.string.updates_action_install)
                    mainIcon = R.drawable.ic_symbol_download
                    mainAction = onInstall
                } else {
                    mainText = stringResource(R.string.updates_open_settings)
                    mainIcon = R.drawable.ic_symbol_settings
                    mainAction = onOpenSettings
                }
                HomeUpdateKind.FAILED -> {
                    mainText = stringResource(R.string.updates_action_retry)
                    mainIcon = R.drawable.ic_symbol_refresh
                    mainAction = onDownload
                }
            }
            UpdateMainButton(
                text = mainText,
                iconRes = mainIcon,
                onClick = mainAction,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 14.dp),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                UpdateSubButton(
                    text = stringResource(R.string.home_update_details),
                    onClick = onDetails,
                    modifier = Modifier.weight(1f),
                )
                if (kind == HomeUpdateKind.AVAILABLE || kind == HomeUpdateKind.FAILED) {
                    UpdateSubButton(
                        text = stringResource(R.string.home_update_later),
                        onClick = onLater,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

/** Lowest-surface release-notes card with the "What's new" link and up to three note lines. */
@Composable
private fun UpdateNotesCard(
    notes: String,
    onOpenLink: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(20.dp)
    val interaction = remember { MutableInteractionSource() }
    val lines = remember(notes) { updateNoteLines(notes) }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp)
            .clip(shape)
            .background(scheme.surfaceContainerLowest)
            .border(1.dp, scheme.onSurface.copy(alpha = 0.04f), shape)
            .padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 13.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Row(
                modifier = Modifier
                    .pressSquish(interaction)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(
                        interactionSource = interaction,
                        indication = null,
                        role = Role.Button,
                        onClick = onOpenLink,
                    )
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = stringResource(R.string.updates_whats_new),
                    color = scheme.primary,
                    fontSize = 11.sp,
                    lineHeight = 11.sp,
                    fontWeight = FontWeight(700),
                    letterSpacing = 0.01.em,
                )
                Icon(
                    painter = painterResource(R.drawable.ic_symbol_open_in_new),
                    contentDescription = null,
                    tint = scheme.primary,
                    modifier = Modifier.size(11.dp),
                )
            }
        }
        Spacer(Modifier.height(7.dp))
        if (lines.isEmpty()) {
            Text(
                text = stringResource(R.string.updates_no_notes),
                color = scheme.onSurfaceVariant,
                fontSize = 12.5.sp,
                lineHeight = 18.75.sp,
            )
        } else {
            lines.forEach { line ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 3.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = 7.dp)
                            .size(4.dp)
                            .background(scheme.primary, CircleShape),
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = line,
                        color = scheme.onSurfaceVariant,
                        fontSize = 12.5.sp,
                        lineHeight = 18.75.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/** 56 dp primary action of the update sheet. */
@Composable
private fun UpdateMainButton(
    text: String,
    @DrawableRes iconRes: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .pressSquish(interaction)
            .height(56.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(scheme.primary)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = scheme.onPrimary,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = text,
            color = scheme.onPrimary,
            fontSize = 15.sp,
            lineHeight = 15.sp,
            fontWeight = FontWeight(660),
            letterSpacing = (-0.01f).em,
            maxLines = 1,
            softWrap = false,
        )
    }
}

/** 48 dp tonal sub button of the update sheet (Details / Later). */
@Composable
private fun UpdateSubButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val bg by animateColorAsState(
        targetValue = if (pressed) scheme.surfaceContainerHighest else scheme.surfaceContainerHigh,
        animationSpec = tween(160),
        label = "updateSubBg",
    )
    Box(
        modifier = modifier
            .pressSquish(interaction)
            .height(48.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(bg)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = scheme.onSurface,
            fontSize = 13.5.sp,
            lineHeight = 13.5.sp,
            fontWeight = FontWeight(640),
            letterSpacing = (-0.01f).em,
            maxLines = 1,
            softWrap = false,
        )
    }
}

/** Primary progress fill with flowing diagonal stripes (150°, 6 dp / 6 dp, 24 dp period). */
@Composable
private fun StripedProgressFill(modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val transition = rememberInfiniteTransition(label = "updateStripes")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "updateStripesPhase",
    )
    Canvas(modifier = modifier) {
        drawRect(color = scheme.primary)
        val stripe = 6.dp.toPx()
        val period = 24.dp.toPx()
        val slope = 1.7320508f
        val shift = phase * period - size.height * slope - period
        val stripeColor = scheme.onPrimary.copy(alpha = 0.24f)
        var x = shift
        while (x < size.width) {
            val drop = size.height * slope
            val path = Path().apply {
                moveTo(x, 0f)
                lineTo(x + stripe, 0f)
                lineTo(x + stripe + drop, size.height)
                lineTo(x + drop, size.height)
                close()
            }
            drawPath(path, color = stripeColor)
            x += period
        }
    }
}



