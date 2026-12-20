package com.qtide.app.backup

import android.content.Context
import com.qtide.app.AppContainer
import com.qtide.app.data.SecretNames
import com.qtide.app.service.ServerController
import com.qtide.app.service.ServerState
import com.qtide.core.model.Service
import com.qtide.core.util.QtideVersion
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Collects the backup payload (settings, non-secret account labels, decrypted secrets),
 * encrypts it into a `.qtidebak` envelope and restores a decrypted payload back into the
 * stores. Cache and logs are never included. Passwords are only passed through to
 * [BackupCrypto]; they are never stored, logged or copied.
 */
class BackupManager(
    private val context: Context,
    private val container: AppContainer,
) {
    private val appContext = context.applicationContext
    private val json = Json {
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    /** Encrypts the current data with [password] and returns the `.qtidebak` JSON text. */
    fun export(password: CharArray, now: Long = System.currentTimeMillis()): String {
        val payload = collect(now)
        val envelope = BackupCrypto.encrypt(json.encodeToString(payload).toByteArray(Charsets.UTF_8), password)
        return BackupCrypto.encode(envelope)
    }

    /** Builds the plaintext payload from the current stores. */
    fun collect(now: Long = System.currentTimeMillis()): BackupPayload {
        val settings = LinkedHashMap<String, BackupSetting>()
        for ((key, value) in container.settings.snapshot()) {
            if (key.startsWith(ACCOUNT_PREFIX) || key.startsWith(TIDAL_PENDING_PREFIX)) continue
            val setting = BackupSetting.of(value) ?: continue
            settings[key] = setting
        }
        val accounts = LinkedHashMap<String, BackupAccount>()
        for (service in Service.entries) {
            val stored = container.settings.storedAccount(service) ?: continue
            accounts[service.slug] = BackupAccount(
                label = stored.label,
                plan = stored.plan,
                country = stored.country,
                qualitySummary = stored.qualitySummary,
            )
        }
        return BackupPayload(
            createdAt = now,
            appVersion = QtideVersion.MANIFEST,
            settings = settings,
            accounts = accounts,
            secrets = container.secrets.snapshot(),
        )
    }

    /**
     * Decodes, decrypts and validates [envelopeText]. Throws [BackupFormatException],
     * [BackupVersionException] or [BackupDecryptException] on invalid files or bad passwords;
     * the summary is only available after GCM authentication succeeded.
     */
    fun inspect(envelopeText: String, password: CharArray): ParsedBackup {
        val envelope = BackupCrypto.decode(envelopeText)
        val plain = BackupCrypto.decrypt(envelope, password)
        val payload = try {
            json.decodeFromString<BackupPayload>(String(plain, Charsets.UTF_8))
        } catch (e: Exception) {
            throw BackupFormatException()
        } finally {
            plain.fill(0)
        }
        validate(payload)
        return ParsedBackup(payload)
    }

    /**
     * Replaces settings, account labels and secrets with the backup content, refreshes the
     * in-memory holders (log masker, health, stats path key) and restarts a running server
     * so it binds the restored link key. Returns false if the secrets could not be stored.
     */
    fun apply(parsed: ParsedBackup): Boolean {
        val payload = parsed.payload
        val entries = HashMap<String, Any?>()
        for ((key, setting) in payload.settings) {
            if (key.startsWith(ACCOUNT_PREFIX) || key.startsWith(TIDAL_PENDING_PREFIX)) continue
            entries[key] = setting.toValue()
        }
        for ((slug, account) in payload.accounts) {
            val service = Service.fromSlug(slug) ?: continue
            val base = "$ACCOUNT_PREFIX${service.slug}."
            entries[base + "label"] = account.label
            account.plan?.takeIf { it.isNotBlank() }?.let { entries[base + "plan"] = it }
            account.country?.takeIf { it.isNotBlank() }?.let { entries[base + "country"] = it }
            account.qualitySummary?.takeIf { it.isNotBlank() }?.let { entries[base + "quality"] = it }
        }
        val known = SecretNames.ALL.toSet()
        val restoredSecrets = payload.secrets.filterKeys { it in known }
        // Secrets first: their replace is atomic, so on failure nothing else has changed yet.
        if (!container.secrets.replaceAll(restoredSecrets)) return false
        container.settings.replaceAll(entries)

        container.accountHealth.reset()
        // Hiro's Apple session is not part of the backup payload: always require a fresh
        // Apple Music sign-in after a restore instead of reusing a stale session.
        container.clearAppleSession()
        // Amazon's in-process sessions and cached manifests are dropped for the same reason;
        // restored credentials are validated (and the session rebuilt) on first use.
        container.clearAmazonSession()
        val pathKey = container.settings.pathKey()
        container.log.addLiteralSecret(pathKey)
        restoredSecrets.values.forEach { container.log.addLiteralSecret(it) }
        container.serverStats.updatePathKey(pathKey)
        val state = ServerController.state.value
        if (state is ServerState.Running || state is ServerState.Starting) {
            ServerController.restart(appContext)
        }
        container.log.info("backup", "backup restored")
        return true
    }

    /** Validates structure and values of a decoded payload before anything is applied. */
    private fun validate(payload: BackupPayload) {
        if (payload.format != BackupPayload.FORMAT) throw BackupFormatException()
        if (payload.version > BackupPayload.VERSION) throw BackupVersionException()
        if (payload.version != BackupPayload.VERSION) throw BackupFormatException()
        if (payload.createdAt <= 0L || payload.appVersion.isBlank()) throw BackupFormatException()
        for ((key, setting) in payload.settings) {
            if (key.isBlank() || key.startsWith(ACCOUNT_PREFIX) || key.startsWith(TIDAL_PENDING_PREFIX)) {
                throw BackupFormatException()
            }
            setting.toValue()
        }
        for ((slug, account) in payload.accounts) {
            if (Service.fromSlug(slug) == null || account.label.isBlank()) throw BackupFormatException()
        }
        for ((name, value) in payload.secrets) {
            if (name !in SecretNames.ALL || value.isBlank()) throw BackupFormatException()
        }
    }

    private companion object {
        const val ACCOUNT_PREFIX = "account."
        const val TIDAL_PENDING_PREFIX = "tidal.pending."
    }
}
