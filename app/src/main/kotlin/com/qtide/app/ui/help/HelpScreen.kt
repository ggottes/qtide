package com.qtide.app.ui.help

import android.content.Intent
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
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
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.qtide.app.AppContainer
import com.qtide.app.R
import com.qtide.app.data.LogLevel
import com.qtide.app.service.ServerController
import com.qtide.app.service.ServerState
import com.qtide.app.ui.components.CenteredContent
import com.qtide.app.ui.components.EmphasizedCard
import com.qtide.app.ui.components.EmphasizedTone
import com.qtide.app.ui.components.EmptyState
import com.qtide.app.ui.components.ExpandableRow
import com.qtide.app.ui.components.ExpressiveTopBar
import com.qtide.app.ui.components.MarkdownText
import com.qtide.app.ui.components.QtideIconButton
import com.qtide.app.ui.components.QtideScaffold
import com.qtide.app.ui.components.QtideSnackbarHost
import com.qtide.app.ui.components.SymbolIcon
import com.qtide.app.ui.components.rememberCopyAction
import com.qtide.app.util.AppLocale
import com.qtide.app.util.SupportReport
import kotlinx.coroutines.launch

/**
 * Help & troubleshooting: search field, flat expandable topics parsed from the bundled
 * help markdown (browse mode) or a flat list of matching entries (search mode), followed by
 * the single emphasized "Still need help?" card with GitHub links and a report copy action.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HelpScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val container = remember { AppContainer.from(context) }
    val serverState by ServerController.state.collectAsStateWithLifecycle()
    val logEntries by container.log.entries.collectAsStateWithLifecycle()
    val revision by container.settings.revision.collectAsStateWithLifecycle()
    val pathKey = remember(revision) { container.settings.pathKey() }
    val language = remember(revision) { container.settings.language }
    val markdown = remember(language) {
        val res = if (language == AppLocale.TURKISH) R.raw.help_tr else R.raw.help_en
        resources.openRawResource(res).bufferedReader(Charsets.UTF_8).use { it.readText() }
    }
    val topics = remember(markdown) { HelpDocument.parse(markdown) }

    val snackbarHostState = remember { SnackbarHostState() }
    val copyAction = rememberCopyAction(snackbarHostState)
    val scope = rememberCoroutineScope()
    val couldNotOpen = stringResource(R.string.help_open_failed)
    val copyLabel = stringResource(R.string.copy)
    val linkCopied = stringResource(R.string.help_link_copied)
    val reportCopied = stringResource(R.string.help_report_copied)
    val recentErrorsHeader = stringResource(R.string.diagnostics_report_recent_errors)
    val stateStopped = stringResource(R.string.diagnostics_state_stopped)
    val stateStarting = stringResource(R.string.diagnostics_state_starting)
    val stateLine = when (val state = serverState) {
        ServerState.Stopped -> stateStopped
        ServerState.Starting -> stateStarting
        is ServerState.Running -> stringResource(R.string.diagnostics_state_running, state.port)
        is ServerState.PortBusy -> stringResource(R.string.diagnostics_state_port_busy, state.port)
        is ServerState.Error -> stringResource(R.string.diagnostics_state_error, state.message)
    }

    var query by rememberSaveable { mutableStateOf("") }
    var expandedTopic by rememberSaveable { mutableStateOf<String?>(null) }
    val scrollState = rememberScrollState()
    val topBarState = rememberTopAppBarState()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(topBarState)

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

    fun copyReport() {
        val problems = logEntries
            .filter { it.level == LogLevel.WARN || it.level == LogLevel.ERROR }
            .takeLast(10)
        val report = SupportReport.build(
            serverLine = stateLine,
            pathKey = pathKey,
            results = emptyList(),
            problems = problems,
            recentErrorsHeader = recentErrorsHeader,
        )
        copyAction.copyWithMessage(report, reportCopied)
    }

    QtideScaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            ExpressiveTopBar(
                title = stringResource(R.string.help_title),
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
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                placeholder = { Text(stringResource(R.string.help_search_placeholder)) },
                leadingIcon = {
                    SymbolIcon(
                        iconRes = R.drawable.ic_symbol_search,
                        contentDescription = null,
                    )
                },
                trailingIcon = if (query.isNotEmpty()) {
                    {
                        QtideIconButton(
                            iconRes = R.drawable.ic_symbol_close,
                            contentDescription = stringResource(R.string.help_clear_search),
                            onClick = { query = "" },
                        )
                    }
                } else {
                    null
                },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                textStyle = MaterialTheme.typography.bodyMedium,
            )

            AnimatedContent(
                targetState = query.trim(),
                transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(150)) },
                label = "helpSearchMode",
            ) { trimmed ->
                if (trimmed.isNotEmpty()) {
                    val matches = HelpDocument.search(topics, trimmed)
                    if (matches.isEmpty()) {
                        EmptyState(
                            iconRes = R.drawable.ic_symbol_search,
                            title = stringResource(R.string.help_no_results),
                            text = stringResource(R.string.help_no_results_hint, trimmed),
                        )
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                        ) {
                            matches.forEachIndexed { index, match ->
                                if (index > 0) {
                                    HorizontalDivider(modifier = Modifier.padding(top = 12.dp))
                                }
                                Text(
                                    text = match.topicTitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(top = if (index > 0) 12.dp else 0.dp),
                                )
                                Text(
                                    text = match.item.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    modifier = Modifier.padding(top = 2.dp, bottom = 4.dp),
                                )
                                MarkdownText(markdown = match.item.body)
                            }
                        }
                    }
                } else {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        HorizontalDivider(modifier = Modifier.padding(top = 8.dp))
                        topics.forEachIndexed { index, topic ->
                            ExpandableRow(
                                title = topic.title,
                                expanded = expandedTopic == topic.title,
                                onToggle = {
                                    expandedTopic = if (expandedTopic == topic.title) null else topic.title
                                },
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    if (topic.intro.isNotBlank()) {
                                        MarkdownText(markdown = topic.intro)
                                    }
                                    topic.items.forEach { item ->
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(
                                                text = item.title,
                                                style = MaterialTheme.typography.titleSmall,
                                            )
                                            MarkdownText(markdown = item.body)
                                        }
                                    }
                                }
                            }
                            if (index < topics.lastIndex) {
                                HorizontalDivider()
                            }
                        }
                    }
                }
            }

            EmphasizedCard(
                modifier = Modifier.padding(top = 20.dp),
                tone = EmphasizedTone.HERO,
            ) {
                Text(
                    text = stringResource(R.string.help_still_need),
                    style = MaterialTheme.typography.titleMedium,
                )
                OutlinedButton(
                    onClick = { openUrl(SupportReport.ISSUES_URL) },
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                ) {
                    CardLinkContent(
                        iconRes = R.drawable.ic_symbol_open_in_new,
                        label = stringResource(R.string.help_report_issue),
                    )
                }
                CardLinkButton(
                    iconRes = R.drawable.ic_symbol_open_in_new,
                    label = stringResource(R.string.help_troubleshooting_docs),
                    onClick = { openUrl(SupportReport.TROUBLESHOOTING_URL) },
                )
                CardLinkButton(
                    iconRes = R.drawable.ic_symbol_content_copy,
                    label = stringResource(R.string.help_copy_report),
                    onClick = { copyReport() },
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun CardLinkButton(
    @DrawableRes iconRes: Int,
    label: String,
    onClick: () -> Unit,
) {
    TextButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp),
    ) {
        CardLinkContent(iconRes = iconRes, label = label)
    }
}

@Composable
private fun CardLinkContent(@DrawableRes iconRes: Int, label: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SymbolIcon(iconRes = iconRes, contentDescription = null, size = 18.dp)
        Text(text = label, style = MaterialTheme.typography.labelLarge, maxLines = 2)
    }
}
