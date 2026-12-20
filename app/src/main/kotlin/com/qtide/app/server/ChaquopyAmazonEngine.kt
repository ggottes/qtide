package com.qtide.app.server

import android.content.Context
import com.chaquo.python.PyObject
import com.chaquo.python.Python
import com.chaquo.python.android.AndroidPlatform
import com.qtide.core.sources.amazon.AmazonAccount
import com.qtide.core.sources.amazon.AmazonCandidate
import com.qtide.core.sources.amazon.AmazonCountry
import com.qtide.core.sources.amazon.AmazonDownloadResult
import com.qtide.core.sources.amazon.AmazonEngine
import com.qtide.core.sources.amazon.AmazonException
import com.qtide.core.sources.amazon.AmazonLoginStart
import com.qtide.core.sources.amazon.AmazonStream
import org.json.JSONObject
import java.io.File

/**
 * [AmazonEngine] backed by the Python port of the Amazon Music mobile API and the
 * Widevine L3 / CENC pipeline through Chaquopy (`app/src/main/python/qtide_amazon.py`,
 * with `qtide_amazon_api.py`, `qtide_amazon_wv.py`, `qtide_amazon_remux.py` and
 * `qtide_amazon_media.py` beside it).
 *
 * Python is started lazily on the first call so app start-up is unaffected. Bridge calls
 * are serialized under one lock (the Python side keeps session/manifest caches);
 * downloads get their own monitor so a long license + download never blocks search.
 * Credentials are owned by Kotlin's encrypted secret store and passed to each call as a
 * JSON string; nothing secret is logged or returned to the UI except the one-time
 * credentials blob at the end of sign-in.
 */
