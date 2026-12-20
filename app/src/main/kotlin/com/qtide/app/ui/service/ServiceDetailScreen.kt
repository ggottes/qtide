package com.qtide.app.ui.service

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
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
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.qtide.app.AppContainer
import com.qtide.app.R
import com.qtide.app.data.StoredAccount
import com.qtide.app.ui.AccountUiState
import com.qtide.app.ui.components.BrandGlyph
import com.qtide.app.ui.components.BrandTile
import com.qtide.app.ui.components.ButtonVariant
import com.qtide.app.ui.components.CenteredContent
import com.qtide.app.ui.components.ConfirmDialog
import com.qtide.app.ui.components.EmphasizedCard
import com.qtide.app.ui.components.EmphasizedTone
import com.qtide.app.ui.components.ExpandableRow
import com.qtide.app.ui.components.ExpressiveTopBar
import com.qtide.app.ui.components.FullWidthButton
import com.qtide.app.ui.components.PillButton
import com.qtide.app.ui.components.QtideDivider
import com.qtide.app.ui.components.QtideScaffold
import com.qtide.app.ui.components.QtideSnackbarHost
import com.qtide.app.ui.components.QualityTags
import com.qtide.app.ui.components.SectionHeader
import com.qtide.app.ui.components.ServiceCardSurface
import com.qtide.app.ui.components.StaggeredAppear
import com.qtide.app.ui.components.StatusPill
import com.qtide.app.ui.components.TextActionButton
import com.qtide.app.ui.components.accountStatusLabel
import com.qtide.app.ui.components.accountTone
import com.qtide.app.ui.components.qualityTags
import com.qtide.app.ui.components.rememberCopyAction
import com.qtide.app.ui.components.rememberNow
import com.qtide.app.ui.components.relativeTimeLabel
import com.qtide.app.ui.home.HomeViewModel
import com.qtide.core.model.Service

private const val DASH = "\u2014"

