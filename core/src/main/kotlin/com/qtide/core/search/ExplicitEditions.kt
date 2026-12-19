package com.qtide.core.search

import com.qtide.core.model.TrackCandidate
import kotlin.math.abs

/**
 * Explicit / clean edition handling (release 1.4.1):
 *  - edition markers in titles: `(Explicit)`, `[Explicit]`, `(Clean)`, `[Clean]`, `(Edited)`,
 *    `(Censored)`, `(Radio Edit)`;
 *  - query hints (`explicit`, `clean`, `sansürsüz`, `sansürlü`, `uncensored`) are stripped
 *    from the upstream query;
 *  - explicit/clean twins (normalized title + primary artist + ±2 s duration) are kept in
 *    the result list, with the preferred edition first (default explicit-first). Clean
 *    versions are never dropped, only moved behind their explicit twin.
 */
object ExplicitEditions {
    enum class Edition { EXPLICIT, CLEAN, UNKNOWN }

    private val EDITION_MARKER = Regex(
        """[\(\[\{]\s*(explicit|clean|edited|censored|radio\s+edit)\s*[\)\]\}]""",
        RegexOption.IGNORE_CASE,
    )
    private val TURKISH_LOWER = mapOf(
        'İ' to 'i', 'I' to 'i', 'ı' to 'i', 'Ş' to 'ş', 'Ü' to 'ü', 'Ö' to 'ö',
        'Ç' to 'ç', 'Ğ' to 'ğ', 'Â' to 'a', 'Î' to 'i', 'Û' to 'u',
    )
    private val DIACRITICS = mapOf(
        'ü' to 'u', 'ö' to 'o', 'ç' to 'c', 'ş' to 's', 'ğ' to 'g', 'ı' to 'i', 'â' to 'a', 'î' to 'i', 'û' to 'u',
    )
    private val EXPLICIT_HINTS = setOf("explicit", "sansursuz", "uncensored")
    private val CLEAN_HINTS = setOf("clean", "sansurlu", "censored")
    private val PRIMARY_ARTIST_SPLIT = Regex(
        "(?i)\\s*(?:,|&|/|;|\\bfeat\\.?\\b|\\bft\\.?\\b|\\bfeaturing\\b|\\bwith\\b|\\bx\\b)",
    )
    private val NON_WORD = Regex("[^\\p{L}\\p{N}]+")
    private val SPACES = Regex("\\s+")
    private const val TWIN_WINDOW_SEC = 2.0

    data class QueryHints(
        val original: String,
        /** Query with the edition hint words removed; falls back to the trimmed original when nothing remains. */
        val cleaned: String,
        /** Preferred edition carried by the query hint, or null when the query had no hint. */
        val prefer: Edition?,
    )

    /** Edition named by a title marker, or null when the title has none. */
    fun editionMarker(title: String): Edition? {
        val match = EDITION_MARKER.find(title) ?: return null
        val word = foldLower(match.groupValues[1]).replace(SPACES, " ").trim()
        return if (word == "explicit") Edition.EXPLICIT else Edition.CLEAN
    }

    /** Edition of a catalogue row: a title marker wins, otherwise the explicit flag when known. */
    fun editionOf(track: TrackCandidate): Edition {
        editionMarker(track.title)?.let { return it }
        return when (track.explicit) {
            true -> Edition.EXPLICIT
            false -> Edition.CLEAN
            null -> Edition.UNKNOWN
        }
    }

    /** Parses the edition hint words out of a search query. */
    fun parseQuery(query: String): QueryHints {
        val original = query.trim()
        if (original.isEmpty()) return QueryHints(original, original, null)
        val kept = ArrayList<String>()
        var prefer: Edition? = null
        val tokens = original.split(SPACES).filter { it.isNotEmpty() }
        for ((index, raw) in tokens.withIndex()) {
            val token = normalizeToken(raw)
            when {
                token in EXPLICIT_HINTS -> prefer = Edition.EXPLICIT
                token in CLEAN_HINTS -> {
                    // "Clean" is a common artist/band word ("Clean Bandit"), so a leading
                    // "Clean" is kept; hint words anywhere else are stripped.
                    if (token == "clean" && index == 0 && tokens.size > 1) {
                        kept += raw
                    } else {
                        prefer = Edition.CLEAN
                    }
                }
                else -> kept += raw
            }
        }
        val cleaned = kept.joinToString(" ").trim()
        return QueryHints(original, cleaned.ifEmpty { original }, prefer)
    }

