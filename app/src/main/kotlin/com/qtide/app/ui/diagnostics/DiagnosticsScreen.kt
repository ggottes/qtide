package com.qtide.app.ui.diagnostics

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.qtide.app.AppContainer
import com.qtide.app.R
import com.qtide.app.data.LogLevel
import com.qtide.app.data.LogMasker
import com.qtide.app.service.ServerController
import com.qtide.app.service.ServerState
import com.qtide.app.ui.components.BrandGlyph
import com.qtide.app.ui.components.BrandTile
import com.qtide.app.ui.components.ButtonVariant
import com.qtide.app.ui.components.CenteredContent
import com.qtide.app.ui.components.ConfirmDialog
import com.qtide.app.ui.components.ExpandableRow
import com.qtide.app.ui.components.ExpressiveTopBar
import com.qtide.app.ui.components.LogLine
import com.qtide.app.ui.components.LogLineDivider
import com.qtide.app.ui.components.PillButton
import com.qtide.app.ui.components.QtideDivider
import com.qtide.app.ui.components.QtideIconButton
import com.qtide.app.ui.components.QtideScaffold
import com.qtide.app.ui.components.QtideSnackbarHost
import com.qtide.app.ui.components.SectionHeader
import com.qtide.app.ui.components.StatusDot
import com.qtide.app.ui.components.TextActionButton
import com.qtide.app.ui.components.formatBytes
import com.qtide.app.ui.components.formatClockSeconds
import com.qtide.app.ui.components.formatUptimeClock
import com.qtide.app.ui.components.monospaceSmallStyle
import com.qtide.app.ui.components.rememberCopyAction
import com.qtide.app.ui.components.rememberNow
import com.qtide.app.ui.components.serverTone
import com.qtide.app.ui.components.statusColors
import com.qtide.app.util.SupportReport
import com.qtide.app.util.SystemDiagnostics
import com.qtide.app.util.TextShare
import com.qtide.core.model.Service
import com.qtide.core.util.QtideVersion
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

// ---------------------------------------------------------------------------------------------
// Test catalogue: one flat row per source (Mochy, BitChord, LastWave, Deezer, Qobuz, Tidal)
// with 2-3 compact tonal buttons, 15 tests in total. Order is the "Run all" order.
// ---------------------------------------------------------------------------------------------

internal enum class DiagTest(
    @param:StringRes val labelRes: Int,
    @param:StringRes val prefixRes: Int,
) {
    MOCHY_MANIFEST(R.string.diagnostics_test_manifest, R.string.diagnostics_prefix_mochy_manifest),
    MOCHY_SEARCH(R.string.diagnostics_test_search, R.string.diagnostics_prefix_search),
    MOCHY_STREAM(R.string.diagnostics_test_stream, R.string.diagnostics_prefix_mochy_stream),
    BITCHORD_AUTH(R.string.diagnostics_test_auth, R.string.diagnostics_prefix_bitchord_auth),
    BITCHORD_SEARCH(R.string.diagnostics_test_search, R.string.diagnostics_prefix_bitchord_search),
    BITCHORD_STREAM(R.string.diagnostics_test_stream, R.string.diagnostics_prefix_bitchord_stream),
    LASTWAVE_MANIFEST(R.string.diagnostics_test_manifest, R.string.diagnostics_prefix_lastwave_manifest),
    LASTWAVE_SEARCH(R.string.diagnostics_test_search, R.string.diagnostics_prefix_lastwave_search),
    LASTWAVE_STREAM(R.string.diagnostics_test_stream, R.string.diagnostics_prefix_lastwave_stream),
    DEEZER_SEARCH(R.string.diagnostics_test_search, R.string.diagnostics_prefix_deezer_search),
    DEEZER_STREAM(R.string.diagnostics_test_stream, R.string.diagnostics_prefix_deezer_stream),
    QOBUZ_SEARCH(R.string.diagnostics_test_search, R.string.diagnostics_prefix_qobuz_search),
    QOBUZ_STREAM(R.string.diagnostics_test_stream, R.string.diagnostics_prefix_qobuz_stream),
    TIDAL_SEARCH(R.string.diagnostics_test_search, R.string.diagnostics_prefix_tidal_search),
    TIDAL_STREAM(R.string.diagnostics_test_stream, R.string.diagnostics_prefix_tidal_stream),
}

internal enum class DiagSource(val label: String, val glyph: BrandGlyph, val tests: List<DiagTest>) {
    MOCHY(
        label = "Mochy",
        glyph = BrandGlyph.MOCHY,
        tests = listOf(DiagTest.MOCHY_MANIFEST, DiagTest.MOCHY_SEARCH, DiagTest.MOCHY_STREAM),
    ),
    BITCHORD(
        label = "BitChord",
        glyph = BrandGlyph.BITCHORD,
        tests = listOf(DiagTest.BITCHORD_AUTH, DiagTest.BITCHORD_SEARCH, DiagTest.BITCHORD_STREAM),
    ),
    LASTWAVE(
        label = "LastWave",
        glyph = BrandGlyph.LASTWAVE,
        tests = listOf(DiagTest.LASTWAVE_MANIFEST, DiagTest.LASTWAVE_SEARCH, DiagTest.LASTWAVE_STREAM),
    ),
    DEEZER(
        label = "Deezer",
        glyph = BrandGlyph.DEEZER,
        tests = listOf(DiagTest.DEEZER_SEARCH, DiagTest.DEEZER_STREAM),
    ),
    QOBUZ(
        label = "Qobuz",
        glyph = BrandGlyph.QOBUZ,
        tests = listOf(DiagTest.QOBUZ_SEARCH, DiagTest.QOBUZ_STREAM),
    ),
    TIDAL(
        label = "Tidal",
        glyph = BrandGlyph.TIDAL,
        tests = listOf(DiagTest.TIDAL_SEARCH, DiagTest.TIDAL_STREAM),
    ),
}

