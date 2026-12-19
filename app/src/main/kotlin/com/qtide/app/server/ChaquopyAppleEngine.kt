package com.qtide.app.server

import android.content.Context
import com.chaquo.python.PyObject
import com.chaquo.python.Python
import com.chaquo.python.android.AndroidPlatform
import com.qtide.core.model.Quality
import com.qtide.core.sources.apple.AppleCandidate
import com.qtide.core.sources.apple.AppleDeviceSlot
import com.qtide.core.sources.apple.AppleDeviceSlots
import com.qtide.core.sources.apple.AppleDownloadResult
import com.qtide.core.sources.apple.AppleEngine
import com.qtide.core.sources.apple.AppleException
import com.qtide.core.sources.apple.AppleLoginResult
import com.qtide.core.sources.apple.AppleLoginStatus
import com.qtide.core.sources.apple.AppleSessionInfo
import org.json.JSONObject
import java.io.File

/**
 * [AppleEngine] backed by the vendored Hiro runtime through Chaquopy
 * (`app/src/main/python/qtide_apple.py`, with `hiro/` and `kotone/` beside it).
 *
 * Python is started lazily on the first call so app start-up is unaffected, and every
 * bridge call is serialized under one lock because Hiro's runtime keeps process-wide state
 * (token cache, HTTP client, temporary files). Python values cross the boundary as JSON
 * strings; passwords and 2FA codes are passed straight into the Python `login` call and
 * never stored, logged or returned. Hiro persists its session under [stateDir]
 * (`filesDir/apple_state`), which is app-private and excluded from `.qtidebak` backups.
 */
class ChaquopyAppleEngine(
    private val appContext: Context,
    private val stateDir: File,
    private val onFailure: (String) -> Unit = {},
) : AppleEngine {
    private val lock = Any()
    /** Downloads get their own monitor so a long streaming fill never blocks search or session calls. */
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
            throw AppleException(UPSTREAM_ERROR, e.message ?: "Hiro bridge failure", e)
        }
        return try {
            JSONObject(raw)
        } catch (e: Exception) {
            throw AppleException(UPSTREAM_ERROR, "invalid Hiro bridge response", e)
        }
    }

    private fun ensureNoError(doc: JSONObject) {
        val error = doc.str("error") ?: return
        throw AppleException(error, doc.str("message").orEmpty())
    }

    override fun sessionInfo(): AppleSessionInfo {
        val doc = call("session_info", stateDir.absolutePath)
        return AppleSessionInfo(
            signedIn = doc.optBoolean("signed_in", false),
            country = doc.str("country").orEmpty(),
            storefront = doc.str("storefront").orEmpty(),
        )
    }

    override fun login(email: String, password: String, code: String): AppleLoginResult {
        val doc = call("login", stateDir.absolutePath, email, password, code)
        val status = when (doc.str("status")?.lowercase()) {
            "ok" -> AppleLoginStatus.OK
            "needs_2fa" -> AppleLoginStatus.NEEDS_TWO_FACTOR
            "bad_2fa" -> AppleLoginStatus.BAD_TWO_FACTOR
            else -> AppleLoginStatus.FAILED
        }
        return AppleLoginResult(
            status = status,
            country = doc.str("country").orEmpty(),
            reason = doc.str("reason").orEmpty(),
            message = doc.str("message").orEmpty(),
        )
    }

    override fun signOut() {
        // Never start Python just to sign out: without a running interpreter there is no
        // in-process token cache, so clearing the session files is enough.
        if (!Python.isStarted()) {
            AppleSessionFiles.clearSession(stateDir)
            return
        }
        try {
            call("sign_out", stateDir.absolutePath)
        } catch (e: AppleException) {
            // The Python side could not run, so clear the session files here instead.
            AppleSessionFiles.clearSession(stateDir)
        }
    }

    override fun deviceSlots(): AppleDeviceSlots {
        val doc = try {
            call("device_slots", stateDir.absolutePath)
        } catch (e: AppleException) {
            onFailure("device slots failed [${e.code}]")
            throw e
        }
        val error = doc.str("error")
        if (error != null) {
            val message = doc.str("message").orEmpty()
            onFailure("device slots failed [$error]: $message")
            throw AppleException(error, message)
        }
        val rows = doc.optJSONArray("slots") ?: return AppleDeviceSlots(emptyList())
        val out = ArrayList<AppleDeviceSlot>(rows.length())
        for (i in 0 until rows.length()) {
            val row = rows.optJSONObject(i) ?: continue
            val position = row.optInt("index", i + 1).takeIf { it > 0 } ?: (i + 1)
            out += AppleDeviceSlot(
                index = position,
                deviceName = row.str("device_name").orEmpty(),
                productName = row.str("product_name").orEmpty(),
                registerDate = row.str("register_date").orEmpty(),
                removable = row.optBoolean("removable", !row.optBoolean("unlink_disabled", false)),
                daysRemaining = row.str("days_remaining"),
                currentDevice = row.optBoolean("is_current_device", false),
            )
        }
        return AppleDeviceSlots(
            slots = out,
            limit = doc.optInt("limit", 10).takeIf { it > 0 } ?: 10,
            atLimit = doc.optBoolean("at_limit", false),
        )
    }

    override fun unbindDeviceSlot(index: Int) {
        val doc = call("unbind_device_slot", stateDir.absolutePath, index)
        val error = doc.str("error")
        if (error != null) {
            val message = doc.str("message").orEmpty()
            onFailure("unbind device slot $index failed [$error]: $message")
            throw AppleException(error, message)
        }
        if (!doc.optBoolean("removed", false)) {
            onFailure("unbind device slot $index was not confirmed")
            throw AppleException(UPSTREAM_ERROR, "unbind was not confirmed")
        }
    }

    override fun search(query: String, limit: Int): List<AppleCandidate> {
        val doc = call("search", stateDir.absolutePath, query, limit)
        ensureNoError(doc)
        val rows = doc.optJSONArray("results") ?: return emptyList()
        val out = ArrayList<AppleCandidate>(rows.length())
        for (i in 0 until rows.length()) {
            val row = rows.optJSONObject(i) ?: continue
            val id = row.str("id") ?: continue
            out += AppleCandidate(
                id = id,
                title = row.str("title").orEmpty(),
                artist = row.str("artist").orEmpty(),
                album = row.str("album").orEmpty(),
                durationMs = row.longOrNull("duration_ms"),
                isrc = row.str("isrc"),
                artworkUrl = row.str("artwork_url"),
                explicit = if (row.has("explicit") && !row.isNull("explicit")) row.optBoolean("explicit", false) else null,
                atmos = row.optBoolean("atmos", false),
                audioQuality = row.str("audio_quality"),
            )
        }
        return out
    }

    override fun download(
        trackId: String,
        quality: Quality,
        atmos: Boolean,
        target: File,
    ): AppleDownloadResult {
        val doc = try {
            callDownload("download", stateDir.absolutePath, trackId, quality.name.lowercase(), atmos, target.absolutePath)
        } catch (e: AppleException) {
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
        return AppleDownloadResult(
            output = doc.str("output").orEmpty(),
            codec = doc.str("codec"),
            sampleRate = doc.intOrNull("sample_rate"),
            bitDepth = doc.intOrNull("bit_depth"),
            durationMs = doc.longOrNull("duration_ms"),
            bytes = doc.longOrNull("bytes") ?: 0L,
            timings = doc.str("timings"),
        )
    }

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

    private companion object {
        const val MODULE = "qtide_apple"
        const val UPSTREAM_ERROR = "upstream_error"
    }
}
