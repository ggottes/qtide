package com.qtide.app.ui.components

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** `hh:mm` label from a minute count (Home hero Uptime and Diagnostics summary). */
fun formatUptimeMinutes(minutes: Int): String {
    val safe = minutes.coerceAtLeast(0)
    return String.format(Locale.getDefault(), "%02d:%02d", safe / 60, safe % 60)
}

/** `hh:mm` from a millisecond duration. */
fun formatUptimeMs(ms: Long): String = formatUptimeMinutes((ms.coerceAtLeast(0L) / 60_000L).toInt())

/** `hh:mm:ss` clock from a millisecond duration (Mockup 1: Home hero uptime `00:15:32`). */
fun formatUptimeClock(ms: Long): String {
    val totalSeconds = ms.coerceAtLeast(0L) / 1_000L
    val hours = totalSeconds / 3_600L
    val minutes = (totalSeconds % 3_600L) / 60L
    val seconds = totalSeconds % 60L
    return String.format(Locale.getDefault(), "%02d:%02d:%02d", hours, minutes, seconds)
}

/** 1024-based byte label: "512 B", "1.2 KB", "148 MB", "1.2 GB". */
fun formatBytes(bytes: Long): String {
    val safe = bytes.coerceAtLeast(0L)
    if (safe < 1024L) return "$safe B"
    val units = listOf("KB", "MB", "GB", "TB")
    var value = safe.toDouble()
    var unit = -1
    while (value >= 1024.0 && unit < units.lastIndex) {
        value /= 1024.0
        unit++
    }
    val pattern = if (value < 10.0) "%.1f %s" else "%.0f %s"
    return String.format(Locale.getDefault(), pattern, value, units[unit])
}

/** Local wall-clock time "HH:mm" for statistics rows. */
fun formatClock(epochMs: Long, locale: Locale = Locale.getDefault()): String =
    SimpleDateFormat("HH:mm", locale).format(Date(epochMs))

/** Local wall-clock time "HH:mm:ss" for per-service statistics rows. */
fun formatClockSeconds(epochMs: Long, locale: Locale = Locale.getDefault()): String =
    SimpleDateFormat("HH:mm:ss", locale).format(Date(epochMs))
