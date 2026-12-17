package com.kukilabu.ui.settings

import android.content.Context
import android.net.Uri
import com.kukilabu.domain.Backup
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * The backup file (domain/Backup's text) where the reader chose to keep
 * it: written to a document they created, read from one they picked.
 */
internal object BackupFiles {
    /** The most a picked file may hold; the text limit, as UTF-8 bytes of mostly ASCII. */
    const val MAX_BYTES = Backup.MAX_TEXT_CHARS

    /** What reading a picked file gave. */
    sealed interface Read {
        data class Ok(val text: String) : Read
        data object TooLarge : Read
        data object Unreadable : Read
    }

    /** "Kuki-Labu backup 2026-12-17.json" for today, the name offered when saving. */
    fun fileName(now: Date = Date()): String =
        Backup.fileName(SimpleDateFormat("yyyy-MM-dd", Locale.US).format(now))

    /** Writes [text] as UTF-8 over the document at [uri]; false when it could not. */
    fun write(context: Context, uri: Uri, text: String): Boolean = runCatching {
        val out = context.contentResolver.openOutputStream(uri, "wt") ?: return false
        out.use { it.write(text.toByteArray(Charsets.UTF_8)) }
        true
    }.getOrDefault(false)

    /**
     * The text of the file at [uri] (UTF-8), read a piece at a time and
     * given up on past [maxBytes], so a huge file is never held whole.
     */
    fun read(context: Context, uri: Uri, maxBytes: Int = MAX_BYTES): Read = runCatching {
        val input = context.contentResolver.openInputStream(uri) ?: return Read.Unreadable
        input.use {
            val out = ByteArrayOutputStream()
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val read = it.read(buffer)
                if (read < 0) break
                out.write(buffer, 0, read)
                if (out.size() > maxBytes) return Read.TooLarge
            }
            Read.Ok(out.toString(Charsets.UTF_8.name()))
        }
    }.getOrDefault(Read.Unreadable)
}
