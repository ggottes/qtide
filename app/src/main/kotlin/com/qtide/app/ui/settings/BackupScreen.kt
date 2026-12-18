package com.qtide.app.ui.settings

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.qtide.app.AppContainer
import com.qtide.app.R
import com.qtide.app.backup.BackupCrypto
import com.qtide.app.backup.BackupDecryptException
import com.qtide.app.backup.BackupFormatException
import com.qtide.app.backup.BackupSummary
import com.qtide.app.backup.BackupVersionException
import com.qtide.app.backup.ParsedBackup
import com.qtide.app.ui.components.ButtonVariant
import com.qtide.app.ui.components.CenteredContent
import com.qtide.app.ui.components.EmphasizedCard
import com.qtide.app.ui.components.EmphasizedTone
import com.qtide.app.ui.components.ExpandableRow
import com.qtide.app.ui.components.ExpressiveTopBar
import com.qtide.app.ui.components.FullWidthButton
import com.qtide.app.ui.components.QtideDivider
import com.qtide.app.ui.components.QtideIconButton
import com.qtide.app.ui.components.QtideScaffold
import com.qtide.app.ui.components.QtideSnackbarHost
import com.qtide.app.ui.components.StatusTone
import com.qtide.app.ui.components.SymbolIcon
import com.qtide.app.ui.components.rememberCopyAction
import com.qtide.app.ui.components.statusColors
import com.qtide.app.util.AppLocale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val MIN_PASSWORD = 8

