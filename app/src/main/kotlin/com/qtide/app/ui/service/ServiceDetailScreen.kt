package com.qtide.app.ui.service

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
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
import com.qtide.app.ui.components.CenteredContent
import com.qtide.app.ui.components.ConfirmDialog
import com.qtide.app.ui.components.EmphasizedCard
import com.qtide.app.ui.components.EmphasizedTone
import com.qtide.app.ui.components.ExpandableRow
import com.qtide.app.ui.components.ExpressiveTopBar
import com.qtide.app.ui.components.FlatRow
import com.qtide.app.ui.components.QtideScaffold
import com.qtide.app.ui.components.QtideSnackbarHost
import com.qtide.app.ui.components.SectionHeader
import com.qtide.app.ui.components.StaggeredAppear
import com.qtide.app.ui.components.StatusPill
import com.qtide.app.ui.components.accountStatusLabel
import com.qtide.app.ui.components.accountTone
import com.qtide.app.ui.components.rememberCopyAction
import com.qtide.app.ui.components.rememberNow
import com.qtide.app.ui.components.relativeTimeLabel
import com.qtide.app.ui.home.HomeViewModel
import com.qtide.core.model.Service

private const val DASH = "\u2014"

/**
 * Service detail: the single identity card (brand tile, name, status pill, account label and
 * tonal plan/country/quality chips), flat Account label/value rows, body actions (Verify
 * account + Sign out confirmation, or a full-width Sign in) and flat expandable rows for the
 * quality explanation and recent activity, then a diagnostics link.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ServiceDetailScreen(
    service: Service,
    onBack: () -> Unit,
    onSignIn: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    viewModel: HomeViewModel = viewModel(),
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val container = remember { AppContainer.from(context) }
    val state by viewModel.state.collectAsStateWithLifecycle()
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
    val chips = listOfNotNull(
        signedDetails?.plan,
        signedDetails?.country,
        signedDetails?.qualitySummary,
    ).filter { it.isNotBlank() }
    val verifyOkMsg = stringResource(R.string.service_detail_verify_ok, stored?.label ?: service.displayName)
    val verifyFailedMsg = stringResource(R.string.service_detail_verify_failed)

    QtideScaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            ExpressiveTopBar(
                title = service.displayName,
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
                EmphasizedCard(tone = EmphasizedTone.HERO) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        BrandTile(glyph = BrandGlyph.of(service), size = 56.dp)
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = service.displayName,
                                style = MaterialTheme.typography.headlineSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (!displayLabel.isNullOrBlank()) {
                                Text(
                                    text = displayLabel,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        StatusPill(
                            text = accountStatusLabel(account),
                            tone = accountTone(account),
                            loading = verifying,
                        )
                    }
                    if (chips.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            for (chip in chips) {
                                TonalChip(text = chip)
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            if (signedDetails != null) {
                SectionHeader(title = stringResource(R.string.service_detail_account_section))
                DetailRow(
                    label = stringResource(R.string.service_detail_label_plan),
                    value = signedDetails.plan?.takeIf { it.isNotBlank() } ?: DASH,
                )
                HorizontalDivider()
                DetailRow(
                    label = stringResource(R.string.service_detail_label_country),
                    value = signedDetails.country?.takeIf { it.isNotBlank() } ?: DASH,
                )
                HorizontalDivider()
                DetailRow(
                    label = stringResource(R.string.service_detail_label_quality),
                    value = signedDetails.qualitySummary?.takeIf { it.isNotBlank() } ?: DASH,
                )
                HorizontalDivider()
                DetailRow(
                    label = stringResource(R.string.service_detail_label_last_check),
                    value = relativeTimeLabel(state.lastCheckAt[service], now),
                )
                if (problemMessage != null) {
                    Text(
                        text = problemMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (account is AccountUiState.Error) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(top = 4.dp, bottom = 4.dp),
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilledTonalButton(
                        onClick = {
                            viewModel.verify(service) { ok ->
                                copyAction.showMessage(if (ok) verifyOkMsg else verifyFailedMsg)
                            }
                        },
                        enabled = !verifying,
                    ) {
                        if (verifying) {
                            CircularWavyProgressIndicator(modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(stringResource(R.string.service_detail_verify))
                    }
                    TextButton(onClick = { confirmRemove = true }) {
                        Text(
                            text = stringResource(R.string.service_detail_sign_out),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
                if (account is AccountUiState.NeedsReauth || account is AccountUiState.Error) {
                    Button(
                        onClick = onSignIn,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                    ) {
                        Text(stringResource(R.string.service_detail_sign_in))
                    }
                }
            } else {
                val message = when (account) {
                    is AccountUiState.NeedsReauth -> account.message
                    is AccountUiState.Error -> stringResource(R.string.account_error, account.message)
                    else -> stringResource(R.string.sign_in_to_use, service.displayName)
                }
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (account is AccountUiState.Error) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.padding(top = 8.dp, bottom = 12.dp),
                )
                Button(
                    onClick = onSignIn,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.service_detail_sign_in))
                }
            }

            Spacer(Modifier.height(20.dp))
            ExpandableRow(
                title = stringResource(R.string.service_detail_quality_title),
                expanded = qualityExpanded,
                onToggle = { qualityExpanded = !qualityExpanded },
            ) {
                Text(
                    text = stringResource(R.string.service_detail_quality_note),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            HorizontalDivider()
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
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (entry in lastRequests) {
                            Text(
                                text = entry.format(),
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                            )
                        }
                    }
                }
            }
            HorizontalDivider()
            FlatRow(
                title = stringResource(R.string.service_detail_diagnostics_open, service.displayName),
                iconRes = R.drawable.ic_symbol_science,
                trailingIconRes = R.drawable.ic_symbol_chevron_right,
                onClick = onOpenDiagnostics,
            )
            Spacer(Modifier.height(32.dp))
        }
    }

    if (confirmRemove) {
        ConfirmDialog(
            title = stringResource(R.string.account_remove_title),
            text = stringResource(R.string.account_remove_text, service.displayName),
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

@Composable
private fun TonalChip(text: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.End,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
