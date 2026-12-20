package com.qtide.app.ui.services

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.qtide.app.R
import com.qtide.app.ui.AccountUiState
import com.qtide.app.ui.components.BrandGlyph
import com.qtide.app.ui.components.BrandStageCompactCard
import com.qtide.app.ui.components.BrandStageInviteCard
import com.qtide.app.ui.components.BrandStageWideCard
import com.qtide.app.ui.components.BrandTile
import com.qtide.app.ui.components.CenteredContent
import com.qtide.app.ui.components.ConfirmDialog
import com.qtide.app.ui.components.ExpressiveTopBar
import com.qtide.app.ui.components.QualityGlyph
import com.qtide.app.ui.components.QualityQTag
import com.qtide.app.ui.components.QualityTag
import com.qtide.app.ui.components.QtideScaffold
import com.qtide.app.ui.components.QtideSnackbarHost
import com.qtide.app.ui.components.RootTopBarActions
import com.qtide.app.ui.components.ServiceCardGrid
import com.qtide.app.ui.components.ServiceUiOrder
import com.qtide.app.ui.components.StaggeredAppear
import com.qtide.app.ui.components.accountStatusLabel
import com.qtide.app.ui.components.cardLineColor
import com.qtide.app.ui.components.orderedServiceAccounts
import com.qtide.app.ui.components.qualityTags
import com.qtide.app.ui.components.relativeTimeLabel
import com.qtide.app.ui.components.rememberCopyAction
import com.qtide.app.ui.components.rememberNow
import com.qtide.app.ui.navigation.FloatingNavBar
import com.qtide.app.ui.navigation.RootTab
import com.qtide.core.model.Service
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val FILTER_ALL = 0
private const val FILTER_CONNECTED = 1

/** Rank of the quality words, best first (mirrors `qualityTags`). */
private val QUALITY_RANK = listOf(
    QualityGlyph.HI_RES,
    QualityGlyph.LOSSLESS,
    QualityGlyph.DOLBY_ATMOS,
    QualityGlyph.NONE,
)

/**
 * The Services root tab (v2 Brand Stage): a two-line summary with the tonal "Verify all" pill,
 * the "All / Connected" segmented filter and the Brand Stage grid (first card wide on an odd
 * count, the rest two by two). Connected cards carry the brand stage, account label, quality
 * chips and the status pill; long press opens the quick menu (verify, diagnostics, sign out).
 * Signed-out services become one-tap invite cards; with no connected account a guide card
 * lists all services with their description.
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
    val scope = rememberCoroutineScope()

    var filter by rememberSaveable { mutableIntStateOf(FILTER_ALL) }
    var menuService by remember { mutableStateOf<Service?>(null) }
    var confirmService by remember { mutableStateOf<Service?>(null) }
    var flashing by remember { mutableStateOf<Set<Service>>(emptySet()) }
    val flashTokens = remember { mutableMapOf<Service, Long>() }

    fun flash(service: Service) {
        val stamp = System.nanoTime()
        flashTokens[service] = stamp
        flashing = flashing + service
        scope.launch {
            delay(1900)
            if (flashTokens[service] == stamp) flashing = flashing - service
        }
    }

    fun verifyOne(service: Service, label: String) {
        viewModel.verify(service) { ok ->
            val message = if (ok) {
                flash(service)
                context.getString(R.string.service_detail_verify_ok, label)
            } else {
                context.getString(R.string.service_detail_verify_failed)
            }
            copyAction.showMessage(message)
        }
    }

    val accounts = remember(state.accounts) { orderedServiceAccounts(state.accounts) }
    val connected = remember(accounts) { accounts.filter { (_, account) -> account.isConnected() } }
    val connectedCount = connected.size
    val hasConnected = connectedCount > 0
    val verifyingAny = state.verifying.isNotEmpty()
    val highestQuality = remember(accounts) {
        highestQualityTag(connected.map { (_, account) -> account })
    }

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
                ServicesSummary(
                    connectedCount = connectedCount,
                    totalCount = Service.entries.size,
                    highestQuality = highestQuality,
                    verifyEnabled = hasConnected && !verifyingAny,
                    verifying = verifyingAny,
                    onVerifyAll = {
                        viewModel.verifyAll { _, failed ->
                            val snapshot = viewModel.state.value.accounts
                            Service.entries.forEach { service ->
                                if (snapshot[service] is AccountUiState.SignedIn) flash(service)
                            }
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
                )
            }

            Spacer(Modifier.height(10.dp))

            StaggeredAppear(index = 1) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ServiceFilterSegments(
                        selected = filter,
                        allCount = Service.entries.size,
                        connectedCount = connectedCount,
                        onSelect = { filter = it },
                    )
                    if (!hasConnected) {
                        ServiceGuideCard(onSignIn = onSignIn)
                    } else {
                        val items = if (filter == FILTER_CONNECTED) connected else accounts
                        ServiceCardGrid(
                            items = items,
                            wideCard = { (service, account) ->
                                BrandServiceCard(
                                    service = service,
                                    account = account,
                                    wide = true,
                                    lastCheckAt = state.lastCheckAt[service],
                                    now = now,
                                    verifying = service in state.verifying,
                                    flashing = service in flashing,
                                    onClick = { onOpenService(service) },
                                    onSignIn = { onSignIn(service) },
                                    onLongClick = { menuService = service },
                                )
                            },
                            compactCard = { (service, account) ->
                                BrandServiceCard(
                                    service = service,
                                    account = account,
                                    wide = false,
                                    lastCheckAt = state.lastCheckAt[service],
                                    now = now,
                                    verifying = service in state.verifying,
                                    flashing = service in flashing,
                                    onClick = { onOpenService(service) },
                                    onSignIn = { onSignIn(service) },
                                    onLongClick = { menuService = service },
                                )
                            },
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }

    val menu = menuService
    if (menu != null) {
        val menuAccount = state.accounts[menu] as? AccountUiState.SignedIn
        if (menuAccount != null) {
            ServiceQuickMenuSheet(
                service = menu,
                account = menuAccount,
                onVerify = {
                    menuService = null
                    verifyOne(menu, menuAccount.label)
                },
                onDiagnostics = {
                    menuService = null
                    onOpenDiagnostics()
                },
                onSignOut = {
                    menuService = null
                    confirmService = menu
                },
                onDismiss = { menuService = null },
            )
        }
    }

    val confirm = confirmService
    if (confirm != null) {
        ConfirmDialog(
            title = stringResource(R.string.account_remove_title),
            text = stringResource(R.string.account_remove_text, confirm.brandName),
            confirmLabel = stringResource(R.string.home_remove_account),
            onConfirm = {
                confirmService = null
                flashing = flashing - confirm
                viewModel.clearAccount(confirm)
            },
            onDismiss = { confirmService = null },
        )
    }
}

/** Best quality word among the connected accounts (Hi-Res > Lossless > Dolby Atmos > MP3). */
private fun highestQualityTag(accounts: List<AccountUiState>): QualityTag? =
    accounts.asSequence()
        .filterIsInstance<AccountUiState.SignedIn>()
        .flatMap { qualityTags(it.qualitySummary).asSequence() }
        .minByOrNull { tag -> QUALITY_RANK.indexOf(tag.glyph).let { if (it < 0) QUALITY_RANK.size else it } }

