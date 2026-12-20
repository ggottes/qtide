package com.qtide.app.ui.connections

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.qtide.app.R
import com.qtide.app.data.TargetApp
import com.qtide.app.data.TargetApps
import com.qtide.app.service.ServerState
import com.qtide.app.ui.AccountUiState
import com.qtide.app.ui.components.BrandGlyph
import com.qtide.app.ui.components.BrandTile
import com.qtide.app.ui.components.ButtonVariant
import com.qtide.app.ui.components.CenteredContent
import com.qtide.app.ui.components.CodeRow
import com.qtide.app.ui.components.CopyAction
import com.qtide.app.ui.components.EmphasizedCard
import com.qtide.app.ui.components.EmphasizedTone
import com.qtide.app.ui.components.ExpandableRow
import com.qtide.app.ui.components.ExpressiveTopBar
import com.qtide.app.ui.components.FullWidthButton
import com.qtide.app.ui.components.LinkCodeRow
import com.qtide.app.ui.components.PillSegmentedControl
import com.qtide.app.ui.components.QtideDivider
import com.qtide.app.ui.components.QtideScaffold
import com.qtide.app.ui.components.QtideSnackbarHost
import com.qtide.app.ui.components.RootTopBarActions
import com.qtide.app.ui.components.SectionHeader
import com.qtide.app.ui.components.ServiceCardGrid
import com.qtide.app.ui.components.ServiceCompactCard
import com.qtide.app.ui.components.ServiceUiOrder
import com.qtide.app.ui.components.ServiceWideCard
import com.qtide.app.ui.components.StaggeredAppear
import com.qtide.app.ui.components.StatusPill
import com.qtide.app.ui.components.TargetPickerSheet
import com.qtide.app.ui.components.TextActionButton
import com.qtide.app.ui.components.accountStatusLabel
import com.qtide.app.ui.components.accountTone
import com.qtide.app.ui.components.rememberCopyAction
import com.qtide.app.ui.home.HomeViewModel
import com.qtide.app.ui.navigation.FloatingNavBar
import com.qtide.app.ui.navigation.RootTab
import com.qtide.app.util.LinkFactory
import com.qtide.core.model.Service
import com.qtide.core.util.LocalHosts

