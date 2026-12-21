package com.kukilabu.data.update

import com.kukilabu.data.pack.HymnPack
import com.kukilabu.data.pack.HymnPackMeta
import com.kukilabu.data.pack.PackCipher
import com.kukilabu.data.pack.PackFormatException
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.DataInputStream
import java.io.File
import java.io.FileInputStream
import java.io.IOException

/** The downloaded pack's sidecar: what the startup import needs without opening the pack. */
@Serializable
data class StoredPackMeta(
    val keyId: String,
    val channel: String,
    val dataVersion: Int,
    val contentHash: String,
    val packMode: String,
    val normalization: Map<String, String> = emptyMap(),
    val songCount: Int,
) {
    fun toPackMeta() = HymnPackMeta(dataVersion, contentHash, packMode, normalization, songCount)
}

/**
 * The one downloaded hymn update this phone keeps: the sealed pack and its
 * sidecar in a no-backup directory (a restored backup never carries a pack
 * for another build). Writes go through a temporary file and a rename.
 */
class HymnDataStore(private val dir: File, private val json: Json) {
    private val packFile get() = File(dir, PACK)
    private val metaFile get() = File(dir, META)

    /** Where a download in progress is written; [save] moves it into place. */
    val partFile: File get() = File(dir, PART)

    /**
     * The stored update's sidecar, or null when there is none, it is
     * unreadable, sealed for another key than [keyId], or does not agree
     * with the pack's own header (an interrupted save).
     */
    fun stored(keyId: String): StoredPackMeta? = try {
        if (!packFile.isFile || !metaFile.isFile) {
            null
        } else {
            val meta = json.decodeFromString(StoredPackMeta.serializer(), metaFile.readText())
            val header = PackCipher.header(readHeaderBytes(packFile))
            meta.takeIf {
                it.keyId == keyId && header.keyId == keyId && header.dataVersion == it.dataVersion &&
                    header.contentHash == it.contentHash && header.packMode == it.packMode
            }
        }
    } catch (_: IOException) {
        null
    } catch (_: PackFormatException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    }

    /** Opens and parses the stored pack; throws [PackFormatException] or [IOException] when it cannot. */
    fun read(key: ByteArray, keyId: String): HymnPack =
        PackCipher.readPack(packFile.readBytes(), key, keyId, json).second

    /** True when a stored update (or part of one) is on the phone. */
    fun hasFiles(): Boolean = packFile.exists() || metaFile.exists()

    /** Moves the verified download [part] into place with its sidecar [meta]. */
    fun save(part: File, meta: StoredPackMeta) {
        dir.mkdirs()
        val metaTmp = File(dir, "$META.tmp")
        metaTmp.writeText(json.encodeToString(StoredPackMeta.serializer(), meta))
        if (!part.renameTo(packFile)) throw IOException("could not store the hymn update")
        if (!metaTmp.renameTo(metaFile)) throw IOException("could not store the hymn update's details")
    }

    /** Deletes the stored update; a download in progress keeps its part-file (it deletes that itself). */
    fun clear() {
        listOf(packFile, metaFile, File(dir, "$META.tmp")).forEach { it.delete() }
    }

    /**
     * The startup import's choice of hymn data. When the stored update is
     * strictly newer than the bundled pack ([bundledDataVersion]), runs
     * [useStored] with its sidecar and a reader for the pack; if that
     * throws (the update no longer opens or imports), the update is
     * deleted, [onDropped] told, and [useBundled] runs instead. A stored
     * update that is not newer, or unreadable, is deleted first.
     * [packKey] returns a fresh key copy on each call; it is wiped after use.
     */
    suspend fun <T> importNewest(
        keyId: String,
        packKey: () -> ByteArray,
        bundledDataVersion: Int?,
        useStored: suspend (meta: StoredPackMeta, readPack: () -> HymnPack) -> T,
        useBundled: suspend () -> T,
        onDropped: (Exception) -> Unit = {},
    ): T {
        val stored = stored(keyId)
        if (stored != null && prefersStored(bundledDataVersion, stored.dataVersion)) {
            try {
                return useStored(stored) {
                    val key = packKey()
                    try {
                        read(key, keyId)
                    } finally {
                        key.fill(0)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onDropped(e)
                clear()
            }
        } else if (hasFiles()) {
            clear()
        }
        return useBundled()
    }

    /** Just the magic, length and header of a sealed pack, enough for [PackCipher.header]. */
    private fun readHeaderBytes(file: File): ByteArray = DataInputStream(FileInputStream(file)).use { input ->
        val start = ByteArray(6)
        input.readFully(start)
        val length = ((start[4].toInt() and 0xff) shl 8) or (start[5].toInt() and 0xff)
        if (length > 4096) throw PackFormatException("malformed hymn pack header")
        val rest = ByteArray(length + 28) // header, nonce and tag: what PackCipher checks is there
        input.readFully(rest)
        start + rest
    }

    companion object {
        const val PACK = "hymns-pack.klp"
        const val META = "hymns-pack.meta.json"
        const val PART = "download.part"

        /**
         * Whether the startup import takes the stored update over the
         * bundled pack: only when it is strictly newer. An app update that
         * bundles the same or newer data wins, and the stored copy goes.
         */
        fun prefersStored(bundledDataVersion: Int?, storedDataVersion: Int): Boolean =
            storedDataVersion > (bundledDataVersion ?: 0)
    }
}
