package com.qtide.app.ui.settings

import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.qtide.app.AppContainer
import com.qtide.app.R
import com.qtide.app.ui.components.CenteredContent
import com.qtide.app.ui.components.EmphasizedCard
import com.qtide.app.ui.components.EmphasizedTone
import com.qtide.app.ui.components.ExpressiveTopBar
import com.qtide.app.ui.components.FlatRow
import com.qtide.app.ui.components.MarkdownText
import com.qtide.app.ui.components.QtideScaffold
import com.qtide.app.ui.components.QtideSnackbarHost
import com.qtide.app.ui.components.SectionHeader
import com.qtide.app.ui.components.SwitchRow
import com.qtide.app.ui.components.SymbolIcon
import com.qtide.app.ui.components.emphasizedColors
import com.qtide.app.ui.components.formatBytes
import com.qtide.app.ui.components.rememberCopyAction
import com.qtide.app.ui.components.rememberNow
import com.qtide.app.update.UpdateRepository
import com.qtide.app.update.UpdateState
import com.qtide.core.util.QtideVersion
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Updates: one state card that morphs through the whole lifecycle (idle → checking → up to
 * date / update available → downloading → ready to install / failed) with an animated tone,
 * the automatic-check switch, the release notes of the available update and a flat GitHub link.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun UpdatesScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val container = remember { AppContainer.from(context) }
    val settings = container.settings
    val state by container.updates.state.collectAsStateWithLifecycle()
    val revision by settings.revision.collectAsStateWithLifecycle()
    val autoCheck = remember(revision) { settings.updateAutoCheck }
    val now = rememberNow(30_000L)
    val snackbarHostState = remember { SnackbarHostState() }
    val copyAction = rememberCopyAction(snackbarHostState)
    val scope = rememberCoroutineScope()
    val couldNotOpen = stringResource(R.string.help_open_failed)
    val copyLabel = stringResource(R.string.copy)
    val linkCopied = stringResource(R.string.help_link_copied)
    val installFailed = stringResource(R.string.updates_installer_failed)
    val noNotes = stringResource(R.string.updates_no_notes)
    val versionCode = remember { packageVersionCode(context) }
    var canInstall by remember { mutableStateOf(container.updates.canInstallFromThisSource()) }
    val scrollState = rememberScrollState()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())

    LifecycleResumeEffect(Unit) {
        canInstall = container.updates.canInstallFromThisSource()
        onPauseOrDispose { }
    }

    fun openUrl(url: String) {
        val ok = runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
        }.isSuccess
        if (!ok) {
            scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                val result = snackbarHostState.showSnackbar(
                    message = couldNotOpen,
                    actionLabel = copyLabel,
                    duration = SnackbarDuration.Long,
                )
                if (result == SnackbarResult.ActionPerformed) {
                    copyAction.copyWithMessage(url, linkCopied)
                }
            }
        }
    }

    val tone = when (state) {
        UpdateState.Idle, UpdateState.Checking, is UpdateState.UpToDate -> EmphasizedTone.HERO
        is UpdateState.Available, is UpdateState.Downloading, is UpdateState.Downloaded -> EmphasizedTone.PRIMARY
        is UpdateState.DownloadFailed, is UpdateState.CheckFailed -> EmphasizedTone.ERROR
    }
    val target = emphasizedColors(tone)
    val containerColor by animateColorAsState(target.container, tween(320), label = "updateCardContainer")
    val contentColor by animateColorAsState(target.content, tween(320), label = "updateCardContent")
    val info = when (val current = state) {
        is UpdateState.Available -> current.info
        is UpdateState.Downloading -> current.info
        is UpdateState.Downloaded -> current.info
        is UpdateState.DownloadFailed -> current.info
        else -> null
    }

    QtideScaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            ExpressiveTopBar(
                title = stringResource(R.string.updates_title),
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
            EmphasizedCard(
                modifier = Modifier.padding(top = 8.dp),
                containerColor = containerColor,
                contentColor = contentColor,
            ) {
                AnimatedContent(
                    targetState = state,
                    transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(160)) },
                    contentKey = { updateStateKey(it) },
                    label = "updateCardBody",
                ) { current ->
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        UpdateCardContent(
                            state = current,
                            contentColor = contentColor,
                            versionCode = versionCode,
                            now = now,
                            canInstall = canInstall,
                            onCheck = { container.updates.check() },
                            onDownload = { container.updates.download() },
                            onCancel = { container.updates.cancelDownload() },
                            onInstall = {
                                if (!container.updates.install()) copyAction.showMessage(installFailed)
                            },
                            onOpenSettings = { container.updates.openInstallSettings() },
                        )
                    }
                }
            }

            SwitchRow(
                title = stringResource(R.string.updates_auto_check),
                checked = autoCheck,
                onCheckedChange = { enabled ->
                    settings.updateAutoCheck = enabled
                    if (enabled) container.updates.autoCheckIfDue()
                },
                modifier = Modifier.padding(top = 8.dp),
            )

            if (info != null) {
                SectionHeader(title = stringResource(R.string.updates_whats_new))
                Text(
                    text = info.version,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                MarkdownText(
                    markdown = info.notes.ifBlank { noNotes },
                    modifier = Modifier.padding(top = 4.dp),
                )
            }

            HorizontalDivider(modifier = Modifier.padding(top = 16.dp))
            FlatRow(
                title = stringResource(R.string.updates_view_on_github),
                iconRes = R.drawable.ic_symbol_open_in_new,
                onClick = { openUrl(info?.htmlUrl ?: UpdateRepository.RELEASES_URL) },
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

private fun updateStateKey(state: UpdateState): Int = when (state) {
    UpdateState.Idle -> 0
    UpdateState.Checking -> 1
    is UpdateState.UpToDate -> 2
    is UpdateState.Available -> 3
    is UpdateState.Downloading -> 4
    is UpdateState.Downloaded -> 5
    is UpdateState.DownloadFailed -> 6
    is UpdateState.CheckFailed -> 7
}

@Composable
private fun UpdateCardContent(
    state: UpdateState,
    contentColor: Color,
    versionCode: Long,
    now: Long,
    canInstall: Boolean,
    onCheck: () -> Unit,
    onDownload: () -> Unit,
    onCancel: () -> Unit,
    onInstall: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val muted = contentColor.copy(alpha = 0.8f)
    when (state) {
        UpdateState.Idle -> {
            CardHeader(stringResource(R.string.updates_status_current), contentColor)
            VersionHeadline(QtideVersion.MANIFEST)
            CardSupport(stringResource(R.string.updates_version_code, versionCode), muted)
            CardAction(stringResource(R.string.updates_check_button), onCheck)
        }
        UpdateState.Checking -> {
            CardHeader(stringResource(R.string.updates_status_checking), contentColor, loading = true)
            VersionHeadline(QtideVersion.MANIFEST)
            CardSupport(stringResource(R.string.updates_version_code, versionCode), muted)
        }
        is UpdateState.UpToDate -> {
            val lastCheck = stringResource(R.string.updates_checked_label, checkedAgoText(state.checkedAt, now))
            CardHeader(stringResource(R.string.updates_status_up_to_date), contentColor)
            VersionHeadline(state.version)
            CardSupport(stringResource(R.string.updates_version_checked, versionCode, lastCheck), muted)
            CardAction(stringResource(R.string.updates_check_button), onCheck)
        }
        is UpdateState.Available -> {
            val size = state.info.apk?.size ?: 0L
            CardHeader(stringResource(R.string.updates_status_available), contentColor)
            VersionHeadline(state.info.version)
            CardSupport(
                if (size > 0L) {
                    stringResource(
                        R.string.updates_available_support,
                        QtideVersion.MANIFEST,
                        state.info.version,
                        formatBytes(size),
                    )
                } else {
                    stringResource(
                        R.string.updates_available_support_no_size,
                        QtideVersion.MANIFEST,
                        state.info.version,
                    )
                },
                muted,
            )
            CardAction(stringResource(R.string.updates_download_button), onDownload)
        }
        is UpdateState.Downloading -> {
            val total = state.totalBytes
            val fraction = if (total > 0L) {
                (state.bytesRead.toDouble() / total.toDouble()).toFloat().coerceIn(0f, 1f)
            } else {
                0f
            }
            val animated by animateFloatAsState(fraction, tween(160), label = "updateProgress")
            CardHeader(stringResource(R.string.updates_status_downloading), contentColor, loading = true)
            VersionHeadline(state.info.version)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (total > 0L) {
                    LinearProgressIndicator(
                        progress = { animated },
                        modifier = Modifier.weight(1f),
                        color = contentColor,
                        trackColor = contentColor.copy(alpha = 0.24f),
                    )
                    Text(
                        text = stringResource(R.string.updates_progress_percent, (animated * 100f).roundToInt()),
                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                        color = contentColor,
                    )
                } else {
                    LinearProgressIndicator(
                        modifier = Modifier.weight(1f),
                        color = contentColor,
                        trackColor = contentColor.copy(alpha = 0.24f),
                    )
                }
            }
            CardSupport(
                if (total > 0L) {
                    stringResource(R.string.updates_progress_bytes, formatBytes(state.bytesRead), formatBytes(total))
                } else {
                    stringResource(R.string.updates_progress_downloaded, formatBytes(state.bytesRead))
                },
                muted,
            )
            CardAction(stringResource(R.string.cancel), onCancel)
        }
        is UpdateState.Downloaded -> {
            CardHeader(stringResource(R.string.updates_status_downloaded), contentColor)
            VersionHeadline(state.info.version)
            if (canInstall) {
                CardAction(stringResource(R.string.updates_install_button), onInstall)
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SymbolIcon(
                        iconRes = R.drawable.ic_symbol_warning,
                        contentDescription = null,
                        tint = contentColor,
                        size = 20.dp,
                    )
                    Text(
                        text = stringResource(R.string.updates_install_permission),
                        style = MaterialTheme.typography.bodySmall,
                        color = contentColor,
                        modifier = Modifier.weight(1f),
                    )
                }
                CardAction(stringResource(R.string.updates_open_settings), onOpenSettings)
            }
        }
        is UpdateState.DownloadFailed -> {
            CardHeader(stringResource(R.string.updates_status_download_failed), contentColor)
            VersionHeadline(state.info.version)
            CardAction(stringResource(R.string.updates_try_again), onDownload)
        }
        is UpdateState.CheckFailed -> {
            val lastCheck = stringResource(R.string.updates_checked_label, checkedAgoText(state.checkedAt, now))
            CardHeader(stringResource(R.string.updates_status_check_failed), contentColor)
            VersionHeadline(QtideVersion.MANIFEST)
            CardSupport(stringResource(R.string.updates_version_checked, versionCode, lastCheck), muted)
            CardAction(stringResource(R.string.updates_try_again), onCheck)
        }
    }
}

