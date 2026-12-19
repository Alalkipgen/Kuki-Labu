package com.kukilabu.data.pack

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.security.SecureRandom
import java.util.zip.GZIPOutputStream
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * The app's reader of sealed packs. pack-vector.klp was written by
 * tool/PackSeal.java (see tool/test_pack_seal.py) from pack-vector.json
 * with a published test key, so this test fails when the tool and the app
 * stop agreeing on the format.
 */
class PackCipherTest {
    private val json = Json { ignoreUnknownKeys = true }
    private val vectorKey = ByteArray(32) { it.toByte() }
    private val vector = resource("pack-vector.klp")
    private val vectorJson = String(resource("pack-vector.json"), Charsets.UTF_8)

    private fun resource(name: String): ByteArray =
        requireNotNull(javaClass.classLoader?.getResourceAsStream(name)) { "missing test resource $name" }
            .use { it.readBytes() }

    @Test
    fun vectorFromPackSealOpens() {
        val (header, text) = PackCipher.open(vector, vectorKey, "vector-1")
        assertEquals(vectorJson, text)
        assertEquals(SealedPackHeader(2, "vector-1", 3, VECTOR_HASH, "release"), header)
        val (_, pack) = PackCipher.readPack(vector, vectorKey, "vector-1", json)
        assertEquals(listOf("vector"), pack.books.map { it.id })
        assertEquals("Pathen ka phat e, ṭhu ₗ ♭", pack.songs.single().firstLine)
    }

    @Test
    fun headerReadsWithoutTheKey() {
        assertEquals(SealedPackHeader(2, "vector-1", 3, VECTOR_HASH, "release"), PackCipher.header(vector))
    }

    @Test
    fun sealedBytesDoNotShowTheText() {
        assertFalse(String(vector, Charsets.ISO_8859_1).contains("Pathen"))
    }

    @Test
    fun wrongKeyOrKeyIdIsRefused() {
        assertThrows(PackFormatException::class.java) { PackCipher.open(vector, ByteArray(32), "vector-1") }
        assertThrows(PackFormatException::class.java) { PackCipher.open(vector, vectorKey, "prod-1") }
        assertThrows(PackFormatException::class.java) { PackCipher.open(vector, ByteArray(16), "vector-1") }
    }

    @Test
    fun everyChangedByteIsRefused() {
        val headerLength = ((vector[4].toInt() and 0xff) shl 8) or (vector[5].toInt() and 0xff)
        val nonceAt = 6 + headerLength
        // A changed header byte may also break the header JSON; either way the pack is refused.
        for (at in listOf(0, 5, 6 + headerLength / 2, nonceAt + 3, nonceAt + 14, vector.size - 1)) {
            val bad = vector.copyOf().also { it[at] = (it[at].toInt() xor 1).toByte() }
            assertThrows("byte $at", PackFormatException::class.java) { PackCipher.open(bad, vectorKey, "vector-1") }
        }
    }

    @Test
    fun truncatedPackIsRefused() {
        for (cut in listOf(0, 3, 6, 40, vector.size - 1)) {
            assertThrows("cut $cut", PackFormatException::class.java) {
                PackCipher.open(vector.copyOf(cut), vectorKey, "vector-1")
            }
        }
    }

    @Test
    fun headerThatDoesNotMatchThePackIsRefused() {
        val other = seal(vectorJson.toByteArray(), dataVersion = 4)
        PackCipher.open(other, vectorKey, "vector-1")
        assertThrows(PackFormatException::class.java) { PackCipher.readPack(other, vectorKey, "vector-1", json) }
    }

    @Test
    fun unsupportedHeaderIsRefused() {
        val badFormat = seal(vectorJson.toByteArray(), header = """{"format":3,"keyId":"vector-1","dataVersion":3,"contentHash":"$VECTOR_HASH","packMode":"release"}""")
        assertThrows(PackFormatException::class.java) { PackCipher.header(badFormat) }
        val badHash = seal(vectorJson.toByteArray(), header = """{"format":2,"keyId":"vector-1","dataVersion":3,"contentHash":"XYZ","packMode":"release"}""")
        assertThrows(PackFormatException::class.java) { PackCipher.header(badHash) }
    }

    @Test
    fun oversizedContentIsRefused() {
        // Compresses to a few dozen KB, unzips past the limit.
        val huge = ByteArray((PackCipher.MAX_PLAIN_BYTES + 1).toInt())
        assertThrows(PackFormatException::class.java) { PackCipher.open(seal(huge), vectorKey, "vector-1") }
    }

    /** The same layout as tool/PackSeal.java seal, for cases the tool refuses to write. */
    private fun seal(
        plain: ByteArray,
        dataVersion: Int = 3,
        header: String = """{"format":2,"keyId":"vector-1","dataVersion":$dataVersion,"contentHash":"$VECTOR_HASH","packMode":"release"}""",
    ): ByteArray {
        val gz = ByteArrayOutputStream().also { out -> GZIPOutputStream(out).use { it.write(plain) } }.toByteArray()
        val h = header.toByteArray(Charsets.UTF_8)
        val prefix = "KLP2".toByteArray(Charsets.US_ASCII) + byteArrayOf((h.size shr 8).toByte(), h.size.toByte()) + h
        val nonce = ByteArray(12).also { SecureRandom().nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(vectorKey, "AES"), GCMParameterSpec(128, nonce))
        cipher.updateAAD(prefix)
        return prefix + nonce + cipher.doFinal(gz)
    }

    private companion object {
        const val VECTOR_HASH = "5e1f0c2a9b8d7e6f5a4b3c2d1e0f9a8b7c6d5e4f3a2b1c0d9e8f7a6b5c4d3e2f"
    }
}