// ---------------------------------------------------------------------------------------------
// HTTP helpers
// ---------------------------------------------------------------------------------------------

private data class HttpResp(
    val code: Int,
    val headers: Map<String, String>,
    val bytesRead: Int,
    val bodyText: String,
)

// The local server waits up to 60 s for an audio download job before answering HEAD/Range
// probes, so the diagnostics read timeout must be longer than that.
private val diagClient: OkHttpClient = OkHttpClient.Builder()
    .connectTimeout(3, TimeUnit.SECONDS)
    .readTimeout(90, TimeUnit.SECONDS)
    .callTimeout(120, TimeUnit.SECONDS)
    .build()

private fun fetch(
    url: String,
    headers: Map<String, String> = emptyMap(),
    method: String = "GET",
): HttpResp {
    val builder = Request.Builder().url(url)
    for ((k, v) in headers) builder.header(k, v)
    if (method == "HEAD") builder.head()
    diagClient.newCall(builder.build()).execute().use { r ->
        val bytes = if (method == "HEAD") ByteArray(0) else r.body.bytes()
        val h = LinkedHashMap<String, String>()
        for (i in 0 until r.headers.size) h[r.headers.name(i).lowercase()] = r.headers.value(i)
        // Keep the full body: search responses for real accounts are several KB and must parse
        // whole. Error previews truncate at the call site (take(120)).
        val text = if (method == "HEAD") "" else String(bytes, Charsets.UTF_8)
        return HttpResp(r.code, h, bytes.size, text)
    }
}

private fun isLocalUrl(url: String): Boolean {
    if (!url.startsWith("http://")) return false
    val authority = url.removePrefix("http://").substringBefore('/').lowercase()
    val host = if (authority.startsWith("[")) {
        authority.substringBefore(']') + "]"
    } else {
        authority.substringBefore(':')
    }
    if (host == "127.0.0.1" || host == "localhost" || host == "[::1]") return true
    return host in com.qtide.core.util.LocalHosts.interfaceHosts().map { it.lowercase() }
}

private fun errorLine(context: Context, prefix: String, e: Exception): String =
    context.getString(
        R.string.diagnostics_line_error,
        prefix,
        e.javaClass.simpleName,
        e.message?.take(120) ?: "",
    )

private const val DIAG_QUERY = "Daft%20Punk%20Harder%20Better%20Faster%20Stronger"

// ---------------------------------------------------------------------------------------------
// Individual tests (each appends result lines to `out`; all run on Dispatchers.IO)
// ---------------------------------------------------------------------------------------------

/** Parses a `/tracks` search response and appends the standard "first track" line. */
private fun searchLines(
    context: Context,
    out: MutableList<String>,
    prefix: String,
    resp: HttpResp,
): String? {
    if (resp.code != 200) {
        out += context.getString(R.string.diagnostics_search_http, prefix, resp.code, resp.bodyText.take(120))
        return null
    }
    val arr = JSONObject(resp.bodyText).optJSONArray("tracks")
    val n = arr?.length() ?: 0
    val first = if (n > 0) arr?.optJSONObject(0) else null
    val id = first?.optString("id")?.takeIf { it.isNotBlank() }
    if (first != null && id != null) {
        out += context.getString(
            R.string.diagnostics_search_first,
            prefix,
            n,
            first.optString("title"),
            first.optString("artist"),
            id,
        )
    } else {
        out += context.getString(R.string.diagnostics_search_empty, prefix)
    }
    return id
}

private fun mochyManifest(context: Context, out: MutableList<String>, base: String) {
    val m = fetch("$base/deezer/manifest.json")
    if (m.code == 200) {
        val j = JSONObject(m.bodyText)
        val arr = j.optJSONArray("resources")
        val res = if (arr != null) (0 until arr.length()).joinToString(",") { arr.optString(it) } else ""
        out += context.getString(R.string.diagnostics_mochy_manifest, m.code, j.optString("id"), res)
    } else {
        out += context.getString(R.string.diagnostics_mochy_manifest_http, m.code, m.bodyText.take(120))
    }
}

