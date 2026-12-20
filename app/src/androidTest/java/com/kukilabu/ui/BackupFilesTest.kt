package com.kukilabu.ui

import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.kukilabu.domain.Backup
import com.kukilabu.ui.settings.BackupFiles
import java.io.File
import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The backup file where the reader keeps it: written over a document
 * and read back whole; a file past the limit is given up on, a missing
 * one is unreadable, and the offered name carries the date.
 */
@RunWith(AndroidJUnit4::class)
class BackupFilesTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun aBackupWritesOverAFileAndReadsBack() {
        val dir = File(context.cacheDir, "backup-files-test").apply { mkdirs() }
        try {
            val file = File(dir, "b.json").apply { writeText("an older, longer text that the backup replaces") }
            val text = Backup.encode(Backup.Contents(app = Backup.APP, format = Backup.FORMAT, createdAt = 1))
            assertEquals(true, BackupFiles.write(context, Uri.fromFile(file), text))
            assertEquals(BackupFiles.Read.Ok(text), BackupFiles.read(context, Uri.fromFile(file)))
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun aFilePastTheLimitIsGivenUpOnAndAMissingOneIsUnreadable() {
        val dir = File(context.cacheDir, "backup-files-test").apply { mkdirs() }
        try {
            val big = File(dir, "big.json").apply { writeBytes(ByteArray(1_025) { 'a'.code.toByte() }) }
            assertEquals(BackupFiles.Read.TooLarge, BackupFiles.read(context, Uri.fromFile(big), maxBytes = 1_024))
            val fits = File(dir, "fits.json").apply { writeBytes(ByteArray(1_024) { 'a'.code.toByte() }) }
            assertEquals(BackupFiles.Read.Ok("a".repeat(1_024)), BackupFiles.read(context, Uri.fromFile(fits), maxBytes = 1_024))
            assertEquals(BackupFiles.Read.Unreadable, BackupFiles.read(context, Uri.fromFile(File(dir, "missing.json"))))
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun theOfferedNameCarriesTheDate() {
        val day = Calendar.getInstance().apply { set(2026, Calendar.DECEMBER, 17) }.time
        assertEquals("Kuki Labu backup 2026-12-17.json", BackupFiles.fileName(day))
    }
}
