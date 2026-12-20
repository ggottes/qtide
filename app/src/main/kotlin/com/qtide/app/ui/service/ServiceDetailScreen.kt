package com.qtide.app.ui.service

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.qtide.app.AppContainer
import com.qtide.app.R
import com.qtide.app.data.StoredAccount
import com.qtide.app.ui.AccountUiState
import com.qtide.app.ui.components.BrandGlyph
import com.qtide.app.ui.components.BrandPillPhase
import com.qtide.app.ui.components.BrandPressEasing
import com.qtide.app.ui.components.BrandTile
import com.qtide.app.ui.components.CenteredContent
import com.qtide.app.ui.components.ConfirmDialog
import com.qtide.app.ui.components.ExpressiveTopBar
import com.qtide.app.ui.components.GhostLetter
import com.qtide.app.ui.components.QtideScaffold
import com.qtide.app.ui.components.QtideSnackbarHost
import com.qtide.app.ui.components.QualityGlyph
import com.qtide.app.ui.components.QualityGlyphIcon
import com.qtide.app.ui.components.QualityTag
import com.qtide.app.ui.components.StaggeredAppear
import com.qtide.app.ui.components.accountStatusLabel
import com.qtide.app.ui.components.accountTone
import com.qtide.app.ui.components.brandPillPhase
import com.qtide.app.ui.components.brandRolesOf
import com.qtide.app.ui.components.cardLineColor
import com.qtide.app.ui.components.pressSquish
import com.qtide.app.ui.components.qualityTags
import com.qtide.app.ui.components.rememberCopyAction
import com.qtide.app.ui.components.rememberNow
import com.qtide.app.ui.components.relativeTimeLabel
import com.qtide.app.ui.components.statusColors
import com.qtide.app.ui.home.HomeViewModel
import com.qtide.app.ui.theme.BrandRoles
import com.qtide.app.ui.theme.LocalQtideDark
import com.qtide.core.model.Service
import kotlinx.coroutines.delay

private const val DASH = "\u2014"