private fun mochySearch(context: Context, out: MutableList<String>, base: String) {
    // Mochy sends "<artist> <title>"; the dummy backend echoes every split and the exact one must be there.
    val prefix = context.getString(R.string.diagnostics_prefix_search)
    val s = fetch("$base/deezer/search?q=$DIAG_QUERY&quality=lossless&atmos=auto")
    if (s.code == 200) {
        val arr = JSONObject(s.bodyText).optJSONArray("tracks")
        val n = arr?.length() ?: 0
        val match = (0 until n).mapNotNull { arr?.optJSONObject(it) }
            .firstOrNull { it.optString("artist") == "Daft Punk" && it.optString("title") == "Harder Better Faster Stronger" }
        out += if (match != null) {
            context.getString(
                R.string.diagnostics_search_match,
                prefix,
                s.code,
                n,
                match.optString("title"),
                match.optString("artist"),
                match.optString("id"),
            )
        } else {
            context.getString(R.string.diagnostics_search_no_match, prefix, s.code, n)
        }
    } else {
        out += context.getString(R.string.diagnostics_search_http, prefix, s.code, s.bodyText.take(120))
    }
}

private fun mochyStream(context: Context, out: MutableList<String>, base: String) {
    val s = fetch("$base/deezer/stream/dummy-1?quality=lossless")
    if (s.code != 200) {
        out += context.getString(R.string.diagnostics_mochy_stream_http, s.code, s.bodyText.take(120))
        return
    }
    val j = JSONObject(s.bodyText)
    val url = j.optString("url").takeIf(::isLocalUrl)
    out += context.getString(
        R.string.diagnostics_mochy_stream_line,
        s.code,
        j.optString("format"),
        j.optString("codec"),
        j.optBoolean("encrypted").toString(),
    )
    if (url == null) {
        out += context.getString(R.string.diagnostics_range_no_url)
        out += context.getString(R.string.diagnostics_head_no_url)
        return
    }
    // Range + HEAD checks on the resolved local audio URL.
    val r = fetch(url, mapOf("Range" to "bytes=0-1023"))
    out += context.getString(
        R.string.diagnostics_range_first,
        r.code,
        r.headers["content-range"].orEmpty(),
        r.bytesRead,
    )
    val bad = fetch(url, mapOf("Range" to "bytes=999999999-"))
    out += context.getString(
        R.string.diagnostics_range_second,
        bad.code,
        bad.headers["content-range"].orEmpty(),
    )
    val h = fetch(url, method = "HEAD")
    out += context.getString(
        R.string.diagnostics_head_line,
        h.code,
        h.headers["accept-ranges"].orEmpty(),
        h.headers["content-length"].orEmpty(),
        h.headers["content-type"].orEmpty(),
    )
}

/**
 * BitChord addon auth check: reads the `/bc` manifest (flags line), calls `/bc/<svc>/search`
 * without any auth headers and expects 401 `missing` when the flag is on (200 when off).
 * Mochy's own search must stay 200 either way.
 */
private fun bitchordAuth(context: Context, out: MutableList<String>, base: String) {
    val prefix = context.getString(R.string.diagnostics_prefix_bitchord_auth)
    val manifest = fetch("$base/bc/deezer/manifest.json")
    var flag: Boolean? = null
    if (manifest.code == 200) {
        val j = JSONObject(manifest.bodyText)
        flag = j.optBoolean("bitchordAuth")
        out += context.getString(
            R.string.diagnostics_bitchord_manifest,
            manifest.code,
            j.optInt("allowDownloads"),
            j.optInt("checkValidLossless"),
            flag.toString(),
        )
    } else {
        out += context.getString(R.string.diagnostics_bitchord_manifest_http, manifest.code, manifest.bodyText.take(120))
    }
    val search = fetch("$base/bc/deezer/search?q=test&quality=lossless")
    val code = if (search.code == 401) {
        runCatching { JSONObject(search.bodyText).optString("code") }.getOrDefault("")
    } else {
        ""
    }
    val mochy = fetch("$base/deezer/search?q=test&quality=lossless")
    val verdict = when {
        flag == true && search.code == 401 && code == "missing" ->
            context.getString(R.string.diagnostics_bitchord_auth_ok_on)
        flag == false && search.code == 200 ->
            context.getString(R.string.diagnostics_bitchord_auth_ok_off)
        flag == null -> context.getString(R.string.diagnostics_bitchord_auth_manifest_unreadable)
        else -> context.getString(R.string.diagnostics_bitchord_auth_unexpected)
    }
    val codeSuffix = if (code.isNotBlank()) " code=$code" else ""
    out += context.getString(
        R.string.diagnostics_bitchord_auth_line,
        prefix,
        verdict,
        flag.toString(),
        search.code,
        codeSuffix,
        mochy.code,
    )
}

private fun bitchordSearch(context: Context, out: MutableList<String>, base: String) {
    val prefix = context.getString(R.string.diagnostics_prefix_bitchord_search)
    val s = fetch("$base/bc/deezer/search?q=$DIAG_QUERY&quality=lossless")
    searchLines(context, out, prefix, s)
}

private fun bitchordStream(context: Context, out: MutableList<String>, base: String) {
    val prefix = context.getString(R.string.diagnostics_prefix_bitchord_stream)
    val s = fetch("$base/bc/deezer/stream/dummy-1?quality=lossless")
    if (s.code != 200) {
        out += context.getString(R.string.diagnostics_search_http, prefix, s.code, s.bodyText.take(120))
        return
    }
    val j = JSONObject(s.bodyText)
    out += context.getString(
        R.string.diagnostics_bitchord_stream_line,
        prefix,
        j.optString("format"),
        j.optString("codec"),
        j.optBoolean("encrypted").toString(),
    )
}

