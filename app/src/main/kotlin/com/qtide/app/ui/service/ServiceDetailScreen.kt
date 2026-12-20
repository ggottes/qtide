package com.qtide.app.ui.service

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
import com.qtide.app.ui.components.ExpandableRow
import com.qtide.app.ui.components.ExpressiveTopBar
import com.qtide.app.ui.components.FlatRow
import com.qtide.app.ui.components.FullWidthButton
import com.qtide.app.ui.components.PillButton
import com.qtide.app.ui.components.QtideDivider
import com.qtide.app.ui.components.QualityTags
import com.qtide.app.ui.components.qualityTags
import com.qtide.app.ui.components.QtideScaffold
import com.qtide.app.ui.components.QtideSnackbarHost
import com.qtide.app.ui.components.StaggeredAppear
import com.qtide.app.ui.components.StatusPill
import com.qtide.app.ui.components.TextActionButton
import com.qtide.app.ui.components.accountStatusLabel
import com.qtide.app.ui.components.accountTone
import com.qtide.app.ui.components.rememberCopyAction
import com.qtide.app.ui.components.rememberNow
import com.qtide.app.ui.components.relativeTimeLabel
import com.qtide.app.ui.home.HomeViewModel
import com.qtide.core.model.Service

private const val DASH = "\u2014"

/**
 * Service detail (Mockup 2, phones 1–2). The app bar keeps the service name with a back
 * button. The content starts with the brand head (56 dp tile, account label, small status
 * pill), then flat label/value rows (Plan, Country, Quality, Last check) separated by thin
 * dividers while an account is stored. Actions follow: a tonal "Verify account" beside a
 * danger "Sign out" text action when connected; in the re-auth/error state the problem message
 * and a full-width "Sign in" replace Verify. A service without an account shows a short note
 * and the full-width "Sign in" button, and hides "Recent activity". Two collapsed accordions
 * (quality explanation, recent activity) and a flat diagnostics row finish the page.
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
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 4.dp, end = 4.dp, top = 6.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    BrandTile(glyph = BrandGlyph.of(service), size = 56.dp)
                    if (!displayLabel.isNullOrBlank()) {
                        Text(
                            text = displayLabel,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontSize = 15.sp,
                                lineHeight = 20.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                    StatusPill(
                        text = accountStatusLabel(account),
                        tone = accountTone(account),
                        loading = verifying,
                        small = true,
                    )
                }
                QtideDivider(modifier = Modifier.padding(top = 10.dp))

                if (signedDetails != null) {
                    DetailRow(
                        label = stringResource(R.string.service_detail_label_plan),
                        value = signedDetails.plan?.takeIf { it.isNotBlank() } ?: DASH,
                    )
                    QtideDivider()
                    DetailRow(
                        label = stringResource(R.string.service_detail_label_country),
                        value = signedDetails.country?.takeIf { it.isNotBlank() } ?: DASH,
                    )
                    QtideDivider()
                    DetailRow(
                        label = stringResource(R.string.service_detail_label_quality),
                        value = signedDetails.qualitySummary?.takeIf { it.isNotBlank() } ?: DASH,
                        qualitySummary = signedDetails.qualitySummary,
                    )
                    QtideDivider()
                    DetailRow(
                        label = stringResource(R.string.service_detail_label_last_delivered),
                        value = delivered?.let { d ->
                            d.label().takeIf { it.isNotBlank() }?.let { "${it} · ${relativeTimeLabel(d.at, now)}" }
                        } ?: DASH,
                    )
                    QtideDivider()
                    DetailRow(
                        label = stringResource(R.string.service_detail_label_last_check),
                        value = relativeTimeLabel(state.lastCheckAt[service], now),
                    )
                    if (problemMessage != null) {
                        Text(
                            text = problemMessage,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 12.5.sp,
                                lineHeight = 18.sp,
                            ),
                            color = if (account is AccountUiState.Error) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 8.dp),
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            FullWidthButton(
                                text = stringResource(R.string.service_detail_sign_in),
                                onClick = onSignIn,
                            )
                            TextActionButton(
                                text = stringResource(R.string.service_detail_sign_out),
                                onClick = { confirmRemove = true },
                                danger = true,
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            PillButton(
                                text = stringResource(R.string.service_detail_verify),
                                onClick = {
                                    viewModel.verify(service) { ok ->
                                        copyAction.showMessage(if (ok) verifyOkMsg else verifyFailedMsg)
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                variant = ButtonVariant.TONAL,
                                iconRes = R.drawable.ic_symbol_verified,
                                enabled = !verifying,
                                loading = verifying,
                            )
                            TextActionButton(
                                text = stringResource(R.string.service_detail_sign_out),
                                onClick = { confirmRemove = true },
                                danger = true,
                            )
                        }
                    }
                    QtideDivider(modifier = Modifier.padding(top = 8.dp))
                } else {
                    val message = when (account) {
                        is AccountUiState.NeedsReauth -> account.message
                        is AccountUiState.Error -> stringResource(R.string.account_error, account.message)
                        else -> stringResource(R.string.sign_in_to_use, service.brandName)
                    }
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 13.5.sp,
                            lineHeight = 19.sp,
                        ),
                        color = if (account is AccountUiState.Error) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 2.dp, bottom = 6.dp),
                    )
                    FullWidthButton(
                        text = stringResource(R.string.service_detail_sign_in),
                        onClick = onSignIn,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                    QtideDivider(modifier = Modifier.padding(top = 16.dp))
                }

                if (service == Service.APPLE && signedDetails != null) {
                    QtideDivider()
                    FlatRow(
                        title = stringResource(R.string.apple_devices_row_title),
                        supporting = stringResource(R.string.apple_devices_row_supporting),
                        trailingIconRes = R.drawable.ic_symbol_chevron_right,
                        onClick = onOpenAppleDevices,
                    )
                }

                ExpandableRow(
                    title = stringResource(R.string.service_detail_quality_title),
                    expanded = qualityExpanded,
                    onToggle = { qualityExpanded = !qualityExpanded },
                ) {
                    Text(
                        text = stringResource(R.string.service_detail_quality_note),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }
                if (signedDetails != null) {
                    QtideDivider()
                    ExpandableRow(
                        title = stringResource(R.string.service_detail_activity),
                        expanded = activityExpanded,
                        onToggle = { activityExpanded = !activityExpanded },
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
                                modifier = Modifier.padding(horizontal = 4.dp),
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
                QtideDivider()
                FlatRow(
                    title = stringResource(R.string.service_detail_diagnostics_open, service.brandName),
                    onClick = onOpenDiagnostics,
                )
                Spacer(Modifier.height(16.dp))
            }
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

/** True when a masked HTTP request line belongs to [service]'s own routes (not /audio/). */
private fun requestTargetsService(message: String, service: Service): Boolean {
    val slug = service.slug
    return message.contains("/$slug/") ||
        message.contains("/bc/$slug") ||
        message.contains("/lw/$slug")
}

/**
 * Flat label/value row (mockup `.kv`): 15 sp label on the left, 15 sp Medium muted value.
 * The label keeps its natural width and the value takes the rest, so a long value wraps on
 * the right instead of squeezing the label one character per line. [qualitySummary] swaps
 * the text value for the quality badges (glyph + word).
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
            .defaultMinSize(minHeight = 56.dp)
            .padding(horizontal = 4.dp, vertical = 8.dp),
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
