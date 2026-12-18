package com.qtide.app.ui.diagnostics

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Card
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.qtide.app.AppContainer
import com.qtide.app.R
import com.qtide.app.data.LogLevel
import com.qtide.app.data.LogMasker
import com.qtide.app.service.ServerController
import com.qtide.app.service.ServerState
import com.qtide.app.ui.components.CopyRow
import com.qtide.app.ui.components.ExpressiveTopBar
import com.qtide.app.ui.components.QtideScaffold
import com.qtide.app.ui.components.QtideSnackbarHost
import com.qtide.app.ui.components.SectionHeader
import com.qtide.app.ui.components.StatusPill
import com.qtide.app.ui.components.formatBytes
import com.qtide.app.ui.components.formatClock
import com.qtide.app.ui.components.formatUptimeMs
import com.qtide.app.ui.components.rememberCopyAction
import com.qtide.app.ui.components.rememberNow
import com.qtide.app.ui.components.serverTone
import com.qtide.app.util.LinkFactory
import com.qtide.core.model.Service
import com.qtide.core.util.QtideVersion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

private enum class DiagTest(@param:StringRes val label: Int) {
    MANIFEST(R.string.diagnostics_test_manifest),
    SEARCH(R.string.diagnostics_test_search),
    STREAM(R.string.diagnostics_test_stream),
    RANGE(R.string.diagnostics_test_range),
    HEAD(R.string.diagnostics_test_head),
    ALL(R.string.diagnostics_test_all),
}

private data class HttpResp(
    val code: Int,
    val headers: Map<String, String>,
    val bytesRead: Int,
    val bodyText: String,
)

private val diagClient: OkHttpClient = OkHttpClient.Builder()
    .connectTimeout(3, TimeUnit.SECONDS)
    .readTimeout(15, TimeUnit.SECONDS)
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
        val text = if (method == "HEAD") "" else String(bytes, Charsets.UTF_8).take(4096)
        return HttpResp(r.code, h, bytes.size, text)
    }
}

private fun errorLine(context: Context, prefix: String, e: Exception): String =
    context.getString(
        R.string.diagnostics_line_error,
        prefix,
        e.javaClass.simpleName,
        e.message?.take(120) ?: "",
    )

private fun streamUrl(base: String): String? {
    val s = fetch("$base/deezer/stream/dummy-1?quality=lossless")
    if (s.code != 200) return null
    return JSONObject(s.bodyText).optString("url").takeIf { it.startsWith("http://127.0.0.1:") }
}

