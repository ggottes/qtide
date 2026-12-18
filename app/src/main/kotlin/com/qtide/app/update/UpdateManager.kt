package com.qtide.app.update

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import com.qtide.app.data.SettingsStore
import com.qtide.core.net.HttpClient
import com.qtide.core.net.OkHttpHttpClient
import com.qtide.core.net.StreamCall
import com.qtide.core.util.QtideVersion
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.io.IOException
import java.security.MessageDigest

/** Lifecycle of the single update status card (one state at a time). */
sealed interface UpdateState {
    /** Nothing checked yet in this process. */
    data object Idle : UpdateState

    /** A check is in flight (manual or silent automatic check). */
    data object Checking : UpdateState

    /** The installed version is the newest published release. */
    data class UpToDate(val version: String, val checkedAt: Long) : UpdateState

    /** A newer release with an APK asset is available for download. */
    data class Available(val info: UpdateInfo, val checkedAt: Long) : UpdateState

    /** A streaming download is in flight; [totalBytes] is 0 when the size is unknown. */
    data class Downloading(
        val info: UpdateInfo,
        val bytesRead: Long,
        val totalBytes: Long,
    ) : UpdateState

    /** The APK was downloaded and verified; ready to hand to the system installer. */
    data class Downloaded(val info: UpdateInfo, val apkPath: String) : UpdateState

    /** Download or verification failed; the card offers "Try again". */
    data class DownloadFailed(val info: UpdateInfo) : UpdateState

    /** The check failed or the release could not be found (e.g. private repo → 404). */
    data class CheckFailed(val checkedAt: Long) : UpdateState
}

/**
 * Application-wide update checker, streaming downloader and installer handoff. One singleton
 * in [com.qtide.app.AppContainer] with its own IO scope, so a download keeps running when the
 * Updates screen closes; the screen simply observes [state].
 *
 * The APK is written to `filesDir/updates/qtide-<version>.apk`. When the release asset carries
 * a SHA-256 `digest` the file is verified against it, otherwise against the asset size.
 * Stale APKs are deleted when the manager is created (i.e. after the update was installed).
 */
