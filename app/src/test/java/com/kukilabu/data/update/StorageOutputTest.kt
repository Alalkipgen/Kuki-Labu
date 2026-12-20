package com.kukilabu.data.update

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertThrows
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

/** A download's file tells a full phone (StorageException) from a dropped connection (any other IOException). */
class StorageOutputTest {
    @Test
    fun aFileThatCannotBeOpenedIsAStorageFailure() {
        val dir = Files.createTempDirectory("storage-output").toFile()
        try {
            assertThrows(StorageException::class.java) { StorageOutput(File(dir, "missing/update.apk")) }
            // A folder where the file should be.
            assertThrows(StorageException::class.java) { StorageOutput(dir) }
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun aFullDiskIsAStorageFailure() {
        val full = File("/dev/full") // Linux: every write fails with "No space left on device"
        assumeTrue(full.exists())
        assertThrows(StorageException::class.java) {
            StorageOutput(full).use { it.write(ByteArray(64 * 1024), 0, 64 * 1024) }
        }
    }

    @Test
    fun whatIsWrittenIsSaved() {
        val file = Files.createTempFile("storage-output", ".apk").toFile()
        try {
            StorageOutput(file).use {
                it.write("Amen".toByteArray(), 0, 4)
                it.sync()
            }
            assertArrayEquals("Amen".toByteArray(), file.readBytes())
        } finally {
            file.delete()
        }
    }
}
