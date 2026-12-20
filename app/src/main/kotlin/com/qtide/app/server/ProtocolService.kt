package com.qtide.app.server

import android.content.Context
import com.qtide.core.auth.BitChordAddonAuth
import com.qtide.core.net.HttpClient
import com.qtide.core.net.OkHttpHttpClient
import com.qtide.core.search.ExplicitPolicy
import com.qtide.core.server.AudioCache
import com.qtide.core.server.DownloadJobs
import com.qtide.core.server.HttpRequest
import com.qtide.core.server.LoopbackHttpServer
import com.qtide.core.server.Router
import com.qtide.core.server.ServerStats
import com.qtide.core.server.TokenManager
import java.io.File
import java.io.IOException

/**
 * Owns the core server objects for one service lifetime: token manager, audio cache,
 * download jobs, router and the loopback socket server. The router delegates to the
 * Phase 3 handlers (`com.qtide.core.server.Handlers` + `UpstreamProxy`), so this class is
 * already the production wiring for real backends registered in [ServiceRegistry].
 */
class ProtocolService(
    context: Context,
    val pathKey: String,
    val port: Int,
    private val registry: ServiceRegistry = ServiceRegistry(),
    val tokens: TokenManager = TokenManager(),
    val cache: AudioCache = AudioCache(File(context.applicationContext.cacheDir, "audio")),
    val jobs: DownloadJobs = DownloadJobs(),
    httpClient: HttpClient = OkHttpHttpClient(),
    private val requestLogger: ((HttpRequest, Int, Long?, Long) -> Unit)? = null,
    private val onRequestStarted: () -> Unit = {},
    private val onRequestFinished: () -> Unit = {},
    /** Live `bitchord_auth_enabled` flag; read on every `/bc` call so the Settings switch applies at once. */
    private val bitchordAuthEnabled: () -> Boolean = { false },
    /** Live explicit/clean ordering policy; read on every search so the Settings choice applies at once. */
    private val explicitPolicy: () -> ExplicitPolicy = { ExplicitPolicy.DEFAULT },
    /** Session-scoped counters shown on Home and Diagnostics; updated from the request hooks. */
    private val stats: ServerStats? = null,
    /** Bind address: `127.0.0.1` normally, `0.0.0.0` while LAN sharing is enabled (Host still validated). */
    private val bindHost: String = "127.0.0.1",
    /** Diagnostic lines for cache fills (served codec/label/bytes or failure), goes to the app log. */
    private val fillLogger: ((String) -> Unit)? = null,
    /** Live app language ("en"/"tr") for the root add-on links page. */
    private val language: () -> String = { "en" },
    /** Consecutive ports above [port] to try when the configured port is taken (0 = strict). */
    private val fallbackAttempts: Int = DEFAULT_FALLBACK_ATTEMPTS,
) {
    private val addonAuth = BitChordAddonAuth(httpClient)

    private val router = Router(
        pathKey = pathKey,
        port = port,
        backends = { registry.backend(it) },
        tokens = tokens,
        cache = cache,
        jobs = jobs,
        httpClient = httpClient,
        bitChordAuthVerifier = { req -> addonAuth.verify(req) },
        bitchordAuthEnabledLive = bitchordAuthEnabled,
        explicitPolicy = explicitPolicy,
        fillLogger = fillLogger,
        language = language,
        stats = stats,
    )

    @Volatile
    private var server: LoopbackHttpServer? = null

    val isRunning: Boolean get() = server?.isRunning == true

    /**
     * Port the server is actually listening on: equals [port] before start and when the
     * configured port was free, or the next free port after a fallback bind.
     */
    val actualPort: Int get() = server?.actualPort ?: port

    /** True while a cache download/decrypt job is still running (idle auto-stop must wait for it). */
    fun hasActiveDownloads(): Boolean = jobs.hasActiveJobs()

    /** Binds [bindHost]:[port] and starts accepting; throws BindException when the port is taken. */
    @Throws(IOException::class)
    @Synchronized
    fun start() {
        if (server != null) return
        val audioPrefix = "/$pathKey/audio/"
        val requestDone: (HttpRequest, Int, Long?, Long) -> Unit = { req, status, bytes, ms ->
            try {
                if (stats != null) {
                    val audioService = if (req.path.startsWith(audioPrefix)) {
                        val token = req.path.removePrefix(audioPrefix)
                            .substringBefore('/')
                            .substringBefore('.')
                        tokens.serviceOf(token)
                    } else {
                        null
                    }
                    stats.record(req, status, bytes, audioService)
                }
                requestLogger?.invoke(req, status, bytes, ms)
            } finally {
                stats?.requestFinished()
                onRequestFinished()
            }
        }
        val s = LoopbackHttpServer(
            host = bindHost,
            port = port,
            handler = { req ->
                onRequestStarted()
                stats?.requestStarted()
                router.handle(req)
            },
            requestLogger = requestDone,
            fallbackAttempts = fallbackAttempts,
        )
        s.start()
        server = s
        // Advertised media URLs must carry the port that was really bound after a fallback.
        router.handlers.updatePort(s.actualPort)
    }

    @Synchronized
    fun stop() {
        server?.stop()
        server = null
        tokens.clear()
        jobs.shutdownNow()
    }

    companion object {
        /** How many ports above the configured one the server tries before reporting PortBusy. */
        const val DEFAULT_FALLBACK_ATTEMPTS: Int = 16
    }
}