private fun runOne(context: Context, out: MutableList<String>, k: DiagTest, base: String) {
    try {
        when (k) {
            DiagTest.MANIFEST -> {
                val m = fetch("$base/deezer/manifest.json")
                if (m.code == 200) {
                    val j = JSONObject(m.bodyText)
                    val arr = j.optJSONArray("resources")
                    val res = if (arr != null) (0 until arr.length()).joinToString(",") { arr.optString(it) } else ""
                    out += context.getString(R.string.diagnostics_mochy_manifest, m.code, j.optString("id"), res)
                } else {
                    out += context.getString(R.string.diagnostics_mochy_manifest_http, m.code, m.bodyText.take(120))
                }
                val bc = fetch("$base/bc/deezer/manifest.json")
                if (bc.code == 200) {
                    val j = JSONObject(bc.bodyText)
                    out += context.getString(
                        R.string.diagnostics_bitchord_manifest,
                        bc.code,
                        j.optInt("allowDownloads"),
                        j.optInt("checkValidLossless"),
                        j.optBoolean("bitchordAuth").toString(),
                    )
                } else {
                    out += context.getString(R.string.diagnostics_bitchord_manifest_http, bc.code, bc.bodyText.take(120))
                }
            }
            DiagTest.SEARCH -> {
                // Mochy sends "<artist> <title>"; the dummy backend echoes every split and the exact one must be there.
                val prefix = context.getString(R.string.diagnostics_prefix_search)
                val s = fetch("$base/deezer/search?q=Daft%20Punk%20Harder%20Better%20Faster%20Stronger&quality=lossless&atmos=auto")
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
            DiagTest.STREAM -> {
                val s = fetch("$base/deezer/stream/dummy-1?quality=lossless")
                if (s.code == 200) {
                    val j = JSONObject(s.bodyText)
                    out += context.getString(
                        R.string.diagnostics_mochy_stream_line,
                        s.code,
                        j.optString("format"),
                        j.optString("codec"),
                        j.optBoolean("encrypted").toString(),
                    )
                } else {
                    out += context.getString(R.string.diagnostics_mochy_stream_http, s.code, s.bodyText.take(120))
                }
            }
            DiagTest.RANGE -> {
                val url = streamUrl(base)
                if (url == null) {
                    out += context.getString(R.string.diagnostics_range_no_url)
                } else {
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
                }
            }
            DiagTest.HEAD -> {
                val url = streamUrl(base)
                if (url == null) {
                    out += context.getString(R.string.diagnostics_head_no_url)
                } else {
                    val r = fetch(url, method = "HEAD")
                    out += context.getString(
                        R.string.diagnostics_head_line,
                        r.code,
                        r.headers["accept-ranges"].orEmpty(),
                        r.headers["content-length"].orEmpty(),
                        r.headers["content-type"].orEmpty(),
                    )
                }
            }
            DiagTest.ALL -> {
                for (k2 in listOf(DiagTest.MANIFEST, DiagTest.SEARCH, DiagTest.STREAM, DiagTest.RANGE, DiagTest.HEAD)) {
                    runOne(context, out, k2, base)
                }
            }
        }
    } catch (e: Exception) {
        out += context.getString(
            R.string.diagnostics_line_error,
            context.getString(k.label),
            e.javaClass.simpleName,
            e.message?.take(120) ?: "",
        )
    }
}

private suspend fun executeDiag(kind: DiagTest, base: String, context: Context): List<String> = withContext(Dispatchers.IO) {
    val out = ArrayList<String>()
    runOne(context, out, kind, base)
    out
}

private const val QOBUZ_DIAG_QUERY =
    "Daft%20Punk%20Harder%20Better%20Faster%20Stronger"

private suspend fun executeQobuzSearch(base: String, context: Context): Pair<List<String>, String?> = withContext(Dispatchers.IO) {
    val prefix = context.getString(R.string.diagnostics_prefix_qobuz_search)
    try {
        val out = ArrayList<String>()
        val s = fetch("$base/qobuz/search?q=$QOBUZ_DIAG_QUERY&quality=hires")
        if (s.code != 200) {
            out += context.getString(R.string.diagnostics_search_http, prefix, s.code, s.bodyText.take(120))
            out to null
        } else {
            val arr = JSONObject(s.bodyText).optJSONArray("tracks")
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
            out to id
        }
    } catch (e: Exception) {
        listOf(errorLine(context, prefix, e)) to null
    }
}

private suspend fun executeQobuzStream(base: String, trackId: String, context: Context): Pair<List<String>, String?> =
    withContext(Dispatchers.IO) {
        val prefix = context.getString(R.string.diagnostics_prefix_qobuz_stream)
        try {
            val out = ArrayList<String>()
            val s = fetch("$base/qobuz/stream/$trackId?quality=hires")
            if (s.code != 200) {
                out += context.getString(R.string.diagnostics_search_http, prefix, s.code, s.bodyText.take(120))
                out to null
            } else {
                val j = JSONObject(s.bodyText)
                val url = j.optString("url").takeIf { it.startsWith("http://127.0.0.1:") }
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
                out to url
            }
        } catch (e: Exception) {
            listOf(errorLine(context, prefix, e)) to null
        }
    }

private suspend fun executeQobuzRange(url: String, context: Context): List<String> = withContext(Dispatchers.IO) {
    val prefix = context.getString(R.string.diagnostics_prefix_qobuz_range)
    try {
        val out = ArrayList<String>()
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
        out
    } catch (e: Exception) {
        listOf(errorLine(context, prefix, e))
    }
}

private suspend fun executeDeezerSearch(base: String, context: Context): Pair<List<String>, String?> = withContext(Dispatchers.IO) {
    val prefix = context.getString(R.string.diagnostics_prefix_deezer_search)
    try {
        val out = ArrayList<String>()
        val s = fetch("$base/deezer/search?q=$QOBUZ_DIAG_QUERY&quality=lossless")
        if (s.code != 200) {
            out += context.getString(R.string.diagnostics_search_http, prefix, s.code, s.bodyText.take(120))
            out to null
        } else {
            val arr = JSONObject(s.bodyText).optJSONArray("tracks")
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
            out to id
        }
    } catch (e: Exception) {
        listOf(errorLine(context, prefix, e)) to null
    }
}

/**
 * Deezer stream test: resolves the track (the job downloads and decrypts the full file)
 * and reports format/codec plus the actual byte size so a 30 s preview (small file) can
 * never pass as a full track.
 */
private suspend fun executeDeezerStream(base: String, trackId: String, context: Context): Pair<List<String>, String?> =
    withContext(Dispatchers.IO) {
        val prefix = context.getString(R.string.diagnostics_prefix_deezer_stream)
        try {
            val out = ArrayList<String>()
            val started = System.currentTimeMillis()
            val s = fetch("$base/deezer/stream/$trackId?quality=lossless")
            if (s.code != 200) {
                out += context.getString(R.string.diagnostics_search_http, prefix, s.code, s.bodyText.take(120))
                out to null
            } else {
                val j = JSONObject(s.bodyText)
                val url = j.optString("url").takeIf { it.startsWith("http://127.0.0.1:") }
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
                    val mb = (size / 1024.0 / 1024.0)
                    val verdictRes = if (size >= 1_000_000L) {
                        R.string.diagnostics_deezer_file_verdict_ok
                    } else {
                        R.string.diagnostics_deezer_file_verdict_small
                    }
                    val verdict = context.getString(verdictRes)
                    out += context.getString(R.string.diagnostics_deezer_file_line, verdict, mb, codec, took)
                }
                out to url
            }
        } catch (e: Exception) {
            listOf(errorLine(context, prefix, e)) to null
        }
    }

