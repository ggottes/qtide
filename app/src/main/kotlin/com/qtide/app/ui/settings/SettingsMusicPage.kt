package com.qtide.app.ui.settings

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.qtide.app.AppContainer
import com.qtide.app.R
import com.qtide.app.data.SettingsStore
import com.qtide.app.ui.components.PillSegmentedControl
import com.qtide.app.ui.components.QtideDivider
import com.qtide.app.ui.components.SectionHeader
import com.qtide.app.ui.components.SettingRow
import com.qtide.app.ui.components.SwitchRow
import com.qtide.app.ui.components.TextActionButton
import kotlinx.coroutines.launch

@Composable
private fun qualityPrefLabel(pref: String): String = stringResource(
    when (pref) {
        "hires" -> R.string.quality_pref_hires
        "lossless" -> R.string.quality_pref_lossless
        "high" -> R.string.quality_pref_high
        "low" -> R.string.quality_pref_low
        else -> R.string.quality_pref_best
    },
)

/** "Music" settings page: download quality, file extensions, Wi-Fi only, library folder. */
@Composable
fun SettingsMusicPage(onBack: () -> Unit) {
    val context = LocalContext.current
    val container = remember { AppContainer.from(context) }
    val settings = container.settings
    val revision by settings.revision.collectAsStateWithLifecycle()
    val downloadQuality = remember(revision) { settings.downloadQuality }
    val streamQuality = remember(revision) { settings.streamQuality }
    val downloadAtmos = remember(revision) { settings.downloadAtmos }
    val alacExt = remember(revision) { settings.alacExtension }
    val atmosExt = remember(revision) { settings.atmosExtension }
    val wifiOnly = remember(revision) { settings.downloadWifiOnly }
    val treeUri = remember(revision) { settings.libraryTreeUri }

    var qualityDialog by rememberSaveable { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun rescan() {
        scope.launch {
            val added = container.library.scan(container.storageNow())
            val msg = if (added > 0) {
                context.getString(R.string.settings_music_scan_done, added)
            } else {
                context.getString(R.string.settings_music_scan_none)
            }
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }

    val pickFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            val granted = runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                )
                true
            }.getOrDefault(false) || runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                true
            }.getOrDefault(false)
            if (granted) {
                settings.libraryTreeUri = uri.toString()
                rescan()
            } else {
                Toast.makeText(context, R.string.download_state_failed, Toast.LENGTH_SHORT).show()
            }
        }
    }

    SettingsSubPage(title = stringResource(R.string.settings_music_title), onBack = onBack) {
        SectionHeader(title = stringResource(R.string.settings_music_downloads_section))
        SettingRow(
            title = stringResource(R.string.settings_music_download_quality),
            supporting = stringResource(R.string.settings_music_download_quality_note),
            trailingText = qualityPrefLabel(downloadQuality),
            trailingIconRes = R.drawable.ic_symbol_chevron_right,
            onClick = { qualityDialog = "download" },
        )
        QtideDivider()
        SwitchRow(
            title = stringResource(R.string.settings_music_atmos),
            supporting = stringResource(R.string.settings_music_atmos_note),
            checked = downloadAtmos,
            onCheckedChange = { settings.downloadAtmos = it },
        )
        QtideDivider()
        Text(
            text = stringResource(R.string.settings_music_alac_ext),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, top = 10.dp, bottom = 2.dp),
        )
        PillSegmentedControl(
            options = listOf(".m4a", ".alac"),
            selectedIndex = if (alacExt == "alac") 1 else 0,
            onSelect = { index -> settings.alacExtension = if (index == 0) "m4a" else "alac" },
        )
        Text(
            text = stringResource(R.string.settings_music_alac_ext_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, bottom = 6.dp),
        )
        Text(
            text = stringResource(R.string.settings_music_atmos_ext),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, top = 6.dp, bottom = 2.dp),
        )
        PillSegmentedControl(
            options = listOf(".m4a", ".eac3"),
            selectedIndex = if (atmosExt == "eac3") 1 else 0,
            onSelect = { index -> settings.atmosExtension = if (index == 0) "m4a" else "eac3" },
        )
        Text(
            text = stringResource(R.string.settings_music_atmos_ext_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, bottom = 6.dp),
        )
        QtideDivider()
        SwitchRow(
            title = stringResource(R.string.settings_music_wifi_only),
            supporting = stringResource(R.string.settings_music_wifi_only_note),
            checked = wifiOnly,
            onCheckedChange = { settings.downloadWifiOnly = it },
        )

        SectionHeader(title = stringResource(R.string.settings_music_playback_section))
        SettingRow(
            title = stringResource(R.string.settings_music_stream_quality),
            supporting = stringResource(R.string.settings_music_stream_quality_note),
            trailingText = qualityPrefLabel(streamQuality),
            trailingIconRes = R.drawable.ic_symbol_chevron_right,
            onClick = { qualityDialog = "stream" },
        )

        SectionHeader(title = stringResource(R.string.settings_music_library_section))
        SettingRow(
            title = stringResource(R.string.settings_music_folder),
            supporting = if (treeUri != null) container.storageNow().locationLabel else stringResource(R.string.settings_music_folder_default),
            trailingIconRes = R.drawable.ic_symbol_chevron_right,
            onClick = { runCatching { pickFolder.launch(null) } },
        )
        if (treeUri != null) {
            TextActionButton(
                text = stringResource(R.string.settings_music_folder_reset),
                onClick = {
                    settings.libraryTreeUri = null
                    rescan()
                },
                modifier = Modifier.padding(start = 4.dp),
            )
        }
        QtideDivider()
        SettingRow(
            title = stringResource(R.string.settings_music_scan),
            supporting = stringResource(R.string.settings_music_scan_note),
            trailingIconRes = R.drawable.ic_symbol_chevron_right,
            onClick = { rescan() },
        )
    }

    val mode = qualityDialog
    if (mode != null) {
        val current = if (mode == "download") downloadQuality else streamQuality
        AlertDialog(
            onDismissRequest = { qualityDialog = null },
            title = {
                Text(
                    stringResource(
                        if (mode == "download") R.string.settings_music_download_quality else R.string.settings_music_stream_quality,
                    ),
                )
            },
            text = {
                Column(modifier = Modifier.selectableGroup()) {
                    SettingsStore.MUSIC_QUALITY_OPTIONS.forEach { option ->
                        LanguageOption(
                            label = qualityPrefLabel(option),
                            selected = current == option,
                            onClick = {
                                if (mode == "download") settings.downloadQuality = option else settings.streamQuality = option
                                qualityDialog = null
                            },
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { qualityDialog = null }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}