    /** Upstream query with edition hint words removed. */
    fun cleanQuery(query: String): String = parseQuery(query).cleaned

    /** Normalized title used for twin detection (edition markers and punctuation removed). */
    fun normalizeTitle(title: String): String {
        val stripped = EDITION_MARKER.replace(title, " ")
        return foldLower(stripped)
            .let { foldDiacritics(it) }
            .replace(NON_WORD, " ")
            .replace(SPACES, " ")
            .trim()
    }

    /** Primary (first) artist of a credit string, normalized for twin detection. */
    fun primaryArtist(artist: String?): String {
        val raw = artist.orEmpty().trim()
        if (raw.isEmpty()) return ""
        val primary = PRIMARY_ARTIST_SPLIT.split(raw, limit = 2).firstOrNull().orEmpty().trim().ifEmpty { raw }
        return foldDiacritics(foldLower(primary))
            .replace(NON_WORD, " ")
            .replace(SPACES, " ")
            .trim()
    }

    /**
     * Groups explicit/clean twins and puts the preferred edition first inside each twin
     * group. Every row is kept; rows without a twin keep their position.
     */
    fun rank(tracks: List<TrackCandidate>, prefer: Edition? = Edition.EXPLICIT): List<TrackCandidate> {
        if (tracks.size < 2 || prefer == null) return tracks
        val groups = ArrayList<MutableList<Int>>()
        val byTitleArtist = HashMap<String, MutableList<Int>>()
        for ((index, track) in tracks.withIndex()) {
            val title = normalizeTitle(track.title)
            val artist = primaryArtist(track.artist)
            val duration = track.durationSec
            if (title.isEmpty() || artist.isEmpty() || duration == null) continue
            val bucket = byTitleArtist.getOrPut("$title|$artist") { ArrayList() }
            val existing = bucket.firstOrNull { gi ->
                val anchor = tracks[groups[gi].first()].durationSec
                anchor != null && abs(anchor - duration) <= TWIN_WINDOW_SEC + 1e-9
            }
            if (existing != null) {
                groups[existing] += index
            } else {
                groups += mutableListOf(index)
                bucket += groups.lastIndex
            }
        }
        val out = tracks.toMutableList()
        for (group in groups) {
            if (group.size < 2) continue
            val ordered = group.sortedWith(
                compareBy<Int> { priority(editionOf(tracks[it]), prefer) }.thenBy { it },
            )
            for ((slot, source) in group.withIndex()) out[slot] = tracks[ordered[slot]]
        }
        return out
    }

    private fun priority(edition: Edition, prefer: Edition): Int = when (prefer) {
        Edition.CLEAN -> when (edition) {
            Edition.CLEAN -> 0
            Edition.UNKNOWN -> 1
            Edition.EXPLICIT -> 2
        }
        else -> when (edition) {
            Edition.EXPLICIT -> 0
            Edition.UNKNOWN -> 1
            Edition.CLEAN -> 2
        }
    }

    /** Edition hint carried by [query], or null when none was given. */
    fun preferFor(query: String?): Edition? = query?.let { parseQuery(it).prefer }

    private fun normalizeToken(raw: String): String {
        val trimmed = raw.trim().trim { it in ",.!?;:\"'()[]{}" }
        return foldDiacritics(foldLower(trimmed))
    }

    private fun foldLower(text: String): String {
        val sb = StringBuilder(text.length)
        for (ch in text) sb.append(TURKISH_LOWER[ch] ?: ch.lowercaseChar())
        return sb.toString()
    }

    private fun foldDiacritics(text: String): String {
        val sb = StringBuilder(text.length)
        for (ch in text) sb.append(DIACRITICS[ch] ?: ch)
        return sb.toString()
    }
}
