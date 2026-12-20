package com.qtide.app.ui.settings

import android.content.Intent
import android.os.Build
import android.text.format.Formatter
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.qtide.app.AppContainer
import com.qtide.app.R
import com.qtide.app.data.SettingsStore
import com.qtide.app.service.ServerController
import com.qtide.app.ui.components.CenteredContent
import com.qtide.app.ui.components.ConfirmDialog
import com.qtide.app.ui.components.EmphasizedCard
import com.qtide.app.ui.components.EmphasizedTone
import com.qtide.app.ui.components.ExpressiveTopBar
import com.qtide.app.ui.components.FlatRow
import com.qtide.app.ui.components.PillSegmentedControl
import com.qtide.app.ui.components.QtideAppIcon
import com.qtide.app.ui.components.QtideDivider
import com.qtide.app.ui.components.QtideScaffold
import com.qtide.app.ui.components.QtideSnackbarHost
import com.qtide.app.ui.components.BatterySetupCard
import com.qtide.app.ui.components.SectionHeader
import com.qtide.app.ui.components.SettingRow
import com.qtide.app.ui.components.StatusPill
import com.qtide.app.ui.components.StatusTone
import com.qtide.app.ui.components.StepperRow
import com.qtide.app.ui.components.SwitchRow
import com.qtide.app.ui.components.SymbolIcon
import com.qtide.app.ui.components.rememberCopyAction
import com.qtide.app.ui.theme.ThemeMode
import com.qtide.app.update.UpdateState
import com.qtide.app.util.AppLocale
import com.qtide.app.util.appVersionCode
import com.qtide.core.search.ExplicitPolicy
import com.qtide.core.util.QtideVersion

/**
 * Settings: the updates card at the top (app icon, name and live update status — tapping it
 * opens the Updates page), then a short grouped list of categories. Each category opens its
 * own full-screen page (back arrow in the top bar) with flat rows, switches and section
 * headers; About stays at the very bottom of the list.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenGeneral: () -> Unit,
    onOpenMusic: () -> Unit,
    onOpenServer: () -> Unit,
    onOpenData: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenUpdates: () -> Unit,
) {
    val scrollState = rememberScrollState()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())

    QtideScaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            ExpressiveTopBar(
                title = stringResource(R.string.settings_title),
                onBack = onBack,
                scrollBehavior = scrollBehavior,
            )
        },
    ) { padding ->
        CenteredContent(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding),
            scrollState = scrollState,
        ) {
            Column(
                modifier = Modifier.padding(top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SettingsUpdateCard(onClick = onOpenUpdates)
                SettingsCategoryRow(
                    iconRes = R.drawable.ic_symbol_settings,
                    title = stringResource(R.string.settings_general_title),
                    supporting = stringResource(R.string.settings_general_summary),
                    onClick = onOpenGeneral,
                )
                SettingsCategoryRow(
                    iconRes = R.drawable.ic_symbol_library_music,
                    title = stringResource(R.string.settings_music_title),
                    supporting = stringResource(R.string.settings_music_summary),
                    onClick = onOpenMusic,
                )
                SettingsCategoryRow(
                    iconRes = R.drawable.ic_symbol_play_arrow,
                    title = stringResource(R.string.settings_server_section),
                    supporting = stringResource(R.string.settings_server_summary),
                    onClick = onOpenServer,
                )
                SettingsCategoryRow(
                    iconRes = R.drawable.ic_symbol_shield,
                    title = stringResource(R.string.settings_data_title),
                    supporting = stringResource(R.string.settings_data_summary),
                    onClick = onOpenData,
                )
                SettingsCategoryRow(
                    iconRes = R.drawable.ic_symbol_info,
                    title = stringResource(R.string.settings_about_title),
                    supporting = stringResource(R.string.settings_about_summary),
                    onClick = onOpenAbout,
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

/**
 * Embedded update entry on the Settings root: the Qtide app icon, the app name and version
 * and a live status pill (or a short hint before the first check). The whole card opens the
 * Updates page.
 */
