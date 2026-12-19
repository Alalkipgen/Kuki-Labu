package com.kukilabu.data.pack

import java.io.ByteArrayOutputStream
import java.security.SecureRandom
import java.util.zip.GZIPOutputStream
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/** The layout of tool/PackSeal.java seal, for tests that need packs the tool would refuse to write. */
object TestSeal {
    /** The key of the committed test vector (bytes 0..31); tests only. */
    val KEY = ByteArray(32) { it.toByte() }

    fun header(keyId: String, dataVersion: Int, contentHash: String, packMode: String) =
        """{"format":2,"keyId":"$keyId","dataVersion":$dataVersion,"contentHash":"$contentHash","packMode":"$packMode"}"""

    fun seal(plain: ByteArray, header: String, key: ByteArray = KEY): ByteArray {
        val gz = ByteArrayOutputStream().also { out -> GZIPOutputStream(out).use { it.write(plain) } }.toByteArray()
        val h = header.toByteArray(Charsets.UTF_8)
        val prefix = "KLP2".toByteArray(Charsets.US_ASCII) + byteArrayOf((h.size shr 8).toByte(), h.size.toByte()) + h
        val nonce = ByteArray(12).also { SecureRandom().nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(128, nonce))
        cipher.updateAAD(prefix)
        return prefix + nonce + cipher.doFinal(gz)
    }
}
