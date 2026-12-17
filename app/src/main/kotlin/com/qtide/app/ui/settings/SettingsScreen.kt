package com.qtide.app.ui.settings

import android.os.Build
import android.text.format.Formatter
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.qtide.app.AppContainer
import com.qtide.app.R
import com.qtide.app.data.SettingsStore
import com.qtide.app.service.ServerController
import com.qtide.app.service.ServerState
import com.qtide.app.ui.components.QtideScaffold
import com.qtide.app.ui.components.QtideSnackbarHost
import com.qtide.app.ui.components.QtideTopBar
import com.qtide.app.ui.components.SectionCard
import com.qtide.app.ui.components.StepperRow
import com.qtide.app.ui.components.SwitchRow
import com.qtide.app.ui.components.rememberCopyAction
import com.qtide.app.ui.home.HomeViewModel
import com.qtide.app.ui.theme.ThemeMode
import com.qtide.core.util.QtideVersion

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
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

    QtideScaffold(
        topBar = { QtideTopBar(title = stringResource(R.string.settings_title), onBack = onBack) },
        snackbarHost = { QtideSnackbarHost(snackbarHostState) },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SectionCard(title = stringResource(R.string.settings_appearance_section)) {
                Text(
                    text = stringResource(R.string.settings_theme_mode),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(6.dp))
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
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    Spacer(Modifier.height(4.dp))
                    SwitchRow(
                        title = stringResource(R.string.settings_dynamic_color),
                        supporting = stringResource(R.string.settings_dynamic_color_note),
                        checked = settings.dynamicColor,
                        onCheckedChange = { settings.dynamicColor = it },
                    )
                }
            }

            SectionCard(title = stringResource(R.string.settings_server_section)) {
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
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.settings_port, settings.port),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val running = appState.server is ServerState.Running
                    Button(
                        onClick = { ServerController.start(context) },
                        enabled = appState.server !is ServerState.Running && appState.server !is ServerState.Starting,
                    ) { Text(stringResource(R.string.start)) }
                    OutlinedButton(
                        onClick = { ServerController.stop(context) },
                        enabled = running || appState.server is ServerState.Starting || appState.server is ServerState.PortBusy,
                    ) { Text(stringResource(R.string.stop)) }
                }
            }

            SectionCard(title = stringResource(R.string.settings_cache_section)) {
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
                val usedBytes = remember(appState, cacheTick) { container.audioCacheBytes() }
                Text(
                    text = stringResource(R.string.settings_cache_size, Formatter.formatShortFileSize(context, usedBytes)),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(6.dp))
                OutlinedButton(
                    onClick = {
                        val removed = container.clearAudioCache()
                        cacheTick++
                        copyAction.showMessage(
                            resources.getString(R.string.settings_cache_cleared, removed),
                        )
                    },
                ) { Text(stringResource(R.string.settings_cache_clear)) }
            }

            SectionCard(title = stringResource(R.string.settings_diagnostics_section)) {
                SwitchRow(
                    title = stringResource(R.string.settings_log_file),
                    checked = settings.logToFile,
                    onCheckedChange = { settings.logToFile = it },
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onOpenLogs) { Text(stringResource(R.string.settings_view_logs)) }
                    OutlinedButton(
                        onClick = {
                            copyAction.copyWithMessage(container.log.formatAll(), logsCopiedMsg)
                        },
                    ) { Text(stringResource(R.string.settings_copy_logs)) }
                }
            }

            SectionCard(title = stringResource(R.string.settings_advanced_section)) {
                SwitchRow(
                    title = stringResource(R.string.settings_bitchord_auth),
                    checked = settings.bitchordAuthEnabled,
                    onCheckedChange = { settings.bitchordAuthEnabled = it },
                )
                Text(
                    text = stringResource(R.string.settings_bitchord_auth_note),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            SectionCard {
                OutlinedButton(onClick = onOpenOnboarding) {
                    Text(stringResource(R.string.settings_onboarding_again))
                }
            }

            SectionCard(title = stringResource(R.string.settings_about_section)) {
                Text(
                    text = stringResource(R.string.settings_about_version, QtideVersion.MANIFEST),
                    fontSize = 13.sp,
                )
                Text(
                    text = stringResource(R.string.settings_about_link),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}
