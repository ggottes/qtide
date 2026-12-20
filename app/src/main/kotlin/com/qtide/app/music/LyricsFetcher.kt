package com.qtide.app.music

import com.qtide.core.net.HttpClient
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/**
 * Fetches song lyrics from free public sources: LRCLIB (synced LRC + plain), NetEase Cloud
 * Music (synced LRC) and lyrics.ovh (plain). Used when a download is tagged so the lyrics are
 * embedded in the audio file. Never throws; returns null when nothing is found.
 */
object LyricsFetcher {
    data class Lyrics(val lrc: String?, val plain: String?) {
        /** Synced LRC when available, otherwise the plain text. */
        val best: String? get() = lrc?.takeIf { it.isNotBlank() } ?: plain?.takeIf { it.isNotBlank() }
    }

    private val http: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .callTimeout(12, TimeUnit.SECONDS)
            .build()
    }

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    fun fetch(title: String, artist: String, album: String?, durationSec: Double?): Lyrics? {
        val cleanTitle = cleanTitle(title)
        val cleanArtist = cleanArtist(artist)
        if (cleanTitle.isBlank()) return null
        return runCatching { fromLrclib(cleanTitle, cleanArtist, album, durationSec) }.getOrNull()
            ?: runCatching { fromNetease(cleanTitle, cleanArtist) }.getOrNull()
            ?: runCatching { fromQqMusic(cleanTitle, cleanArtist, durationSec) }.getOrNull()
            ?: runCatching { fromKugou(cleanTitle, cleanArtist, album, durationSec) }.getOrNull()
            ?: runCatching { fromLyricsOvh(cleanArtist, cleanTitle) }.getOrNull()
    }

    fun cleanTitle(raw: String): String = raw
        .replace(
            Regex("""\s*[\(\[][^)\]]*\b(feat|ft\.|with|remaster|remastered|version|live|mix|edit|acoustic|mono|stereo|deluxe|explicit|clean|bonus|demo)\b[^)\]]*[\)\]]""", RegexOption.IGNORE_CASE),
            "",
        )
        .replace(Regex("""\s+-\s+(remaster(ed)?|radio edit|single version|album version|lp version|live|acoustic).*$""", RegexOption.IGNORE_CASE), "")
        .replace(Regex("""\s+"""), " ")
        .trim()

    private fun cleanArtist(raw: String): String =
        raw.substringBefore(",").substringBefore(" feat").substringBefore(" ft.").substringBefore(" & ").trim()

    private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8").replace("+", "%20")

    private fun getJson(url: String, vararg headers: Pair<String, String>): String? {
        val builder = Request.Builder()
            .url(url)
            .header("User-Agent", HttpClient.USER_AGENT)
            .header("Accept", "application/json")
        for ((k, v) in headers) builder.header(k, v)
        http.newCall(builder.build()).execute().use { response ->
            if (!response.isSuccessful) return null
            return response.body?.string()?.takeIf { it.isNotBlank() }
        }
    }

    private fun postJson(url: String, body: String, vararg headers: Pair<String, String>): String? {
        val builder = Request.Builder()
            .url(url)
            .header("User-Agent", HttpClient.USER_AGENT)
            .header("Accept", "application/json")
            .post(body.toRequestBody("application/json; charset=utf-8".toMediaType()))
        for ((k, v) in headers) builder.header(k, v)
        http.newCall(builder.build()).execute().use { response ->
            if (!response.isSuccessful) return null
            return response.body?.string()?.takeIf { it.isNotBlank() }
        }
    }

    /** Keeps only timed `[mm:ss.xx]` lines, trimming leading/trailing credit junk. */
    private fun timedOnly(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val lines = raw.replace("\r\n", "\n").split('\n').filter { line ->
            Regex("""^\s*\[\d{1,3}:\d{2}(?:[.:]\d{1,3})?]\s*\S""").containsMatchIn(line)
        }
        return lines.joinToString("\n").trim().takeIf { it.isNotEmpty() }
    }

    private fun artistMatches(artist: String, candidate: String): Boolean {
        val a = normalizeKey(artist)
        val c = normalizeKey(candidate)
        if (a.isEmpty() || c.isEmpty()) return false
        return a == c || c.contains(a) || a.contains(c)
    }

    private fun JsonObject.str(key: String): String? =
        (this[key] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() && !it.equals("null", true) }

    // ---- LRCLIB -------------------------------------------------------------------------

    private fun fromLrclib(title: String, artist: String, album: String?, durationSec: Double?): Lyrics? {
        val query = buildString {
            append("https://lrclib.net/api/search?track_name=").append(encode(title))
            if (artist.isNotBlank()) append("&artist_name=").append(encode(artist))
        }
        val body = getJson(query) ?: return null
        val rows = runCatching { json.parseToJsonElement(body).jsonArray }.getOrNull() ?: return null
        return pickLrclib(rows, title, artist, album, durationSec)
    }

    private fun pickLrclib(
        rows: JsonArray,
        title: String,
        artist: String,
        album: String?,
        durationSec: Double?,
    ): Lyrics? {
        data class Candidate(val synced: String?, val plain: String?, val score: Double)
        val normTitle = normalizeKey(title)
        val normArtist = normalizeKey(artist)
        val candidates = ArrayList<Candidate>()
        for (element in rows) {
            val obj = element as? JsonObject ?: continue
            if (obj["instrumental"]?.jsonPrimitive?.booleanOrNull == true) continue
            val synced = obj.str("syncedLyrics")
            val plain = obj.str("plainLyrics")
            if (synced.isNullOrBlank() && plain.isNullOrBlank()) continue
            var score = 0.0
            if (synced != null) score += 30.0
            val rowTitle = normalizeKey(obj.str("trackName"))
            val rowArtist = normalizeKey(obj.str("artistName"))
            if (rowTitle == normTitle) score += 20.0
            if (normArtist.isNotEmpty() && (rowArtist == normArtist || rowArtist.contains(normArtist) || normArtist.contains(rowArtist))) score += 15.0
            val rowAlbum = normalizeKey(obj.str("albumName"))
            if (!album.isNullOrBlank() && rowAlbum.isNotEmpty() && rowAlbum == normalizeKey(album)) score += 10.0
            val rowDuration = (obj["duration"] as? JsonPrimitive)?.doubleOrNull
            if (durationSec != null && durationSec > 0 && rowDuration != null && kotlin.math.abs(rowDuration - durationSec) <= 3.0) score += 8.0
            if (rowDuration != null && kotlin.math.abs(rowDuration - (durationSec ?: 0.0)) > 12.0 && durationSec != null && durationSec > 0) score -= 25.0
            candidates += Candidate(synced, plain, score)
        }
        val best = candidates.maxByOrNull { it.score } ?: return null
        return Lyrics(best.synced, best.plain)
    }

    // ---- NetEase Cloud Music -------------------------------------------------------------

    private fun fromNetease(title: String, artist: String): Lyrics? {
        val q = listOf(artist, title).filter { it.isNotBlank() }.joinToString(" ")
        val searchBody = getJson(
            "https://music.163.com/api/search/get?s=${encode(q)}&type=1&limit=6&offset=0",
            "Referer" to "https://music.163.com/",
        ) ?: return null
        val songs = runCatching {
            json.parseToJsonElement(searchBody).jsonObject["result"]?.jsonObject?.get("songs")?.jsonArray
        }.getOrNull() ?: return null
        val normTitle = normalizeKey(title)
        val normArtist = normalizeKey(artist)
        var bestId: Long? = null
        var bestScore = Int.MIN_VALUE
        for (element in songs) {
            val song = element as? JsonObject ?: continue
            val id = (song["id"] as? JsonPrimitive)?.contentOrNull?.toLongOrNull() ?: continue
            val name = normalizeKey(song.str("name"))
            val artists = (song["artists"] as? JsonArray)?.joinToString(" ") {
                ((it as? JsonObject)?.str("name") ?: "")
            }.orEmpty()
            val normRowArtist = normalizeKey(artists)
            var score = 0
            if (name == normTitle) score += 20
            if (normArtist.isNotEmpty() && (normRowArtist == normArtist || normRowArtist.contains(normArtist))) score += 15
            if (score > bestScore) {
                bestScore = score
                bestId = id
            }
        }
        val id = bestId ?: return null
        if (bestScore < 15) return null
        val body = getJson(
            "https://music.163.com/api/song/lyric?id=$id&lv=1&tv=-1&rv=1",
            "Referer" to "https://music.163.com/",
        ) ?: return null
        val obj = runCatching { json.parseToJsonElement(body).jsonObject }.getOrNull() ?: return null
        if (obj["nolyric"]?.jsonPrimitive?.booleanOrNull == true) return null
        if (obj["uncollected"]?.jsonPrimitive?.booleanOrNull == true) return null
        val lrc = (obj["lrc"] as? JsonObject)?.str("lyric")?.takeIf { it.contains("[") && it.isNotBlank() }
        val pureMusic = lrc != null && (lrc.contains("纯音乐") || lrc.contains("Pure music", true)) && !Regex("""\[\d{2}:\d{2}""").containsMatchIn(lrc)
        if (pureMusic) return null
        if (lrc.isNullOrBlank()) return null
        return Lyrics(lrc, null)
    }

    // ---- QQ Music (anonymous musicu API) -------------------------------------------------

    private fun fromQqMusic(title: String, artist: String, durationSec: Double?): Lyrics? {
        val searchBody = buildString {
            append("""{"req":{"module":"music.search.SearchCgiService","method":"DoSearchForQQMusicDesktop","param":{"query":""")
            append(jsonQuote(title + " " + artist))
            append(""","num_per_page":10,"page_num":1,"search_type":0}}}""")
        }
        val searchJson = postJson("https://u.y.qq.com/cgi-bin/musicu.fcg", searchBody, "Referer" to "https://y.qq.com/")
            ?: return null
        val list = runCatching {
            json.parseToJsonElement(searchJson).jsonObject["req"]?.jsonObject?.get("data")?.jsonObject
                ?.get("body")?.jsonObject?.get("song")?.jsonObject?.get("list")?.jsonArray
        }.getOrNull() ?: return null
        val normTitle = normalizeKey(title)
        data class QSong(val mid: String, val id: Long, val score: Double)
        var best: QSong? = null
        for (element in list) {
            val song = element as? JsonObject ?: continue
            val mid = song.str("mid") ?: continue
            val id = (song["id"] as? JsonPrimitive)?.contentOrNull?.toLongOrNull() ?: continue
            val name = normalizeKey(song.str("name"))
            val singers = (song["singer"] as? JsonArray)?.joinToString(" ") {
                ((it as? JsonObject)?.str("name") ?: "")
            }.orEmpty()
            val interval = (song["interval"] as? JsonPrimitive)?.doubleOrNull
            var score = 0.0
            if (name == normTitle) score += 20.0
            if (artistMatches(artist, singers)) score += 15.0
            if (durationSec != null && durationSec > 0 && interval != null) {
                val diff = kotlin.math.abs(interval - durationSec)
                if (diff <= 3.0) score += 8.0
                if (diff > 12.0) score -= 25.0
            }
            if (best == null || score > best.score) best = QSong(mid, id, score)
        }
        val song = best ?: return null
        if (song.score < 15.0) return null
        val lyricBody = """{"req":{"module":"music.musichallSong.PlayLyricInfo","method":"GetPlayLyricInfo","param":{"songMID":"${song.mid}","songID":${song.id}}}}"""
        val lyricJson = postJson("https://u.y.qq.com/cgi-bin/musicu.fcg", lyricBody, "Referer" to "https://y.qq.com/")
            ?: return null
        val encoded = runCatching {
            json.parseToJsonElement(lyricJson).jsonObject["req"]?.jsonObject?.get("data")?.jsonObject?.str("lyric")
        }.getOrNull() ?: return null
        val decoded = runCatching { String(java.util.Base64.getDecoder().decode(encoded), Charsets.UTF_8) }.getOrNull()
        val timed = timedOnly(decoded) ?: return null
        return Lyrics(timed, null)
    }

    private fun jsonQuote(value: String): String {
        val sb = StringBuilder("\"")
        for (ch in value) {
            when (ch) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("")
                '\t' -> sb.append("\\t")
                else -> if (ch.code < 32) sb.append(" ") else sb.append(ch)
            }
        }
        sb.append('"')
        return sb.toString()
    }

    // ---- KuGou ---------------------------------------------------------------------------

    private fun fromKugou(title: String, artist: String, album: String?, durationSec: Double?): Lyrics? {
        val keywordRaw = buildString {
            append(title).append(" - ").append(artist)
            if (!album.isNullOrBlank()) append(' ').append(album)
        }
        val keyword = encode(keywordRaw)
        val searchBody = getJson(
            "https://mobileservice.kugou.com/api/v3/search/song?version=9108&plat=0&pagesize=8&showtype=0&keyword=$keyword",
        ) ?: return null
        val info = runCatching {
            json.parseToJsonElement(searchBody).jsonObject["data"]?.jsonObject?.get("info")?.jsonArray
        }.getOrNull().orEmpty()
        var candidateId: Long? = null
        var candidateKey: String? = null
        for (element in info) {
            val song = element as? JsonObject ?: continue
            val hash = song.str("hash") ?: continue
            val duration = (song["duration"] as? JsonPrimitive)?.doubleOrNull
            if (durationSec != null && durationSec > 0 && duration != null && kotlin.math.abs(duration - durationSec) > 8.0) continue
            val found = kugouSearch("hash=$hash") ?: continue
            candidateId = found.first
            candidateKey = found.second
            break
        }
        if (candidateId == null || candidateKey == null) {
            val durationParam = durationSec?.takeIf { it > 0 }?.let { (it * 1000).toLong().toString() }.orEmpty()
            val found = kugouSearch("duration=$durationParam&keyword=$keyword") ?: return null
            candidateId = found.first
            candidateKey = found.second
        }
        val dlBody = getJson(
            "https://lyrics.kugou.com/download?fmt=lrc&charset=utf8&client=pc&ver=1&id=$candidateId&accesskey=${encode(candidateKey)}",
        ) ?: return null
        val content = runCatching { json.parseToJsonElement(dlBody).jsonObject.str("content") }.getOrNull() ?: return null
        val decoded = runCatching { String(java.util.Base64.getDecoder().decode(content), Charsets.UTF_8) }.getOrNull()
        val timed = timedOnly(decoded) ?: return null
        return Lyrics(timed, null)
    }

    private fun kugouSearch(query: String): Pair<Long, String>? {
        val body = getJson("https://lyrics.kugou.com/search?ver=1&man=yes&client=pc&$query") ?: return null
        val candidates = runCatching {
            json.parseToJsonElement(body).jsonObject["candidates"]?.jsonArray
        }.getOrNull() ?: return null
        val first = candidates.firstOrNull() as? JsonObject ?: return null
        val id = (first["id"] as? JsonPrimitive)?.contentOrNull?.toLongOrNull() ?: return null
        val key = first.str("accesskey") ?: return null
        return id to key
    }

    // ---- lyrics.ovh ----------------------------------------------------------------------

    private fun fromLyricsOvh(artist: String, title: String): Lyrics? {
        if (artist.isBlank()) return null
        val body = getJson("https://api.lyrics.ovh/v1/${encode(artist)}/${encode(title)}") ?: return null
        val obj = runCatching { json.parseToJsonElement(body).jsonObject }.getOrNull() ?: return null
        val text = obj.str("lyrics") ?: return null
        // lyrics.ovh returns "Paroles de la chanson ..." header lines; keep the lyric body.
        val cleaned = text.lineSequence()
            .dropWhile { it.trim().isEmpty() }
            .toList()
            .joinToString("\n")
            .trim()
        return cleaned.takeIf { it.isNotBlank() }?.let { Lyrics(null, it) }
    }
}