/**
 * Backup & restore: the single emphasized card offers export (password dialog → SAF
 * CreateDocument → `.qtidebak`), below it a flat import block (SAF OpenDocument → password
 * dialog with inline GCM error → decrypted summary confirmation → restore).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val container = remember { AppContainer.from(context) }
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val copyAction = rememberCopyAction(snackbarHostState)
    val savedMsg = stringResource(R.string.backup_saved)
    val saveFailedMsg = stringResource(R.string.backup_save_failed)
    val restoredMsg = stringResource(R.string.backup_restored)
    val restoreFailedMsg = stringResource(R.string.backup_restore_failed)
    val scrollState = rememberScrollState()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())

    var exportDialogOpen by rememberSaveable { mutableStateOf(false) }
    var includedOpen by rememberSaveable { mutableStateOf(false) }
    // Survives rotation/process death while the system file picker is in front; "" means none.
    var exportPassword by rememberSaveable { mutableStateOf("") }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream"),
    ) { uri ->
        val password = exportPassword.toCharArray()
        exportPassword = ""
        if (uri != null && password.isNotEmpty()) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        val text = container.backup.export(password)
                        val out = context.contentResolver.openOutputStream(uri)
                            ?: error("no output stream")
                        out.use { it.write(text.toByteArray(Charsets.UTF_8)) }
                    }.isSuccess.also { success ->
                        if (!success) runCatching { context.contentResolver.delete(uri, null, null) }
                    }
                }
                password.fill('\u0000')
                copyAction.showMessage(if (ok) savedMsg else saveFailedMsg)
            }
        } else {
            password.fill('\u0000')
            if (uri != null) copyAction.showMessage(saveFailedMsg)
        }
    }

    var importUri by remember { mutableStateOf<Uri?>(null) }
    var importName by remember { mutableStateOf("") }
    var importDialogOpen by remember { mutableStateOf(false) }
    var importErrorRes by remember { mutableStateOf<Int?>(null) }
    var decrypting by remember { mutableStateOf(false) }
    var parsed by remember { mutableStateOf<ParsedBackup?>(null) }
    var summaryOpen by remember { mutableStateOf(false) }
    var restoring by remember { mutableStateOf(false) }

    val openLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            importUri = uri
            importName = displayName(context, uri)
            importErrorRes = null
            importDialogOpen = true
        }
    }

    fun decrypt(password: String) {
        val uri = importUri ?: return
        decrypting = true
        importErrorRes = null
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val text = readTextLimited(context, uri, BackupCrypto.MAX_ENVELOPE_CHARS)
                    val chars = password.toCharArray()
                    try {
                        container.backup.inspect(text, chars)
                    } finally {
                        chars.fill('\u0000')
                    }
                }
            }
            decrypting = false
            val cancelled = result.exceptionOrNull() as? CancellationException
            if (cancelled != null) throw cancelled
            result.fold(
                onSuccess = { value ->
                    parsed = value
                    importDialogOpen = false
                    summaryOpen = true
                },
                onFailure = { error ->
                    importErrorRes = when (error) {
                        is BackupVersionException -> R.string.backup_error_version
                        is BackupDecryptException -> R.string.backup_error_wrong_password
                        is BackupFormatException -> R.string.backup_error_format
                        else -> R.string.backup_read_failed
                    }
                },
            )
        }
    }

    fun restore() {
        val pending = parsed ?: return
        restoring = true
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching { container.backup.apply(pending) }.getOrDefault(false)
            }
            restoring = false
            summaryOpen = false
            parsed = null
            copyAction.showMessage(if (ok) restoredMsg else restoreFailedMsg)
            if (ok) {
                // The backup may carry a different language; apply it to the live UI.
                AppLocale.activity(context)?.let { AppLocale.reapply(it, container.settings.language) }
            }
        }
    }

    QtideScaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            ExpressiveTopBar(
                title = stringResource(R.string.backup_title),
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
                tone = EmphasizedTone.HERO,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        modifier = Modifier.size(40.dp),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            SymbolIcon(
                                iconRes = R.drawable.ic_symbol_upload,
                                contentDescription = null,
                                size = 22.dp,
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.backup_export_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                Text(
                    text = stringResource(R.string.backup_export_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FullWidthButton(
                    text = stringResource(R.string.backup_export_action),
                    onClick = { exportDialogOpen = true },
                    variant = ButtonVariant.TONAL,
                )
            }

            Column(modifier = Modifier.padding(top = 18.dp)) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(horizontal = 4.dp),
                ) {
                    SymbolIcon(
                        iconRes = R.drawable.ic_symbol_download,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.backup_import_title),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = stringResource(R.string.backup_import_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                FullWidthButton(
                    text = stringResource(R.string.backup_import_action),
                    onClick = { openLauncher.launch(arrayOf("*/*")) },
                    variant = ButtonVariant.OUTLINE,
                    modifier = Modifier.padding(top = 12.dp),
                )
            }

            QtideDivider(modifier = Modifier.padding(top = 18.dp))
            ExpandableRow(
                title = stringResource(R.string.backup_included_title),
                expanded = includedOpen,
                onToggle = { includedOpen = !includedOpen },
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    BackupItemGroup(
                        title = stringResource(R.string.backup_included_group),
                        items = listOf(
                            stringResource(R.string.backup_included_settings),
                            stringResource(R.string.backup_included_accounts),
                            stringResource(R.string.backup_included_sessions),
                            stringResource(R.string.backup_included_key),
                        ),
                    )
                    BackupItemGroup(
                        title = stringResource(R.string.backup_excluded_group),
                        items = listOf(
                            stringResource(R.string.backup_excluded_cache),
                            stringResource(R.string.backup_excluded_logs),
                        ),
                    )
                }
            }
            QtideDivider()
            Spacer(Modifier.height(24.dp))
        }
    }

    if (exportDialogOpen) {
        ExportPasswordDialog(
            onConfirm = { password ->
                exportDialogOpen = false
                exportPassword = String(password)
                val stamp = SimpleDateFormat("yyyyMMdd", Locale.ROOT).format(Date())
                exportLauncher.launch("qtide-backup-$stamp.qtidebak")
            },
            onDismiss = { exportDialogOpen = false },
        )
    }

    if (importDialogOpen) {
        ImportPasswordDialog(
            fileName = importName,
            busy = decrypting,
            errorRes = importErrorRes,
            onDecrypt = { decrypt(it) },
            onDismiss = { importDialogOpen = false },
        )
    }

    val pending = parsed
    if (summaryOpen && pending != null) {
        val summary = pending.summary
        val locale = Locale.forLanguageTag(container.settings.language)
        val dateText = remember(summary.createdAt, locale) {
            SimpleDateFormat("d MMM yyyy", locale).format(Date(summary.createdAt))
        }
        SummaryDialog(
            summary = summary,
            dateText = dateText,
            restoring = restoring,
            onRestore = { restore() },
            onDismiss = {
                summaryOpen = false
                parsed = null
            },
        )
    }
}