/** Two-line summary: "N of M connected" + best quality tag, and the tonal verify-all pill. */
@Composable
private fun ServicesSummary(
    connectedCount: Int,
    totalCount: Int,
    highestQuality: QualityTag?,
    verifyEnabled: Boolean,
    verifying: Boolean,
    onVerifyAll: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 1.dp)
            .heightIn(min = 36.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Text(
                text = stringResource(R.string.services_summary, connectedCount, totalCount),
                color = scheme.onSurface,
                fontSize = 16.5.sp,
                lineHeight = 19.8.sp,
                fontWeight = FontWeight(710),
                letterSpacing = (-0.025f).em,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (highestQuality != null) {
                QualityQTag(
                    tag = highestQuality,
                    color = scheme.onSurface,
                    fontSize = 11.5.sp,
                    waveWidth = 13.dp,
                    waveHeight = 7.dp,
                    atmosWidth = 11.5.dp,
                    atmosHeight = 8.dp,
                    gap = 4.dp,
                    fontWeight = 640,
                )
            }
        }
        VerifyAllPill(enabled = verifyEnabled, loading = verifying, onClick = onVerifyAll)
    }
}

/** Tonal "Verify all" action: 34 dp primary-container pill with the verified icon. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun VerifyAllPill(
    enabled: Boolean,
    loading: Boolean,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.95f else 1f,
        animationSpec = tween(130),
        label = "verifyAllScale",
    )
    val content = scheme.onPrimaryContainer
    Row(
        modifier = Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .alpha(if (enabled) 1f else 0.45f)
            .height(34.dp)
            .clip(CircleShape)
            .background(scheme.primaryContainer)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(start = 9.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (loading) {
            CircularWavyProgressIndicator(
                modifier = Modifier.size(15.dp),
                color = content,
                trackColor = content.copy(alpha = 0.22f),
            )
        } else {
            Icon(
                painter = painterResource(R.drawable.ic_symbol_verified),
                contentDescription = null,
                tint = content,
                modifier = Modifier.size(16.dp),
            )
        }
        Text(
            text = stringResource(R.string.services_verify_all),
            color = content,
            fontSize = 12.sp,
            lineHeight = 12.sp,
            fontWeight = FontWeight(680),
            letterSpacing = (-0.01f).em,
            maxLines = 1,
            softWrap = false,
        )
    }
}

/** Segmented "All / Connected" filter: 40 dp container pill, the active item lifts on lowest. */
@Composable
private fun ServiceFilterSegments(
    selected: Int,
    allCount: Int,
    connectedCount: Int,
    onSelect: (Int) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(40.dp)
            .clip(CircleShape)
            .background(scheme.surfaceContainer)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        ServiceFilterItem(
            label = stringResource(R.string.logs_filter_all),
            count = allCount,
            active = selected == FILTER_ALL,
            modifier = Modifier.weight(1f),
            onClick = { onSelect(FILTER_ALL) },
        )
        ServiceFilterItem(
            label = stringResource(R.string.account_signed_in),
            count = connectedCount,
            active = selected == FILTER_CONNECTED,
            modifier = Modifier.weight(1f),
            onClick = { onSelect(FILTER_CONNECTED) },
        )
    }
}

