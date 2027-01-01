package com.digitalcookie.djdecks.android

import android.content.Context
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.provider.OpenableColumns
import com.digitalcookie.djdecks.Song
import java.io.File
import java.io.IOException
import kotlin.math.abs

/** The person's own songs: copies kept in the app's private folder, so they stay whatever happens to the originals. */
class Library(private val context: Context) {
    private val folder = File(context.filesDir, "songs").apply {
        mkdirs()
        // copies that were cut short when the app was closed
        listFiles().orEmpty().filter { it.extension == PART }.forEach(File::delete)
    }

    /** Newest first. */
    fun songs(): List<Song> = folder.listFiles().orEmpty().filter { it.extension != PART }
        .sortedWith(compareByDescending<File> { it.lastModified() }.thenBy { it.name })
        .map { Song(it.nameWithoutExtension, 4 + abs(it.name.hashCode() % 3), file = it) }

    /** Copies a picked file in. Picking the same file again changes nothing. */
    fun add(uri: Uri): Song {
        val name = nameOf(uri)
        val part = File(folder, "${System.nanoTime()}.$PART")
        try {
            (context.contentResolver.openInputStream(uri) ?: throw IOException("the file did not open")).use { from ->
                part.outputStream().use { from.copyTo(it) }
            }
            check(isSong(part)) { "no sound in the file" }
            val base = name.substringBeforeLast('.').take(70)
            val kind = name.substringAfterLast('.', "audio").take(8)
            val target = generateSequence(1) { it + 1 }
                .map { File(folder, if (it == 1) "$base.$kind" else "$base $it.$kind") }
                .first { !it.exists() || it.length() == part.length() }
            if (!part.renameTo(target)) throw IOException("the copy could not be kept")
            target.setLastModified(System.currentTimeMillis())
            return songs().first { it.file == target }
        } finally {
            part.delete()
        }
    }

    /** Where a new recording is written until it is finished. */
    fun newRecording() = File(folder, "${System.nanoTime()}.$PART")

    /** Keeps a finished recording as the next MIX. */
    fun keep(recording: File): Song? {
        val target = generateSequence(1) { it + 1 }.map { File(folder, "$MIX$it.m4a") }.first { !it.exists() }
        if (!recording.renameTo(target)) return null
        return songs().firstOrNull { it.file == target }
    }

    fun lastRecording() = songs().firstOrNull { it.title.startsWith(MIX) }

    fun nameOf(uri: Uri): String {
        val name = runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { if (it.moveToFirst()) it.getString(0) else null }
        }.getOrNull() ?: uri.lastPathSegment ?: "song"
        return name.replace('/', '-').trim('.', ' ').ifEmpty { "song" }
    }

    private fun isSong(file: File): Boolean {
        val reader = MediaExtractor()
        return try {
            reader.setDataSource(file.path)
            (0 until reader.trackCount).any { reader.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true }
        } catch (e: IOException) {
            false
        } finally {
            reader.release()
        }
    }

    private companion object { const val PART = "part"; const val MIX = "MIX " }
}