class UpdateManager(
    context: Context,
    private val settings: SettingsStore,
    private val http: HttpClient = OkHttpHttpClient(),
    private val now: () -> Long = System::currentTimeMillis,
    private val currentVersion: String = QtideVersion.MANIFEST,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
) {
    private val appContext = context.applicationContext
    private val updatesDir = File(appContext.filesDir, UPDATES_DIR)
    private val repository = UpdateRepository(http)

    private val _state = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val state: StateFlow<UpdateState> = _state

    private var checkJob: Job? = null
    private var downloadJob: Job? = null

    /** Incremented by every download start/cancel; jobs with an older run id never touch state. */
    @Volatile
    private var downloadRun = 0

    @Volatile
    private var activeCall: StreamCall? = null

    init {
        cleanupStaleApks()
    }

    /**
     * Silent automatic check: runs at launch when enabled and the last check is at least 24 h
     * old. Never retries on failure and does nothing once a state exists.
     */
    fun autoCheckIfDue() {
        if (!settings.updateAutoCheck) return
        if (_state.value !is UpdateState.Idle) return
        val last = settings.updateLastCheck
        if (last > 0L && now() - last < AUTO_CHECK_INTERVAL_MS) return
        startCheck()
    }

    /** Manual check from the Updates card ("Check for updates" / "Try again"). */
    fun check() {
        val current = _state.value
        if (current is UpdateState.Checking ||
            current is UpdateState.Downloading ||
            current is UpdateState.Downloaded
        ) {
            return
        }
        startCheck()
    }

    /** Starts (or retries) the streaming download of the available APK. */
    fun download() {
        val info = when (val s = _state.value) {
            is UpdateState.Available -> s.info
            is UpdateState.DownloadFailed -> s.info
            else -> return
        }
        val asset = info.apk ?: return
        val previous = downloadJob
        val run = ++downloadRun
        _state.value = UpdateState.Downloading(info, 0L, asset.size.coerceAtLeast(0L))
        downloadJob = scope.launch {
            // A cancelled previous run may still be deleting its .part file.
            previous?.join()
            if (run != downloadRun) return@launch
            val target = File(updatesDir, "qtide-${info.version}.apk")
            val part = File("$target.part")
            var opened: StreamCall? = null
            try {
                if (!updatesDir.exists()) updatesDir.mkdirs()
                target.delete()
                part.delete()
                val call = http.openStream(asset.url, headers = mapOf("Accept" to "application/octet-stream"))
                opened = call
                // A cancel that landed while openStream was connecting already advanced
                // downloadRun; never publish a stale call or state for it.
                if (run != downloadRun) {
                    runCatching { call.cancel() }
                    throw CancellationException("superseded")
                }
                activeCall = call
                call.use { stream ->
                    if (stream.status != 200) throw IOException("download answered ${stream.status}")
                    val headerLength = stream.header("content-length")?.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
                    val total = if (asset.size > 0L) asset.size else headerLength
                    var read = 0L
                    var lastEmit = 0L
                    part.outputStream().use { out ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            if (run != downloadRun) throw CancellationException("superseded")
                            val n = stream.body.read(buffer)
                            if (n < 0) break
                            out.write(buffer, 0, n)
                            read += n
                            val at = now()
                            if (at - lastEmit >= PROGRESS_INTERVAL_MS) {
                                lastEmit = at
                                if (run == downloadRun) {
                                    _state.value = UpdateState.Downloading(info, read, total)
                                }
                            }
                        }
                        out.flush()
                    }
                    if (run != downloadRun) throw CancellationException("superseded")
                    _state.value = UpdateState.Downloading(info, read, total)
                    verify(part, asset)
                    target.delete()
                    if (!part.renameTo(target)) throw IOException("could not move downloaded APK")
                    if (run == downloadRun) _state.value = UpdateState.Downloaded(info, target.absolutePath)
                }
            } catch (e: CancellationException) {
                part.delete()
                if (run == downloadRun) _state.value = UpdateState.Available(info, settings.updateLastCheck)
                else throw e
            } catch (e: Exception) {
                part.delete()
                if (run == downloadRun) _state.value = UpdateState.DownloadFailed(info)
            } finally {
                // Always drop our own call reference (even when superseded) so a later cancel
                // cannot touch a call that belongs to a previous run.
                val mine = opened
                if (mine != null && activeCall === mine) activeCall = null
            }
        }
    }

    /** Aborts an in-flight download; the card returns to "Update available". */
    fun cancelDownload() {
        val current = _state.value as? UpdateState.Downloading ?: return
        downloadRun++
        val call = activeCall
        activeCall = null
        downloadJob?.cancel()
        runCatching { call?.cancel() }
        _state.value = UpdateState.Available(current.info, settings.updateLastCheck)
    }

    /** True when the system allows this app to request package installs. */
    fun canInstallFromThisSource(): Boolean = appContext.packageManager.canRequestPackageInstalls()

    /**
     * Opens the system installer for the downloaded APK, or the "install unknown apps" screen
     * for this app when the permission is still missing. Returns true when the installer was
     * launched.
     */
    fun install(): Boolean {
        val downloaded = _state.value as? UpdateState.Downloaded ?: return false
        val file = File(downloaded.apkPath)
        if (!file.isFile) {
            _state.value = UpdateState.Available(downloaded.info, settings.updateLastCheck)
            return false
        }
        if (!canInstallFromThisSource()) {
            // Opening the system "install unknown apps" screen is a successful handoff, not a
            // failure: the UI must not claim the installer could not be opened.
            return openInstallSettings()
        }
        return runCatching {
            val uri = FileProvider.getUriForFile(appContext, "${appContext.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, APK_MIME)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            appContext.startActivity(intent)
        }.isSuccess
    }

    /** Opens the system "install unknown apps" settings page for Qtide. */
    fun openInstallSettings(): Boolean = runCatching {
        val intent = Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            "package:${appContext.packageName}".toUri(),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        appContext.startActivity(intent)
    }.isSuccess

    private fun startCheck() {
        if (checkJob?.isActive == true) return
        _state.value = UpdateState.Checking
        checkJob = scope.launch {
            val checkedAt = now()
            val result = runCatching { repository.latest() }
            settings.updateLastCheck = checkedAt
            result.fold(
                onSuccess = { latest ->
                    _state.value = when (latest) {
                        LatestRelease.NotFound -> UpdateState.CheckFailed(checkedAt)
                        is LatestRelease.Found -> {
                            val info = latest.info
                            if (info.apk != null && UpdateRepository.isNewer(info.version, currentVersion)) {
                                UpdateState.Available(info, checkedAt)
                            } else {
                                UpdateState.UpToDate(currentVersion, checkedAt)
                            }
                        }
                    }
                },
                onFailure = { _state.value = UpdateState.CheckFailed(checkedAt) },
            )
        }
    }

    private fun verify(file: File, asset: ReleaseAsset) {
        if (!file.isFile || file.length() <= 0L) throw IOException("empty download")
        val sha = asset.sha256
        if (sha != null) {
            if (!sha256(file).equals(sha, ignoreCase = true)) throw IOException("checksum mismatch")
        } else if (asset.size > 0L && file.length() != asset.size) {
            throw IOException("size mismatch")
        }
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val n = input.read(buffer)
                if (n < 0) break
                digest.update(buffer, 0, n)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    /** Removes APKs/partial files left behind by earlier runs (e.g. after an installed update). */
    private fun cleanupStaleApks() {
        runCatching {
            updatesDir.listFiles()?.forEach { if (it.isFile) it.delete() }
        }
    }

    private companion object {
        const val UPDATES_DIR = "updates"
        const val APK_MIME = "application/vnd.android.package-archive"
        const val PROGRESS_INTERVAL_MS = 80L
        const val AUTO_CHECK_INTERVAL_MS = 24L * 60L * 60L * 1000L
    }
}
