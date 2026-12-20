package com.qtide.app

import android.content.Context
import com.qtide.app.backup.BackupManager
import com.qtide.app.data.AccountHealthStore
import com.qtide.app.data.AppLog
import com.qtide.app.data.SecretNames
import com.qtide.app.data.SecretStore
import com.qtide.app.data.SettingsStore
import com.qtide.app.server.ChaquopyAmazonEngine
import com.qtide.app.server.ChaquopyAppleEngine
import com.qtide.core.model.SecretSource
import com.qtide.core.model.Service
import com.qtide.app.update.UpdateManager
import com.qtide.core.server.ServerStats
import com.qtide.core.sources.amazon.AmazonEngine
import com.qtide.core.sources.apple.AppleEngine
import java.io.File

/**
 * Manual dependency container created once by [QtideApplication]: settings, encrypted
 * secrets, masked app log and cache helpers. Server clients are attached in later phases.
 */
class AppContainer(context: Context) {
    private val app = context.applicationContext

    val settings: SettingsStore = SettingsStore(app)
    val secrets: SecretStore = SecretStore(app)

    /** Live secret lookup for backends; sign-in/sign-out takes effect without restarting the server. */
    val secretSource: SecretSource = SecretSource { name -> secrets.get(name) }

    val log: AppLog = AppLog(
        file = File(app.filesDir, "logs/qtide.log"),
        fileEnabled = { settings.logToFile },
    )
    val audioCacheDir: File = File(app.cacheDir, "audio")

    /** Shared session-scoped account verification results for Home/Services/Detail. */
    val accountHealth: AccountHealthStore = AccountHealthStore()

    /**
     * Embedded Hiro runtime for Apple Music (Chaquopy). Hiro keeps the Apple session
     * (`session.json`, `store.json`, `device.json`) under [appleStateDir]; that directory is
     * app-private and never part of `.qtidebak` backups.
     */
    val appleStateDir: File = File(app.filesDir, "apple_state")
    val appleEngine: AppleEngine by lazy {
        ChaquopyAppleEngine(app, appleStateDir) { message -> log.warn("apple", message) }
    }

    /**
     * Embedded Amazon Music runtime (Chaquopy): OAuth device registration, catalogue
     * search, DASH selection, Widevine L3 licensing and CENC decrypt/remux. Credentials are
     * not kept by the engine; they live in the encrypted [SecretStore].
     */
    val amazonEngine: AmazonEngine by lazy {
        ChaquopyAmazonEngine(app) { message -> log.warn("amazon", message) }
    }

    /** Session-scoped server counters (uptime, requests, bytes sent, last request). */
    val serverStats: ServerStats = ServerStats(settings.pathKey())

    /** Encrypted `.qtidebak` backup export/import over settings, accounts and secrets. */
    val backup: BackupManager = BackupManager(app, this)

    /** GitHub release update checker and APK downloader (own scope; survives screen changes). */
    val updates: UpdateManager = UpdateManager(app, settings)

    // ---- music: catalogue, downloads, local library and in-app playback -------------------

    /** Live service clients shared by the server and the in-app music features. */
    val backends: Map<Service, com.qtide.core.model.ServiceBackend> by lazy {
        com.qtide.app.server.ServiceRegistry.productionBackends(
            secretSource,
            appleEngine = appleEngine,
            amazonEngine = amazonEngine,
        )
    }

    /** Services the user is signed in to (used for catalogue search and availability). */
    fun connectedServices(): List<Service> = Service.entries.filter { svc ->
        if (svc == Service.APPLE) {
            settings.storedAccount(Service.APPLE) != null
        } else {
            val secretName = when (svc) {
                Service.DEEZER -> SecretNames.DEEZER_ARL
                Service.QOBUZ -> SecretNames.QOBUZ_USER_TOKEN
                Service.TIDAL -> SecretNames.TIDAL_REFRESH_TOKEN
                Service.AMAZON -> SecretNames.AMAZON_CREDENTIALS
                Service.APPLE -> ""
            }
            !secrets.get(secretName).isNullOrBlank()
        }
    }