@Composable
private fun SettingsUpdateCard(onClick: () -> Unit) {
    val context = LocalContext.current
    val container = remember { AppContainer.from(context) }
    val updateState by container.updates.state.collectAsStateWithLifecycle()
    val versionCode = remember { appVersionCode(context) }
    val statusText: String?
    val statusTone: StatusTone
    val statusLoading: Boolean
    when (val s = updateState) {
        UpdateState.Idle -> {
            statusText = null
            statusTone = StatusTone.INFO
            statusLoading = false
        }
        UpdateState.Checking -> {
            statusText = stringResource(R.string.updates_status_checking)
            statusTone = StatusTone.STARTING
            statusLoading = true
        }
        is UpdateState.UpToDate -> {
            statusText = stringResource(R.string.updates_status_up_to_date)
            statusTone = StatusTone.RUNNING
            statusLoading = false
        }
        is UpdateState.Available -> {
            statusText = stringResource(R.string.updates_status_available)
            statusTone = StatusTone.WARNING
            statusLoading = false
        }
        is UpdateState.Downloading -> {
            statusText = stringResource(R.string.updates_downloading)
            statusTone = StatusTone.WARNING
            statusLoading = false
        }
        is UpdateState.Downloaded -> {
            statusText = stringResource(R.string.updates_ready)
            statusTone = StatusTone.RUNNING
            statusLoading = false
        }
        is UpdateState.DownloadFailed -> {
            statusText = stringResource(R.string.updates_status_download_failed)
            statusTone = StatusTone.ERROR
            statusLoading = false
        }
        is UpdateState.CheckFailed -> {
            statusText = stringResource(R.string.updates_status_check_failed)
            statusTone = StatusTone.ERROR
            statusLoading = false
        }
    }
    val muted = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
    EmphasizedCard(
        tone = EmphasizedTone.PRIMARY,
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            QtideAppIcon(size = 52.dp)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 24.sp,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(
                        R.string.settings_about_version,
                        "${QtideVersion.MANIFEST} ($versionCode)",
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                painter = painterResource(R.drawable.ic_symbol_chevron_right),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(22.dp),
            )
        }
        if (statusText != null) {
            StatusPill(
                text = statusText,
                tone = statusTone,
                loading = statusLoading,
                small = true,
            )
        } else {
            Text(
                text = stringResource(R.string.settings_update_tap_hint),
                style = MaterialTheme.typography.bodySmall,
                color = muted,
            )
        }
    }
}

/** Rounded category row with an icon tile, title, one-line summary and a chevron. */
@Composable
private fun SettingsCategoryRow(
    @DrawableRes iconRes: Int,
    title: String,
    supporting: String,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = scheme.surfaceContainerLow,
        contentColor = scheme.onSurface,
    ) {
        Row(
            modifier = Modifier
                .defaultMinSize(minHeight = 72.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Surface(
                modifier = Modifier.size(44.dp),
                shape = RoundedCornerShape(14.dp),
                color = scheme.secondaryContainer,
                contentColor = scheme.onSecondaryContainer,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(iconRes),
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(text = title, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = supporting,
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 2,
                )
            }
            Icon(
                painter = painterResource(R.drawable.ic_symbol_chevron_right),
                contentDescription = null,
                modifier = Modifier.size(22.dp),
                tint = scheme.onSurfaceVariant,
            )
        }
    }
}