class ChaquopyAmazonEngine(
    private val appContext: Context,
    private val onFailure: (String) -> Unit = {},
) : AmazonEngine {
    private val lock = Any()
    /** Downloads get their own monitor so a long fill never blocks search or session calls. */
    private val downloadLock = Any()
    private val module: PyObject by lazy { startPython().getModule(MODULE) }

    private fun startPython(): Python {
        if (!Python.isStarted()) Python.start(AndroidPlatform(appContext))
        return Python.getInstance()
    }

    /** Calls one bridge function and returns its JSON object; I/O failures map to upstream errors. */
    private fun call(function: String, vararg args: Any?): JSONObject = synchronized(lock) {
        invoke(function, *args)
    }

    private fun callDownload(function: String, vararg args: Any?): JSONObject = synchronized(downloadLock) {
        invoke(function, *args)
    }

    private fun invoke(function: String, vararg args: Any?): JSONObject {
        val raw = try {
            module.callAttr(function, *args).toString()
        } catch (e: Exception) {
            throw AmazonException(UPSTREAM_ERROR, e.message ?: "Amazin bridge failure", e)
        }
        return try {
            JSONObject(raw)
        } catch (e: Exception) {
            throw AmazonException(UPSTREAM_ERROR, "invalid Amazin bridge response", e)
        }
    }

    private fun ensureNoError(doc: JSONObject) {
        val error = doc.str("error") ?: return
        throw AmazonException(error, doc.str("message").orEmpty())
    }

    override fun countries(): List<AmazonCountry> {
        val doc = call("countries")
        ensureNoError(doc)
        val rows = doc.optJSONArray("countries") ?: return emptyList()
        val out = ArrayList<AmazonCountry>(rows.length())
        for (i in 0 until rows.length()) {
            val row = rows.optJSONObject(i) ?: continue
            val code = row.str("code") ?: continue
            out += AmazonCountry(
                code = code.uppercase(),
                name = row.str("name").orEmpty(),
                region = row.str("region").orEmpty(),
            )
        }
        return out
    }

    override fun loginStart(country: String): AmazonLoginStart {
        val doc = call("login_start", country)
        ensureNoError(doc)
        val url = doc.str("url") ?: throw AmazonException(UPSTREAM_ERROR, "Amazin sign-in URL unavailable")
        return AmazonLoginStart(
            url = url,
            country = doc.str("country").orEmpty(),
            region = doc.str("region").orEmpty(),
        )
    }

    override fun loginCancel() {
        // Nothing can be pending before the Python runtime ever started.
        if (!Python.isStarted()) return
        try {
            call("login_cancel")
        } catch (_: AmazonException) {
            // No pending browser sign-in to drop.
        }
    }

    override fun loginFinish(callbackUrl: String): AmazonAccount {
        val doc = call("login_finish", callbackUrl)
        ensureNoError(doc)
        return accountFrom(doc)
    }

    override fun accountInfo(credentials: String): AmazonAccount {
        val doc = call("account_info", credentials)
        ensureNoError(doc)
        return accountFrom(doc)
    }

    override fun signOut() {
        // Never start Python just to sign out: without a running interpreter there is no
        // in-process session or manifest cache to clear.
        if (!Python.isStarted()) return
        try {
            call("sign_out")
        } catch (_: AmazonException) {
            // Best effort; the Kotlin side already removed the stored credentials.
        }
    }

    override fun search(credentials: String, query: String, tier: String, limit: Int): List<AmazonCandidate> {
        val doc = call("search", credentials, query, tier, limit)
        ensureNoError(doc)
        val rows = doc.optJSONArray("tracks") ?: return emptyList()
        val out = ArrayList<AmazonCandidate>(rows.length())
        for (i in 0 until rows.length()) {
            val row = rows.optJSONObject(i) ?: continue
            val id = row.str("id") ?: continue
            out += AmazonCandidate(
                id = id.uppercase(),
                title = row.str("title").orEmpty(),
                artist = row.str("artist").orEmpty(),
                album = row.str("album").orEmpty(),
                durationSec = row.doubleOrNull("duration"),
                artworkUrl = row.str("artworkURL"),
                explicit = if (row.has("explicit") && !row.isNull("explicit")) row.optBoolean("explicit", false) else null,
                format = row.str("format"),
                audioQuality = row.str("audioQuality"),
            )
        }
        return out
    }

    override fun prepare(
        credentials: String,
        trackId: String,
        tier: String,
        atmos: Boolean,
        nativeFile: Boolean,
    ): AmazonStream {
        val doc = call("prepare", credentials, trackId, tier, atmos, nativeFile)
        ensureNoError(doc)
        return streamFrom(doc)
    }

    override fun download(
        credentials: String,
        trackId: String,
        tier: String,
        atmos: Boolean,
        nativeFile: Boolean,
        target: File,
    ): AmazonDownloadResult {
        val doc = try {
            callDownload("download", credentials, trackId, tier, atmos, nativeFile, target.absolutePath)
        } catch (e: AmazonException) {
            onFailure("download $trackId failed [${e.code}]: ${e.message.orEmpty()}")
            runCatching { target.delete() }
            throw e
        }
        if (doc.str("error") != null) {
            val code = doc.str("error").orEmpty()
            val message = doc.str("message").orEmpty()
            onFailure("download $trackId failed [$code]: $message")
            runCatching { target.delete() }
            ensureNoError(doc)
        }
        return AmazonDownloadResult(
            output = doc.str("output").orEmpty(),
            bytes = doc.longOrNull("bytes") ?: 0L,
            timings = doc.str("timings"),
            stream = streamFrom(doc),
        )
    }

    private fun accountFrom(doc: JSONObject): AmazonAccount = AmazonAccount(
        name = doc.str("name").orEmpty(),
        country = doc.str("country").orEmpty(),
        region = doc.str("region").orEmpty(),
        tier = doc.str("tier").orEmpty(),
        plan = doc.str("plan").orEmpty(),
        credentials = doc.str("credentials").orEmpty(),
    )

    private fun streamFrom(doc: JSONObject): AmazonStream = AmazonStream(
        asin = doc.str("asin").orEmpty(),
        codec = doc.str("codec").orEmpty(),
        container = doc.str("container").orEmpty(),
        mime = doc.str("mime").orEmpty(),
        extension = doc.str("extension").orEmpty(),
        kind = doc.str("kind").orEmpty(),
        audioMode = doc.str("audio_mode").orEmpty(),
        requestedQuality = doc.str("requested_quality").orEmpty(),
        label = doc.str("label").orEmpty(),
        hasSpatial = doc.optBoolean("has_spatial", false),
        sampleRate = doc.intOrNull("sample_rate"),
        bitDepth = doc.intOrNull("bit_depth"),
        bitrate = doc.intOrNull("bitrate"),
        trackType = doc.str("track_type"),
        mpdId = doc.str("mpd_id"),
    )

    private fun JSONObject.str(key: String): String? {
        if (!has(key) || isNull(key)) return null
        return optString(key, "").trim().takeIf { it.isNotEmpty() }
    }

    private fun JSONObject.longOrNull(key: String): Long? {
        if (!has(key) || isNull(key)) return null
        return optLong(key).takeIf { it > 0L }
    }

    private fun JSONObject.intOrNull(key: String): Int? {
        if (!has(key) || isNull(key)) return null
        return optInt(key).takeIf { it > 0 }
    }

    private fun JSONObject.doubleOrNull(key: String): Double? {
        if (!has(key) || isNull(key)) return null
        return optDouble(key, Double.NaN).takeIf { it.isFinite() && it > 0.0 }
    }

    private companion object {
        const val MODULE = "qtide_amazon"
        const val UPSTREAM_ERROR = "upstream_error"
    }
}