/**
 * Service detail (the account check centre, v2 "Cover + Interleaved Page"). The brand cover
 * carries the ghost letter, the 56 dp tile, the service name over the full account label and
 * the meta row with the last check + status pill. An info sheet overlaps the cover's bottom
 * edge: bento Plan/Country tiles and the role-coloured quality chips. Below it the boxless
 * actions (primary Verify + red outline Sign out, or the problem note + full-width Sign in)
 * and the pill accordions (quality explainer, recent activity, Apple devices link, diagnostics
 * link). A stored account is kept visible while re-checking or after a transient error.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ServiceDetailScreen(
    service: Service,
    onBack: () -> Unit,
    onSignIn: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    onOpenAppleDevices: () -> Unit = {},
    viewModel: HomeViewModel = viewModel(),
) {
    val context = LocalContext.current
    val container = remember { AppContainer.from(context) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val logEntries by container.log.entries.collectAsStateWithLifecycle()
    val account = state.accounts[service] ?: AccountUiState.SignedOut
    val stored = viewModel.settings.storedAccount(service)
    val snackbarHostState = remember { SnackbarHostState() }
    val copyAction = rememberCopyAction(snackbarHostState)
    val now = rememberNow()
    var confirmRemove by rememberSaveable { mutableStateOf(false) }
    var openAccordion by rememberSaveable { mutableIntStateOf(-1) }
    var verifyFlashToken by remember { mutableIntStateOf(0) }
    var verifiedFlash by remember { mutableStateOf(false) }
    val topBarState = rememberTopAppBarState()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(topBarState)

    // Verify flash: the cover pill swaps its dot for a tick for 1.9 s after a successful check.
    LaunchedEffect(verifyFlashToken) {
        if (verifyFlashToken > 0) {
            verifiedFlash = true
            delay(1900L)
            verifiedFlash = false
        }
    }

    val verifying = account is AccountUiState.Checking || service in state.verifying
    // Keep the stored account visible while it is re-checking, needs re-auth or the last check
    // failed, so Sign out and the account sheet never disappear on a transient error.
    val signedDetails: StoredAccount? = when (account) {
        is AccountUiState.SignedIn -> StoredAccount(
            label = account.label,
            plan = account.plan,
            country = account.country,
            qualitySummary = account.qualitySummary,
        )
        else -> stored
    }
    val problemMessage: String? = when (account) {
        is AccountUiState.NeedsReauth -> account.message
        is AccountUiState.Error -> stringResource(R.string.account_error, account.message)
        else -> null
    }
    val displayLabel = signedDetails?.label
    val verifyOkMsg = stringResource(R.string.service_detail_verify_ok, stored?.label ?: service.brandName)
    val verifyFailedMsg = stringResource(R.string.service_detail_verify_failed)
    val lastCheck = if (signedDetails != null) {
        stringResource(
            R.string.services_last_check,
            relativeTimeLabel(state.lastCheckAt[service], now),
        )
    } else {
        null
    }
    val lastRequests = remember(logEntries, service) {
        logEntries
            .filter { it.tag == "http" && requestTargetsService(it.message, service) }
            .takeLast(5)
            .reversed()
            .map { it.format() }
    }

    QtideScaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            ExpressiveTopBar(
                title = service.brandName,
                onBack = onBack,
                scrollBehavior = scrollBehavior,
            )
        },
        snackbarHost = { QtideSnackbarHost(snackbarHostState) },
    ) { padding ->
        CenteredContent(
            modifier = Modifier
                .padding(padding)
                .consumeWindowInsets(padding),
        ) {
            StaggeredAppear(index = 0) {
                DetailCover(
                    service = service,
                    account = account,
                    label = displayLabel,
                    lastCheck = lastCheck,
                    verifying = verifying,
                    verifiedFlash = verifiedFlash,
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(y = if (signedDetails != null) (-24).dp else 0.dp)
                    .padding(top = if (signedDetails != null) 0.dp else 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (signedDetails != null) {
                    StaggeredAppear(
                        index = 1,
                        modifier = Modifier.padding(horizontal = 6.dp),
                    ) {
                        DetailSheet(details = signedDetails)
                    }
                }
                StaggeredAppear(index = 2) {
                    DetailActions(
                        stored = signedDetails != null,
                        problemMessage = problemMessage,
                        isError = account is AccountUiState.Error,
                        signedOutNote = stringResource(R.string.sign_in_to_use, service.brandName),
                        verifying = verifying,
                        onVerify = {
                            viewModel.verify(service) { ok ->
                                copyAction.showMessage(if (ok) verifyOkMsg else verifyFailedMsg)
                                if (ok) verifyFlashToken++
                            }
                        },
                        onSignIn = onSignIn,
                        onSignOut = { confirmRemove = true },
                    )
                }
                StaggeredAppear(index = 3) {
                    DetailPills(
                        service = service,
                        openAccordion = openAccordion,
                        onAccordionChange = { openAccordion = it },
                        showActivity = signedDetails != null,
                        lastRequests = lastRequests,
                        onOpenDiagnostics = onOpenDiagnostics,
                        onOpenAppleDevices = onOpenAppleDevices,
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    if (confirmRemove) {
        ConfirmDialog(
            title = stringResource(R.string.account_remove_title),
            text = stringResource(R.string.account_remove_text, service.brandName),
            confirmLabel = stringResource(R.string.home_remove_account),
            onConfirm = {
                confirmRemove = false
                viewModel.clearAccount(service)
            },
            onDismiss = { confirmRemove = false },
        )
    }
}

/**
 * Brand cover of the page: service wash with the 150° brand wash in the bottom-left corner,
 * the giant ghost letter top right, the 56 dp tile with its white hairline ring, the service
 * name over the account label and the meta row (last check + status pill).
 */
