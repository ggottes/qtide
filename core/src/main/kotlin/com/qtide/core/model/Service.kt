package com.qtide.core.model

/** The three music services Qtide can serve. Slugs are the URL path segments. */
enum class Service(
    val slug: String,
    val manifestId: String,
    val displayName: String,
    val description: String,
) {
    DEEZER(
        slug = "deezer",
        manifestId = "qtide-deezer",
        displayName = "Qtide Deezer",
        description = "Deezer: your own account, FLAC on a HiFi plan",
    ),
    QOBUZ(
        slug = "qobuz",
        manifestId = "qtide-qobuz",
        displayName = "Qtide Qobuz",
        description = "Qobuz: your own account, Hi-Res and CD FLAC",
    ),
    TIDAL(
        slug = "tidal",
        manifestId = "qtide-tidal",
        displayName = "Qtide Tidal",
        description = "Tidal: your own account, Hi-Res, CD and Dolby Atmos",
    );

    companion object {
        fun fromSlug(raw: String): Service? = entries.firstOrNull { it.slug.equals(raw, ignoreCase = true) }
    }
}

enum class MediaKind { CACHE_FILE, PROXY, DASH_MANIFEST }
