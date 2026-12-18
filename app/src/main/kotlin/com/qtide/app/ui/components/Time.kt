package com.qtide.app.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.qtide.app.R
import kotlinx.coroutines.delay

/**
 * Wall-clock millis that refreshes on an interval so relative labels stay current.
 * Pass [enabled] = false to freeze the clock (e.g. an uptime ticker while the server is off);
 * the value snaps to the current time again when it is re-enabled.
 */
@Composable
fun rememberNow(intervalMs: Long = 30_000L, enabled: Boolean = true): Long {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(intervalMs, enabled) {
        if (!enabled) return@LaunchedEffect
        now = System.currentTimeMillis()
        while (true) {
            delay(intervalMs)
            now = System.currentTimeMillis()
        }
    }
    return now
}

/** "just now" / "N min ago" / "N h ago" for the last successful account check. */
@Composable
fun relativeTimeLabel(timestamp: Long?, now: Long = rememberNow()): String {
    if (timestamp == null) return stringResource(R.string.health_last_check_never)
    val diff = (now - timestamp).coerceAtLeast(0L)
    val minutes = diff / 60_000L
    return when {
        minutes < 1 -> stringResource(R.string.health_last_check_just_now)
        minutes < 60 -> stringResource(R.string.health_last_check_minutes, minutes.toInt())
        else -> stringResource(R.string.health_last_check_hours, (minutes / 60L).toInt())
    }
}