/**
 * Service detail (the account check centre), built from cards like the rest of the app. The
 * app bar keeps the service name with a back button. A hero card leads with the brand tile,
 * the account label (or the service name when signed out), the last check line and the
 * status pill. When an account is stored, an "Account details" card lists Plan, Country,
 * Account quality, Last delivered and Last check under thin dividers; below it an action
 * card holds the tonal "Verify account" pill beside the danger "Sign out" action. In the
 * re-auth/error state the card shows the problem message and a full-width "Sign in" instead
 * of Verify. A service without an account shows a card with a short note and the full-width
 * "Sign in" button and hides "Recent activity". The Appel devices row (Apple only), the two
 * explainer accordions (quality, recent activity) and the diagnostics row are cards too.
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
    val serverStats by container.serverStats.state.collectAsStateWithLifecycle()
    val delivered = serverStats.lastDelivered[service]
    val logEntries by container.log.entries.collectAsStateWithLifecycle()
    val account = state.accounts[service] ?: AccountUiState.SignedOut
    val stored = viewModel.settings.storedAccount(service)
    val snackbarHostState = remember { SnackbarHostState() }
    val copyAction = rememberCopyAction(snackbarHostState)
    val now = rememberNow()
    var confirmRemove by rememberSaveable { mutableStateOf(false) }
    var qualityExpanded by rememberSaveable { mutableStateOf(false) }
    var activityExpanded by rememberSaveable { mutableStateOf(false) }
    val topBarState = rememberTopAppBarState()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(topBarState)

    val verifying = account is AccountUiState.Checking || service in state.verifying
    // Keep the stored account visible while it is re-checking, needs re-auth or the last check
    // failed, so Sign out and the account rows never disappear on a transient error.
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
                AccountHeroCard(
                    service = service,
                    account = account,
                    label = displayLabel,
                    verifying = verifying,
                    supporting = if (signedDetails != null) {
                        stringResource(
                            R.string.services_last_check,
                            relativeTimeLabel(state.lastCheckAt[service], now),
                        )
                    } else {
                        null
                    },
                )
            }

            if (signedDetails != null) {
                StaggeredAppear(index = 1) {
                    SectionHeader(title = stringResource(R.string.service_detail_account_section))
                    ServiceCardSurface {
                        DetailRow(
                            label = stringResource(R.string.service_detail_label_plan),
                            value = signedDetails.plan?.takeIf { it.isNotBlank() } ?: DASH,
                        )
                        CardDivider()
                        DetailRow(
                            label = stringResource(R.string.service_detail_label_country),
                            value = signedDetails.country?.takeIf { it.isNotBlank() } ?: DASH,
                        )
                        CardDivider()
                        DetailRow(
                            label = stringResource(R.string.service_detail_label_quality),
                            value = signedDetails.qualitySummary?.takeIf { it.isNotBlank() } ?: DASH,
                            qualitySummary = signedDetails.qualitySummary,
                        )
                        CardDivider()
                        DetailRow(
                            label = stringResource(R.string.service_detail_label_last_delivered),
                            value = delivered?.let { d ->
                                d.label().takeIf { it.isNotBlank() }?.let { "${it} · ${relativeTimeLabel(d.at, now)}" }
                            } ?: DASH,
                        )
                        CardDivider()
                        DetailRow(
                            label = stringResource(R.string.service_detail_label_last_check),
                            value = relativeTimeLabel(state.lastCheckAt[service], now),
                        )
                    }
                    AccountActionsCard(
                        problemMessage = problemMessage,
                        isError = account is AccountUiState.Error,
                        verifying = verifying,
                        onVerify = {
                            viewModel.verify(service) { ok ->
                                copyAction.showMessage(if (ok) verifyOkMsg else verifyFailedMsg)
                            }
                        },
                        onSignIn = onSignIn,
                        onSignOut = { confirmRemove = true },
                        modifier = Modifier.padding(top = 10.dp),
                    )
                }
                if (service == Service.APPLE) {
                    StaggeredAppear(index = 2) {
                        DetailLinkCard(
                            glyph = BrandGlyph.APPLE,
                            title = stringResource(R.string.apple_devices_row_title),
                            supporting = stringResource(R.string.apple_devices_row_supporting),
                            onClick = onOpenAppleDevices,
                            modifier = Modifier.padding(top = 10.dp),
                        )
                    }
                }
            } else {
                StaggeredAppear(index = 1) {
                    ServiceCardSurface(modifier = Modifier.padding(top = 10.dp)) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = when (account) {
                                    is AccountUiState.NeedsReauth -> account.message
                                    is AccountUiState.Error -> stringResource(R.string.account_error, account.message)
                                    else -> stringResource(R.string.sign_in_to_use, service.brandName)
                                },
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = 13.5.sp,
                                    lineHeight = 19.sp,
                                ),
                                color = if (account is AccountUiState.Error) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                            FullWidthButton(
                                text = stringResource(R.string.service_detail_sign_in),
                                onClick = onSignIn,
                            )
                        }
                    }
                }
            }

            StaggeredAppear(index = 3) {
                AccordionCard(
                    title = stringResource(R.string.service_detail_quality_title),
                    iconRes = R.drawable.ic_symbol_graphic_eq,
                    expanded = qualityExpanded,
                    onToggle = { qualityExpanded = !qualityExpanded },
                    modifier = Modifier.padding(top = 10.dp),
                ) {
                    Text(
                        text = stringResource(R.string.service_detail_quality_note),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 2.dp, bottom = 4.dp),
                    )
                }
                if (signedDetails != null) {
                    AccordionCard(
                        title = stringResource(R.string.service_detail_activity),
                        iconRes = R.drawable.ic_symbol_terminal,
                        expanded = activityExpanded,
                        onToggle = { activityExpanded = !activityExpanded },
                        modifier = Modifier.padding(top = 10.dp),
                    ) {
                        val lastRequests = logEntries
                            .filter { it.tag == "http" && requestTargetsService(it.message, service) }
                            .takeLast(5)
                            .reversed()
                        if (lastRequests.isEmpty()) {
                            Text(
                                text = stringResource(R.string.service_detail_no_activity),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 12.sp,
                                    lineHeight = 18.sp,
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 2.dp, bottom = 4.dp),
                            )
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp, bottom = 4.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainer)
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                for (entry in lastRequests) {
                                    Text(
                                        text = entry.format(),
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
                DetailLinkCard(
                    iconRes = R.drawable.ic_symbol_science,
                    title = stringResource(R.string.service_detail_diagnostics_open, service.brandName),
                    onClick = onOpenDiagnostics,
                    modifier = Modifier.padding(top = 10.dp),
                )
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

/** Hero card of the page: brand tile, account label (or service name), last check, status pill. */
@Composable
private fun AccountHeroCard(
    service: Service,
    account: AccountUiState,
    label: String?,
    verifying: Boolean,
    supporting: String?,
) {
    val scheme = MaterialTheme.colorScheme
    EmphasizedCard(
        tone = EmphasizedTone.HERO,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            BrandTile(glyph = BrandGlyph.of(service), size = 52.dp)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                Text(
                    text = label?.takeIf { it.isNotBlank() } ?: service.brandName,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = 19.sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 24.sp,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (supporting != null) {
                    Text(
                        text = supporting,
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            StatusPill(
                text = accountStatusLabel(account),
                tone = accountTone(account),
                loading = verifying,
                small = true,
            )
        }
    }
}

/** Action card of a stored account: Verify + Sign out, or the problem message + Sign in. */
@Composable
private fun AccountActionsCard(
    problemMessage: String?,
    isError: Boolean,
    verifying: Boolean,
    onVerify: () -> Unit,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (problemMessage != null) {
        ServiceCardSurface(modifier = modifier) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = problemMessage,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp,
                    ),
                    color = if (isError) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                FullWidthButton(
                    text = stringResource(R.string.service_detail_sign_in),
                    onClick = onSignIn,
                )
                TextActionButton(
                    text = stringResource(R.string.service_detail_sign_out),
                    onClick = onSignOut,
                    danger = true,
                )
            }
        }
    } else {
        ServiceCardSurface(modifier = modifier) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                PillButton(
                    text = stringResource(R.string.service_detail_verify),
                    onClick = onVerify,
                    modifier = Modifier.weight(1f),
                    variant = ButtonVariant.TONAL,
                    iconRes = R.drawable.ic_symbol_verified,
                    enabled = !verifying,
                    loading = verifying,
                )
                TextActionButton(
                    text = stringResource(R.string.service_detail_sign_out),
                    onClick = onSignOut,
                    danger = true,
                )
            }
        }
    }
}