private fun lastwaveManifest(context: Context, out: MutableList<String>, base: String) {
    val m = fetch("$base/lw/deezer/manifest.json")
    if (m.code != 200) {
        out += context.getString(R.string.diagnostics_lastwave_manifest_http, m.code, m.bodyText.take(120))
        return
    }
    val j = JSONObject(m.bodyText)
    val arr = j.optJSONArray("resources")
    val res = if (arr != null) (0 until arr.length()).joinToString(",") { arr.optString(it) } else ""
    // BitChord-only flags and Mochy settings must never leak into the LastWave manifest.
    val leaked = listOf("settings", "allowDownloads", "checkValidLossless", "bitchordAuth")
        .filter { j.has(it) }
        .joinToString(",")
        .ifEmpty { "none" }
    out += context.getString(R.string.diagnostics_lastwave_manifest, m.code, j.optString("id"), res, leaked)
}

private fun lastwaveSearch(context: Context, out: MutableList<String>, base: String) {
    val prefix = context.getString(R.string.diagnostics_prefix_lastwave_search)
    val s = fetch("$base/lw/deezer/search?q=$DIAG_QUERY&quality=lossless&atmos=auto")
    if (s.code != 200) {
        out += context.getString(R.string.diagnostics_search_http, prefix, s.code, s.bodyText.take(120))
        return
    }
    val arr = JSONObject(s.bodyText).optJSONArray("tracks")
    val n = arr?.length() ?: 0
    val first = if (n > 0) arr?.optJSONObject(0) else null
    if (first == null) {
        out += context.getString(R.string.diagnostics_search_empty, prefix)
        return
    }
    out += context.getString(
        R.string.diagnostics_search_first,
        prefix,
        n,
        first.optString("title"),
        first.optString("artist"),
        first.optString("id"),
    )
    out += context.getString(
        R.string.diagnostics_lastwave_first_row,
        first.optString("format"),
        first.optString("audioQuality"),
        first.optString("audioMode"),
        first.optBoolean("atmos").toString(),
    )
}

private fun lastwaveStream(context: Context, out: MutableList<String>, base: String) {
    val prefix = context.getString(R.string.diagnostics_prefix_lastwave_stream)
    val s = fetch("$base/lw/deezer/stream/dummy-1?quality=lossless&atmos=none")
    if (s.code != 200) {
        out += context.getString(R.string.diagnostics_search_http, prefix, s.code, s.bodyText.take(120))
        return
    }
    val j = JSONObject(s.bodyText)
    out += context.getString(
        R.string.diagnostics_lastwave_stream_line,
        prefix,
        j.optString("format"),
        j.optString("codec"),
        j.optString("audioQuality"),
        j.optString("audioMode"),
        j.optBoolean("atmos").toString(),
    )
}

private fun deezerSearch(context: Context, out: MutableList<String>, base: String): String? {
    val prefix = context.getString(R.string.diagnostics_prefix_deezer_search)
    val s = fetch("$base/deezer/search?q=$DIAG_QUERY&quality=lossless")
    return searchLines(context, out, prefix, s)
}

/**
 * Deezer stream test: resolves the track (the job downloads and decrypts the full file)
 * and reports format/codec plus the actual byte size so a 30 s preview (small file) can
 * never pass as a full track.
 */
private fun deezerStream(context: Context, out: MutableList<String>, base: String, trackId: String) {
    val prefix = context.getString(R.string.diagnostics_prefix_deezer_stream)
    val started = System.currentTimeMillis()
    val s = fetch("$base/deezer/stream/$trackId?quality=lossless")
    if (s.code != 200) {
        out += context.getString(R.string.diagnostics_search_http, prefix, s.code, s.bodyText.take(120))
        return
    }
    val j = JSONObject(s.bodyText)
    val url = j.optString("url").takeIf(::isLocalUrl)
    val codec = j.optString("codec")
    out += context.getString(
        R.string.diagnostics_deezer_stream_line,
        prefix,
        j.optString("format"),
        codec,
        j.optString("quality"),
        j.optInt("sampleRate"),
        j.optInt("bitDepth"),
    )
    if (url != null) {
        val head = fetch(url, method = "HEAD")
        val size = head.headers["content-length"]?.toLongOrNull() ?: 0L
        val took = System.currentTimeMillis() - started
        val mb = size / 1024.0 / 1024.0
        val verdictRes = if (size >= 1_000_000L) {
            R.string.diagnostics_deezer_file_verdict_ok
        } else {
            R.string.diagnostics_deezer_file_verdict_small
        }
        val verdict = context.getString(verdictRes)
        out += context.getString(R.string.diagnostics_deezer_file_line, verdict, mb, codec, took)
    }
}

private fun qobuzSearch(context: Context, out: MutableList<String>, base: String): String? {
    val prefix = context.getString(R.string.diagnostics_prefix_qobuz_search)
    val s = fetch("$base/qobuz/search?q=$DIAG_QUERY&quality=hires")
    return searchLines(context, out, prefix, s)
}

