package com.kukilabu.ui.reader

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

/**
 * Chords as a .cho file (domain/ChordSheet's text): shared from the ⋮
 * sheet, and read back from a file the reader picks.
 */
internal object ChordFiles {
    /** The most a picked file may hold; a hymn's chord sheet is a few kilobytes. */
    const val MAX_BYTES = 64 * 1024

    /**
     * Writes [text] to a cache file named [fileName] and opens the share
     * sheet for it. False when the file can't be written (a full disk)
     * or shared; the caller says so instead of the app crashing.
     */
    fun share(context: Context, fileName: String, text: String): Boolean = runCatching {
        val dir = File(context.cacheDir, "shared_chords").apply { mkdirs() }
        // Only the file being shared stays behind.
        dir.listFiles()?.forEach { it.delete() }
        val file = File(dir, fileName).apply { writeText(text) }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, fileName.removeSuffix(".cho"))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, null))
    }.isSuccess

    /** The text of the file at [uri] (UTF-8, a byte-order mark dropped); null when unreadable or too big for a chord sheet. */
    fun read(context: Context, uri: Uri): String? = runCatching {
        context.contentResolver.openInputStream(uri)?.use { input ->
            val buffer = ByteArray(MAX_BYTES + 1)
            var count = 0
            while (count < buffer.size) {
                val read = input.read(buffer, count, buffer.size - count)
                if (read < 0) break
                count += read
            }
            if (count > MAX_BYTES) null else String(buffer, 0, count, Charsets.UTF_8).removePrefix("\uFEFF")
        }
    }.getOrNull()
}