/**
 * Tonal card holding one collapsed-by-default accordion with a leading icon tile, e.g. the
 * quality explainer or the recent activity list.
 */
@Composable
private fun AccordionCard(
    title: String,
    @DrawableRes iconRes: Int,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    ServiceCardSurface(modifier = modifier) {
        ExpandableRow(
            title = title,
            expanded = expanded,
            onToggle = onToggle,
            leading = { IconTile(iconRes = iconRes) },
            modifier = Modifier.padding(horizontal = 10.dp),
        ) {
            content()
        }
    }
}

/** Clickable tonal card that opens another page: tile, title, optional supporting line, chevron. */
@Composable
private fun DetailLinkCard(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    supporting: String? = null,
    @DrawableRes iconRes: Int? = null,
    glyph: BrandGlyph? = null,
) {
    val scheme = MaterialTheme.colorScheme
    ServiceCardSurface(modifier = modifier, onClick = onClick) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 64.dp)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            when {
                glyph != null -> BrandTile(glyph = glyph, size = 40.dp)
                iconRes != null -> IconTile(iconRes = iconRes, size = 40.dp)
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        lineHeight = 20.sp,
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (supporting != null) {
                    Text(
                        text = supporting,
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Icon(
                painter = painterResource(R.drawable.ic_symbol_chevron_right),
                contentDescription = null,
                tint = scheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/** Rounded tonal icon tile used by the accordion and link cards. */
@Composable
private fun IconTile(
    @DrawableRes iconRes: Int,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.size(size),
        shape = RoundedCornerShape(size * 0.32f),
        color = scheme.secondaryContainer,
        contentColor = scheme.onSecondaryContainer,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                modifier = Modifier.size(size * 0.5f),
            )
        }
    }
}

/** Divider between the rows inside a detail card, inset past the card's 14 dp padding. */
@Composable
private fun CardDivider() {
    QtideDivider(modifier = Modifier.padding(horizontal = 14.dp))
}

/** True when a masked HTTP request line belongs to [service]'s own routes (not /audio/). */
private fun requestTargetsService(message: String, service: Service): Boolean {
    val slug = service.slug
    return message.contains("/$slug/") ||
        message.contains("/bc/$slug") ||
        message.contains("/lw/$slug")
}

/**
 * Label/value row inside a detail card (mockup `.kv`): 15 sp label on the left, 15 sp Medium
 * muted value on the right. The label keeps its natural width and the value takes the rest,
 * so a long value wraps on the right instead of squeezing the label one character per line.
 * [qualitySummary] swaps the text value for the quality badges (glyph + word).
 */
@Composable
private fun DetailRow(
    label: String,
    value: String,
    qualitySummary: String? = null,
) {
    val valueStyle = MaterialTheme.typography.bodyLarge.copy(
        fontSize = 15.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Medium,
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = 15.sp,
                lineHeight = 20.sp,
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterEnd,
        ) {
            if (qualitySummary != null && qualityTags(qualitySummary).isNotEmpty()) {
                QualityTags(summary = qualitySummary, style = valueStyle)
            } else {
                Text(
                    text = value,
                    style = valueStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.End,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