/** Shared shell for a Settings sub-page: back arrow, collapsible title, centered content. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SettingsSubPage(
    title: String,
    onBack: () -> Unit,
    snackbarHostState: SnackbarHostState? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scrollState = rememberScrollState()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    QtideScaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            ExpressiveTopBar(
                title = title,
                onBack = onBack,
                scrollBehavior = scrollBehavior,
            )
        },
        snackbarHost = {
            if (snackbarHostState != null) QtideSnackbarHost(snackbarHostState)
        },
    ) { padding ->
        CenteredContent(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding),
            scrollState = scrollState,
        ) {
            content()
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun policyLabel(policy: ExplicitPolicy): String = stringResource(
    when (policy) {
        ExplicitPolicy.EXPLICIT_FIRST -> R.string.settings_explicit_first
        ExplicitPolicy.CLEAN_FIRST -> R.string.settings_explicit_clean_first
        ExplicitPolicy.ANY -> R.string.settings_explicit_any
    },
)

/** "General" page: Appearance (theme, dynamic color, language) and App (explicit policy). */
@Composable
fun SettingsGeneralPage(onBack: () -> Unit) {
    val context = LocalContext.current
    val container = remember { AppContainer.from(context) }
    val settings = container.settings
    // AppState does not carry these plain preferences, so its StateFlow conflates equal
    // snapshots; observing the settings revision directly makes every control refresh.
    val revision by settings.revision.collectAsStateWithLifecycle()
    val themeMode = remember(revision) { settings.themeMode }
    val dynamicColor = remember(revision) { settings.dynamicColor }
    val language = remember(revision) { settings.language }
    var languageOpen by rememberSaveable { mutableStateOf(false) }
    var pendingLanguage by rememberSaveable { mutableStateOf(AppLocale.ENGLISH) }

    SettingsSubPage(title = stringResource(R.string.settings_general_title), onBack = onBack) {
        SectionHeader(title = stringResource(R.string.settings_appearance_section))
        Text(
            text = stringResource(R.string.settings_theme_mode),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, bottom = 2.dp),
        )
        val mode = ThemeMode.fromKey(themeMode)
        PillSegmentedControl(
            options = ThemeMode.entries.map { stringResource(it.labelRes) },
            selectedIndex = mode.ordinal,
            onSelect = { index -> settings.themeMode = ThemeMode.entries[index].key },
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            SwitchRow(
                title = stringResource(R.string.settings_dynamic_color),
                supporting = stringResource(R.string.settings_dynamic_color_note),
                checked = dynamicColor,
                onCheckedChange = { settings.dynamicColor = it },
                modifier = Modifier.padding(top = 6.dp),
            )
        }
        QtideDivider(modifier = Modifier.padding(top = 4.dp))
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

        SectionHeader(title = stringResource(R.string.settings_app_section))
        Text(
            text = stringResource(R.string.settings_explicit_policy),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, bottom = 2.dp),
        )
        val policy = remember(revision) { ExplicitPolicy.fromKey(settings.explicitPolicy) }
        PillSegmentedControl(
            options = ExplicitPolicy.entries.map { policyLabel(it) },
            selectedIndex = policy.ordinal,
            onSelect = { index -> settings.explicitPolicy = ExplicitPolicy.entries[index].key },
        )
        Text(
            text = stringResource(R.string.settings_explicit_policy_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, bottom = 6.dp),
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
}