private suspend fun executeTidalSearch(base: String, context: Context): Pair<List<String>, String?> = withContext(Dispatchers.IO) {
    val prefix = context.getString(R.string.diagnostics_prefix_tidal_search)
    try {
        val out = ArrayList<String>()
        val s = fetch("$base/tidal/search?q=$QOBUZ_DIAG_QUERY&quality=hires")
        if (s.code != 200) {
            out += context.getString(R.string.diagnostics_search_http, prefix, s.code, s.bodyText.take(120))
            out to null
        } else {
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
            out to id
        }
    } catch (e: Exception) {
        listOf(errorLine(context, prefix, e)) to null
    }
}

private suspend fun executeTidalStream(base: String, trackId: String, context: Context): Pair<List<String>, String?> =
    withContext(Dispatchers.IO) {
        val prefix = context.getString(R.string.diagnostics_prefix_tidal_stream)
        try {
            val out = ArrayList<String>()
            val s = fetch("$base/tidal/stream/$trackId?quality=hires&atmos=auto")
            if (s.code != 200) {
                out += context.getString(R.string.diagnostics_search_http, prefix, s.code, s.bodyText.take(120))
                out to null
            } else {
                val j = JSONObject(s.bodyText)
                val url = j.optString("url").takeIf { it.startsWith("http://127.0.0.1:") }
                val format = j.optString("format")
                val manifest = j.optString("manifest")
                out += context.getString(
                    R.string.diagnostics_tidal_stream_line,
                    format,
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
                out to url
            }
        } catch (e: Exception) {
            listOf(errorLine(context, prefix, e)) to null
        }
    }

/**
 * BitChord addon auth check: reads the `/bc` manifest flag, calls `/bc/<svc>/search`
 * without any auth headers and expects 401 `missing` when the flag is on (200 when off).
 * Mochy's own search must stay 200 either way.
 */
private suspend fun executeBitChordAuth(base: String, context: Context): List<String> = withContext(Dispatchers.IO) {
    val prefix = context.getString(R.string.diagnostics_prefix_bitchord_auth)
    try {
        val out = ArrayList<String>()
        val manifest = fetch("$base/bc/deezer/manifest.json")
        val flag = if (manifest.code == 200) JSONObject(manifest.bodyText).optBoolean("bitchordAuth") else null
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
        out
    } catch (e: Exception) {
        listOf(errorLine(context, prefix, e))
    }
}

@Composable
private fun stateLabel(s: ServerState): String = when (s) {
    ServerState.Stopped -> stringResource(R.string.diagnostics_state_stopped)
    ServerState.Starting -> stringResource(R.string.diagnostics_state_starting)
    is ServerState.Running -> stringResource(R.string.diagnostics_state_running, s.port)
    is ServerState.PortBusy -> stringResource(R.string.diagnostics_state_port_busy, s.port)
    is ServerState.Error -> stringResource(R.string.diagnostics_state_error, s.message)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiagnosticsScreen(
    onBack: () -> Unit,
    autorun: Boolean = false,
) {
    val context = LocalContext.current
    val container = remember { AppContainer.from(context) }
    val pathKey = remember { container.settings.pathKey() }
    val port = container.settings.port
    val state by ServerController.state.collectAsStateWithLifecycle()
    val logEntries by container.log.entries.collectAsStateWithLifecycle()
    val stats by container.serverStats.state.collectAsStateWithLifecycle()
    val statsNow = rememberNow(15_000L)
    val scope = rememberCoroutineScope()
    val reportCopiedMsg = stringResource(R.string.diagnostics_report_copied)
    val reportRecentErrors = stringResource(R.string.diagnostics_report_recent_errors)
    val qobuzStreamNeedSearch = stringResource(R.string.diagnostics_qobuz_stream_need_search)
    val qobuzRangeNeedSearch = stringResource(R.string.diagnostics_qobuz_range_need_search)
    val deezerStreamNeedSearch = stringResource(R.string.diagnostics_deezer_stream_need_search)
    val tidalStreamNeedSearch = stringResource(R.string.diagnostics_tidal_stream_need_search)
    var results by remember { mutableStateOf(emptyList<String>()) }
    var runningKey by remember { mutableStateOf<String?>(null) }
    var qobuzTrackId by remember { mutableStateOf<String?>(null) }
    var qobuzStreamUrl by remember { mutableStateOf<String?>(null) }
    var deezerTrackId by remember { mutableStateOf<String?>(null) }
    var tidalTrackId by remember { mutableStateOf<String?>(null) }
    var linksExpanded by rememberSaveable { mutableStateOf(false) }
    var mochyExpanded by rememberSaveable { mutableStateOf(true) }
    var qobuzExpanded by rememberSaveable { mutableStateOf(false) }
    var deezerExpanded by rememberSaveable { mutableStateOf(false) }
    var tidalExpanded by rememberSaveable { mutableStateOf(false) }
    var bitchordExpanded by rememberSaveable { mutableStateOf(false) }
    var errorsExpanded by rememberSaveable { mutableStateOf(false) }
    var activityExpanded by rememberSaveable { mutableStateOf(false) }
    val base = "http://127.0.0.1:$port/$pathKey"
    val running = state is ServerState.Running
    val busy = runningKey != null
    val snackbarHostState = remember { SnackbarHostState() }
    val copyAction = rememberCopyAction(snackbarHostState)
    val scrollState = rememberScrollState()
    val topBarState = rememberTopAppBarState()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(topBarState)
    val monospaceStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)

    fun launchTest(key: String, block: suspend () -> Unit) {
        if (runningKey != null) return
        runningKey = key
        scope.launch {
            try {
                block()
            } finally {
                runningKey = null
            }
        }
    }

    // "Run all tests" on Home opens Diagnostics with autorun; run the ALL suite once per visit.
    var autorunDone by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(autorun) {
        if (autorun && !autorunDone && running && runningKey == null) {
            autorunDone = true
            launchTest("diag:ALL") {
                results = results + executeDiag(DiagTest.ALL, base, context)
            }
        }
    }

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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "Qtide · Local media server · ${QtideVersion.MANIFEST}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    StatusPill(
                        text = stateLabel(state),
                        tone = serverTone(state),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(
                            onClick = { ServerController.start(context) },
                            enabled = !running && state !is ServerState.Starting,
                        ) { Text(stringResource(R.string.start)) }
                        OutlinedButton(
                            onClick = { ServerController.stop(context) },
                            enabled = running,
                        ) { Text(stringResource(R.string.stop)) }
                    }
                }
            }

            DiagSection(
                title = stringResource(R.string.diagnostics_links_title),
                expanded = linksExpanded,
                onToggle = { linksExpanded = !linksExpanded },
            ) {
                Text(
                    text = stringResource(R.string.diagnostics_mochy_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                for (svc in Service.entries) {
                    val links = LinkFactory.serviceLinks(pathKey, svc, port)
                    CopyRow("${stringResource(R.string.home_mochy_link)} · ${svc.slug}", links.mochy, copyAction)
                    CopyRow("${stringResource(R.string.home_bitchord_link)} · ${svc.slug}", links.bitchord, copyAction)
                    CopyRow("${stringResource(R.string.home_lastwave_link)} · ${svc.slug}", links.lastwave, copyAction)
                    CopyRow("${stringResource(R.string.home_share_code)} · ${svc.slug}", links.shareCode, copyAction)
                }
            }

            DiagSection(
                title = stringResource(R.string.diagnostics_section_mochy),
                expanded = mochyExpanded,
                onToggle = { mochyExpanded = !mochyExpanded },
            ) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    for (t in DiagTest.entries) {
                        val key = "diag:${t.name}"
                        DiagActionButton(
                            label = stringResource(t.label),
                            running = runningKey == key,
                            enabled = running && !busy,
                            onClick = {
                                launchTest(key) {
                                    results = results + executeDiag(t, base, context)
                                }
                            },
                        )
                    }
                }
            }

            DiagSection(
                title = "Qobuz",
                expanded = qobuzExpanded,
                onToggle = { qobuzExpanded = !qobuzExpanded },
            ) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    DiagActionButton(
                        label = stringResource(R.string.diagnostics_qobuz_search_button),
                        running = runningKey == "qobuz:search",
                        enabled = running && !busy,
                        onClick = {
                            launchTest("qobuz:search") {
                                val (lines, id) = executeQobuzSearch(base, context)
                                results = results + lines
                                if (id != null) {
                                    qobuzTrackId = id
                                    qobuzStreamUrl = null
                                }
                            }
                        },
                    )
                    DiagActionButton(
                        label = stringResource(R.string.diagnostics_qobuz_stream_button),
                        running = runningKey == "qobuz:stream",
                        enabled = running && !busy,
                        onClick = {
                            launchTest("qobuz:stream") {
                                val id = qobuzTrackId
                                if (id == null) {
                                    results = results + qobuzStreamNeedSearch
                                } else {
                                    val (lines, url) = executeQobuzStream(base, id, context)
                                    results = results + lines
                                    if (url != null) qobuzStreamUrl = url
                                }
                            }
                        },
                    )
                    DiagActionButton(
                        label = stringResource(R.string.diagnostics_qobuz_range_button),
                        running = runningKey == "qobuz:range",
                        enabled = running && !busy,
                        onClick = {
                            launchTest("qobuz:range") {
                                var url = qobuzStreamUrl
                                val id = qobuzTrackId
                                if (url == null && id != null) {
                                    val (lines, fresh) = executeQobuzStream(base, id, context)
                                    results = results + lines
                                    url = fresh
                                    if (fresh != null) qobuzStreamUrl = fresh
                                }
                                if (url == null) {
                                    results = results + qobuzRangeNeedSearch
                                } else {
                                    results = results + executeQobuzRange(url, context)
                                }
                            }
                        },
                    )
                }
            }

            DiagSection(
                title = "Deezer",
                expanded = deezerExpanded,
                onToggle = { deezerExpanded = !deezerExpanded },
            ) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    DiagActionButton(
                        label = stringResource(R.string.diagnostics_deezer_search_button),
                        running = runningKey == "deezer:search",
                        enabled = running && !busy,
                        onClick = {
                            launchTest("deezer:search") {
                                val (lines, id) = executeDeezerSearch(base, context)
                                results = results + lines
                                if (id != null) deezerTrackId = id
                            }
                        },
                    )
                    DiagActionButton(
                        label = stringResource(R.string.diagnostics_deezer_stream_button),
                        running = runningKey == "deezer:stream",
                        enabled = running && !busy,
                        onClick = {
                            launchTest("deezer:stream") {
                                val id = deezerTrackId
                                if (id == null) {
                                    results = results + deezerStreamNeedSearch
                                } else {
                                    val (lines, _) = executeDeezerStream(base, id, context)
                                    results = results + lines
                                }
                            }
                        },
                    )
                }
            }

            DiagSection(
                title = "Tidal",
                expanded = tidalExpanded,
                onToggle = { tidalExpanded = !tidalExpanded },
            ) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    DiagActionButton(
                        label = stringResource(R.string.diagnostics_tidal_search_button),
                        running = runningKey == "tidal:search",
                        enabled = running && !busy,
                        onClick = {
                            launchTest("tidal:search") {
                                val (lines, id) = executeTidalSearch(base, context)
                                results = results + lines
                                if (id != null) tidalTrackId = id
                            }
                        },
                    )
                    DiagActionButton(
                        label = stringResource(R.string.diagnostics_tidal_stream_button),
                        running = runningKey == "tidal:stream",
                        enabled = running && !busy,
                        onClick = {
                            launchTest("tidal:stream") {
                                val id = tidalTrackId
                                if (id == null) {
                                    results = results + tidalStreamNeedSearch
                                } else {
                                    val (lines, _) = executeTidalStream(base, id, context)
                                    results = results + lines
                                }
                            }
                        },
                    )
                }
            }

            DiagSection(
                title = "BitChord auth",
                expanded = bitchordExpanded,
                onToggle = { bitchordExpanded = !bitchordExpanded },
            ) {
                DiagActionButton(
                    label = stringResource(R.string.diagnostics_bitchord_test_button),
                    running = runningKey == "bitchord:auth",
                    enabled = running && !busy,
                    onClick = {
                        launchTest("bitchord:auth") {
                            results = results + executeBitChordAuth(base, context)
                        }
                    },
                )
            }

            if (results.isNotEmpty()) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = stringResource(R.string.diagnostics_results_title),
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(onClick = { results = emptyList() }) {
                                Text(stringResource(R.string.diagnostics_clear_results))
                            }
                        }
                        FilledTonalButton(
                            onClick = {
                                val problems = logEntries.filter {
                                    it.level == LogLevel.WARN || it.level == LogLevel.ERROR
                                }.takeLast(10)
                                val body = buildString {
                                    append(results.joinToString("\n"))
                                    if (problems.isNotEmpty()) {
                                        append(reportRecentErrors)
                                        append(problems.joinToString("\n") { it.format() })
                                    }
                                }
                                val report = LogMasker.mask(body, listOf(pathKey))
                                copyAction.copyWithMessage(report, reportCopiedMsg)
                            },
                        ) { Text(stringResource(R.string.diagnostics_copy_report)) }
                        for (line in results) {
                            Text(
                                text = LogMasker.mask(line, listOf(pathKey)),
                                style = monospaceStyle,
                            )
                        }
                    }
                }
            }

            val problems = logEntries.filter {
                it.level == LogLevel.WARN || it.level == LogLevel.ERROR
            }.takeLast(10)
            DiagSection(
                title = stringResource(R.string.diagnostics_errors_title),
                expanded = errorsExpanded,
                onToggle = { errorsExpanded = !errorsExpanded },
            ) {
                if (problems.isEmpty()) {
                    Text(
                        text = stringResource(R.string.diagnostics_errors_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    for (entry in problems) {
                        Text(text = entry.format(), style = monospaceStyle)
                    }
                }
            }

            val tail = logEntries.takeLast(50)
            DiagSection(
                title = stringResource(R.string.diagnostics_activity_title),
                expanded = activityExpanded,
                onToggle = { activityExpanded = !activityExpanded },
            ) {
                if (tail.isEmpty()) {
                    Text(
                        text = stringResource(R.string.logs_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    for (entry in tail) {
                        Text(text = entry.format(), style = monospaceStyle)
                    }
                }
            }
            SectionHeader(
                title = stringResource(R.string.diagnostics_stats_title),
                action = {
                    TextButton(onClick = { container.serverStats.reset() }) {
                        Text(stringResource(R.string.diagnostics_stats_reset))
                    }
                },
            )
            Text(
                text = stringResource(
                    R.string.diagnostics_stats_summary,
                    stats.startedAt?.let { formatUptimeMs(stats.uptimeMs(statsNow)) } ?: "—",
                    stats.totalRequests,
                    stats.activeRequests,
                    stats.failedRequests,
                    formatBytes(stats.bytesSent),
                ),
                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
            )
            for (service in Service.entries) {
                val s = stats.perService[service]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = serviceName(service),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = if (s == null || s.requests == 0L) {
                            stringResource(R.string.diagnostics_stats_service_none)
                        } else {
                            stringResource(
                                R.string.diagnostics_stats_service,
                                s.requests,
                                formatBytes(s.bytesSent),
                                formatClock(s.lastRequestAt),
                            )
                        },
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            stats.lastRequest?.let { last ->
                val svc = last.serviceSlug
                    ?.let { Service.fromSlug(it) }
                    ?.let { serviceName(it) }
                    ?: stringResource(R.string.diagnostics_stats_server)
                Text(
                    text = stringResource(R.string.diagnostics_stats_last, svc, last.endpoint, last.status),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

private fun serviceName(service: Service): String = when (service) {
    Service.DEEZER -> "Deezer"
    Service.QOBUZ -> "Qobuz"
    Service.TIDAL -> "Tidal"
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DiagActionButton(
    label: String,
    running: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    OutlinedButton(onClick = onClick, enabled = enabled) {
        if (running) {
            CircularWavyProgressIndicator(modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun DiagSection(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggle)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                content = content,
            )
        }
    }
}