/**
 * The Add-ons root tab. It leads with one wide target card: the chosen app (brand tile and
 * name), a "Change" action that opens the target picker, a segmented control when several
 * apps are selected and a full-width "Open <app>" button. Below it the signed-in services sit
 * in the same card grid as Home and Services (wide card on top, two by two underneath); tapping
 * a card opens a bottom sheet with the copyable link boxes for the chosen app (BitChord adds
 * its expandable share-code strip inside the sheet). Signed-out services are not listed. While
 * the server is stopped the sheet shows a plain "Server is stopped" info row. The guide row
 * stays at the bottom.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ConnectionsScreen(
    onOpenDiagnostics: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onSignIn: (Service) -> Unit = {},
    onSelectTab: (RootTab) -> Unit = {},
    viewModel: HomeViewModel = viewModel(),
) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsStateWithLifecycle()
    val settingsRevision by viewModel.settings.revision.collectAsStateWithLifecycle()
    val lanEnabled = remember(settingsRevision) { viewModel.settings.lanSharingEnabled }
    val lanHost = remember(settingsRevision, lanEnabled) {
        if (lanEnabled) LocalHosts.lanIpv4() ?: LinkFactory.HOST else LinkFactory.HOST
    }
    val snackbarHostState = remember { SnackbarHostState() }
    val copyAction = rememberCopyAction(snackbarHostState)
    val topBarState = rememberTopAppBarState()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(topBarState)
    var guideExpanded by rememberSaveable { mutableStateOf(false) }
    var pickerOpen by rememberSaveable { mutableStateOf(false) }
    var chosenApp by rememberSaveable { mutableStateOf<String?>(null) }
    var sheetSlug by rememberSaveable { mutableStateOf<String?>(null) }
    var scanTick by remember { mutableIntStateOf(0) }
    val installed = remember(scanTick) { TargetApps.scan(context.packageManager) }
    val selectedTargets = remember(state.selectedTargets) {
        TargetApp.entries.filter { it in state.selectedTargets }
    }
    // The chosen app; falls back to the first selected one when the choice was deselected.
    val activeTarget = selectedTargets.firstOrNull { it.name == chosenApp } ?: selectedTargets.firstOrNull()
    val activeTargets = remember(activeTarget) { listOfNotNull(activeTarget) }
    val connectedServices = remember(state.accounts) {
        ServiceUiOrder.filter { service ->
            val account = state.accounts[service]
            account is AccountUiState.SignedIn || account is AccountUiState.Checking
        }
    }
    val openFailedMsg = stringResource(R.string.connections_open_failed)
    val serverRunning = state.server is ServerState.Running
    val configuredPort = remember(settingsRevision) { viewModel.settings.port }
    val livePort = (state.server as? ServerState.Running)?.port ?: configuredPort

    LifecycleResumeEffect(Unit) {
        scanTick += 1
        onPauseOrDispose { }
    }

    fun openTarget(target: TargetApp) {
        val intent = TargetApps.opener(context.packageManager, target)
        val ok = intent != null && runCatching { context.startActivity(intent) }.isSuccess
        if (!ok) copyAction.showMessage(openFailedMsg)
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

    val sheetService = remember(sheetSlug) { sheetSlug?.let { Service.fromSlug(it) } }
    if (sheetService != null) {
        ServiceLinksSheet(
            service = sheetService,
            targets = activeTargets,
            account = state.accounts[sheetService] ?: AccountUiState.SignedOut,
            pathKey = state.pathKey,
            host = lanHost,
            port = livePort,
            serverRunning = serverRunning,
            copyAction = copyAction,
            onCopied = { viewModel.settings.connectionsOnboarded = true },
            onSignIn = {
                sheetSlug = null
                onSignIn(sheetService)
            },
            onDismiss = { sheetSlug = null },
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
        bottomBar = { FloatingNavBar(RootTab.CONNECTIONS, onSelectTab) },
        snackbarHost = { QtideSnackbarHost(snackbarHostState) },
    ) { padding ->
        CenteredContent(
            modifier = Modifier
                .padding(padding)
                .consumeWindowInsets(padding),
        ) {
            StaggeredAppear(index = 0) {
                TargetHeroCard(
                    selectedTargets = selectedTargets,
                    activeTarget = activeTarget,
                    onSelectTarget = { chosenApp = it.name },
                    onChange = { pickerOpen = true },
                    onOpen = { openTarget(it) },
                )
                SectionHeader(title = stringResource(R.string.connections_links_section))
                if (connectedServices.isEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.connections_services_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        TextActionButton(
                            text = stringResource(R.string.tab_services),
                            onClick = { onSelectTab(RootTab.SERVICES) },
                        )
                    }
                } else {
                    ServiceCardGrid(
                        items = connectedServices,
                        modifier = Modifier.padding(top = 4.dp),
                        wideCard = { service ->
                            ServiceWideCard(
                                title = service.brandName,
                                glyph = BrandGlyph.of(service),
                                account = state.accounts[service] ?: AccountUiState.SignedOut,
                                verifying = service in state.verifying,
                                onClick = { sheetSlug = service.slug },
                            )
                        },
                        compactCard = { service ->
                            ServiceCompactCard(
                                title = service.brandName,
                                glyph = BrandGlyph.of(service),
                                account = state.accounts[service] ?: AccountUiState.SignedOut,
                                verifying = service in state.verifying,
                                onClick = { sheetSlug = service.slug },
                            )
                        },
                    )
                }
            }

            StaggeredAppear(index = 1) {
                QtideDivider(modifier = Modifier.padding(top = 14.dp))
                ExpandableRow(
                    title = stringResource(R.string.connections_guide_title),
                    expanded = guideExpanded,
                    onToggle = { guideExpanded = !guideExpanded },
                    modifier = Modifier.padding(top = 6.dp),
                ) {
                    GuideSteps(targets = activeTargets)
                }
                if (activeTarget == TargetApp.BITCHORD && viewModel.settings.bitchordAuthEnabled) {
                    Text(
                        text = stringResource(R.string.connections_bitchord_auth_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp, end = 4.dp, bottom = 8.dp),
                    )
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

/**
 * Top card of the Add-ons tab: the active target app, the target picker entry, the app
 * switcher when several targets are selected and the "Open <app>" button.
 */