private fun qobuzStream(context: Context, out: MutableList<String>, base: String, trackId: String) {
    val prefix = context.getString(R.string.diagnostics_prefix_qobuz_stream)
    val s = fetch("$base/qobuz/stream/$trackId?quality=hires")
    if (s.code != 200) {
        out += context.getString(R.string.diagnostics_search_http, prefix, s.code, s.bodyText.take(120))
        return
    }
    val j = JSONObject(s.bodyText)
    val url = j.optString("url").takeIf(::isLocalUrl)
    out += context.getString(
        R.string.diagnostics_qobuz_stream_line,
        prefix,
        j.optString("format"),
        j.optString("codec"),
        j.optString("quality"),
        j.optInt("sampleRate"),
        j.optInt("bitDepth"),
        j.optString("manifest"),
    )
    if (url != null) {
        // Range checks on the resolved local stream URL.
        val r = fetch(url, mapOf("Range" to "bytes=0-1023"))
        out += context.getString(
            R.string.diagnostics_qobuz_range_first,
            r.code,
            r.headers["content-range"].orEmpty(),
            r.bytesRead,
        )
        val bad = fetch(url, mapOf("Range" to "bytes=999999999-"))
        out += context.getString(
            R.string.diagnostics_qobuz_range_second,
            bad.code,
            bad.headers["content-range"].orEmpty(),
        )
    }
}

private fun tidalSearch(context: Context, out: MutableList<String>, base: String): String? {
    val prefix = context.getString(R.string.diagnostics_prefix_tidal_search)
    val s = fetch("$base/tidal/search?q=$DIAG_QUERY&quality=hires")
    if (s.code != 200) {
        out += context.getString(R.string.diagnostics_search_http, prefix, s.code, s.bodyText.take(120))
        return null
    }
    val arr = JSONObject(s.bodyText).optJSONArray("tracks")
    val n = arr?.length() ?: 0
    val first = if (n > 0) arr?.optJSONObject(0) else null
    val id = first?.optString("id")?.takeIf { it.isNotBlank() }
    var atmosCount = 0
    var hiresCount = 0
    for (i in 0 until n) {
        val row = arr?.optJSONObject(i) ?: continue
        if (row.optBoolean("atmos") || row.optString("audioQuality") == "DOLBY_ATMOS") atmosCount++
        if (row.optString("audioQuality").contains("HI_RES", ignoreCase = true)) hiresCount++
    }
    if (first != null && id != null) {
        out += context.getString(
            R.string.diagnostics_tidal_search_match,
            prefix,
            n,
            first.optString("title"),
            first.optString("artist"),
            id,
            atmosCount,
            hiresCount,
        )
        out += context.getString(
            R.string.diagnostics_tidal_first_row,
            first.optString("audioQuality"),
            first.optString("audioMode"),
            (first.optJSONArray("audioModes")?.toString() ?: "null"),
            first.optBoolean("atmos").toString(),
        )
    } else {
        out += context.getString(R.string.diagnostics_search_empty, prefix)
    }
    return id
}

private fun tidalStream(context: Context, out: MutableList<String>, base: String, trackId: String) {
    val prefix = context.getString(R.string.diagnostics_prefix_tidal_stream)
    val s = fetch("$base/tidal/stream/$trackId?quality=hires&atmos=auto")
    if (s.code != 200) {
        out += context.getString(R.string.diagnostics_search_http, prefix, s.code, s.bodyText.take(120))
        return
    }
    val j = JSONObject(s.bodyText)
    val url = j.optString("url").takeIf(::isLocalUrl)
    val manifest = j.optString("manifest")
    out += context.getString(
        R.string.diagnostics_tidal_stream_line,
        j.optString("format"),
        j.optString("codec"),
        j.optString("container"),
        manifest,
        j.optString("quality"),
        j.optString("audioQuality"),
        j.optString("audioMode"),
        (j.optJSONArray("audioModes")?.toString() ?: "null"),
        j.optBoolean("atmos").toString(),
        j.optInt("sampleRate"),
        j.optInt("bitDepth"),
    )
    if (url != null && (url.endsWith(".mpd") || manifest == "dash")) {
        val mpd = fetch(url)
        val xml = mpd.bodyText
        val firstLine = xml.lineSequence().firstOrNull { it.isNotBlank() }?.trim()?.take(160).orEmpty()
        val mediaCount = Regex("(?<![A-Za-z])media=\"").findAll(xml).count()
        val timelineCount = Regex("<S d=\"").findAll(xml).count()
        val baseUrls = Regex("<(?:[A-Za-z0-9_.-]+:)?BaseURL>([^<]+)</(?:[A-Za-z0-9_.-]+:)?BaseURL>").findAll(xml).count()
        val shownLine = firstLine.ifBlank { context.getString(R.string.diagnostics_tidal_mpd_empty) }
        out += context.getString(R.string.diagnostics_tidal_mpd_first, mpd.code, shownLine)
        out += context.getString(
            R.string.diagnostics_tidal_mpd_meta,
            mediaCount,
            timelineCount,
            baseUrls,
            xml.contains("data:").toString(),
        )
    }
}

internal data class TestOutcome(
    val lines: List<String>,
    val trackIds: Map<Service, String> = emptyMap(),
)

