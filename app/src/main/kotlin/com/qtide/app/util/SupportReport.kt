package com.qtide.app.util

import android.os.Build
import com.qtide.app.data.LogEntry
import com.qtide.app.data.LogMasker
import com.qtide.core.util.QtideVersion

/**
 * Builds the plain-text support/diagnostics report shared by Diagnostics (results + recent
 * errors) and Help (environment + recent errors). Every line passes through [LogMasker] with
 * the `pathKey` literal so the report can be shared or attached to an issue safely.
 */
object SupportReport {
    const val REPO_URL = "https://github.com/ggottes/qtide"
    const val ISSUES_URL = "$REPO_URL/issues/new"
    const val TROUBLESHOOTING_URL = "$REPO_URL/blob/main/docs/TROUBLESHOOTING.md"

    /** One technical line: app version, Android version and device model (no personal data). */
    fun environment(): String =
        "Qtide ${QtideVersion.MANIFEST} · Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT}) · " +
            "${Build.MANUFACTURER} ${Build.MODEL}"

    fun build(
        serverLine: String,
        pathKey: String,
        results: List<String>,
        problems: List<LogEntry>,
        recentErrorsHeader: String,
        systemLines: List<String> = emptyList(),
    ): String {
        val body = buildString {
            appendLine(environment())
            appendLine("Server: $serverLine")
            if (systemLines.isNotEmpty()) {
                appendLine("System:")
                for (line in systemLines) appendLine("  $line")
            }
            if (results.isNotEmpty()) {
                appendLine()
                appendLine(results.joinToString("\n"))
            }
            if (problems.isNotEmpty()) {
                append(recentErrorsHeader)
                append(problems.joinToString("\n") { it.format() })
                append("\n")
            }
        }
        return LogMasker.mask(body, listOf(pathKey))
    }
}
