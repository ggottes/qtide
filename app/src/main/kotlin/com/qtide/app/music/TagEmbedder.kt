package com.qtide.app.music

import org.jaudiotagger.audio.AudioFileIO
import org.jaudiotagger.tag.FieldKey
import org.jaudiotagger.tag.Tag
import org.jaudiotagger.tag.TagOptionSingleton
import org.jaudiotagger.tag.images.ArtworkFactory
import org.jaudiotagger.tag.reference.PictureTypes
import java.io.File
import java.util.logging.Level
import java.util.logging.Logger

/**
 * Writes title/artist/album/track/year/ISRC, embedded cover art and lyrics into a downloaded
 * audio file through jaudiotagger (MP3/ID3, FLAC, MP4/M4A/ALAC, Ogg, WAV). Raw elementary
 * streams (.eac3, .ac4) have no tag container and are skipped.
 */
object TagEmbedder {
    data class Meta(
        val title: String,
        val artist: String,
        val album: String,
        val trackNumber: Int?,
        val discNumber: Int?,
        val year: Int?,
        val isrc: String?,
        val lyrics: String?,
        val coverFile: File?,
    )

    private val supported = setOf("mp3", "flac", "m4a", "alac", "mp4", "aac", "ogg", "oga", "opus", "wav", "mka")

    private fun isAndroid(): Boolean = runCatching {
        Class.forName("android.os.Build").name.isNotEmpty()
    }.getOrDefault(false)

    fun embed(file: File, extension: String, meta: Meta): Boolean {
        val ext = extension.lowercase()
        if (ext !in supported) return false
        if (!file.isFile || file.length() <= 0L) return false
        return runCatching {
            runCatching { Logger.getLogger("org.jaudiotagger").level = Level.OFF }
            runCatching { TagOptionSingleton.getInstance().isAndroid = isAndroid() }
            val audioFile = AudioFileIO.read(file)
            val tag: Tag = audioFile.tagOrCreateAndSetDefault
            fun setField(key: FieldKey, value: String?) {
                if (value.isNullOrBlank()) return
                runCatching { tag.setField(key, value) }
            }
            setField(FieldKey.TITLE, meta.title.trim())
            setField(FieldKey.ARTIST, meta.artist.trim())
            setField(FieldKey.ALBUM, meta.album.trim())
            if (meta.artist.isNotBlank()) setField(FieldKey.ALBUM_ARTIST, meta.artist.trim())
            meta.trackNumber?.takeIf { it > 0 }?.let { setField(FieldKey.TRACK, it.toString()) }
            meta.discNumber?.takeIf { it > 1 }?.let { setField(FieldKey.DISC_NO, it.toString()) }
            meta.year?.takeIf { it > 0 }?.let { setField(FieldKey.YEAR, it.toString()) }
            setField(FieldKey.ISRC, meta.isrc?.trim())
            setField(FieldKey.LYRICS, meta.lyrics?.trim()?.takeIf { it.isNotEmpty() })
            val cover = meta.coverFile
            if (cover != null && cover.isFile && cover.length() > 0L) {
                runCatching {
                    val bytes = cover.readBytes()
                    if (bytes.isNotEmpty()) {
                        val artwork = ArtworkFactory.getNew()
                        artwork.binaryData = bytes
                        artwork.mimeType = mimeOf(bytes, cover.name)
                        artwork.description = "Cover"
                        artwork.pictureType = PictureTypes.DEFAULT_ID
                        runCatching { tag.deleteArtworkField() }
                        tag.setField(artwork)
                    }
                }
            }
            AudioFileIO.write(audioFile)
            true
        }.getOrDefault(false)
    }

    private fun mimeOf(bytes: ByteArray, name: String): String {
        if (bytes.size >= 8 && bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte() && bytes[2] == 0x4E.toByte() && bytes[3] == 0x47.toByte()) {
            return "image/png"
        }
        if (bytes.size >= 3 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte()) return "image/jpeg"
        if (bytes.size >= 12 && String(bytes, 0, 4, Charsets.US_ASCII) == "RIFF") return "image/webp"
        val lower = name.lowercase()
        return when {
            lower.endsWith(".png") -> "image/png"
            lower.endsWith(".webp") -> "image/webp"
            else -> "image/jpeg"
        }
    }
}
