package com.qtide.app.backup

import kotlinx.serialization.Serializable

/**
 * Typed value of one SharedPreferences entry. SharedPreferences only stores strings, booleans,
 * ints, longs, floats and string sets; [type] records which one so restore writes the same type.
 */
@Serializable
data class BackupSetting(
    val type: String,
    val value: String? = null,
    val bool: Boolean? = null,
    val number: Long? = null,
    val values: List<String>? = null,
) {
    /** Converts back to the value type SharedPreferences expects. */
    fun toValue(): Any = when (type) {
        TYPE_STRING -> value ?: ""
        TYPE_BOOL -> bool ?: false
        TYPE_INT -> (number ?: 0L).toInt()
        TYPE_LONG -> number ?: 0L
        TYPE_STRING_SET -> (values ?: emptyList()).toSet()
        else -> throw BackupFormatException("Unknown setting type: $type")
    }

    companion object {
        const val TYPE_STRING = "string"
        const val TYPE_BOOL = "bool"
        const val TYPE_INT = "int"
        const val TYPE_LONG = "long"
        const val TYPE_STRING_SET = "string_set"

        /** Converts a SharedPreferences value; unsupported types (e.g. Float) are skipped. */
        fun of(value: Any?): BackupSetting? = when (value) {
            is String -> BackupSetting(TYPE_STRING, value = value)
            is Boolean -> BackupSetting(TYPE_BOOL, bool = value)
            is Int -> BackupSetting(TYPE_INT, number = value.toLong())
            is Long -> BackupSetting(TYPE_LONG, number = value)
            is Set<*> -> BackupSetting(TYPE_STRING_SET, values = value.filterIsInstance<String>().sorted())
            else -> null
        }
    }
}

/** Non-secret cached account label (same fields as `SettingsStore.storedAccount`). */
@Serializable
data class BackupAccount(
    val label: String,
    val plan: String? = null,
    val country: String? = null,
    val qualitySummary: String? = null,
)

/**
 * Decrypted content of a backup. Secrets are plaintext only inside this structure, which never
 * leaves the encrypted envelope unencrypted and is never logged or copied to the clipboard.
 */
@Serializable
data class BackupPayload(
    val format: String = FORMAT,
    val version: Int = VERSION,
    val createdAt: Long,
    val appVersion: String,
    val settings: Map<String, BackupSetting> = emptyMap(),
    val accounts: Map<String, BackupAccount> = emptyMap(),
    val secrets: Map<String, String> = emptyMap(),
) {
    companion object {
        const val FORMAT = "qtide-backup-payload"
        const val VERSION = 1
    }
}

/** Summary shown in the second import step, only after decryption succeeded. */
data class BackupSummary(
    val createdAt: Long,
    val appVersion: String,
    val accountCount: Int,
    val settingCount: Int,
)

/** A successfully decrypted and validated backup waiting for the user's restore confirmation. */
data class ParsedBackup(val payload: BackupPayload) {
    val summary: BackupSummary = BackupSummary(
        createdAt = payload.createdAt,
        appVersion = payload.appVersion,
        accountCount = payload.accounts.size,
        settingCount = payload.settings.size,
    )
}
