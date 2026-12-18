package com.qtide.app.ui.settings

import android.content.Intent
import android.os.Build
import android.text.format.Formatter
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.qtide.app.AppContainer
import com.qtide.app.R
import com.qtide.app.data.SettingsStore
import com.qtide.app.service.ServerController
import com.qtide.app.ui.components.CenteredContent
import com.qtide.app.ui.components.ConfirmDialog
import com.qtide.app.ui.components.ExpressiveTopBar
import com.qtide.app.ui.components.FlatRow
import com.qtide.app.ui.components.QtideScaffold
import com.qtide.app.ui.components.QtideSnackbarHost
import com.qtide.app.ui.components.SectionHeader
import com.qtide.app.ui.components.SettingRow
import com.qtide.app.ui.components.StepperRow
import com.qtide.app.ui.components.SwitchRow
import com.qtide.app.ui.components.SymbolIcon
import com.qtide.app.ui.components.rememberCopyAction
import com.qtide.app.ui.components.rememberNow
import com.qtide.app.ui.home.HomeViewModel
import com.qtide.app.ui.theme.ThemeMode
import com.qtide.app.update.UpdateInfo
import com.qtide.app.update.UpdateState
import com.qtide.app.util.AppLocale
import com.qtide.app.util.appVersionCode
import com.qtide.core.util.QtideVersion