@Composable
private fun ServiceFilterItem(
    label: String,
    count: Int,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val bg by animateColorAsState(
        targetValue = if (active) scheme.surfaceContainerLowest else Color.Transparent,
        animationSpec = tween(180),
        label = "segmentBg",
    )
    val fg by animateColorAsState(
        targetValue = if (active) scheme.onSurface else scheme.onSurfaceVariant,
        animationSpec = tween(180),
        label = "segmentFg",
    )
    val countBg by animateColorAsState(
        targetValue = if (active) scheme.primary else scheme.onSurfaceVariant.copy(alpha = 0.11f),
        animationSpec = tween(180),
        label = "segmentCountBg",
    )
    val countFg by animateColorAsState(
        targetValue = if (active) scheme.onPrimary else scheme.onSurfaceVariant,
        animationSpec = tween(180),
        label = "segmentCountFg",
    )
    val shape = CircleShape
    Box(
        modifier = modifier
            .fillMaxHeight()
            .then(
                if (active) {
                    Modifier
                        .shadow(
                            elevation = 4.dp,
                            shape = shape,
                            ambientColor = Color.Black.copy(alpha = 0.07f),
                            spotColor = Color.Black.copy(alpha = 0.20f),
                        )
                        .clip(shape)
                        .background(bg)
                        .border(1.dp, scheme.onSurface.copy(alpha = 0.06f), shape)
                } else {
                    Modifier
                        .clip(shape)
                        .background(bg)
                },
            )
            .selectable(selected = active, role = Role.Tab, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Text(
                text = label,
                color = fg,
                fontSize = 12.5.sp,
                lineHeight = 15.sp,
                fontWeight = FontWeight(660),
                letterSpacing = (-0.01f).em,
                maxLines = 1,
                softWrap = false,
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(99.dp))
                    .background(countBg)
                    .padding(horizontal = 6.dp, vertical = 3.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = count.toString(),
                    color = countFg,
                    fontSize = 10.sp,
                    lineHeight = 10.sp,
                    fontWeight = FontWeight(700),
                )
            }
        }
    }
}

/** Brand Stage card for one service: wide or compact when connected, invite when not. */
@Composable
private fun BrandServiceCard(
    service: Service,
    account: AccountUiState,
    wide: Boolean,
    lastCheckAt: Long?,
    now: Long,
    verifying: Boolean,
    flashing: Boolean,
    onClick: () -> Unit,
    onSignIn: () -> Unit,
    onLongClick: () -> Unit,
) {
    val glyph = BrandGlyph.of(service)
    val title = service.brandName
    if (!account.isConnected()) {
        BrandStageInviteCard(title = title, glyph = glyph, onClick = onSignIn)
        return
    }
    val signedIn = account as? AccountUiState.SignedIn
    if (wide) {
        BrandStageWideCard(
            title = title,
            glyph = glyph,
            account = account,
            onClick = onClick,
            supporting = signedIn?.label ?: accountStatusLabel(account),
            ago = if (signedIn != null) relativeTimeLabel(lastCheckAt, now) else null,
            qualitySummary = signedIn?.qualitySummary,
            verifying = verifying,
            verifiedFlash = flashing,
            onLongClick = onLongClick,
        )
    } else {
        BrandStageCompactCard(
            title = title,
            glyph = glyph,
            account = account,
            onClick = onClick,
            qualitySummary = signedIn?.qualitySummary,
            verifying = verifying,
            verifiedFlash = flashing,
            onLongClick = onLongClick,
        )
    }
}

