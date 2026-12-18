package com.qtide.app.ui.settings

import android.content.Intent
import android.os.Build
import android.text.format.Formatter
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHostState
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
import com.qtide.app.ui.components.ConfirmDialog
import com.qtide.app.ui.components.ExpressiveTopBar
import com.qtide.app.ui.components.QtideScaffold
import com.qtide.app.ui.components.QtideSnackbarHost
import com.qtide.app.ui.components.SectionHeader
import com.qtide.app.ui.components.SettingRow
import com.qtide.app.ui.components.StepperRow
import com.qtide.app.ui.components.SwitchRow
import com.qtide.app.ui.components.SymbolIcon
import com.qtide.app.ui.components.rememberCopyAction
import com.qtide.app.ui.home.HomeViewModel
import com.qtide.app.ui.theme.ThemeMode
import com.qtide.app.util.AppLocale
import com.qtide.core.util.QtideVersion

/** Title above an M3 ListItem group card. */
@Composable
private fun SettingsSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    SectionHeader(title = title, modifier = Modifier.padding(top = 8.dp))
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(content = content)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    onOpenLogs: () -> Unit,
    onOpenOnboarding: () -> Unit,
    viewModel: HomeViewModel = viewModel(),
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val container = remember { AppContainer.from(context) }
    val settings = viewModel.settings
    val appState by viewModel.state.collectAsStateWithLifecycle()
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            SettingsSection(title = stringResource(R.string.settings_appearance_section)) {
                Column(
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = stringResource(R.string.settings_theme_mode),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    val mode = ThemeMode.fromKey(settings.themeMode)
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
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    SwitchRow(
                        title = stringResource(R.string.settings_dynamic_color),
                        supporting = stringResource(R.string.settings_dynamic_color_note),
                        checked = settings.dynamicColor,
                        onCheckedChange = { settings.dynamicColor = it },
                    )
                }
                SettingRow(
                    title = stringResource(R.string.settings_language),
                    trailingText = stringResource(
                        if (settings.language == AppLocale.TURKISH) R.string.language_turkish else R.string.language_english,
                    ),
                    trailingIcon = Icons.Default.ChevronRight,
                    onClick = {
                        pendingLanguage = settings.language
                        languageOpen = true
                    },
                )
            }

            SettingsSection(title = stringResource(R.string.settings_server_section)) {
                SwitchRow(
                    title = stringResource(R.string.settings_autostart),
                    checked = settings.serverAutostart,
                    onCheckedChange = { settings.serverAutostart = it },
                )
                SwitchRow(
                    title = stringResource(R.string.settings_boot),
                    checked = settings.serverBoot,
                    onCheckedChange = { settings.serverBoot = it },
                )
                Text(
                    text = stringResource(R.string.settings_port, settings.port),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }

            SettingsSection(title = stringResource(R.string.settings_cache_section)) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    val usedBytes = remember(appState, cacheTick) { container.audioCacheBytes() }
                    Text(
                        text = stringResource(
                            R.string.settings_cache_size,
                            Formatter.formatShortFileSize(context, usedBytes),
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    StepperRow(
                        label = stringResource(R.string.settings_cache_mb, settings.cacheMaxMb),
                        value = settings.cacheMaxMb,
                        step = 50,
                        min = SettingsStore.MIN_CACHE_MB,
                        max = SettingsStore.MAX_CACHE_MB,
                        onChange = { settings.cacheMaxMb = it },
                    )
                    StepperRow(
                        label = stringResource(R.string.settings_cache_files, settings.cacheMaxFiles),
                        value = settings.cacheMaxFiles,
                        step = 1,
                        min = SettingsStore.MIN_CACHE_FILES,
                        max = SettingsStore.MAX_CACHE_FILES,
                        onChange = { settings.cacheMaxFiles = it },
                    )
                    Spacer(Modifier.height(4.dp))
                    FilledTonalButton(onClick = { confirmClearCache = true }) {
                        Text(stringResource(R.string.settings_cache_clear))
                    }
                }
            }

            SettingsSection(title = stringResource(R.string.settings_diagnostics_logs_section)) {
                SettingRow(
                    title = stringResource(R.string.home_diagnostics_button),
                    icon = Icons.Default.BugReport,
                    trailingIcon = Icons.Default.ChevronRight,
                    onClick = onOpenDiagnostics,
                )
                SettingRow(
                    title = stringResource(R.string.logs_title),
                    icon = Icons.Default.Description,
                    trailingIcon = Icons.Default.ChevronRight,
                    onClick = onOpenLogs,
                )
                SwitchRow(
                    title = stringResource(R.string.settings_log_file),
                    checked = settings.logToFile,
                    onCheckedChange = { settings.logToFile = it },
                )
                SettingRow(
                    title = stringResource(R.string.settings_copy_logs),
                    icon = Icons.Default.ContentCopy,
                    onClick = { copyAction.copyWithMessage(container.log.formatAll(), logsCopiedMsg) },
                )
            }

            SettingsSection(title = stringResource(R.string.settings_advanced_section)) {
                SwitchRow(
                    title = stringResource(R.string.settings_bitchord_auth),
                    supporting = stringResource(R.string.settings_bitchord_auth_note),
                    checked = settings.bitchordAuthEnabled,
                    onCheckedChange = { settings.bitchordAuthEnabled = it },
                )
                SettingRow(
                    title = stringResource(R.string.settings_onboarding_again),
                    icon = Icons.Default.RestartAlt,
                    trailingIcon = Icons.Default.ChevronRight,
                    onClick = onOpenOnboarding,
                )
            }

            SettingsSection(title = stringResource(R.string.settings_about_section)) {
                SettingRow(
                    title = stringResource(R.string.settings_about_version, QtideVersion.MANIFEST),
                    icon = Icons.Default.Info,
                )
                SettingRow(
                    title = "GitHub",
                    supporting = aboutLink,
                    icon = Icons.Default.OpenInNew,
                    onClick = {
                        val ok = runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, aboutLink.toUri()))
                        }.isSuccess
                        if (!ok) copyAction.showMessage(resources.getString(R.string.connections_open_failed))
                    },
                )
                SettingRow(
                    title = stringResource(R.string.settings_privacy_open),
                    icon = Icons.Default.PrivacyTip,
                    trailingIcon = Icons.Default.ChevronRight,
                    onClick = { privacyOpen = true },
                )
            }
            Spacer(Modifier.height(20.dp))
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

/** Radio row inside the Settings language dialog (\"English\" / \"Türkçe\"). */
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
