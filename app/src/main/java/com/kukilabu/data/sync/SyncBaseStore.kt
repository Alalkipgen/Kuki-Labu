package com.kukilabu.data.sync

import com.kukilabu.domain.SyncFile
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * The base of each account's syncs: the copy this phone and Drive last
 * agreed on, with the Drive file and version it was, so an unchanged
 * file need not be downloaded again. One file per account, in a folder
 * Android backup leaves out; kept after signing out, so signing back in
 * still knows what was removed meanwhile. A missing or damaged one reads
 * as none, and the next sync then only adds up.
 */
class SyncBaseStore(private val dir: File) {

    @Serializable
    data class Base(val fileId: String, val version: Long, val contents: SyncFile.Contents)

    suspend fun read(permissionId: String): Base? = withContext(Dispatchers.IO) {
        val file = fileFor(permissionId)
        try {
            if (file.isFile) json.decodeFromString(Base.serializer(), file.readText()) else null
        } catch (e: IOException) {
            null
        } catch (e: IllegalArgumentException) {
            null
        }
    }

    suspend fun save(permissionId: String, base: Base) = withContext(Dispatchers.IO) {
        dir.mkdirs()
        val file = fileFor(permissionId)
        val temp = File(dir, file.name + ".tmp")
        temp.writeText(json.encodeToString(Base.serializer(), base))
        if (!temp.renameTo(file)) {
            file.delete()
            if (!temp.renameTo(file)) throw IOException("could not save the sync base")
        }
    }

    suspend fun clear(permissionId: String) {
        withContext(Dispatchers.IO) { fileFor(permissionId).delete() }
    }

    private fun fileFor(permissionId: String) =
        File(dir, "base-" + permissionId.replace(Regex("[^A-Za-z0-9_-]"), "_") + ".json")

    private companion object {
        val json = Json { ignoreUnknownKeys = true }
    }
}
