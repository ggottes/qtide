package com.qtide.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.qtide.app.data.LogEntry
import com.qtide.app.data.LogLevel

/** Monospace body style shared by log lines and diagnostics results. */
@Composable
fun monospaceSmallStyle(): TextStyle =
    MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)

/** Theme-role color for a log level letter; colors are never hardcoded. */
@Composable
fun logLevelColor(level: LogLevel) = when (level) {
    LogLevel.DEBUG -> MaterialTheme.colorScheme.onSurfaceVariant
    LogLevel.INFO -> MaterialTheme.colorScheme.primary
    LogLevel.WARN -> MaterialTheme.colorScheme.tertiary
    LogLevel.ERROR -> MaterialTheme.colorScheme.error
}

/**
 * One flat log line: `HH:mm:ss  L  tag  message` in monospace `bodySmall` with the level
 * letter tinted by its theme role (I primary, W tertiary, E error, D muted).
 */
@Composable
fun LogLine(
    entry: LogEntry,
    modifier: Modifier = Modifier,
) {
    val style = monospaceSmallStyle()
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(text = entry.time(), style = style, color = muted)
        Text(
            text = entry.level.name.first().toString(),
            style = style,
            color = logLevelColor(entry.level),
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = "${entry.tag}  ${entry.message}",
            style = style,
            modifier = Modifier.weight(1f),
        )
    }
}

/** Thin divider between flat log rows. */
@Composable
fun LogLineDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(modifier = modifier)
}
