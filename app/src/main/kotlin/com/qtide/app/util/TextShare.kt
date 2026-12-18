package com.qtide.app.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Shares a plain-text report (diagnostics report, logs) through the system share sheet.
 * The text is written to `cacheDir/reports/` and exposed read-only through [FileProvider]
 * (`res/xml/file_paths.xml`); old reports are pruned so the cache cannot grow without bound.
 */
object TextShare {
    private const val MAX_AGE_MS = 24L * 60L * 60L * 1000L

    /** `yyyyMMdd-HHmmss` file-name stamp used for saved and shared reports. */
    fun stamp(now: Long = System.currentTimeMillis()): String =
        SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date(now))

    fun shareText(context: Context, baseName: String, text: String, chooserTitle: String) {
        val dir = File(context.applicationContext.cacheDir, "reports").apply { mkdirs() }
        val cutoff = System.currentTimeMillis() - MAX_AGE_MS
        dir.listFiles()?.forEach { file ->
            if (file.isFile && file.lastModified() < cutoff) file.delete()
        }
        val file = File(dir, "$baseName-${stamp()}.txt")
        file.writeText(text, Charsets.UTF_8)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }
}