/** "Server" page: start switches, Diagnostics & logs and the experimental BitChord switch. */
@Composable
fun SettingsServerPage(
    onBack: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    onOpenLogs: () -> Unit,
) {
    val context = LocalContext.current
    val container = remember { AppContainer.from(context) }
    val settings = container.settings
    val revision by settings.revision.collectAsStateWithLifecycle()
    val serverAutostart = remember(revision) { settings.serverAutostart }
    val serverBoot = remember(revision) { settings.serverBoot }
    val logToFile = remember(revision) { settings.logToFile }
    val bitchordAuth = remember(revision) { settings.bitchordAuthEnabled }
    val lanSharing = remember(revision) { settings.lanSharingEnabled }
    val idleMinutes = remember(revision) { settings.idleAutoStopMinutes }
    val serverPort = remember(revision) { settings.port }
    var idleOpen by rememberSaveable { mutableStateOf(false) }
    var portOpen by rememberSaveable { mutableStateOf(false) }
    var portInput by rememberSaveable { mutableStateOf("") }

    SettingsSubPage(title = stringResource(R.string.settings_server_section), onBack = onBack) {
        SectionHeader(title = stringResource(R.string.settings_server_section))
        BatterySetupCard(modifier = Modifier.padding(bottom = 6.dp))
        SwitchRow(
            title = stringResource(R.string.settings_autostart),
            checked = serverAutostart,
            onCheckedChange = { settings.serverAutostart = it },
        )
        QtideDivider()
        SwitchRow(
            title = stringResource(R.string.settings_boot),
            checked = serverBoot,
            onCheckedChange = { settings.serverBoot = it },
        )

        SectionHeader(title = stringResource(R.string.settings_idle_section))
        SettingRow(
            title = stringResource(R.string.settings_idle_auto_stop),
            supporting = stringResource(R.string.settings_idle_auto_stop_note),
            trailingText = idleAutoStopLabel(idleMinutes),
            trailingIconRes = R.drawable.ic_symbol_chevron_right,
            onClick = { idleOpen = true },
        )

        SectionHeader(title = stringResource(R.string.settings_diagnostics_logs_section))
        FlatRow(
            title = stringResource(R.string.diagnostics_title),
            iconRes = R.drawable.ic_symbol_bug_report,
            trailingIconRes = R.drawable.ic_symbol_chevron_right,
            onClick = onOpenDiagnostics,
        )
        QtideDivider()
        FlatRow(
            title = stringResource(R.string.logs_title),
            iconRes = R.drawable.ic_symbol_terminal,
            trailingIconRes = R.drawable.ic_symbol_chevron_right,
            onClick = onOpenLogs,
        )
        QtideDivider()
        SwitchRow(
            title = stringResource(R.string.settings_log_file),
            checked = logToFile,
            onCheckedChange = { settings.logToFile = it },
        )

        SectionHeader(title = stringResource(R.string.settings_advanced_section))
        SettingRow(
            title = stringResource(R.string.settings_port_title),
            supporting = stringResource(R.string.settings_port_note),
            trailingText = serverPort.toString(),
            trailingIconRes = R.drawable.ic_symbol_chevron_right,
            onClick = {
                portInput = serverPort.toString()
                portOpen = true
            },
        )
        QtideDivider()
        SwitchRow(
            title = stringResource(R.string.settings_lan_sharing),
            supporting = stringResource(R.string.settings_lan_sharing_note),
            checked = lanSharing,
            onCheckedChange = { enabled ->
                settings.lanSharingEnabled = enabled
                // Bind host and accepted Host names change with this switch: rebind now.
                ServerController.restartIfActive(context)
            },
        )
        QtideDivider()
        SwitchRow(
            title = stringResource(R.string.settings_bitchord_auth),
            supporting = stringResource(R.string.settings_bitchord_auth_note),
            checked = bitchordAuth,
            onCheckedChange = { settings.bitchordAuthEnabled = it },
        )
    }

    if (portOpen) {
        val parsed = portInput.trim().toIntOrNull()
        val valid = parsed != null && parsed in SettingsStore.MIN_PORT..SettingsStore.MAX_PORT
        AlertDialog(
            onDismissRequest = { portOpen = false },
            title = { Text(stringResource(R.string.settings_port_dialog_title)) },
            text = {
                Column {
                    OutlinedTextField(
                        value = portInput,
                        onValueChange = { next -> portInput = next.filter { it.isDigit() }.take(5) },
                        label = { Text(stringResource(R.string.settings_port_label)) },
                        singleLine = true,
                        isError = portInput.isNotEmpty() && !valid,
                        supportingText = {
                            Text(
                                stringResource(
                                    if (portInput.isNotEmpty() && !valid) {
                                        R.string.settings_port_invalid
                                    } else {
                                        R.string.settings_port_hint
                                    },
                                ),
                            )
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Done,
                        ),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = valid,
                    onClick = {
                        portOpen = false
                        if (parsed != null && parsed != settings.port) {
                            settings.serverPort = parsed
                            // Port is read at bind time: rebind the running server now.
                            ServerController.restartIfActive(context)
                        }
                    },
                ) {
                    Text(stringResource(R.string.settings_port_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { portOpen = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    if (idleOpen) {
        AlertDialog(
            onDismissRequest = { idleOpen = false },
            title = { Text(stringResource(R.string.settings_idle_auto_stop)) },
            text = {
                Column(modifier = Modifier.selectableGroup()) {
                    SettingsStore.IDLE_AUTO_STOP_OPTIONS.forEach { minutes ->
                        LanguageOption(
                            label = idleAutoStopLabel(minutes),
                            selected = idleMinutes == minutes,
                            onClick = {
                                settings.idleAutoStopMinutes = minutes
                                idleOpen = false
                            },
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { idleOpen = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}

@Composable
private fun idleAutoStopLabel(minutes: Int): String =
    if (minutes <= 0) {
        stringResource(R.string.settings_idle_never)
    } else {
        stringResource(R.string.settings_idle_minutes, minutes)
    }

/** "Data" page: cache usage and limits, clear cache, backup, privacy note. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsDataPage(
    onBack: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenPrivacy: () -> Unit,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val container = remember { AppContainer.from(context) }
    val settings = container.settings
    val revision by settings.revision.collectAsStateWithLifecycle()
    val cacheMaxMb = remember(revision) { settings.cacheMaxMb }
    val cacheMaxFiles = remember(revision) { settings.cacheMaxFiles }
    val snackbarHostState = remember { SnackbarHostState() }
    val copyAction = rememberCopyAction(snackbarHostState)
    var cacheTick by remember { mutableIntStateOf(0) }
    var confirmClearCache by rememberSaveable { mutableStateOf(false) }

    val usedBytes = remember(revision, cacheTick) { container.audioCacheBytes() }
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

    SettingsSubPage(
        title = stringResource(R.string.settings_data_title),
        onBack = onBack,
        snackbarHostState = snackbarHostState,
    ) {
        SectionHeader(title = stringResource(R.string.settings_storage_section))
        Column(modifier = Modifier.padding(vertical = 8.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 32.dp)
                    .padding(horizontal = 4.dp),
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
                    .padding(top = 8.dp, bottom = 4.dp),
            )
        }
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
        QtideDivider()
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
        QtideDivider()
        FlatRow(
            title = stringResource(R.string.settings_cache_clear),
            iconRes = R.drawable.ic_symbol_delete,
            onClick = { confirmClearCache = true },
        )
        QtideDivider()
        FlatRow(
            title = stringResource(R.string.backup_title),
            iconRes = R.drawable.ic_symbol_shield,
            trailingIconRes = R.drawable.ic_symbol_chevron_right,
            onClick = onOpenBackup,
        )

        SectionHeader(title = stringResource(R.string.settings_privacy_title))
        FlatRow(
            title = stringResource(R.string.settings_privacy_open),
            iconRes = R.drawable.ic_symbol_lock,
            trailingIconRes = R.drawable.ic_symbol_chevron_right,
            onClick = onOpenPrivacy,
        )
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
}

/** "About" page: support rows (help, donate, GitHub) and app rows (setup wizard, version). */
@Composable
fun SettingsAboutPage(
    onBack: () -> Unit,
    onOpenHelp: () -> Unit,
    onOpenDonate: () -> Unit,
    onOpenOnboarding: () -> Unit,
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val copyAction = rememberCopyAction(snackbarHostState)
    val githubUrl = stringResource(R.string.settings_github_url)
    val openFailedMsg = stringResource(R.string.help_open_failed)

    SettingsSubPage(
        title = stringResource(R.string.settings_about_title),
        onBack = onBack,
        snackbarHostState = snackbarHostState,
    ) {
        SectionHeader(title = stringResource(R.string.settings_support_section))
        FlatRow(
            title = stringResource(R.string.help_title),
            iconRes = R.drawable.ic_symbol_help,
            trailingIconRes = R.drawable.ic_symbol_chevron_right,
            onClick = onOpenHelp,
        )
        QtideDivider()
        FlatRow(
            title = stringResource(R.string.settings_donate),
            iconRes = R.drawable.ic_symbol_favorite,
            trailingIconRes = R.drawable.ic_symbol_chevron_right,
            onClick = onOpenDonate,
        )
        QtideDivider()
        FlatRow(
            title = stringResource(R.string.settings_github),
            supporting = stringResource(R.string.settings_github_sub),
            iconRes = R.drawable.ic_symbol_open_in_new,
            onClick = {
                val ok = runCatching {
                    context.startActivity(Intent(Intent.ACTION_VIEW, githubUrl.toUri()))
                }.isSuccess
                if (!ok) copyAction.showMessage(openFailedMsg)
            },
        )

        SectionHeader(title = stringResource(R.string.settings_app_section))
        FlatRow(
            title = stringResource(R.string.settings_onboarding_again),
            iconRes = R.drawable.ic_symbol_refresh,
            trailingIconRes = R.drawable.ic_symbol_chevron_right,
            onClick = onOpenOnboarding,
        )
        QtideDivider()
        FlatRow(
            title = stringResource(
                R.string.settings_about_version,
                "${QtideVersion.MANIFEST} (${appVersionCode(context)})",
            ),
            iconRes = R.drawable.ic_symbol_info,
        )
    }
}

/** Privacy note page opened from the Data page. */
@Composable
fun SettingsPrivacyPage(onBack: () -> Unit) {
    SettingsSubPage(title = stringResource(R.string.settings_privacy_title), onBack = onBack) {
        Text(
            text = stringResource(R.string.settings_privacy_body),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 12.dp, start = 4.dp, end = 4.dp),
        )
    }
}

/** Radio row inside the Settings language dialog ("English" / "Türkçe"). */
@Composable
internal fun LanguageOption(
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
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        )
    }
}
