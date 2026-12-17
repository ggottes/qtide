package com.qtide.core.util

import com.qtide.core.model.AccountInfo
import com.qtide.core.model.Service

/**
 * One line for the account / module page: the service, then whoever and whatever plan it
 * could name ("Qtide Deezer · Name · Family · DE"). Empty or blank parts are skipped.
 */
object AccountLabel {
    const val SEPARATOR = " · "

    fun format(service: String, vararg parts: String?): String {
        val rest = parts.mapNotNull { it?.trim()?.takeIf(String::isNotEmpty) }.joinToString(SEPARATOR)
        return if (rest.isEmpty()) service else "$service$SEPARATOR$rest"
    }

    fun format(service: Service, vararg parts: String?): String = format(service.displayName, *parts)

    fun forAccount(service: Service, info: AccountInfo): String =
        format(service, info.displayName, info.plan, info.country)

    /** Masks an e-mail for display: `j***@example.com`. Non-e-mails are returned trimmed. */
    fun maskEmail(email: String): String {
        val trimmed = email.trim()
        val at = trimmed.indexOf('@')
        if (at <= 0) return trimmed
        return "${trimmed.first()}***${trimmed.substring(at)}"
    }
}