@Composable
private fun DetailCover(
    service: Service,
    account: AccountUiState,
    label: String?,
    lastCheck: String?,
    verifying: Boolean,
    verifiedFlash: Boolean,
) {
    val scheme = MaterialTheme.colorScheme
    val dark = LocalQtideDark.current
    val glyph = BrandGlyph.of(service)
    val roles = brandRolesOf(glyph)
    val shape = RoundedCornerShape(36.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(roles.wash)
            .drawBehind {
                drawRect(
                    Brush.linearGradient(
                        0f to Color.Transparent,
                        0.42f to Color.Transparent,
                        1f to roles.brand.copy(alpha = 0.16f),
                        start = Offset(size.width, 0f),
                        end = Offset(0f, size.height),
                    ),
                )
            },
    ) {
        Box(modifier = Modifier.matchParentSize()) {
            GhostLetter(
                letter = glyph.stageLetter,
                color = roles.ink,
                fontSize = 190.dp,
                alpha = 0.2f,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 12.dp, y = (-32).dp),
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 28.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CoverTile(glyph = glyph, roles = roles, dark = dark)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 36.dp),
                ) {
                    Text(
                        text = service.brandName,
                        color = scheme.onSurfaceVariant,
                        fontSize = 12.5.sp,
                        lineHeight = 16.25.sp,
                        fontWeight = FontWeight(600),
                        letterSpacing = 0.002.em,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = label?.takeIf { it.isNotBlank() } ?: service.brandName,
                        color = scheme.onSurface,
                        fontSize = 22.sp,
                        lineHeight = 26.sp,
                        fontWeight = FontWeight(720),
                        letterSpacing = (-0.02f).em,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (lastCheck != null) {
                    Text(
                        text = lastCheck,
                        color = scheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        lineHeight = 15.6.sp,
                        fontWeight = FontWeight(500),
                        letterSpacing = (-0.003f).em,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    Spacer(Modifier.weight(1f))
                }
                DetailStatusPill(
                    account = account,
                    verifying = verifying,
                    verifiedFlash = verifiedFlash,
                )
            }
        }
    }
}

/** 56 dp brand tile of the cover: white hairline ring outside the tile, brand-tinted shadow. */
@Composable
private fun CoverTile(
    glyph: BrandGlyph,
    roles: BrandRoles,
    dark: Boolean,
) {
    val tileShape = RoundedCornerShape(17.dp)
    val ring = if (dark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.70f)
    val shadowColor = if (dark) Color.Black.copy(alpha = 0.55f) else roles.brand.copy(alpha = 0.70f)
    Box(
        modifier = Modifier
            .shadow(
                elevation = 10.dp,
                shape = tileShape,
                ambientColor = shadowColor,
                spotColor = shadowColor,
            )
            .drawBehind {
                val stroke = 1.5.dp.toPx()
                val radius = 17.dp.toPx() + stroke / 2f
                drawRoundRect(
                    color = ring,
                    topLeft = Offset(-stroke / 2f, -stroke / 2f),
                    size = Size(size.width + stroke, size.height + stroke),
                    cornerRadius = CornerRadius(radius, radius),
                    style = Stroke(width = stroke),
                )
            },
    ) {
        BrandTile(
            glyph = glyph,
            size = 56.dp,
            cornerRadius = 17.dp,
            topHighlight = true,
        )
    }
}

