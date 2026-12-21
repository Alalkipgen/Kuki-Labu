package com.kukilabu.data.pack

import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * The mask that hides the pack key in the APK, derived from the app's
 * signing certificate (see docs/DECISIONS.md). The build stores
 * `A = key XOR mask` in [PackKeys]; the app reads its own certificate,
 * derives the same `mask`, and recovers `key = A XOR mask`. A clone
 * re-signed with another certificate derives a different mask, so its
 * key is wrong and the sealed pack fails to open.
 *
 * `mask = HKDF-SHA256(salt = INFO, ikm = certSha256, info = INFO)`, taken
 * to 32 bytes. The identical derivation runs in the Gradle build
 * (`GeneratePackKeysTask`), so the two must never drift; it is checked by
 * `PackKeyMaskTest` against a committed vector.
 *
 * Debug builds and JVM tests only (src/debug): a release build carries the
 * masked key and this derivation only in the native library (D-196).
 */
object PackKeyMask {
    /** Domain separation; the build uses the same bytes. */
    private val INFO = "kuki-labu-pack-key/v2".toByteArray(Charsets.US_ASCII)
    private const val KEY_BYTES = 32

    /** The 32-byte mask for a signing certificate's SHA-256 digest. */
    fun forCertSha256(certSha256: ByteArray): ByteArray =
        hkdfSha256(salt = INFO, ikm = certSha256, info = INFO, length = KEY_BYTES)

    /** Recovers the pack key: `key = masked XOR mask(cert)`. */
    fun unmask(masked: ByteArray, certSha256: ByteArray): ByteArray {
        val mask = forCertSha256(certSha256)
        return ByteArray(masked.size) { (masked[it].toInt() xor mask[it % mask.size].toInt()).toByte() }
    }

    private fun hkdfSha256(salt: ByteArray, ikm: ByteArray, info: ByteArray, length: Int): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(salt, "HmacSHA256"))
        val prk = mac.doFinal(ikm)
        val out = ByteArray(length)
        var pos = 0
        var counter = 1
        var t = ByteArray(0)
        while (pos < length) {
            mac.init(SecretKeySpec(prk, "HmacSHA256"))
            mac.update(t)
            mac.update(info)
            mac.update(counter.toByte())
            t = mac.doFinal()
            val n = minOf(t.size, length - pos)
            System.arraycopy(t, 0, out, pos, n)
            pos += n
            counter++
        }
        return out
    }
}
