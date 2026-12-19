package com.kukilabu.data.pack

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.security.GeneralSecurityException
import java.util.zip.GZIPInputStream
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/** A sealed pack that cannot be read: wrong format, wrong key, changed or cut short. */
class PackFormatException(message: String, cause: Throwable? = null) : Exception(message, cause)

/** The plaintext header of a sealed pack; authenticated together with the content. */
@Serializable
data class SealedPackHeader(
    val format: Int,
    val keyId: String,
    val dataVersion: Int,
    val contentHash: String,
    val packMode: String,
)

/**
 * Reads sealed hymn packs, format 2 (see docs/DATA.md; written by
 * tool/PackSeal.java): "KLP2", a big-endian uint16 header length, the
 * JSON header, a 12-byte nonce, then AES-256-GCM of the gzipped pack JSON
 * with everything before the nonce as additional data.
 *
 * The key ships inside the app, so sealing keeps the hymn texts out of
 * plain sight in the APK and in downloaded updates; it is not a secret
 * against someone who takes the app apart. Whether a downloaded pack is
 * genuine is decided by the signed manifest, not by this key.
 */
object PackCipher {
    private val MAGIC = "KLP2".toByteArray(Charsets.US_ASCII)
    private const val NONCE_BYTES = 12
    private const val TAG_BITS = 128
    private const val MAX_HEADER_BYTES = 4096
    private val HEX64 = Regex("[0-9a-f]{64}")
    private val headerJson = Json { ignoreUnknownKeys = true }

    /** Unzipped pack JSON larger than this is refused (the real corpus is about 1 MB). */
    const val MAX_PLAIN_BYTES = 32L * 1024 * 1024

    /** The header alone, without the key: what a pack claims to be. */
    fun header(sealed: ByteArray): SealedPackHeader = parseHeader(sealed, prefixLength(sealed))

    /**
     * Decrypts [sealed] with [key] and returns its header and pack JSON.
     * Throws [PackFormatException] when the pack is not format 2, was
     * sealed for another key id than [keyId], or fails authentication.
     */
    fun open(sealed: ByteArray, key: ByteArray, keyId: String): Pair<SealedPackHeader, String> {
        val prefix = prefixLength(sealed)
        val header = parseHeader(sealed, prefix)
        if (header.keyId != keyId) {
            throw PackFormatException("hymn pack sealed for key ${header.keyId}, this app reads $keyId")
        }
        if (key.size != 32) throw PackFormatException("a pack key is 32 bytes")
        val gz = try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(
                Cipher.DECRYPT_MODE,
                SecretKeySpec(key, "AES"),
                GCMParameterSpec(TAG_BITS, sealed, prefix, NONCE_BYTES),
            )
            cipher.updateAAD(sealed, 0, prefix)
            cipher.doFinal(sealed, prefix + NONCE_BYTES, sealed.size - prefix - NONCE_BYTES)
        } catch (e: GeneralSecurityException) {
            throw PackFormatException("hymn pack failed its integrity check", e)
        }
        return header to gunzip(gz)
    }

    private fun prefixLength(sealed: ByteArray): Int {
        if (sealed.size < 6 || !sealed.copyOfRange(0, 4).contentEquals(MAGIC)) {
            throw PackFormatException("not a format 2 hymn pack")
        }
        val length = ((sealed[4].toInt() and 0xff) shl 8) or (sealed[5].toInt() and 0xff)
        if (length < 2 || length > MAX_HEADER_BYTES || sealed.size < 6 + length + NONCE_BYTES + TAG_BITS / 8) {
            throw PackFormatException("truncated or malformed hymn pack")
        }
        return 6 + length
    }

    private fun parseHeader(sealed: ByteArray, prefix: Int): SealedPackHeader {
        val header = try {
            headerJson.decodeFromString(SealedPackHeader.serializer(), String(sealed, 6, prefix - 6, Charsets.UTF_8))
        } catch (e: IllegalArgumentException) {
            throw PackFormatException("unreadable hymn pack header", e)
        }
        if (header.format != 2 || header.dataVersion < 1 || !HEX64.matches(header.contentHash)) {
            throw PackFormatException("unsupported hymn pack header")
        }
        return header
    }

    private fun gunzip(gz: ByteArray): String {
        val out = ByteArrayOutputStream()
        try {
            GZIPInputStream(ByteArrayInputStream(gz)).use { input ->
                val buffer = ByteArray(64 * 1024)
                var total = 0L
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    total += read
                    if (total > MAX_PLAIN_BYTES) throw PackFormatException("hymn pack is too large")
                    out.write(buffer, 0, read)
                }
            }
        } catch (e: java.io.IOException) {
            throw PackFormatException("hymn pack content is not readable", e)
        }
        return out.toString(Charsets.UTF_8.name())
    }

    /**
     * Opens and parses a sealed pack, and checks the pack inside is the one
     * the header names (same dataVersion, contentHash and packMode).
     */
    fun readPack(sealed: ByteArray, key: ByteArray, keyId: String, json: Json): Pair<SealedPackHeader, HymnPack> {
        val (header, text) = open(sealed, key, keyId)
        val pack = try {
            json.decodeFromString(HymnPack.serializer(), text)
        } catch (e: IllegalArgumentException) {
            throw PackFormatException("hymn pack JSON is not readable", e)
        }
        if (pack.dataVersion != header.dataVersion || pack.contentHash != header.contentHash ||
            pack.packMode != header.packMode
        ) {
            throw PackFormatException("hymn pack content does not match its header")
        }
        return header to pack
    }
}