/**
 * Long-press quick menu: grab handle, service head (tile, name, "account · qualities") and the
 * action list — verify account, diagnostics, sign out (error red, asks for confirmation).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ServiceQuickMenuSheet(
    service: Service,
    account: AccountUiState.SignedIn,
    onVerify: () -> Unit,
    onDiagnostics: () -> Unit,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val line = cardLineColor()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val glyph = BrandGlyph.of(service)
    val quality = qualityTags(account.qualitySummary).joinToString(", ") { it.label }
    val subtitle = listOf(account.label, quality)
        .filter { it.isNotBlank() }
        .joinToString(" \u00b7 ")
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = scheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .width(30.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(scheme.outlineVariant)
                    .align(Alignment.CenterHorizontally),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 2.dp, end = 2.dp, top = 2.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                BrandTile(glyph = glyph, size = 38.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = service.brandName,
                        color = scheme.onSurface,
                        fontSize = 15.5.sp,
                        lineHeight = 18.6.sp,
                        fontWeight = FontWeight(680),
                        letterSpacing = (-0.02f).em,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (subtitle.isNotEmpty()) {
                        Text(
                            text = subtitle,
                            color = scheme.onSurfaceVariant,
                            fontSize = 11.5.sp,
                            lineHeight = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(scheme.surfaceContainer),
            ) {
                QuickMenuRow(
                    iconRes = R.drawable.ic_symbol_verified,
                    label = stringResource(R.string.service_detail_verify),
                    onClick = onVerify,
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 13.dp)
                        .height(1.dp)
                        .background(line),
                )
                QuickMenuRow(
                    iconRes = R.drawable.ic_symbol_science,
                    label = stringResource(R.string.home_diagnostics_button),
                    onClick = onDiagnostics,
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 13.dp)
                        .height(1.dp)
                        .background(line),
                )
                QuickMenuRow(
                    iconRes = R.drawable.ic_symbol_delete,
                    label = stringResource(R.string.service_detail_sign_out),
                    destructive = true,
                    onClick = onSignOut,
                )
            }
        }
    }
}

@Composable
private fun QuickMenuRow(
    @DrawableRes iconRes: Int,
    label: String,
    onClick: () -> Unit,
    destructive: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val bg by animateColorAsState(
        targetValue = if (pressed) scheme.surfaceContainerHigh else Color.Transparent,
        animationSpec = tween(130),
        label = "menuRowBg",
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .background(bg)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 13.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(11.dp),
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = if (destructive) scheme.error else scheme.onSurfaceVariant,
            modifier = Modifier.size(19.dp),
        )
        Text(
            text = label,
            color = if (destructive) scheme.error else scheme.onSurface,
            fontSize = 13.5.sp,
            lineHeight = 17.sp,
            fontWeight = FontWeight(600),
            letterSpacing = (-0.01f).em,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Empty state when no account is connected: guide head + one-tap sign-in rows per service. */
@Composable
private fun ServiceGuideCard(onSignIn: (Service) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val line = cardLineColor()
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = stringResource(R.string.onboarding_services_title),
            color = scheme.onSurface,
            fontSize = 19.sp,
            lineHeight = 21.85.sp,
            fontWeight = FontWeight(730),
            letterSpacing = (-0.03f).em,
            modifier = Modifier.padding(start = 2.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
        )
        val shape = RoundedCornerShape(24.dp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(scheme.surfaceContainer)
                .border(1.dp, line, shape),
        ) {
            ServiceUiOrder.forEachIndexed { index, service ->
                if (index > 0) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp)
                            .height(1.dp)
                            .background(line),
                    )
                }
                GuideRow(service = service, onClick = { onSignIn(service) })
            }
        }
    }
}

@Composable
private fun GuideRow(service: Service, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val bg by animateColorAsState(
        targetValue = if (pressed) scheme.surfaceContainerHigh else Color.Transparent,
        animationSpec = tween(130),
        label = "guideRowBg",
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .background(bg)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        BrandTile(glyph = BrandGlyph.of(service), size = 34.dp)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = service.brandName,
                color = scheme.onSurface,
                fontSize = 13.5.sp,
                lineHeight = 16.9.sp,
                fontWeight = FontWeight(660),
                letterSpacing = (-0.015f).em,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(guideDescription(service)),
                color = scheme.onSurfaceVariant,
                fontSize = 11.sp,
                lineHeight = 14.3.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 1.dp),
            )
        }
        Icon(
            painter = painterResource(R.drawable.ic_symbol_chevron_right),
            contentDescription = null,
            tint = scheme.onSurfaceVariant,
            modifier = Modifier.size(17.dp),
        )
    }
}

private fun guideDescription(service: Service): Int = when (service) {
    Service.DEEZER -> R.string.onboarding_service_deezer_desc
    Service.QOBUZ -> R.string.onboarding_service_qobuz_desc
    Service.TIDAL -> R.string.onboarding_service_tidal_desc
    Service.APPLE -> R.string.onboarding_service_apple_desc
    Service.AMAZON -> R.string.onboarding_service_amazon_desc
}

private fun AccountUiState.isConnected(): Boolean =
    this is AccountUiState.SignedIn || this is AccountUiState.Checking
