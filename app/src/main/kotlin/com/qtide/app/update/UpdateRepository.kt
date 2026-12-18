package com.qtide.app.update

import com.qtide.core.net.HttpClient
import com.qtide.core.util.QtideJson
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import java.io.IOException

/** One APK asset attached to a GitHub release. */
data class ReleaseAsset(
    val name: String,
    val url: String,
    val size: Long,
    /** Lower-case hex SHA-256 from the GitHub asset `digest` field, when present. */
    val sha256: String?,
)

/** A published GitHub release: version, release notes and the installable APK asset. */
data class UpdateInfo(
    val version: String,
    val tagName: String,
    val notes: String,
    val htmlUrl: String,
    val apk: ReleaseAsset?,
)

/** Result of asking GitHub for the latest release. */
sealed interface LatestRelease {
    data class Found(val info: UpdateInfo) : LatestRelease

    /** 404: the repository has no published release yet. */
    data object NotFound : LatestRelease
}

/**
 * Reads the latest GitHub release of `ggottes/qtide` through the Releases API. Releases carry
 * a universal APK and an arm64-v8a split; the universal asset is preferred because it installs
 * on every device. A 404 → [LatestRelease.NotFound], shown as a friendly "Could not check for
 * updates" state (never retried automatically).
 */
class UpdateRepository(
    private val http: HttpClient,
    private val repo: String = DEFAULT_REPO,
) {
    /** Fetches and parses the latest release; throws [IOException] on network/server errors. */
    fun latest(): LatestRelease {
        val url = "https://api.github.com/repos/$repo/releases/latest"
        val result = http.get(
            url,
            headers = mapOf(
                "Accept" to "application/vnd.github+json",
                "X-GitHub-Api-Version" to "2022-11-28",
            ),
        )
        if (result.status == 404) return LatestRelease.NotFound
        if (result.status != 200) throw IOException("GitHub API answered ${result.status}")
        val info = parseRelease(result.bodyText()) ?: return LatestRelease.NotFound
        return LatestRelease.Found(info)
    }

    companion object {
        const val DEFAULT_REPO = "ggottes/qtide"
        const val RELEASES_URL = "https://github.com/ggottes/qtide/releases"

        private val TAG_VERSION = Regex("^[vV]?(\\d+(?:\\.\\d+)*)")

        /** Parses a GitHub release JSON object; null for drafts, pre-releases and bad payloads. */
        fun parseRelease(body: String): UpdateInfo? {
            val root = runCatching { QtideJson.parseToJsonElement(body).jsonObject }.getOrNull() ?: return null
            if (root["draft"]?.jsonPrimitive?.booleanOrNull == true) return null
            if (root["prerelease"]?.jsonPrimitive?.booleanOrNull == true) return null
            val tag = root["tag_name"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            val version = normalizeVersion(tag) ?: return null
            val assets = (root["assets"] as? JsonArray).orEmpty()
            val apks = assets.mapNotNull { it as? JsonObject }
                .mapNotNull { asset ->
                    val name = asset["name"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                    if (!name.endsWith(".apk", ignoreCase = true)) return@mapNotNull null
                    val url = asset["browser_download_url"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                    val size = asset["size"]?.jsonPrimitive?.longOrNull ?: 0L
                    val digest = asset["digest"]?.jsonPrimitive?.contentOrNull
                    val sha = digest
                        ?.takeIf { it.startsWith("sha256:", ignoreCase = true) }
                        ?.substringAfter(':')
                        ?.lowercase()
                        ?.takeIf { it.length == 64 }
                    ReleaseAsset(name = name, url = url, size = size, sha256 = sha)
                }
            // Releases attach a universal APK and an arm64-v8a split; the universal build works
            // on every device, so prefer it over a device-specific split.
            val apk = apks.firstOrNull { it.name.contains("universal", ignoreCase = true) }
                ?: apks.firstOrNull()
            val htmlUrl = root["html_url"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                ?: "$RELEASES_URL/tag/$tag"
            return UpdateInfo(
                version = version,
                tagName = tag,
                notes = root["body"]?.jsonPrimitive?.contentOrNull.orEmpty().trim(),
                htmlUrl = htmlUrl,
                apk = apk,
            )
        }

        /** "v1.4.0" → "1.4.0"; null when the tag does not start with a numeric version. */
        fun normalizeVersion(tag: String): String? = TAG_VERSION.find(tag.trim())?.groupValues?.get(1)

        /** Compares dotted numeric versions segment by segment (missing segments count as 0). */
        fun compareVersions(a: String, b: String): Int {
            val left = a.split('.')
            val right = b.split('.')
            for (i in 0 until maxOf(left.size, right.size)) {
                val x = left.getOrNull(i)?.takeWhile { it.isDigit() }?.toIntOrNull() ?: 0
                val y = right.getOrNull(i)?.takeWhile { it.isDigit() }?.toIntOrNull() ?: 0
                if (x != y) return x.compareTo(y)
            }
            return 0
        }

        /** True when [remote] is a strictly newer version than [current]. */
        fun isNewer(remote: String, current: String): Boolean = compareVersions(remote, current) > 0
    }
}
