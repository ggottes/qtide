package com.qtide.app.ui.diagnostics

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.qtide.app.AppContainer
import com.qtide.app.R
import com.qtide.app.data.LogMasker
import com.qtide.app.service.ServerController
import com.qtide.app.service.ServerState
import com.qtide.app.ui.components.CopyRow
import com.qtide.app.ui.components.QtideScaffold
import com.qtide.app.ui.components.QtideSnackbarHost
import com.qtide.app.ui.components.QtideTopBar
import com.qtide.app.ui.components.rememberCopyAction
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

private enum class DiagTest(val label: String) {
    MANIFEST("Manifest"),
    SEARCH("Ara"),
    STREAM("Stream"),
    RANGE("Range 0-1023"),
    HEAD("HEAD"),
    ALL("Hepsi"),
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

private fun streamUrl(base: String): String? {
    val s = fetch("$base/deezer/stream/dummy-1?quality=lossless")
    if (s.code != 200) return null
    return JSONObject(s.bodyText).optString("url").takeIf { it.startsWith("http://127.0.0.1:") }
}

private fun runOne(out: MutableList<String>, k: DiagTest, base: String) {
    try {
        when (k) {
            DiagTest.MANIFEST -> {
                val m = fetch("$base/deezer/manifest.json")
                if (m.code == 200) {
                    val j = JSONObject(m.bodyText)
                    val arr = j.optJSONArray("resources")
                    val res = if (arr != null) (0 until arr.length()).joinToString(",") { arr.optString(it) } else ""
                    out += "Mochy manifest: ${m.code} · id=${j.optString("id")} · resources=[$res]"
                } else {
                    out += "Mochy manifest: ${m.code} ${m.bodyText.take(120)}"
                }
                val bc = fetch("$base/bc/deezer/manifest.json")
                if (bc.code == 200) {
                    val j = JSONObject(bc.bodyText)
                    out += "BitChord manifest: ${bc.code} · allowDownloads=${j.optInt("allowDownloads")} · checkValidLossless=${j.optInt("checkValidLossless")} · bitchordAuth=${j.optBoolean("bitchordAuth")}"
                } else {
                    out += "BitChord manifest: ${bc.code} ${bc.bodyText.take(120)}"
                }
            }
            DiagTest.SEARCH -> {
                // Mochy sends "<artist> <title>"; the dummy backend echoes every split and the exact one must be there.
                val s = fetch("$base/deezer/search?q=Daft%20Punk%20Harder%20Better%20Faster%20Stronger&quality=lossless&atmos=auto")
                if (s.code == 200) {
                    val arr = JSONObject(s.bodyText).optJSONArray("tracks")
                    val n = arr?.length() ?: 0
                    val match = (0 until n).mapNotNull { arr?.optJSONObject(it) }
                        .firstOrNull { it.optString("artist") == "Daft Punk" && it.optString("title") == "Harder Better Faster Stronger" }
                    out += if (match != null) {
                        "Arama: ${s.code} · $n parça · Mochy eşleşmesi: ${match.optString("title")} — ${match.optString("artist")} (${match.optString("id")})"
                    } else {
                        "Arama: ${s.code} · $n parça · eşleşen satır YOK"
                    }
                } else {
                    out += "Arama: ${s.code} ${s.bodyText.take(120)}"
                }
            }
            DiagTest.STREAM -> {
                val s = fetch("$base/deezer/stream/dummy-1?quality=lossless")
                if (s.code == 200) {
                    val j = JSONObject(s.bodyText)
                    out += "Stream: ${s.code} · url=http://127.0.0.1…/audio/*** · format=${j.optString("format")} · codec=${j.optString("codec")} · encrypted=${j.optBoolean("encrypted")}"
                } else {
                    out += "Stream: ${s.code} ${s.bodyText.take(120)}"
                }
            }
            DiagTest.RANGE -> {
                val url = streamUrl(base)
                if (url == null) {
                    out += "Range: stream URL alınamadı"
                } else {
                    val r = fetch(url, mapOf("Range" to "bytes=0-1023"))
                    out += "Range 0-1023: ${r.code} · Content-Range=${r.headers["content-range"]} · ${r.bytesRead} byte"
                    val bad = fetch(url, mapOf("Range" to "bytes=999999999-"))
                    out += "Range 999999999-: ${bad.code} · Content-Range=${bad.headers["content-range"]}"
                }
            }
            DiagTest.HEAD -> {
                val url = streamUrl(base)
                if (url == null) {
                    out += "HEAD: stream URL alınamadı"
                } else {
                    val r = fetch(url, method = "HEAD")
                    out += "HEAD: ${r.code} · Accept-Ranges=${r.headers["accept-ranges"]} · Content-Length=${r.headers["content-length"]} · Content-Type=${r.headers["content-type"]}"
                }
            }
            DiagTest.ALL -> {
                for (k2 in listOf(DiagTest.MANIFEST, DiagTest.SEARCH, DiagTest.STREAM, DiagTest.RANGE, DiagTest.HEAD)) {
                    runOne(out, k2, base)
                }
            }
        }
    } catch (e: Exception) {
        out += "${k.label}: HATA ${e.javaClass.simpleName}: ${e.message?.take(120) ?: ""}"
    }
}

private suspend fun executeDiag(kind: DiagTest, base: String): List<String> = withContext(Dispatchers.IO) {
    val out = ArrayList<String>()
    runOne(out, kind, base)
    out
}

private const val QOBUZ_DIAG_QUERY =
    "Daft%20Punk%20Harder%20Better%20Faster%20Stronger"

private suspend fun executeQobuzSearch(base: String): Pair<List<String>, String?> = withContext(Dispatchers.IO) {
    try {
        val out = ArrayList<String>()
        val s = fetch("$base/qobuz/search?q=$QOBUZ_DIAG_QUERY&quality=hires")
        if (s.code != 200) {
            out += "Qobuz arama: ${s.code} ${s.bodyText.take(120)}"
            out to null
        } else {
            val arr = JSONObject(s.bodyText).optJSONArray("tracks")
            val n = arr?.length() ?: 0
            val first = if (n > 0) arr?.optJSONObject(0) else null
            val id = first?.optString("id")?.takeIf { it.isNotBlank() }
            if (first != null && id != null) {
                out += "Qobuz arama: 200 · $n parça · ilk: ${first.optString("title")} — ${first.optString("artist")} ($id)"
            } else {
                out += "Qobuz arama: 200 · 0 parça (giriş yapılmadı olabilir)"
            }
            out to id
        }
    } catch (e: Exception) {
        listOf("Qobuz arama: HATA ${e.javaClass.simpleName}: ${e.message?.take(120) ?: ""}") to null
    }
}

private suspend fun executeQobuzStream(base: String, trackId: String): Pair<List<String>, String?> =
    withContext(Dispatchers.IO) {
        try {
            val out = ArrayList<String>()
            val s = fetch("$base/qobuz/stream/$trackId?quality=hires")
            if (s.code != 200) {
                out += "Qobuz stream: ${s.code} ${s.bodyText.take(120)}"
                out to null
            } else {
                val j = JSONObject(s.bodyText)
                val url = j.optString("url").takeIf { it.startsWith("http://127.0.0.1:") }
                out += "Qobuz stream: 200 · url=http://127.0.0.1…/audio/*** · format=${j.optString("format")} · codec=${j.optString("codec")} · quality=${j.optString("quality")} · sampleRate=${j.optInt("sampleRate")} · bitDepth=${j.optInt("bitDepth")} · manifest=${j.optString("manifest")}"
                out to url
            }
        } catch (e: Exception) {
            listOf("Qobuz stream: HATA ${e.javaClass.simpleName}: ${e.message?.take(120) ?: ""}") to null
        }
    }

private suspend fun executeQobuzRange(url: String): List<String> = withContext(Dispatchers.IO) {
    try {
        val out = ArrayList<String>()
        val r = fetch(url, mapOf("Range" to "bytes=0-1023"))
        out += "Qobuz Range 0-1023: ${r.code} · Content-Range=${r.headers["content-range"]} · ${r.bytesRead} byte"
        val bad = fetch(url, mapOf("Range" to "bytes=999999999-"))
        out += "Qobuz Range 999999999-: ${bad.code} · Content-Range=${bad.headers["content-range"]}"
        out
    } catch (e: Exception) {
        listOf("Qobuz Range: HATA ${e.javaClass.simpleName}: ${e.message?.take(120) ?: ""}")
    }
}

private suspend fun executeDeezerSearch(base: String): Pair<List<String>, String?> = withContext(Dispatchers.IO) {
    try {
        val out = ArrayList<String>()
        val s = fetch("$base/deezer/search?q=$QOBUZ_DIAG_QUERY&quality=lossless")
        if (s.code != 200) {
            out += "Deezer arama: ${s.code} ${s.bodyText.take(120)}"
            out to null
        } else {
            val arr = JSONObject(s.bodyText).optJSONArray("tracks")
            val n = arr?.length() ?: 0
            val first = if (n > 0) arr?.optJSONObject(0) else null
            val id = first?.optString("id")?.takeIf { it.isNotBlank() }
            if (first != null && id != null) {
                out += "Deezer arama: 200 · $n parça · ilk: ${first.optString("title")} — ${first.optString("artist")} ($id)"
            } else {
                out += "Deezer arama: 200 · 0 parça (giriş yapılmadı olabilir)"
            }
            out to id
        }
    } catch (e: Exception) {
        listOf("Deezer arama: HATA ${e.javaClass.simpleName}: ${e.message?.take(120) ?: ""}") to null
    }
}

/**
 * Deezer stream test: resolves the track (the job downloads and decrypts the full file)
 * and reports format/codec plus the actual byte size so a 30 s preview (small file) can
 * never pass as a full track.
 */
private suspend fun executeDeezerStream(base: String, trackId: String): Pair<List<String>, String?> =
    withContext(Dispatchers.IO) {
        try {
            val out = ArrayList<String>()
            val started = System.currentTimeMillis()
            val s = fetch("$base/deezer/stream/$trackId?quality=lossless")
            if (s.code != 200) {
                out += "Deezer stream: ${s.code} ${s.bodyText.take(120)}"
                out to null
            } else {
                val j = JSONObject(s.bodyText)
                val url = j.optString("url").takeIf { it.startsWith("http://127.0.0.1:") }
                val codec = j.optString("codec")
                out += "Deezer stream: 200 · url=http://127.0.0.1…/audio/*** · format=${j.optString("format")} · codec=$codec · quality=${j.optString("quality")} · sampleRate=${j.optInt("sampleRate")} · bitDepth=${j.optInt("bitDepth")}"
                if (url != null) {
                    val head = fetch(url, method = "HEAD")
                    val size = head.headers["content-length"]?.toLongOrNull() ?: 0L
                    val took = System.currentTimeMillis() - started
                    val mb = (size / 1024.0 / 1024.0)
                    val verdict = if (size >= 1_000_000L) "tam dosya" else "KÜÇÜK dosya (önizleme olabilir)"
                    out += "Deezer dosya: $verdict · %.2f MB · codec=$codec · indirme $took ms".format(mb)
                }
                out to url
            }
        } catch (e: Exception) {
            listOf("Deezer stream: HATA ${e.javaClass.simpleName}: ${e.message?.take(120) ?: ""}") to null
        }
    }

private suspend fun executeTidalSearch(base: String): Pair<List<String>, String?> = withContext(Dispatchers.IO) {
    try {
        val out = ArrayList<String>()
        val s = fetch("$base/tidal/search?q=$QOBUZ_DIAG_QUERY&quality=hires")
        if (s.code != 200) {
            out += "Tidal arama: ${s.code} ${s.bodyText.take(120)}"
            out to null
        } else {
            val arr = JSONObject(s.bodyText).optJSONArray("tracks")
            val n = arr?.length() ?: 0
            val first = if (n > 0) arr?.optJSONObject(0) else null
            val id = first?.optString("id")?.takeIf { it.isNotBlank() }
            if (first != null && id != null) {
                out += "Tidal arama: 200 · $n parça · ilk: ${first.optString("title")} — ${first.optString("artist")} ($id)"
            } else {
                out += "Tidal arama: 200 · 0 parça (giriş yapılmadı olabilir)"
            }
            out to id
        }
    } catch (e: Exception) {
        listOf("Tidal arama: HATA ${e.javaClass.simpleName}: ${e.message?.take(120) ?: ""}") to null
    }
}

private suspend fun executeTidalStream(base: String, trackId: String): Pair<List<String>, String?> =
    withContext(Dispatchers.IO) {
        try {
            val out = ArrayList<String>()
            val s = fetch("$base/tidal/stream/$trackId?quality=hires")
            if (s.code != 200) {
                out += "Tidal stream: ${s.code} ${s.bodyText.take(120)}"
                out to null
            } else {
                val j = JSONObject(s.bodyText)
                val url = j.optString("url").takeIf { it.startsWith("http://127.0.0.1:") }
                val format = j.optString("format")
                val manifest = j.optString("manifest")
                out += "Tidal stream: 200 · url=http://127.0.0.1…/audio/*** · format=$format · codec=${j.optString("codec")} · container=${j.optString("container")} · manifest=$manifest · quality=${j.optString("quality")} · sampleRate=${j.optInt("sampleRate")} · bitDepth=${j.optInt("bitDepth")}"
                if (url != null && (url.endsWith(".mpd") || manifest == "dash")) {
                    val mpd = fetch(url)
                    val xml = mpd.bodyText
                    val firstLine = xml.lineSequence().firstOrNull { it.isNotBlank() }?.trim()?.take(160).orEmpty()
                    val mediaCount = Regex("(?<![A-Za-z])media=\"").findAll(xml).count()
                    val timelineCount = Regex("<S d=\"").findAll(xml).count()
                    val baseUrls = Regex("<BaseURL>([^<]+)</BaseURL>").findAll(xml).count()
                    out += "Tidal .mpd: ${mpd.code} · ilk satır: ${firstLine.ifBlank { "(boş)" }}"
                    out += "Tidal .mpd: media=$mediaCount · SegmentTimeline satırı=$timelineCount · BaseURL=$baseUrls · data: URL=${xml.contains("data:")}"
                }
                out to url
            }
        } catch (e: Exception) {
            listOf("Tidal stream: HATA ${e.javaClass.simpleName}: ${e.message?.take(120) ?: ""}") to null
        }
    }

/**
 * BitChord addon auth check: reads the `/bc` manifest flag, calls `/bc/<svc>/search`
 * without any auth headers and expects 401 `missing` when the flag is on (200 when off).
 * Mochy's own search must stay 200 either way.
 */
private suspend fun executeBitChordAuth(base: String): List<String> = withContext(Dispatchers.IO) {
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
            flag == true && search.code == 401 && code == "missing" -> "OK (auth açık: 401 missing)"
            flag == false && search.code == 200 -> "OK (auth kapalı: 200)"
            flag == null -> "manifest okunamadı"
            else -> "BEKLENMEYEN"
        }
        out += "BitChord auth: $verdict · manifest bitchordAuth=$flag · başlıksız /bc/search=${search.code}${if (code.isNotBlank()) " code=$code" else ""} · Mochy /deezer/search=${mochy.code}"
        out
    } catch (e: Exception) {
        listOf("BitChord auth: HATA ${e.javaClass.simpleName}: ${e.message?.take(120) ?: ""}")
    }
}