/**
 * Settings: flat groups with section headers and thin dividers (no cards), a single emphasized
 * surface only when an update is available (Updates row, added by the update phase).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    onOpenLogs: () -> Unit,
    onOpenOnboarding: () -> Unit,
    onOpenHelp: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenUpdates: () -> Unit,
    onOpenDonate: () -> Unit,
    viewModel: HomeViewModel = viewModel(),
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val container = remember { AppContainer.from(context) }
    val settings = viewModel.settings
    val appState by viewModel.state.collectAsStateWithLifecycle()
    // AppState does not carry the plain preferences below, so its StateFlow conflates equal
    // snapshots; observing the settings revision directly makes every switch/stepper refresh.
    val revision by settings.revision.collectAsStateWithLifecycle()
    val themeMode = remember(revision) { settings.themeMode }
    val dynamicColor = remember(revision) { settings.dynamicColor }
    val language = remember(revision) { settings.language }
    val serverAutostart = remember(revision) { settings.serverAutostart }
    val serverBoot = remember(revision) { settings.serverBoot }
    val cacheMaxMb = remember(revision) { settings.cacheMaxMb }
    val cacheMaxFiles = remember(revision) { settings.cacheMaxFiles }
    val logToFile = remember(revision) { settings.logToFile }
    val bitchordAuth = remember(revision) { settings.bitchordAuthEnabled }
    val updateLastCheck = remember(revision) { settings.updateLastCheck }
    val updateState by container.updates.state.collectAsStateWithLifecycle()
    val now = rememberNow(30_000L)
    val logsCopiedMsg = stringResource(R.string.logs_copied)
    val snackbarHostState = remember { SnackbarHostState() }
    val copyAction = rememberCopyAction(snackbarHostState)
    var cacheTick by remember { mutableIntStateOf(0) }
    var confirmClearCache by rememberSaveable { mutableStateOf(false) }
    var privacyOpen by rememberSaveable { mutableStateOf(false) }
    var languageOpen by rememberSaveable { mutableStateOf(false) }
    var pendingLanguage by rememberSaveable { mutableStateOf(AppLocale.ENGLISH) }
    val scrollState = rememberScrollState()
    val topBarState = rememberTopAppBarState()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(topBarState)
    val aboutLink = stringResource(R.string.settings_about_link)
    val openFailedMsg = stringResource(R.string.help_open_failed)

    val usedBytes = remember(appState, cacheTick) { container.audioCacheBytes() }
    val cacheLimitBytes = cacheMaxMb.toLong() * 1024L * 1024L
    val cacheFraction by animateFloatAsState(
        targetValue = if (cacheLimitBytes <= 0L) {
            0f
        } else {
            (usedBytes.toDouble() / cacheLimitBytes.toDouble()).toFloat().coerceIn(0f, 1f)
        },
        animationSpec = tween(400),
        label = "cacheUsage",
    )

    QtideScaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            ExpressiveTopBar(
                title = stringResource(R.string.settings_title),
                onBack = onBack,
                scrollBehavior = scrollBehavior,
            )
        },
        snackbarHost = { QtideSnackbarHost(snackbarHostState) },
    ) { padding ->
        CenteredContent(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding),
            scrollState = scrollState,
        ) {
            // --- Appearance -------------------------------------------------------------
            SectionHeader(title = stringResource(R.string.settings_appearance_section))
            Text(
                text = stringResource(R.string.settings_theme_mode),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 6.dp),
            )
            val mode = ThemeMode.fromKey(themeMode)
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                ThemeMode.entries.forEachIndexed { index, entry ->
                    SegmentedButton(
                        selected = entry == mode,
                        onClick = { settings.themeMode = entry.key },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = ThemeMode.entries.size,
                        ),
                    ) {
                        Text(stringResource(entry.labelRes), maxLines = 1)
                    }
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                SwitchRow(
                    title = stringResource(R.string.settings_dynamic_color),
                    supporting = stringResource(R.string.settings_dynamic_color_note),
                    checked = dynamicColor,
                    onCheckedChange = { settings.dynamicColor = it },
                )
            }
            HorizontalDivider()
            SettingRow(
                title = stringResource(R.string.settings_language),
                trailingText = stringResource(
                    if (language == AppLocale.TURKISH) R.string.language_turkish else R.string.language_english,
                ),
                trailingIconRes = R.drawable.ic_symbol_chevron_right,
                onClick = {
                    pendingLanguage = language
                    languageOpen = true
                },
            )

            // --- Server -----------------------------------------------------------------
            SectionHeader(title = stringResource(R.string.settings_server_section))
            SwitchRow(
                title = stringResource(R.string.settings_autostart),
                checked = serverAutostart,
                onCheckedChange = { settings.serverAutostart = it },
            )
            HorizontalDivider()
            SwitchRow(
                title = stringResource(R.string.settings_boot),
                checked = serverBoot,
                onCheckedChange = { settings.serverBoot = it },
            )
            HorizontalDivider()
            FlatRow(
                title = stringResource(R.string.settings_port_label),
                trailingText = stringResource(R.string.settings_port_fixed, settings.port),
            )

            // --- Updates ----------------------------------------------------------------
            SectionHeader(title = stringResource(R.string.updates_title))
            val updateInfo = when (val s = updateState) {
                is UpdateState.Available -> s.info
                is UpdateState.Downloading -> s.info
                is UpdateState.Downloaded -> s.info
                is UpdateState.DownloadFailed -> s.info
                else -> null
            }
            if (updateInfo != null) {
                val checkedAt = (updateState as? UpdateState.Available)?.checkedAt ?: updateLastCheck
                UpdateHighlightRow(
                    info = updateInfo,
                    checkedAt = checkedAt,
                    now = now,
                    onClick = onOpenUpdates,
                )
            } else {
                val statusText = when (updateState) {
                    is UpdateState.UpToDate -> stringResource(R.string.updates_status_up_to_date)
                    UpdateState.Checking -> stringResource(R.string.updates_status_checking)
                    else -> null
                }
                SettingRow(
                    title = stringResource(R.string.updates_title),
                    iconRes = R.drawable.ic_symbol_download,
                    trailingText = statusText,
                    trailingIconRes = R.drawable.ic_symbol_chevron_right,
                    onClick = onOpenUpdates,
                )
            }

            // --- Data & storage ---------------------------------------------------------
            SectionHeader(title = stringResource(R.string.settings_data_section))
            Column(modifier = Modifier.padding(vertical = 8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 32.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.settings_cache_label),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = stringResource(
                            R.string.settings_cache_usage,
                            Formatter.formatShortFileSize(context, usedBytes),
                            Formatter.formatShortFileSize(context, cacheLimitBytes),
                        ),
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                LinearProgressIndicator(
                    progress = { cacheFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 8.dp),
                )
                StepperRow(
                    label = stringResource(R.string.settings_cache_max_mb),
                    value = cacheMaxMb,
                    step = 50,
                    min = SettingsStore.MIN_CACHE_MB,
                    max = SettingsStore.MAX_CACHE_MB,
                    onChange = {
                        settings.cacheMaxMb = it
                        // Apply the new limit to the live cache immediately (trims if smaller).
                        ServerController.applyCacheLimits(settings.cacheMaxMb, settings.cacheMaxFiles)
                        cacheTick++
                    },
                )
                HorizontalDivider()
                StepperRow(
                    label = stringResource(R.string.settings_cache_max_files),
                    value = cacheMaxFiles,
                    step = 1,
                    min = SettingsStore.MIN_CACHE_FILES,
                    max = SettingsStore.MAX_CACHE_FILES,
                    onChange = {
                        settings.cacheMaxFiles = it
                        ServerController.applyCacheLimits(settings.cacheMaxMb, settings.cacheMaxFiles)
                        cacheTick++
                    },
                )
                HorizontalDivider()
                FlatRow(
                    title = stringResource(R.string.settings_cache_clear),
                    iconRes = R.drawable.ic_symbol_delete,
                    onClick = { confirmClearCache = true },
                )
                HorizontalDivider()
                FlatRow(
                    title = stringResource(R.string.backup_title),
                    iconRes = R.drawable.ic_symbol_shield,
                    trailingIconRes = R.drawable.ic_symbol_chevron_right,
                    onClick = onOpenBackup,
                )
            }

            // --- Diagnostics & logs -----------------------------------------------------
            SectionHeader(title = stringResource(R.string.settings_diagnostics_logs_section))
            FlatRow(
                title = stringResource(R.string.home_diagnostics_button),
                iconRes = R.drawable.ic_symbol_bug_report,
                trailingIconRes = R.drawable.ic_symbol_chevron_right,
                onClick = onOpenDiagnostics,
            )
            HorizontalDivider()
            FlatRow(
                title = stringResource(R.string.logs_title),
                iconRes = R.drawable.ic_symbol_terminal,
                trailingIconRes = R.drawable.ic_symbol_chevron_right,
                onClick = onOpenLogs,
            )
            HorizontalDivider()
            SwitchRow(
                title = stringResource(R.string.settings_log_file),
                checked = logToFile,
                onCheckedChange = { settings.logToFile = it },
            )
            HorizontalDivider()
            FlatRow(
                title = stringResource(R.string.settings_copy_logs),
                iconRes = R.drawable.ic_symbol_content_copy,
                onClick = { copyAction.copyWithMessage(container.log.formatAll(), logsCopiedMsg) },
            )

            // --- Advanced ---------------------------------------------------------------
            SectionHeader(title = stringResource(R.string.settings_advanced_section))
            SwitchRow(
                title = stringResource(R.string.settings_bitchord_auth),
                supporting = stringResource(R.string.settings_bitchord_auth_note),
                checked = bitchordAuth,
                onCheckedChange = { settings.bitchordAuthEnabled = it },
            )
            HorizontalDivider()
            SettingRow(
                title = stringResource(R.string.settings_onboarding_again),
                trailingIconRes = R.drawable.ic_symbol_chevron_right,
                onClick = onOpenOnboarding,
            )

            // --- Support & about --------------------------------------------------------
            SectionHeader(title = stringResource(R.string.settings_support_section))
            FlatRow(
                title = stringResource(R.string.help_title),
                iconRes = R.drawable.ic_symbol_help,
                trailingIconRes = R.drawable.ic_symbol_chevron_right,
                onClick = onOpenHelp,
            )
            HorizontalDivider()
            FlatRow(
                title = stringResource(R.string.settings_support_donate),
                iconRes = R.drawable.ic_symbol_favorite,
                trailingIconRes = R.drawable.ic_symbol_chevron_right,
                onClick = onOpenDonate,
            )
            HorizontalDivider()
            FlatRow(
                title = "GitHub",
                supporting = aboutLink,
                iconRes = R.drawable.ic_symbol_open_in_new,
                onClick = {
                    val ok = runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, aboutLink.toUri()))
                    }.isSuccess
                    if (!ok) copyAction.showMessage(openFailedMsg)
                },
            )
            HorizontalDivider()
            FlatRow(
                title = stringResource(R.string.settings_privacy_open),
                iconRes = R.drawable.ic_symbol_lock,
                trailingIconRes = R.drawable.ic_symbol_chevron_right,
                onClick = { privacyOpen = true },
            )
            HorizontalDivider()
            FlatRow(
                title = stringResource(
                    R.string.settings_about_version,
                    "${QtideVersion.MANIFEST} (${appVersionCode(context)})",
                ),
                iconRes = R.drawable.ic_symbol_info,
            )
            Spacer(Modifier.height(24.dp))
        }
    }

    if (confirmClearCache) {
        ConfirmDialog(
            title = stringResource(R.string.settings_cache_clear),
            text = stringResource(R.string.settings_cache_clear_confirm),
            confirmLabel = stringResource(R.string.settings_cache_clear),
            onConfirm = {
                confirmClearCache = false
                val removed = container.clearAudioCache()
                cacheTick++
                copyAction.showMessage(resources.getString(R.string.settings_cache_cleared, removed))
            },
            onDismiss = { confirmClearCache = false },
        )
    }

    if (languageOpen) {
        AlertDialog(
            onDismissRequest = { languageOpen = false },
            title = { Text(stringResource(R.string.settings_language)) },
            text = {
                Column(modifier = Modifier.selectableGroup()) {
                    LanguageOption(
                        label = stringResource(R.string.language_english),
                        selected = pendingLanguage == AppLocale.ENGLISH,
                        onClick = { pendingLanguage = AppLocale.ENGLISH },
                    )
                    LanguageOption(
                        label = stringResource(R.string.language_turkish),
                        selected = pendingLanguage == AppLocale.TURKISH,
                        onClick = { pendingLanguage = AppLocale.TURKISH },
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val chosen = pendingLanguage
                        languageOpen = false
                        AppLocale.activity(context)?.let { AppLocale.apply(it, chosen) }
                    },
                ) {
                    Text(stringResource(R.string.language_apply))
                }
            },
            dismissButton = {
                TextButton(onClick = { languageOpen = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    if (privacyOpen) {
        ModalBottomSheet(
            onDismissRequest = { privacyOpen = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 24.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(R.string.settings_privacy_title),
                    style = MaterialTheme.typography.headlineSmall,
                )
                Text(
                    text = stringResource(R.string.settings_privacy_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(
                    onClick = { privacyOpen = false },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.signin_deezer_web_close))
                }
            }
        }
    }
}

/** The single emphasized Settings surface: shown only while an update is available. */
@Composable
private fun UpdateHighlightRow(
    info: UpdateInfo,
    checkedAt: Long,
    now: Long,
    onClick: () -> Unit,
) {
    val checkedLabel = stringResource(R.string.updates_checked_label, checkedAgoText(checkedAt, now))
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    ) {
        Row(
            modifier = Modifier
                .defaultMinSize(minHeight = 56.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SymbolIcon(
                iconRes = R.drawable.ic_symbol_download,
                contentDescription = null,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = stringResource(R.string.settings_update_available_row, info.version),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = stringResource(
                        R.string.settings_update_current_row,
                        QtideVersion.MANIFEST,
                        checkedLabel,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                )
            }
            SymbolIcon(
                iconRes = R.drawable.ic_symbol_chevron_right,
                contentDescription = null,
            )
        }
    }
}

/** Radio row inside the Settings language dialog ("English" / "Türkçe"). */
@Composable
private fun LanguageOption(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SymbolIcon(
            iconRes = if (selected) R.drawable.ic_symbol_check_circle else R.drawable.ic_symbol_radio_button_unchecked,
            contentDescription = null,
            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}