    /** Where downloaded music and the local library live (SAF tree or the app's Music/Qtide). */
    fun storageNow(): com.qtide.app.music.LibraryStorage {
        val uri = settings.libraryTreeUri
        if (!uri.isNullOrBlank()) {
            runCatching { com.qtide.app.music.SafStorage(app, android.net.Uri.parse(uri)) }.getOrNull()?.let { return it }
        }
        val base = app.getExternalFilesDir(android.os.Environment.DIRECTORY_MUSIC) ?: File(app.filesDir, "Music")
        return com.qtide.app.music.AppDirStorage(File(base, "Qtide"))
    }

    val library: com.qtide.app.music.LibraryStore by lazy { com.qtide.app.music.LibraryStore(app, log) }

    val downloads: com.qtide.app.music.DownloadManager by lazy {
        com.qtide.app.music.DownloadManager(app, settings, { backends }, library, { storageNow() }, log)
    }

    val catalog: com.qtide.app.music.CatalogRepository by lazy {
        com.qtide.app.music.CatalogRepository({ backends }, { connectedServices() })
    }

    val player: com.qtide.app.music.PlayerEngine by lazy {
        com.qtide.app.music.PlayerEngine(app, settings, { backends }, { storageNow() }, log)
    }

    init {
        // pathKey is never printed in logs/reports; register it as a literal secret.
        log.addLiteralSecret(settings.pathKey())
    }

    /** Stores a secret and registers its value with the log masker. */
    fun putSecret(name: String, value: String): Boolean {
        val ok = secrets.put(name, value)
        if (ok) log.addLiteralSecret(value)
        return ok
    }

    /** Removes stored session secrets + cached account labels for one service. */
    fun clearAccount(service: Service) {
        when (service) {
            Service.DEEZER -> {
                secrets.remove(SecretNames.DEEZER_ARL)
            }
            Service.QOBUZ -> {
                secrets.remove(SecretNames.QOBUZ_USER_TOKEN)
                secrets.remove(SecretNames.QOBUZ_APP_PAIR)
            }
            Service.TIDAL -> {
                secrets.remove(SecretNames.TIDAL_REFRESH_TOKEN)
            }
            Service.APPLE -> {
                // Apple Music stores no Qtide secret: drop Hiro's persisted session
                // while keeping the local device identity so a new slot is not consumed.
                clearAppleSession()
            }
            Service.AMAZON -> {
                secrets.remove(SecretNames.AMAZON_CREDENTIALS)
                clearAmazonSession()
            }
        }
        settings.clearAccount(service)
        accountHealth.clear(service)
        log.info("account", "${service.slug}: account removed")
    }

    /**
     * Clears Hiro's persisted Apple Music session and in-process token cache while keeping
     * the local device identity files under [appleStateDir], so the next sign-in reuses
     * the same Apple device slot.
     */
    fun clearAppleSession() {
        runCatching { appleEngine.signOut() }
    }

    /** Drops the in-process Amazon sessions, pending sign-in state and cached manifests. */
    fun clearAmazonSession() {
        runCatching { amazonEngine.signOut() }
    }

    fun audioCacheBytes(): Long {
        val files = audioCacheDir.listFiles() ?: return 0L
        return files.sumOf { if (it.isFile) it.length() else 0L }
    }

    /** Deletes every file under the audio cache directory; returns the deleted file count. */
    fun clearAudioCache(): Int {
        val files = audioCacheDir.listFiles() ?: return 0
        var removed = 0
        for (f in files) {
            if (f.isFile && f.delete()) removed++
        }
        return removed
    }

    companion object {
        fun from(context: Context): AppContainer = (context.applicationContext as QtideApplication).container
    }
}