/**
 * 28 dp status pill of the cover: success/status container with the 6.5 dp dot (+ halo), a
 * wavy spinner while checking and a short scale pulse with a tick when a check just passed.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DetailStatusPill(
    account: AccountUiState,
    verifying: Boolean,
    verifiedFlash: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = statusColors(accountTone(account))
    val phase = brandPillPhase(account, verifying, verifiedFlash)
    val pulse = remember { Animatable(1f) }
    LaunchedEffect(phase) {
        if (phase == BrandPillPhase.FLASH) {
            pulse.snapTo(1f)
            pulse.animateTo(1.09f, tween(140, easing = LinearEasing))
            pulse.animateTo(1f, tween(260, easing = BrandPressEasing))
        } else {
            pulse.snapTo(1f)
        }
    }
    Row(
        modifier = modifier
            .graphicsLayer {
                scaleX = pulse.value
                scaleY = pulse.value
            }
            .height(28.dp)
            .clip(CircleShape)
            .background(colors.container)
            .padding(start = 10.dp, end = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        when (phase) {
            BrandPillPhase.SPIN -> CircularWavyProgressIndicator(
                modifier = Modifier.size(11.dp),
                color = colors.content,
                trackColor = colors.content.copy(alpha = 0.22f),
            )
            BrandPillPhase.FLASH -> Icon(
                painter = painterResource(R.drawable.ic_symbol_check),
                contentDescription = null,
                tint = colors.content,
                modifier = Modifier.size(13.dp),
            )
            BrandPillPhase.IDLE -> Box(
                modifier = Modifier
                    .size(6.5.dp)
                    .drawBehind {
                        if (colors.halo > 0f) {
                            drawCircle(
                                color = colors.dot,
                                radius = size.minDimension / 2f + 2.5.dp.toPx(),
                                alpha = colors.halo,
                            )
                        }
                        drawCircle(color = colors.dot)
                    },
            )
        }
        Text(
            text = accountStatusLabel(account),
            color = colors.content,
            fontSize = 12.sp,
            lineHeight = 12.sp,
            fontWeight = FontWeight(700),
            maxLines = 1,
            softWrap = false,
        )
    }
}

/**
 * Info sheet overlapping the cover's bottom edge: lowest-surface page with the hairline ring
 * and soft shadow, the "Account details" header, two bento tiles (Plan / Country) and the
 * role-coloured quality chips.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DetailSheet(
    details: StoredAccount,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val line = cardLineColor()
    val shape = RoundedCornerShape(28.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 6.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.25f),
                spotColor = Color.Black.copy(alpha = 0.25f),
            )
            .clip(shape)
            .background(scheme.surfaceContainerLow)
            .border(1.dp, line, shape)
            .padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 16.dp),
    ) {
        Text(
            text = stringResource(R.string.service_detail_account_section),
            color = scheme.onSurface,
            fontSize = 15.sp,
            lineHeight = 19.5.sp,
            fontWeight = FontWeight(660),
            letterSpacing = (-0.01f).em,
            modifier = Modifier.padding(start = 2.dp, end = 2.dp, bottom = 10.dp),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BentoValueTile(
                label = stringResource(R.string.service_detail_label_plan),
                value = details.plan?.takeIf { it.isNotBlank() } ?: DASH,
                modifier = Modifier.weight(1f),
            )
            BentoValueTile(
                label = stringResource(R.string.service_detail_label_country),
                value = details.country?.takeIf { it.isNotBlank() } ?: DASH,
                modifier = Modifier.weight(1f),
            )
        }
        Text(
            text = stringResource(R.string.service_detail_label_quality),
            color = scheme.onSurfaceVariant,
            fontSize = 12.sp,
            lineHeight = 15.6.sp,
            fontWeight = FontWeight(550),
            modifier = Modifier.padding(start = 2.dp, end = 2.dp, top = 12.dp, bottom = 6.dp),
        )
        val tags = qualityTags(details.qualitySummary)
        if (tags.isEmpty()) {
            Text(
                text = DASH,
                color = scheme.onSurfaceVariant,
                fontSize = 13.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight(620),
            )
        } else {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                tags.forEach { tag -> RoleQualityChip(tag = tag) }
            }
        }
    }
}

/** Bento tile of the info sheet: muted label over the value, 20 dp corners, hairline ring. */
@Composable
private fun BentoValueTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = modifier
            .heightIn(min = 66.dp)
            .clip(shape)
            .background(scheme.surfaceContainer)
            .border(1.dp, cardLineColor(), shape)
            .padding(start = 12.dp, end = 12.dp, top = 11.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            color = scheme.onSurfaceVariant,
            fontSize = 11.5.sp,
            lineHeight = 13.8.sp,
            fontWeight = FontWeight(520),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = value,
            color = scheme.onSurface,
            fontSize = 17.sp,
            lineHeight = 19.55.sp,
            fontWeight = FontWeight(650),
            letterSpacing = (-0.01f).em,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

/** Role-coloured quality chip of the detail sheet (`.d-chip.q-*`), 32 dp, 12 dp corners. */
@Composable
private fun RoleQualityChip(
    tag: QualityTag,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val (container, content) = when (tag.glyph) {
        QualityGlyph.HI_RES -> scheme.primaryContainer to scheme.onPrimaryContainer
        QualityGlyph.LOSSLESS -> scheme.secondaryContainer to scheme.onSecondaryContainer
        QualityGlyph.DOLBY_ATMOS -> scheme.tertiaryContainer to scheme.onTertiaryContainer
        QualityGlyph.NONE -> scheme.surfaceContainerHighest to scheme.onSurfaceVariant
    }
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = modifier
            .height(32.dp)
            .clip(shape)
            .background(container)
            .padding(start = 8.dp, end = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        QualityGlyphIcon(
            glyph = tag.glyph,
            tint = content,
            waveWidth = 15.dp,
            waveHeight = 8.dp,
            atmosWidth = 13.dp,
            atmosHeight = 9.dp,
        )
        Text(
            text = tag.label,
            color = content,
            fontSize = 13.sp,
            lineHeight = 13.sp,
            fontWeight = FontWeight(620),
            maxLines = 1,
            softWrap = false,
        )
    }
}

/**
 * Boxless actions on the page: primary Verify + red outline Sign out side by side, or the
 * problem message + full-width Sign in + Sign out when the stored account needs a new login,
 * or the signed-out note + full-width Sign in when no account is stored.
 */
@Composable
private fun DetailActions(
    stored: Boolean,
    problemMessage: String?,
    isError: Boolean,
    signedOutNote: String,
    verifying: Boolean,
    onVerify: () -> Unit,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    when {
        stored && problemMessage != null -> Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = problemMessage,
                color = if (isError) scheme.error else scheme.onSurfaceVariant,
                fontSize = 12.5.sp,
                lineHeight = 18.sp,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            DetailActionPill(
                text = stringResource(R.string.service_detail_sign_in),
                container = scheme.primary,
                content = scheme.onPrimary,
                onClick = onSignIn,
                modifier = Modifier.fillMaxWidth(),
            )
            DetailActionPill(
                text = stringResource(R.string.service_detail_sign_out),
                iconRes = R.drawable.ic_symbol_delete,
                container = Color.Transparent,
                content = scheme.error,
                ring = scheme.error,
                onClick = onSignOut,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        stored -> Row(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DetailActionPill(
                text = stringResource(R.string.service_detail_verify),
                iconRes = R.drawable.ic_symbol_verified,
                container = scheme.primary,
                content = scheme.onPrimary,
                shadowColor = scheme.primary.copy(alpha = 0.85f),
                onClick = onVerify,
                enabled = !verifying,
                spinner = verifying,
                modifier = Modifier.weight(1f),
            )
            DetailActionPill(
                text = stringResource(R.string.service_detail_sign_out),
                iconRes = R.drawable.ic_symbol_delete,
                container = Color.Transparent,
                content = scheme.error,
                ring = scheme.error,
                onClick = onSignOut,
                modifier = Modifier.weight(1f),
            )
        }
        else -> Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = problemMessage ?: signedOutNote,
                color = if (problemMessage != null && isError) scheme.error else scheme.onSurfaceVariant,
                fontSize = 12.5.sp,
                lineHeight = 18.sp,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            DetailActionPill(
                text = stringResource(R.string.service_detail_sign_in),
                container = scheme.primary,
                content = scheme.onPrimary,
                onClick = onSignIn,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/**
 * 52 dp pill action of the detail page (`.d-actions .btn`): filled primary or transparent
 * with an error ring; the primary one carries the soft brand shadow. [spinner] swaps the
 * leading icon for the wavy spinner while [enabled] is false.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DetailActionPill(
    text: String,
    container: Color,
    content: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes iconRes: Int? = null,
    ring: Color? = null,
    ringWidth: Dp = 1.5.dp,
    shadowColor: Color? = null,
    enabled: Boolean = true,
    spinner: Boolean = false,
) {
    val interaction = remember { MutableInteractionSource() }
    var base = modifier.pressSquish(interaction)
    if (shadowColor != null) {
        base = base.shadow(
            elevation = 10.dp,
            shape = CircleShape,
            ambientColor = shadowColor,
            spotColor = shadowColor,
        )
    }
    base = base
        .height(52.dp)
        .clip(CircleShape)
        .background(container)
    if (ring != null) {
        base = base.border(ringWidth, ring, CircleShape)
    }
    Row(
        modifier = base
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
    ) {
        if (spinner) {
            CircularWavyProgressIndicator(
                modifier = Modifier.size(15.dp),
                color = content,
                trackColor = content.copy(alpha = 0.25f),
            )
        } else if (iconRes != null) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = content,
                modifier = Modifier.size(18.dp),
            )
        }
        Text(
            text = text,
            color = content,
            fontSize = 14.sp,
            lineHeight = 14.sp,
            fontWeight = FontWeight(650),
            letterSpacing = (-0.01f).em,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Pill-to-panel accordion group: the quality explainer, the recent activity log (stored
 * accounts only), the Apple devices link (Apple only) and the diagnostics link. One
 * accordion is open at a time.
 */
@Composable
private fun DetailPills(
    service: Service,
    openAccordion: Int,
    onAccordionChange: (Int) -> Unit,
    showActivity: Boolean,
    lastRequests: List<String>,
    onOpenDiagnostics: () -> Unit,
    onOpenAppleDevices: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        PillAccordion(
            title = stringResource(R.string.service_detail_quality_title),
            lead = { AccentLead(R.drawable.ic_symbol_graphic_eq) },
            open = openAccordion == 0,
            onToggle = { onAccordionChange(if (openAccordion == 0) -1 else 0) },
        ) {
            AccordionBodyText(text = stringResource(R.string.service_detail_quality_note))
        }
        if (showActivity) {
            PillAccordion(
                title = stringResource(R.string.service_detail_activity),
                lead = { AccentLead(R.drawable.ic_symbol_terminal) },
                open = openAccordion == 1,
                onToggle = { onAccordionChange(if (openAccordion == 1) -1 else 1) },
            ) {
                if (lastRequests.isEmpty()) {
                    AccordionBodyText(text = stringResource(R.string.service_detail_no_activity))
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        for (line in lastRequests) {
                            Text(
                                text = line,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                lineHeight = 16.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }
        if (service == Service.APPLE) {
            PillLinkRow(
                title = stringResource(R.string.apple_devices_row_title),
                supporting = stringResource(R.string.apple_devices_row_supporting),
                lead = { BrandTile(glyph = BrandGlyph.APPLE, size = 40.dp) },
                onClick = onOpenAppleDevices,
            )
        }
        PillLinkRow(
            title = stringResource(R.string.service_detail_diagnostics_open, service.brandName),
            lead = { AccentLead(R.drawable.ic_symbol_science) },
            onClick = onOpenDiagnostics,
        )
    }
}

/**
 * 60 dp pill header that opens into a panel: closed it is a surface-container pill with the
 * hairline ring and the trailing chevron circle; open it turns into the 24 dp top cap of a
 * surface-high panel and the chevron rotates 90° on a primary-container circle.
 */
@Composable
private fun PillAccordion(
    title: String,
    lead: @Composable () -> Unit,
    open: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val bg by animateColorAsState(
        targetValue = if (open) scheme.surfaceContainerHigh else scheme.surfaceContainer,
        animationSpec = tween(200),
        label = "pillAccordionBg",
    )
    val ring by animateColorAsState(
        targetValue = if (open) Color.Transparent else cardLineColor(),
        animationSpec = tween(200),
        label = "pillAccordionRing",
    )
    val bottomRadius by animateDpAsState(
        targetValue = if (open) 0.dp else 30.dp,
        animationSpec = tween(280, easing = BrandPressEasing),
        label = "pillAccordionRadius",
    )
    val headShape = RoundedCornerShape(
        topStart = 24.dp,
        topEnd = 24.dp,
        bottomEnd = bottomRadius,
        bottomStart = bottomRadius,
    )
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .pressSquish(interaction)
                .heightIn(min = 60.dp)
                .clip(headShape)
                .background(bg)
                .border(1.dp, ring, headShape)
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    role = Role.Button,
                    onClick = onToggle,
                )
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            lead()
            Text(
                text = title,
                color = scheme.onSurface,
                fontSize = 15.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight(620),
                letterSpacing = (-0.012f).em,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            AccordionTrail(open = open)
        }
        AnimatedVisibility(
            visible = open,
            enter = expandVertically(
                animationSpec = tween(300, easing = BrandPressEasing),
                expandFrom = Alignment.Top,
            ) + fadeIn(tween(220)),
            exit = shrinkVertically(
                animationSpec = tween(300, easing = BrandPressEasing),
                shrinkTowards = Alignment.Top,
            ) + fadeOut(tween(180)),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp))
                    .background(scheme.surfaceContainerHigh)
                    .padding(start = 60.dp, end = 22.dp, bottom = 16.dp),
            ) {
                content()
            }
        }
    }
}

/** 32 dp trailing circle of the accordion pills; primary container with a 90° chevron when open. */
@Composable
private fun AccordionTrail(
    open: Boolean,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val bg by animateColorAsState(
        targetValue = if (open) scheme.primaryContainer else scheme.surfaceContainerHighest,
        animationSpec = tween(220),
        label = "accordionTrailBg",
    )
    val fg by animateColorAsState(
        targetValue = if (open) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
        animationSpec = tween(220),
        label = "accordionTrailFg",
    )
    val rotation by animateFloatAsState(
        targetValue = if (open) 90f else 0f,
        animationSpec = tween(260, easing = BrandPressEasing),
        label = "accordionTrailRotation",
    )
    Box(
        modifier = modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(bg),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_symbol_chevron_right),
            contentDescription = null,
            tint = fg,
            modifier = Modifier
                .size(18.dp)
                .graphicsLayer { rotationZ = rotation },
        )
    }
}

/** 36 dp secondary-container icon tile leading the accordion and diagnostics pills. */
@Composable
private fun AccentLead(
    @DrawableRes iconRes: Int,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .size(36.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(scheme.secondaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = scheme.onSecondaryContainer,
            modifier = Modifier.size(18.dp),
        )
    }
}

/** Pill link row (Apple devices, diagnostics): same shell as a closed accordion, opens a page. */
@Composable
private fun PillLinkRow(
    title: String,
    onClick: () -> Unit,
    lead: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    supporting: String? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .pressSquish(interaction)
            .heightIn(min = 60.dp)
            .clip(CircleShape)
            .background(scheme.surfaceContainer)
            .border(1.dp, cardLineColor(), CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        lead()
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Text(
                text = title,
                color = scheme.onSurface,
                fontSize = 15.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight(620),
                letterSpacing = (-0.012f).em,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (supporting != null) {
                Text(
                    text = supporting,
                    color = scheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    lineHeight = 15.6.sp,
                    fontWeight = FontWeight(500),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        AccordionTrail(open = false)
    }
}

/** Panel body text of the accordions: 12.5 sp with 1.55 line height in the muted ink. */
@Composable
private fun AccordionBodyText(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontSize = 12.5.sp,
        lineHeight = 19.4.sp,
        letterSpacing = (-0.003f).em,
        modifier = modifier.fillMaxWidth(),
    )
}

/** True when a masked HTTP request line belongs to [service]'s own routes (not /audio/). */
private fun requestTargetsService(message: String, service: Service): Boolean {
    val slug = service.slug
    return message.contains("/$slug/") ||
        message.contains("/bc/$slug") ||
        message.contains("/lw/$slug")
}