@Composable
private fun CardHeader(text: String, contentColor: Color, loading: Boolean = false) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (loading) {
            CircularWavyProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = contentColor,
                trackColor = contentColor.copy(alpha = 0.24f),
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            color = contentColor,
        )
    }
}

@Composable
private fun VersionHeadline(version: String) {
    Text(
        text = version,
        style = MaterialTheme.typography.headlineLarge.copy(fontFeatureSettings = "tnum"),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun CardSupport(text: String, color: Color) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = color,
    )
}

@Composable
private fun CardAction(label: String, onClick: () -> Unit) {
    FilledTonalButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(label)
    }
}

/** Lowercase relative label for the last update check (e.g. "just now", "5 min ago"). */
@Composable
internal fun checkedAgoText(checkedAt: Long, now: Long): String {
    val minutes = ((now - checkedAt).coerceAtLeast(0L)) / 60_000L
    return when {
        minutes < 1L -> stringResource(R.string.updates_checked_just_now)
        minutes < 60L -> stringResource(R.string.updates_checked_minutes_ago, minutes.toInt())
        minutes < 24L * 60L -> stringResource(R.string.updates_checked_hours_ago, (minutes / 60L).toInt())
        else -> stringResource(R.string.updates_checked_days_ago, (minutes / (24L * 60L)).toInt())
    }
}

/** Installed versionCode (long form on API 28+). */
private fun packageVersionCode(context: Context): Long = runCatching {
    val info = context.packageManager.getPackageInfo(context.packageName, 0)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        info.longVersionCode
    } else {
        @Suppress("DEPRECATION")
        info.versionCode.toLong()
    }
}.getOrDefault(0L)