internal suspend fun executeTest(
    context: Context,
    test: DiagTest,
    base: String,
    trackIds: Map<Service, String>,
): TestOutcome = withContext(Dispatchers.IO) {
    val out = ArrayList<String>()
    var ids = trackIds
    try {
        when (test) {
            DiagTest.MOCHY_MANIFEST -> mochyManifest(context, out, base)
            DiagTest.MOCHY_SEARCH -> mochySearch(context, out, base)
            DiagTest.MOCHY_STREAM -> mochyStream(context, out, base)
            DiagTest.BITCHORD_AUTH -> bitchordAuth(context, out, base)
            DiagTest.BITCHORD_SEARCH -> bitchordSearch(context, out, base)
            DiagTest.BITCHORD_STREAM -> bitchordStream(context, out, base)
            DiagTest.LASTWAVE_MANIFEST -> lastwaveManifest(context, out, base)
            DiagTest.LASTWAVE_SEARCH -> lastwaveSearch(context, out, base)
            DiagTest.LASTWAVE_STREAM -> lastwaveStream(context, out, base)
            DiagTest.DEEZER_SEARCH -> {
                deezerSearch(context, out, base)?.let { ids = ids + (Service.DEEZER to it) }
            }
            DiagTest.DEEZER_STREAM -> {
                val id = ids[Service.DEEZER]
                if (id == null) {
                    out += context.getString(R.string.diagnostics_deezer_stream_need_search)
                } else {
                    deezerStream(context, out, base, id)
                }
            }
            DiagTest.QOBUZ_SEARCH -> {
                qobuzSearch(context, out, base)?.let { ids = ids + (Service.QOBUZ to it) }
            }
            DiagTest.QOBUZ_STREAM -> {
                val id = ids[Service.QOBUZ]
                if (id == null) {
                    out += context.getString(R.string.diagnostics_qobuz_stream_need_search)
                } else {
                    qobuzStream(context, out, base, id)
                }
            }
            DiagTest.TIDAL_SEARCH -> {
                tidalSearch(context, out, base)?.let { ids = ids + (Service.TIDAL to it) }
            }
            DiagTest.TIDAL_STREAM -> {
                val id = ids[Service.TIDAL]
                if (id == null) {
                    out += context.getString(R.string.diagnostics_tidal_stream_need_search)
                } else {
                    tidalStream(context, out, base, id)
                }
            }
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        out += errorLine(context, context.getString(test.prefixRes), e)
    }
    val changed = ids.filter { (service, id) -> trackIds[service] != id }
    TestOutcome(out, changed)
}

// ---------------------------------------------------------------------------------------------
// Screen

private const val DASH = "\u2014"
// ---------------------------------------------------------------------------------------------

@Composable
private fun stateLabel(s: ServerState): String = when (s) {
    ServerState.Stopped -> stringResource(R.string.diagnostics_state_stopped)
    ServerState.Starting -> stringResource(R.string.diagnostics_state_starting)
    is ServerState.Running -> stringResource(R.string.diagnostics_status_running, s.port)
    is ServerState.PortBusy -> stringResource(R.string.diagnostics_state_port_busy, s.port)
    is ServerState.Error -> stringResource(R.string.diagnostics_state_error, s.message)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiagnosticsScreen(
    onBack: () -> Unit,
    onOpenLogs: () -> Unit,
    autorun: Boolean = false,
) {
    val context = LocalContext.current
    val container = remember { AppContainer.from(context) }
    val pathKey = remember { container.settings.pathKey() }
    val state by ServerController.state.collectAsStateWithLifecycle()
    val logEntries by container.log.entries.collectAsStateWithLifecycle()
    val stats by container.serverStats.state.collectAsStateWithLifecycle()
    val running = state is ServerState.Running
    val port = (state as? ServerState.Running)?.port ?: container.settings.port
    // One-second tick so the uptime and summary stay live; startedAt itself only changes on a
    // real server restart, so leaving and returning to the app never resets the clock.
    val statsNow = rememberNow(1_000L, enabled = running)
    val diag: DiagnosticsViewModel = viewModel()
    val reportCopiedMsg = stringResource(R.string.diagnostics_report_copied)
    val reportSavedMsg = stringResource(R.string.diagnostics_report_saved)
    val reportSaveFailedMsg = stringResource(R.string.diagnostics_report_save_failed)
    val reportShareFailedMsg = stringResource(R.string.diagnostics_report_share_failed)
    val reportRecentErrors = stringResource(R.string.diagnostics_report_recent_errors)
    val shareChooser = stringResource(R.string.diagnostics_share_report)
    val clearedMsg = stringResource(R.string.diagnostics_results_cleared)
    val snackbarHostState = remember { SnackbarHostState() }
    val copyAction = rememberCopyAction(snackbarHostState)

    // Results, run-all progress and track IDs live in the screen-scoped ViewModel so a
    // rotation never wipes them and the running test keeps going.
    val results = diag.results
    val runningTest = diag.runningTest
    val runAllActive = diag.runAllActive
    val runAllDone = diag.runAllDone
    val runAllTotal = diag.runAllTotal
    var confirmClear by rememberSaveable { mutableStateOf(false) }
    var confirmReset by rememberSaveable { mutableStateOf(false) }
    var statsOpen by rememberSaveable { mutableStateOf(false) }
    var systemOpen by rememberSaveable { mutableStateOf(false) }
    var pendingReport by rememberSaveable { mutableStateOf("") }
    // Background diagnostics (battery exemption, notifications, memory, exit reasons); refresh
    // whenever the server state changes or a test run finishes.
    val systemLines = remember(state, results.size) { SystemDiagnostics.lines(context) }

    val base = "http://127.0.0.1:$port/$pathKey"
    val stateText = stateLabel(state)
    val uptimeText = if (running && stats.startedAt != null) {
        formatUptimeClock(stats.uptimeMs(statsNow))
    } else {
        DASH
    }

    fun buildReport(): String = SupportReport.build(
        serverLine = stateText,
        pathKey = pathKey,
        results = results.toList(),
        problems = logEntries.filter { it.level == LogLevel.WARN || it.level == LogLevel.ERROR }.takeLast(10),
        recentErrorsHeader = reportRecentErrors,
        systemLines = systemLines,
    )

    val saveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri != null) {
            val ok = runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(pendingReport.toByteArray(Charsets.UTF_8))
                } ?: error("no output stream")
            }.isSuccess
            copyAction.showMessage(if (ok) reportSavedMsg else reportSaveFailedMsg)
        }
    }

    // Home's "Run all tests" opens Diagnostics with autorun; start the suite once the server is up.
    var autorunDone by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(autorun, running) {
        if (autorun && !autorunDone && running) {
            autorunDone = true
            diag.startRunAll(base, running)
        }
    }

    val scrollState = rememberScrollState()
    val topBarState = rememberTopAppBarState()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(topBarState)
    val monospaceStyle = monospaceSmallStyle()
    val recentErrors = remember(logEntries) {
        logEntries
            .filter { it.level == LogLevel.WARN || it.level == LogLevel.ERROR }
            .takeLast(3)
    }
    val hasResults = results.isNotEmpty()

    QtideScaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            ExpressiveTopBar(
                title = stringResource(R.string.diagnostics_title),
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
            // --- Server status: dot + one-line state + single Stop/Start button -----------
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .defaultMinSize(minHeight = 52.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                StatusDot(color = statusColors(serverTone(state)).dot)
                Text(
                    text = stateText,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                if (running) {
                    PillButton(
                        text = stringResource(R.string.stop),
                        onClick = { ServerController.stop(context) },
                        variant = ButtonVariant.TONAL,
                    )
                } else {
                    PillButton(
                        text = stringResource(R.string.start),
                        onClick = { ServerController.start(context) },
                        variant = ButtonVariant.TONAL,
                        enabled = state !is ServerState.Starting,
                    )
                }
            }
            Text(
                text = stringResource(
                    R.string.diagnostics_summary,
                    uptimeText,
                    stats.totalRequests,
                    formatBytes(stats.bytesSent),
                ),
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 2.dp),
            )
            QtideDivider(modifier = Modifier.padding(top = 12.dp))

            // --- System / background: battery exemption, memory, last process exits ---------
            ExpandableRow(
                title = stringResource(R.string.diagnostics_system_section),
                expanded = systemOpen,
                onToggle = { systemOpen = !systemOpen },
            ) {
                Text(
                    text = systemLines.joinToString("\n"),
                    style = monospaceStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                )
            }
            QtideDivider()

            // --- Tests: one block per source, Run all in the header -----------------------
            SectionHeader(
                title = stringResource(R.string.diagnostics_tests_section),
                action = {
                    TextActionButton(
                        text = if (runAllActive) {
                            stringResource(R.string.diagnostics_running_count, runAllDone, runAllTotal)
                        } else {
                            stringResource(R.string.diagnostics_run_all)
                        },
                        onClick = { diag.toggleRunAll(base, running) },
                        enabled = runAllActive || (running && runningTest == null),
                    )
                },
            )
            DiagSource.entries.forEach { source ->
                SourceBlock(
                    source = source,
                    runningTest = runningTest,
                    enabled = running && runningTest == null && !runAllActive,
                    onRun = { diag.runSingle(it, base, running) },
                )
            }

            // --- Results: always visible in a toned monospace box + 4 header icons --------
            SectionHeader(
                title = stringResource(R.string.diagnostics_results_section),
                action = {
                    Row {
                        QtideIconButton(
                            iconRes = R.drawable.ic_symbol_content_copy,
                            contentDescription = stringResource(R.string.diagnostics_result_copy),
                            enabled = hasResults,
                            onClick = { copyAction.copyWithMessage(buildReport(), reportCopiedMsg) },
                        )
                        QtideIconButton(
                            iconRes = R.drawable.ic_symbol_save,
                            contentDescription = stringResource(R.string.diagnostics_result_save),
                            enabled = hasResults,
                            onClick = {
                                pendingReport = buildReport()
                                saveLauncher.launch("qtide-report-${TextShare.stamp()}.txt")
                            },
                        )
                        QtideIconButton(
                            iconRes = R.drawable.ic_symbol_share,
                            contentDescription = stringResource(R.string.diagnostics_result_share),
                            enabled = hasResults,
                            onClick = {
                                val report = buildReport()
                                val ok = runCatching {
                                    TextShare.shareText(context, "qtide-report", report, shareChooser)
                                }.isSuccess
                                if (!ok) copyAction.showMessage(reportShareFailedMsg)
                            },
                        )
                        QtideIconButton(
                            iconRes = R.drawable.ic_symbol_delete,
                            contentDescription = stringResource(R.string.diagnostics_result_clear),
                            enabled = hasResults,
                            onClick = { confirmClear = true },
                        )
                    }
                },
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainer, MaterialTheme.shapes.large)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (hasResults) {
                    results.forEach { line ->
                        AnimatedResultLine(
                            text = LogMasker.mask(line, listOf(pathKey)),
                            style = monospaceStyle,
                        )
                    }
                } else {
                    Text(
                        text = stringResource(R.string.diagnostics_results_empty),
                        style = monospaceStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // --- Recent errors: last three warn/error lines; filters live in Logs ---------
            SectionHeader(
                title = stringResource(R.string.diagnostics_recent_errors),
                action = {
                    TextActionButton(
                        text = stringResource(R.string.diagnostics_all_logs),
                        onClick = onOpenLogs,
                    )
                },
            )
            if (recentErrors.isEmpty()) {
                Text(
                    text = stringResource(R.string.diagnostics_errors_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp, top = 4.dp),
                )
            } else {
                recentErrors.forEachIndexed { index, entry ->
                    LogLine(
                        entry = entry,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                    if (index < recentErrors.lastIndex) {
                        LogLineDivider()
                    }
                }
            }

            // --- Server statistics: collapsed accordion (closed by default) ---------------
            ExpandableRow(
                title = stringResource(R.string.diagnostics_stats_section),
                expanded = statsOpen,
                onToggle = { statsOpen = !statsOpen },
                modifier = Modifier.padding(top = 8.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(
                            R.string.diagnostics_stats_summary,
                            uptimeText,
                            stats.totalRequests,
                            stats.activeRequests,
                            stats.failedRequests,
                            formatBytes(stats.bytesSent),
                        ),
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 4.dp),
                    )
                    Service.entries.forEachIndexed { index, service ->
                        val s = stats.perService[service]
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            BrandTile(glyph = BrandGlyph.of(service), size = 32.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = service.displayName,
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                Text(
                                    text = if (s == null || s.requests == 0L) {
                                        stringResource(R.string.diagnostics_stats_service_none)
                                    } else {
                                        stringResource(
                                            R.string.diagnostics_stats_service,
                                            s.requests,
                                            formatBytes(s.bytesSent),
                                            formatClockSeconds(s.lastRequestAt),
                                        )
                                    },
                                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        if (index < Service.entries.lastIndex) QtideDivider()
                    }
                    stats.lastRequest?.let { last ->
                        val svc = last.serviceSlug
                            ?.let { Service.fromSlug(it) }
                            ?.let { it.displayName }
                            ?: stringResource(R.string.diagnostics_stats_server)
                        Text(
                            text = stringResource(R.string.diagnostics_stats_last_request, svc, last.endpoint, last.status),
                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        TextActionButton(
                            text = stringResource(R.string.diagnostics_reset),
                            onClick = { confirmReset = true },
                            danger = true,
                        )
                    }
                }
            }

            // --- Footer -------------------------------------------------------------------
            Text(
                text = stringResource(R.string.diagnostics_footer, QtideVersion.MANIFEST),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 20.dp, bottom = 24.dp),
            )
        }
    }

    if (confirmClear) {
        ConfirmDialog(
            title = stringResource(R.string.diagnostics_clear_results_title),
            text = stringResource(R.string.diagnostics_clear_results_body),
            confirmLabel = stringResource(R.string.diagnostics_result_clear),
            onConfirm = {
                diag.clearResults()
                confirmClear = false
                copyAction.showMessage(clearedMsg)
            },
            onDismiss = { confirmClear = false },
        )
    }

    if (confirmReset) {
        ConfirmDialog(
            title = stringResource(R.string.diagnostics_reset_confirm_title),
            text = stringResource(R.string.diagnostics_reset_confirm_body),
            confirmLabel = stringResource(R.string.diagnostics_reset),
            onConfirm = {
                confirmReset = false
                container.serverStats.reset()
            },
            onDismiss = { confirmReset = false },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SourceBlock(
    source: DiagSource,
    runningTest: DiagTest?,
    enabled: Boolean,
    onRun: (DiagTest) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            BrandTile(glyph = source.glyph, size = 32.dp)
            Text(
                text = source.label,
                style = MaterialTheme.typography.titleSmall,
            )
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            for (test in source.tests) {
                PillButton(
                    text = stringResource(test.labelRes),
                    onClick = { onRun(test) },
                    variant = ButtonVariant.TONAL,
                    enabled = enabled,
                    loading = runningTest == test,
                )
            }
        }
    }
}

@Composable
private fun AnimatedResultLine(
    text: String,
    style: TextStyle,
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(220)) + slideInVertically(tween(220)) { height -> height / 2 },
    ) {
        Text(
            text = text,
            style = style,
        )
    }
}
