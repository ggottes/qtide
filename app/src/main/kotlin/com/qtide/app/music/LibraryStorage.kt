package com.qtide.app.music

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream

/** One audio file found in the storage (path is relative to the storage root, `/` separated). */
data class StoredFile(
    val path: String,
    val name: String,
    val size: Long,
    val lastModified: Long,
)

/**
 * Where downloaded music and local library files live. The default implementation writes into
 * the app's external Music/Qtide folder; a user-picked SAF tree is supported as well.
 */
interface LibraryStorage {
    val locationLabel: String

    /** Copies [source] to [path], creating parent folders. Returns false on failure. */
    fun write(path: String, source: File): Boolean

    fun writeBytes(path: String, bytes: ByteArray): Boolean

    fun exists(path: String): Boolean

    fun delete(path: String): Boolean

    /** Every audio file in the storage (recursive). */
    fun listAudio(): List<StoredFile>

    /** A URI ExoPlayer can open for [path], or null when the file is missing. */
    fun uriFor(path: String): String?
}

val AUDIO_EXTENSIONS: Set<String> = setOf(
    "flac", "mp3", "m4a", "alac", "aac", "ogg", "opus", "wav", "eac3", "ac3", "ac4", "mp4", "mka",
)

private fun isAudioName(name: String): Boolean =
    name.substringAfterLast('.', "").lowercase() in AUDIO_EXTENSIONS

/** Default storage: a plain folder (app external Music/Qtide unless configured otherwise). */
class AppDirStorage(private val root: File) : LibraryStorage {
    override val locationLabel: String get() = root.absolutePath

    private fun fileFor(path: String): File {
        val clean = path.trimStart('/').replace('\\', '/')
        return File(root, clean)
    }

    override fun write(path: String, source: File): Boolean = runCatching {
        val target = fileFor(path)
        target.parentFile?.mkdirs()
        val tmp = File(target.path + ".tmp")
        source.inputStream().use { input ->
            FileOutputStream(tmp).use { output -> input.copyTo(output, 128 * 1024) }
        }
        if (target.exists()) target.delete()
        if (!tmp.renameTo(target)) {
            tmp.copyTo(target, overwrite = true)
            tmp.delete()
        }
        target.isFile && target.length() > 0
    }.getOrDefault(false)

    override fun writeBytes(path: String, bytes: ByteArray): Boolean = runCatching {
        val target = fileFor(path)
        target.parentFile?.mkdirs()
        FileOutputStream(target).use { it.write(bytes) }
        true
    }.getOrDefault(false)

    override fun exists(path: String): Boolean = fileFor(path).isFile

    override fun delete(path: String): Boolean = runCatching { fileFor(path).delete() }.getOrDefault(false)

    override fun listAudio(): List<StoredFile> {
        if (!root.isDirectory) return emptyList()
        val out = ArrayList<StoredFile>()
        root.walkTopDown().forEach { f ->
            if (f.isFile && isAudioName(f.name)) {
                val rel = f.relativeTo(root).path.replace('\\', '/')
                out += StoredFile(rel, f.name, f.length(), f.lastModified())
            }
        }
        return out.sortedBy { it.path }
    }

    override fun uriFor(path: String): String? {
        val f = fileFor(path)
        if (!f.isFile) return null
        return Uri.fromFile(f).toString()
    }
}

/** User-picked folder through the Storage Access Framework (persisted tree permission). */
class SafStorage(private val context: Context, private val treeUri: Uri) : LibraryStorage {
    override val locationLabel: String
        get() = treeUri.lastPathSegment?.substringAfterLast(':')?.takeIf { it.isNotBlank() } ?: treeUri.toString()

    private fun root(): DocumentFile? = runCatching { DocumentFile.fromTreeUri(context, treeUri) }.getOrNull()

    private fun resolve(path: String, createDirs: Boolean): DocumentFile? {
        var dir = root() ?: return null
        val parts = path.trimStart('/').split('/').filter { it.isNotEmpty() }
        if (parts.isEmpty()) return dir
        for (part in parts.dropLast(1)) {
            var next = dir.findFile(part)
            if (next == null && createDirs) next = dir.createDirectory(part)
            if (next == null || !next.isDirectory) return null
            dir = next
        }
        val name = parts.last()
        var file = dir.findFile(name)
        if (file == null && createDirs) file = dir.createFile(mimeForName(name), name)
        return file
    }

    private fun mimeForName(name: String): String = when (name.substringAfterLast('.', "").lowercase()) {
        "flac" -> "audio/flac"
        "mp3" -> "audio/mpeg"
        "m4a", "alac", "aac", "mp4" -> "audio/mp4"
        "ogg" -> "audio/ogg"
        "opus" -> "audio/opus"
        "wav" -> "audio/wav"
        "eac3", "ac3" -> "audio/eac3"
        else -> "audio/*"
    }

    private fun openOutput(doc: DocumentFile): OutputStream? =
        runCatching { context.contentResolver.openOutputStream(doc.uri, "wt") }.getOrNull()

    override fun write(path: String, source: File): Boolean = runCatching {
        val doc = resolve(path, createDirs = true) ?: return false
        source.inputStream().use { input ->
            openOutput(doc)?.use { output -> input.copyTo(output, 128 * 1024) } ?: return false
        }
        doc.length() > 0
    }.getOrDefault(false)

    override fun writeBytes(path: String, bytes: ByteArray): Boolean = runCatching {
        val doc = resolve(path, createDirs = true) ?: return false
        openOutput(doc)?.use { it.write(bytes) } ?: return false
        true
    }.getOrDefault(false)

    override fun exists(path: String): Boolean = resolve(path, createDirs = false)?.isFile == true

    override fun delete(path: String): Boolean = runCatching { resolve(path, createDirs = false)?.delete() == true }.getOrDefault(false)

    override fun listAudio(): List<StoredFile> {
        val out = ArrayList<StoredFile>()
        val rootDir = root() ?: return emptyList()
        fun walk(dir: DocumentFile, prefix: String) {
            val children = runCatching { dir.listFiles() }.getOrNull() ?: return
            for (child in children) {
                val name = child.name ?: continue
                val rel = if (prefix.isEmpty()) name else "$prefix/$name"
                if (child.isDirectory) {
                    walk(child, rel)
                } else if (isAudioName(name)) {
                    out += StoredFile(rel, name, child.length(), child.lastModified())
                }
            }
        }
        walk(rootDir, "")
        return out.sortedBy { it.path }
    }

    override fun uriFor(path: String): String? = resolve(path, createDirs = false)?.takeIf { it.isFile }?.uri?.toString()

    fun openInput(path: String): InputStream? =
        resolve(path, createDirs = false)?.let { runCatching { context.contentResolver.openInputStream(it.uri) }.getOrNull() }
}
