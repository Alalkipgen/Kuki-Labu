package com.kukilabu.data.update

import java.io.Closeable
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

/** Saving a download on the phone failed (most often a full disk), not the connection. */
class StorageException(cause: IOException) : IOException(cause)

/**
 * The file a download is saved to. Opening, writing and syncing it
 * fail with [StorageException], so the sheets can tell a full phone
 * from a dropped connection.
 */
internal class StorageOutput(target: File) : Closeable {
    private val out = saving { FileOutputStream(target) }

    fun write(buffer: ByteArray, offset: Int, length: Int) = saving { out.write(buffer, offset, length) }

    /** Flushes the file to the disk before it is checked and used. */
    fun sync() = saving { out.fd.sync() }

    override fun close() = saving { out.close() }

    private inline fun <T> saving(block: () -> T): T =
        try {
            block()
        } catch (e: IOException) {
            throw StorageException(e)
        }
}
