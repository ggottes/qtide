package com.qtide.app.ui.logs

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.qtide.app.AppContainer
import com.qtide.app.R
import com.qtide.app.data.LogLevel
import com.qtide.app.ui.components.ConfirmDialog
import com.qtide.app.ui.components.EmptyState
import com.qtide.app.ui.components.ExpressiveTopBar
import com.qtide.app.ui.components.LogLine
import com.qtide.app.ui.components.LogLineDivider
import com.qtide.app.ui.components.PageMaxWidth
import com.qtide.app.ui.components.QtideScaffold
import com.qtide.app.ui.components.QtideSnackbarHost
import com.qtide.app.ui.components.SymbolIcon
import com.qtide.app.ui.components.rememberCopyAction
import com.qtide.app.util.TextShare

private enum class LogFilter(@param:StringRes val labelRes: Int) {
    ALL(R.string.logs_filter_all),
    INFO(R.string.logs_filter_info),
    WARN(R.string.logs_filter_warn),
    ERROR(R.string.logs_filter_error),
    ;

    fun matches(level: LogLevel): Boolean = when (this) {
        ALL -> true
        INFO -> level == LogLevel.INFO
        WARN -> level == LogLevel.WARN
        ERROR -> level == LogLevel.ERROR
    }
}

/**
 * Logs: segmented level filter, search field, Copy / Share / Clear actions and a flat
 * `LazyColumn` of monospace rows separated by thin dividers (no card wrappers).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val container = remember { AppContainer.from(context) }
    val entries by container.log.entries.collectAsStateWithLifecycle()
    val copiedMsg = stringResource(R.string.logs_copied)
    val clearedMsg = stringResource(R.string.logs_cleared)
    val shareFailedMsg = stringResource(R.string.logs_share_failed)
    val shareChooser = stringResource(R.string.logs_share)
    val snackbarHostState = remember { SnackbarHostState() }
    val copyAction = rememberCopyAction(snackbarHostState)
    val topBarState = rememberTopAppBarState()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(topBarState)
    var filter by rememberSaveable { mutableStateOf(LogFilter.ALL) }
    var query by rememberSaveable { mutableStateOf("") }
    var confirmClear by rememberSaveable { mutableStateOf(false) }

    val filtered = remember(entries, filter, query) {
        val q = query.trim()
        entries.asReversed().filter { entry ->
            filter.matches(entry.level) && (
                q.isEmpty() ||
                    entry.tag.contains(q, ignoreCase = true) ||
                    entry.message.contains(q, ignoreCase = true) ||
                    entry.level.name.contains(q, ignoreCase = true) ||
                    entry.format().contains(q, ignoreCase = true)
                )
        }
    }

    QtideScaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            ExpressiveTopBar(
                title = stringResource(R.string.logs_title),
                onBack = onBack,
                scrollBehavior = scrollBehavior,
            )
        },
        snackbarHost = { QtideSnackbarHost(snackbarHostState) },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = PageMaxWidth)
                    .fillMaxWidth()
                    .fillMaxHeight(),
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                    ) {
                        LogFilter.entries.forEachIndexed { index, item ->
                            SegmentedButton(
                                selected = filter == item,
                                onClick = { filter = item },
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = index,
                                    count = LogFilter.entries.size,
                                ),
                            ) {
                                Text(stringResource(item.labelRes), maxLines = 1)
                            }
                        }
                    }
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp),
                        placeholder = { Text(stringResource(R.string.logs_search_placeholder)) },
                        leadingIcon = {
                            SymbolIcon(
                                iconRes = R.drawable.ic_symbol_search,
                                contentDescription = null,
                            )
                        },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        textStyle = MaterialTheme.typography.bodyMedium,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        LogActionButton(
                            iconRes = R.drawable.ic_symbol_content_copy,
                            label = stringResource(R.string.logs_copy),
                            enabled = filtered.isNotEmpty(),
                            onClick = {
                                copyAction.copyWithMessage(
                                    filtered.joinToString("\n") { it.format() },
                                    copiedMsg,
                                )
                            },
                        )
                        LogActionButton(
                            iconRes = R.drawable.ic_symbol_share,
                            label = stringResource(R.string.logs_share),
                            enabled = filtered.isNotEmpty(),
                            onClick = {
                                val text = filtered.joinToString("\n") { it.format() }
                                val ok = runCatching {
                                    TextShare.shareText(context, "qtide-logs", text, shareChooser)
                                }.isSuccess
                                if (!ok) copyAction.showMessage(shareFailedMsg)
                            },
                        )
                        LogActionButton(
                            iconRes = R.drawable.ic_symbol_delete,
                            label = stringResource(R.string.logs_clear),
                            enabled = entries.isNotEmpty(),
                            onClick = { confirmClear = true },
                        )
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(top = 4.dp))
                when {
                    entries.isEmpty() -> Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        EmptyState(
                            iconRes = R.drawable.ic_symbol_terminal,
                            title = stringResource(R.string.logs_empty),
                        )
                    }
                    filtered.isEmpty() -> Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        EmptyState(
                            iconRes = R.drawable.ic_symbol_terminal,
                            title = stringResource(R.string.logs_no_match),
                        )
                    }
                    else -> LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(bottom = 24.dp),
                    ) {
                        itemsIndexed(filtered) { index, entry ->
                            LogLine(
                                entry = entry,
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )
                            if (index < filtered.lastIndex) {
                                LogLineDivider(modifier = Modifier.padding(horizontal = 16.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (confirmClear) {
        ConfirmDialog(
            title = stringResource(R.string.logs_clear_title),
            text = stringResource(R.string.logs_clear_body),
            confirmLabel = stringResource(R.string.logs_clear),
            onConfirm = {
                container.log.clear()
                confirmClear = false
                copyAction.showMessage(clearedMsg)
            },
            onDismiss = { confirmClear = false },
        )
    }
}

@Composable
private fun LogActionButton(
    @DrawableRes iconRes: Int,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.height(48.dp),
        contentPadding = PaddingValues(horizontal = 10.dp),
    ) {
        SymbolIcon(iconRes = iconRes, contentDescription = null, size = 18.dp)
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
    }
}
