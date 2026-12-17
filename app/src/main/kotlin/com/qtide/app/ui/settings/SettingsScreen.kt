package com.qtide.app.ui.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.text.format.Formatter
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import com.qtide.app.ui.components.QtideTopBar
import com.qtide.app.ui.components.SectionCard
import com.qtide.app.ui.home.HomeViewModel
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
    val logsCopiedMsg = stringResource(R.string.copied, stringResource(R.string.logs_copy))
    var cacheTick by remember { mutableIntStateOf(0) }

    QtideScaffold(
        topBar = { QtideTopBar(title = stringResource(R.string.settings_title), onBack = onBack) },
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
            SectionCard(title = stringResource(R.string.settings_server_section)) {
                SwitchRow(
                    label = stringResource(R.string.settings_autostart),
                    checked = settings.serverAutostart,
                    onCheckedChange = { settings.serverAutostart = it },
                )
                SwitchRow(
                    label = stringResource(R.string.settings_boot),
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
                        Toast.makeText(
                            context,
                            resources.getString(R.string.settings_cache_cleared, removed),
                            Toast.LENGTH_SHORT,
                        ).show()
                    },
                ) { Text(stringResource(R.string.settings_cache_clear)) }
            }

            SectionCard(title = stringResource(R.string.settings_diagnostics_section)) {
                SwitchRow(
                    label = stringResource(R.string.settings_log_file),
                    checked = settings.logToFile,
                    onCheckedChange = { settings.logToFile = it },
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onOpenLogs) { Text(stringResource(R.string.settings_view_logs)) }
                    OutlinedButton(
                        onClick = {
                            val cm = context.getSystemService(ClipboardManager::class.java)
                            cm.setPrimaryClip(ClipData.newPlainText("Qtide", container.log.formatAll()))
                            Toast.makeText(context, logsCopiedMsg, Toast.LENGTH_SHORT).show()
                        },
                    ) { Text(stringResource(R.string.settings_copy_logs)) }
                }
            }

            SectionCard(title = stringResource(R.string.settings_advanced_section)) {
                SwitchRow(
                    label = stringResource(R.string.settings_bitchord_auth),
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

@Composable
private fun SwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            modifier = Modifier.weight(1f),
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun StepperRow(
    label: String,
    value: Int,
    step: Int,
    min: Int,
    max: Int,
    onChange: (Int) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.Normal,
            modifier = Modifier.weight(1f),
        )
        OutlinedButton(
            onClick = { onChange((value - step).coerceAtLeast(min)) },
            enabled = value > min,
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 4.dp),
        ) { Text("-") }
        Text(
            text = value.toString(),
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(min = 44.dp),
        )
        OutlinedButton(
            onClick = { onChange((value + step).coerceAtMost(max)) },
            enabled = value < max,
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 4.dp),
        ) { Text("+") }
    }
}