@Composable
private fun TargetHeroCard(
    selectedTargets: List<TargetApp>,
    activeTarget: TargetApp?,
    onSelectTarget: (TargetApp) -> Unit,
    onChange: () -> Unit,
    onOpen: (TargetApp) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    EmphasizedCard(
        tone = EmphasizedTone.HERO,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (activeTarget != null) {
                BrandTile(glyph = BrandGlyph.of(activeTarget), size = 40.dp)
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp),
                ) {
                    Text(
                        text = stringResource(R.string.connections_target_section),
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = activeTarget.label,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 20.sp,
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 25.sp,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            } else {
                Surface(
                    modifier = Modifier.size(40.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = scheme.surfaceContainerHighest,
                    contentColor = scheme.onSurfaceVariant,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(R.drawable.ic_symbol_apps),
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.connections_target_section),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            TextActionButton(
                text = stringResource(R.string.connections_targets_change),
                onClick = onChange,
            )
        }

        if (selectedTargets.isEmpty()) {
            Text(
                text = stringResource(R.string.connections_targets_empty),
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
            )
        } else {
            if (selectedTargets.size > 1) {
                PillSegmentedControl(
                    options = selectedTargets.map { it.label },
                    selectedIndex = selectedTargets.indexOf(activeTarget),
                    onSelect = { index -> selectedTargets.getOrNull(index)?.let(onSelectTarget) },
                )
            }
            activeTarget?.let { target ->
                FullWidthButton(
                    text = stringResource(openLabelRes(target)),
                    onClick = { onOpen(target) },
                    iconRes = BrandGlyph.of(target).iconRes,
                )
            }
        }
    }
}

private fun openLabelRes(target: TargetApp): Int = when (target) {
    TargetApp.MOCHY -> R.string.target_open_mochy
    TargetApp.BITCHORD -> R.string.target_open_bitchord
    TargetApp.LASTWAVE -> R.string.target_open_lastwave
}

/**
 * Bottom sheet with the copyable link boxes of one service for the chosen target app. Keeps
 * the link cards full width so the URLs stay readable; BitChord shows its share code in an
 * expandable strip inside the sheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ServiceLinksSheet(
    service: Service,
    targets: List<TargetApp>,
    account: AccountUiState,
    pathKey: String,
    host: String,
    port: Int,
    serverRunning: Boolean,
    copyAction: CopyAction,
    onCopied: () -> Unit,
    onSignIn: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val connected = account is AccountUiState.SignedIn || account is AccountUiState.Checking
    val links = remember(pathKey, service, host, port) {
        LinkFactory.serviceLinks(pathKey, service, port = port, host = host)
    }
    val linkCopiedMsg = stringResource(R.string.connections_link_copied, service.brandName)
    val shareCopiedMsg = stringResource(R.string.connections_share_code_copied, service.brandName)
    val shareLabel = stringResource(R.string.connections_bit_chord_code)
    var shareCodeOpen by remember(service) { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                BrandTile(glyph = BrandGlyph.of(service), size = 42.dp)
                Text(
                    text = service.brandName,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 25.sp,
                    ),
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                StatusPill(
                    text = accountStatusLabel(account),
                    tone = accountTone(account),
                    loading = account is AccountUiState.Checking,
                    small = true,
                )
            }
            when {
                !connected -> UnconnectedServiceBody(service = service, onSignIn = onSignIn)
                !serverRunning -> ServerStoppedRow()
                targets.isEmpty() -> ServiceBodyNote(text = stringResource(R.string.connections_targets_empty))
                else -> {
                    Text(
                        text = stringResource(R.string.connections_sheet_hint, targets.first().label),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    targets.forEach { target ->
                        val link = when (target) {
                            TargetApp.MOCHY -> links.mochy
                            TargetApp.BITCHORD -> links.bitchord
                            TargetApp.LASTWAVE -> links.lastwave
                        }
                        val copyLink = {
                            copyAction.copyWithMessage(link, linkCopiedMsg)
                            onCopied()
                        }
                        val copyLinkLabel = stringResource(R.string.connections_copy_link, target.label)
                        if (target == TargetApp.BITCHORD) {
                            BitChordLinkGroup(
                                link = link,
                                shareCode = links.shareCode,
                                shareLabel = shareLabel,
                                linkOnClickLabel = copyLinkLabel,
                                shareOnClickLabel = stringResource(R.string.connections_copy_share_code),
                                expanded = shareCodeOpen,
                                onToggle = { shareCodeOpen = !shareCodeOpen },
                                onCopyLink = copyLink,
                                onCopyShare = {
                                    copyAction.copyWithMessage(links.shareCode, shareCopiedMsg)
                                    onCopied()
                                },
                            )
                        } else {
                            LinkCodeRow(
                                value = link,
                                onCopy = copyLink,
                                leading = { BrandTile(glyph = BrandGlyph.of(target), size = 28.dp) },
                                onClickLabel = copyLinkLabel,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UnconnectedServiceBody(
    service: Service,
    onSignIn: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 2.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(R.string.connections_service_unconnected, service.brandName),
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 12.5.sp,
                lineHeight = 18.sp,
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        TextActionButton(
            text = stringResource(R.string.services_sign_in),
            onClick = onSignIn,
        )
    }
}

@Composable
private fun ServerStoppedRow() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 2.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_symbol_info),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = stringResource(R.string.connections_server_stopped_short),
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 12.5.sp,
                lineHeight = 18.sp,
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun ServiceBodyNote(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall.copy(
            fontSize = 12.5.sp,
            lineHeight = 18.sp,
        ),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 2.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
    )
}

@Composable
private fun BitChordLinkGroup(
    link: String,
    shareCode: String,
    shareLabel: String,
    linkOnClickLabel: String,
    shareOnClickLabel: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    onCopyLink: () -> Unit,
    onCopyShare: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val angle by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(220),
        label = "shareCodeChevron",
    )
    val expandedState = stringResource(R.string.expandable_state_expanded)
    val collapsedState = stringResource(R.string.expandable_state_collapsed)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(scheme.surfaceContainer),
    ) {
        LinkCodeRow(
            value = link,
            onCopy = onCopyLink,
            leading = { BrandTile(glyph = BrandGlyph.BITCHORD, size = 28.dp) },
            onClickLabel = linkOnClickLabel,
            flat = true,
        )
        QtideDivider()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .semantics { stateDescription = if (expanded) expandedState else collapsedState }
                .clickable(role = Role.Button, onClick = onToggle)
                .padding(start = 14.dp, end = 10.dp, top = 2.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = shareLabel,
                modifier = Modifier.weight(1f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                lineHeight = 16.sp,
                color = if (expanded) scheme.onSurface else scheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Icon(
                painter = painterResource(R.drawable.ic_symbol_keyboard_arrow_down),
                contentDescription = null,
                tint = scheme.onSurfaceVariant,
                modifier = Modifier
                    .size(18.dp)
                    .rotate(angle),
            )
        }
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(tween(220)) + fadeIn(tween(220)),
            exit = shrinkVertically(tween(200)) + fadeOut(tween(160)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 6.dp, end = 5.dp, top = 2.dp, bottom = 6.dp),
            ) {
                CodeRow(
                    value = shareCode,
                    onCopy = onCopyShare,
                    onClickLabel = shareOnClickLabel,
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
