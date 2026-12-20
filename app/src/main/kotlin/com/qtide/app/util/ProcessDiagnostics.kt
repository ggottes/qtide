package com.qtide.app.util

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** One historical process exit reported by the system (Android 11+). Carries no secrets. */
data class ExitRecord(
    val timestamp: Long,
    val reason: Int,
    val status: Int,
    val description: String?,
    val importance: Int,
    val pssKb: Long?,
    val rssKb: Long?,
    val processName: String?,
)

/** Snapshot of device memory pressure and the app's own Java heap. */
data class MemorySnapshot(
    val totalMb: Long,
    val availableMb: Long,
    val thresholdMb: Long,
    val lowMemory: Boolean,
    val heapUsedMb: Long,
    val heapMaxMb: Long,
) {
    fun line(): String =
        "memory total=${totalMb}MB available=${availableMb}MB threshold=${thresholdMb}MB low=$lowMemory " +
            "heap=${heapUsedMb}/${heapMaxMb}MB"

    /** True when the system reports low memory right now. */
    fun underPressure(): Boolean = lowMemory || availableMb <= thresholdMb
}

/**
 * Background-kill diagnostics: why the process died (LMK / signal / user / OEM freezer) and
 * how much memory the device has free. Reason codes are copied here as constants so the
 * mapping and formatting are plain JVM code covered by unit tests.
 */
object ProcessDiagnostics {
    const val MAX_RECORDS: Int = 8

    const val REASON_EXIT_SELF = 1
    const val REASON_SIGNALED = 2
    const val REASON_LOW_MEMORY = 3
    const val REASON_CRASH = 4
    const val REASON_CRASH_NATIVE = 5
    const val REASON_ANR = 6
    const val REASON_INITIALIZATION_FAILURE = 7
    const val REASON_PERMISSION_CHANGE = 8
    const val REASON_EXCESSIVE_RESOURCE_USAGE = 9
    const val REASON_USER_REQUESTED = 10
    const val REASON_USER_STOPPED = 11
    const val REASON_DEPENDENCY_DIED = 12
    const val REASON_OTHER = 13
    const val REASON_FREEZER = 14
    const val REASON_PACKAGE_STATE_CHANGE = 15
    const val REASON_PACKAGE_UPDATED = 16

    fun reasonName(code: Int): String = when (code) {
        REASON_EXIT_SELF -> "EXIT_SELF"
        REASON_SIGNALED -> "SIGNALED"
        REASON_LOW_MEMORY -> "LOW_MEMORY"
        REASON_CRASH -> "CRASH"
        REASON_CRASH_NATIVE -> "CRASH_NATIVE"
        REASON_ANR -> "ANR"
        REASON_INITIALIZATION_FAILURE -> "INITIALIZATION_FAILURE"
        REASON_PERMISSION_CHANGE -> "PERMISSION_CHANGE"
        REASON_EXCESSIVE_RESOURCE_USAGE -> "EXCESSIVE_RESOURCE_USAGE"
        REASON_USER_REQUESTED -> "USER_REQUESTED"
        REASON_USER_STOPPED -> "USER_STOPPED"
        REASON_DEPENDENCY_DIED -> "DEPENDENCY_DIED"
        REASON_OTHER -> "OTHER"
        REASON_FREEZER -> "FREEZER"
        REASON_PACKAGE_STATE_CHANGE -> "PACKAGE_STATE_CHANGE"
        REASON_PACKAGE_UPDATED -> "PACKAGE_UPDATED"
        else -> "REASON_$code"
    }

    /** A kill the OS/OEM inflicted on the app rather than a crash, exit or user gesture. */
    fun isMemoryKill(code: Int): Boolean =
        code == REASON_LOW_MEMORY || code == REASON_EXCESSIVE_RESOURCE_USAGE || code == REASON_DEPENDENCY_DIED

    /** One line per exit record: time, reason, status, memory and description. No tokens or URLs. */
    fun formatExit(r: ExitRecord): String {
        val time = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date(r.timestamp))
        val extra = ArrayList<String>()
        extra += "reason=${reasonName(r.reason)}"
        extra += "status=${r.status}"
        if (r.pssKb != null) extra += "pss=${r.pssKb / 1024}MB"
        if (r.rssKb != null) extra += "rss=${r.rssKb / 1024}MB"
        if (r.importance != 0) extra += "importance=${r.importance}"
        r.processName?.takeIf { it.isNotBlank() }?.let { extra += "process=$it" }
        val desc = r.description?.replace(Regex("\\s+"), " ")?.trim()?.takeIf { it.isNotEmpty() }?.take(120)
        val tail = if (desc != null) " ($desc)" else ""
        return "$time ${extra.joinToString(" ")}${tail}"
    }

    fun formatMemory(m: MemorySnapshot): String = m.line()

    /** Android 11+ historical exit reasons, newest first; empty on older systems or on failure. */
    @Suppress("NewApi")
    fun exitRecords(context: Context): List<ExitRecord> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return emptyList()
        val am = context.getSystemService(ActivityManager::class.java) ?: return emptyList()
        // 0 selects the app's processes of the package (SDK 36 android.jar exposes only the pid overload).
        val raw = am.getHistoricalProcessExitReasons(context.packageName, 0, MAX_RECORDS)
        return raw.map { info ->
            ExitRecord(
                timestamp = info.timestamp,
                reason = info.reason,
                status = info.status,
                description = info.description,
                importance = info.importance,
                pssKb = info.pss.takeIf { it > 0 },
                rssKb = info.rss.takeIf { it > 0 },
                processName = info.processName,
            )
        }
    }

    fun exitRecordsSafe(context: Context): List<ExitRecord> =
        runCatching { exitRecords(context) }.getOrDefault(emptyList())

    fun memory(context: Context): MemorySnapshot? = runCatching {
        val am = context.getSystemService(ActivityManager::class.java) ?: return null
        val info = ActivityManager.MemoryInfo()
        am.getMemoryInfo(info)
        val runtime = Runtime.getRuntime()
        MemorySnapshot(
            totalMb = info.totalMem / MB,
            availableMb = info.availMem / MB,
            thresholdMb = info.threshold / MB,
            lowMemory = info.lowMemory,
            heapUsedMb = (runtime.totalMemory() - runtime.freeMemory()) / MB,
            heapMaxMb = runtime.maxMemory() / MB,
        )
    }.getOrNull()

    private const val MB = 1024L * 1024L
}

/** Collects the non-secret system/background lines shown in Diagnostics and the support report. */
object SystemDiagnostics {
    fun lines(context: Context): List<String> {
        val out = ArrayList<String>()
        val vendor = OemBattery.vendorOf(Build.MANUFACTURER, Build.BRAND)
        out += "background battery_optimization_ignored=${OemBattery.isIgnoringBatteryOptimizations(context)} " +
            "notifications=${OemBattery.areNotificationsEnabled(context)} " +
            "oem=${vendor?.name ?: "generic"}"
        ProcessDiagnostics.memory(context)?.let { out += ProcessDiagnostics.formatMemory(it) }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val records = ProcessDiagnostics.exitRecordsSafe(context)
            if (records.isEmpty()) {
                out += "exit_history: none recorded"
            } else {
                records.forEach { out += "exit: ${ProcessDiagnostics.formatExit(it)}" }
            }
        } else {
            out += "exit_history: unavailable on Android < 11"
        }
        return out
    }
}