private fun stateLabel(s: ServerState): String = when (s) {
    ServerState.Stopped -> "Stopped"
    ServerState.Starting -> "Starting…"
    is ServerState.Running -> "Running · 127.0.0.1:${s.port}"
    is ServerState.PortBusy -> "Port busy · ${s.port}"
    is ServerState.Error -> "Error · ${s.message}"
}

@Composable
fun DiagnosticsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val container = remember { AppContainer.from(context) }
    val pathKey = remember { container.settings.pathKey() }
    val port = container.settings.port
    val state by ServerController.state.collectAsStateWithLifecycle()
    val logEntries by container.log.entries.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val reportCopiedMsg = stringResource(R.string.diagnostics_report_copied)
    var results by remember { mutableStateOf(emptyList<String>()) }
    var busy by remember { mutableStateOf(false) }
    var qobuzTrackId by remember { mutableStateOf<String?>(null) }
    var qobuzStreamUrl by remember { mutableStateOf<String?>(null) }
    var deezerTrackId by remember { mutableStateOf<String?>(null) }
    var tidalTrackId by remember { mutableStateOf<String?>(null) }
    val base = "http://127.0.0.1:$port/$pathKey"
    val running = state is ServerState.Running
    val snackbarHostState = remember { SnackbarHostState() }
    val copyAction = rememberCopyAction(snackbarHostState)

    QtideScaffold(
        topBar = {
            QtideTopBar(
                title = stringResource(R.string.diagnostics_title),
                onBack = onBack,
            )
        },
        snackbarHost = { QtideSnackbarHost(snackbarHostState) },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp),
        ) {
            Text(
                "Qtide · Local media server · ${QtideVersion.MANIFEST}",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))

            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text(stateLabel(state), fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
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

            Spacer(Modifier.height(12.dp))
            Text(stringResource(R.string.diagnostics_links_title), fontWeight = FontWeight.SemiBold)
            Text(
                stringResource(R.string.diagnostics_mochy_hint),
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            for (svc in Service.entries) {
                val links = LinkFactory.serviceLinks(pathKey, svc, port)
                CopyRow("${stringResource(R.string.home_mochy_link)} · ${svc.slug}", links.mochy, copyAction)
                CopyRow("${stringResource(R.string.home_bitchord_link)} · ${svc.slug}", links.bitchord, copyAction)
                CopyRow("${stringResource(R.string.home_share_code)} · ${svc.slug}", links.shareCode, copyAction)
            }

            Spacer(Modifier.height(12.dp))
            Text("Tanılama", fontWeight = FontWeight.SemiBold)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                for (t in DiagTest.entries) {
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                busy = true
                                val lines = executeDiag(t, base)
                                results = results + lines
                                busy = false
                            }
                        },
                        enabled = running && !busy,
                    ) { Text(t.label, fontSize = 12.sp) }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text("Qobuz", fontWeight = FontWeight.SemiBold)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            busy = true
                            val (lines, id) = executeQobuzSearch(base)
                            results = results + lines
                            if (id != null) {
                                qobuzTrackId = id
                                qobuzStreamUrl = null
                            }
                            busy = false
                        }
                    },
                    enabled = running && !busy,
                ) { Text("Qobuz Ara", fontSize = 12.sp) }
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            busy = true
                            val id = qobuzTrackId
                            if (id == null) {
                                results = results + "Qobuz stream: önce Qobuz Ara"
                            } else {
                                val (lines, url) = executeQobuzStream(base, id)
                                results = results + lines
                                if (url != null) qobuzStreamUrl = url
                            }
                            busy = false
                        }
                    },
                    enabled = running && !busy,
                ) { Text("Qobuz Stream", fontSize = 12.sp) }
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            busy = true
                            var url = qobuzStreamUrl
                            val id = qobuzTrackId
                            if (url == null && id != null) {
                                val (lines, fresh) = executeQobuzStream(base, id)
                                results = results + lines
                                url = fresh
                                if (fresh != null) qobuzStreamUrl = fresh
                            }
                            if (url == null) {
                                results = results + "Qobuz Range: önce Qobuz Ara/Stream"
                            } else {
                                results = results + executeQobuzRange(url)
                            }
                            busy = false
                        }
                    },
                    enabled = running && !busy,
                ) { Text("Qobuz Range 0-1023", fontSize = 12.sp) }
            }
            Spacer(Modifier.height(8.dp))
            Text("Deezer", fontWeight = FontWeight.SemiBold)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            busy = true
                            val (lines, id) = executeDeezerSearch(base)
                            results = results + lines
                            if (id != null) deezerTrackId = id
                            busy = false
                        }
                    },
                    enabled = running && !busy,
                ) { Text("Deezer Ara", fontSize = 12.sp) }
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            busy = true
                            val id = deezerTrackId
                            if (id == null) {
                                results = results + "Deezer stream: önce Deezer Ara"
                            } else {
                                val (lines, _) = executeDeezerStream(base, id)
                                results = results + lines
                            }
                            busy = false
                        }
                    },
                    enabled = running && !busy,
                ) { Text("Deezer Stream (tam dosya)", fontSize = 12.sp) }
            }
            Spacer(Modifier.height(8.dp))
            Text("Tidal", fontWeight = FontWeight.SemiBold)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            busy = true
                            val (lines, id) = executeTidalSearch(base)
                            results = results + lines
                            if (id != null) tidalTrackId = id
                            busy = false
                        }
                    },
                    enabled = running && !busy,
                ) { Text("Tidal Ara", fontSize = 12.sp) }
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            busy = true
                            val id = tidalTrackId
                            if (id == null) {
                                results = results + "Tidal stream: önce Tidal Ara"
                            } else {
                                val (lines, _) = executeTidalStream(base, id)
                                results = results + lines
                            }
                            busy = false
                        }
                    },
                    enabled = running && !busy,
                ) { Text("Tidal Stream (.mpd)", fontSize = 12.sp) }
            }
            Spacer(Modifier.height(8.dp))
            Text("BitChord auth", fontWeight = FontWeight.SemiBold)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            busy = true
                            results = results + executeBitChordAuth(base)
                            busy = false
                        }
                    },
                    enabled = running && !busy,
                ) { Text("BitChord auth testi", fontSize = 12.sp) }
            }
            if (results.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { results = emptyList() }) { Text("Sonuçları temizle") }
                    OutlinedButton(
                        onClick = {
                            val problems = logEntries.filter {
                                it.level == com.qtide.app.data.LogLevel.WARN ||
                                    it.level == com.qtide.app.data.LogLevel.ERROR
                            }.takeLast(10)
                            val body = buildString {
                                append(results.joinToString("\n"))
                                if (problems.isNotEmpty()) {
                                    append("\nSon hatalar:\n")
                                    append(problems.joinToString("\n") { it.format() })
                                }
                            }
                            val report = LogMasker.mask(body, listOf(pathKey))
                            copyAction.copyWithMessage(report, reportCopiedMsg)
                        },
                    ) { Text(stringResource(R.string.diagnostics_copy_report)) }
                }
                Spacer(Modifier.height(4.dp))
                for (line in results) {
                    Text(
                        text = LogMasker.mask(line, listOf(pathKey)),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(vertical = 2.dp),
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            Text(stringResource(R.string.diagnostics_errors_title), fontWeight = FontWeight.SemiBold)
            val problems = logEntries.filter {
                it.level == com.qtide.app.data.LogLevel.WARN || it.level == com.qtide.app.data.LogLevel.ERROR
            }.takeLast(10)
            if (problems.isEmpty()) {
                Text(
                    stringResource(R.string.diagnostics_errors_empty),
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                for (entry in problems) {
                    Text(
                        text = entry.format(),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        modifier = Modifier.padding(vertical = 1.dp),
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            Text(stringResource(R.string.diagnostics_activity_title), fontWeight = FontWeight.SemiBold)
            val tail = logEntries.takeLast(50)
            if (tail.isEmpty()) {
                Text(
                    stringResource(R.string.logs_empty),
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                for (entry in tail) {
                    Text(
                        text = entry.format(),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        modifier = Modifier.padding(vertical = 1.dp),
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