@Composable
private fun ExportPasswordDialog(
    onConfirm: (CharArray) -> Unit,
    onDismiss: () -> Unit,
) {
    var password by remember { mutableStateOf("") }
    var repeat by remember { mutableStateOf("") }
    val tooShort = password.isNotEmpty() && password.length < MIN_PASSWORD
    val mismatch = repeat.isNotEmpty() && repeat != password
    val valid = password.length >= MIN_PASSWORD && password == repeat
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.backup_export_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PasswordField(
                    value = password,
                    onValueChange = { password = it },
                    label = stringResource(R.string.backup_password_label),
                    isError = tooShort,
                )
                if (tooShort) {
                    Text(
                        text = stringResource(R.string.backup_password_too_short),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                PasswordField(
                    value = repeat,
                    onValueChange = { repeat = it },
                    label = stringResource(R.string.backup_password_repeat),
                    isError = mismatch,
                )
                if (mismatch) {
                    Text(
                        text = stringResource(R.string.backup_password_mismatch),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                Text(
                    text = stringResource(R.string.backup_password_unrecoverable),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(password.toCharArray()) },
                enabled = valid,
            ) {
                Text(stringResource(R.string.backup_dialog_create))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}

/** Labeled group of short bullet items inside the "What's in a backup?" accordion. */
@Composable
private fun BackupItemGroup(title: String, items: List<String>) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        items.forEach { item ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    modifier = Modifier.size(4.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    content = {},
                )
                Text(
                    text = item,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ImportPasswordDialog(
    fileName: String,
    busy: Boolean,
    errorRes: Int?,
    onDecrypt: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var password by remember { mutableStateOf("") }
    val errorText = errorRes?.let { stringResource(it) }
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text(stringResource(R.string.backup_import_password_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = fileName,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                PasswordField(
                    value = password,
                    onValueChange = { password = it },
                    label = stringResource(R.string.backup_import_password_label),
                    isError = errorText != null,
                    enabled = !busy,
                )
                if (errorText != null) {
                    Text(
                        text = errorText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onDecrypt(password) },
                enabled = password.isNotEmpty() && !busy,
            ) {
                if (busy) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.backup_decrypting))
                } else {
                    Text(stringResource(R.string.backup_decrypt))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !busy) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}

@Composable
private fun SummaryDialog(
    summary: BackupSummary,
    dateText: String,
    restoring: Boolean,
    onRestore: () -> Unit,
    onDismiss: () -> Unit,
) {
    val warningColors = statusColors(StatusTone.WARNING)
    AlertDialog(
        onDismissRequest = { if (!restoring) onDismiss() },
        title = { Text(stringResource(R.string.backup_summary_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.backup_summary_exported, dateText, summary.appVersion),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = stringResource(
                        R.string.backup_summary_counts,
                        summary.accountCount,
                        summary.settingCount,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SymbolIcon(
                        iconRes = R.drawable.ic_symbol_warning,
                        contentDescription = null,
                        tint = warningColors.content,
                        size = 20.dp,
                    )
                    Text(
                        text = stringResource(R.string.backup_replace_warning),
                        style = MaterialTheme.typography.bodySmall,
                        color = warningColors.content,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onRestore, enabled = !restoring) {
                if (restoring) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.backup_restoring))
                } else {
                    Text(stringResource(R.string.backup_restore))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !restoring) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}

@Composable
private fun PasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    isError: Boolean = false,
    enabled: Boolean = true,
) {
    var visible by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(label) },
        singleLine = true,
        enabled = enabled,
        isError = isError,
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        trailingIcon = {
            QtideIconButton(
                iconRes = if (visible) R.drawable.ic_symbol_visibility_off else R.drawable.ic_symbol_visibility,
                contentDescription = stringResource(
                    if (visible) R.string.backup_hide_password else R.string.backup_show_password,
                ),
                onClick = { visible = !visible },
                enabled = enabled,
            )
        },
    )
}

private fun displayName(context: Context, uri: Uri): String = runCatching {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) cursor.getString(0) else null
    }
}.getOrNull() ?: uri.lastPathSegment?.substringAfterLast('/') ?: "qtide-backup.qtidebak"

private fun readTextLimited(context: Context, uri: Uri, maxChars: Int): String {
    val reader = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)
        ?: throw BackupFormatException()
    reader.use {
        val builder = StringBuilder()
        val buffer = CharArray(8192)
        while (true) {
            val count = it.read(buffer)
            if (count < 0) break
            builder.append(buffer, 0, count)
            if (builder.length > maxChars) throw BackupFormatException()
        }
        return builder.toString()
    }
}
