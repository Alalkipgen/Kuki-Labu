package com.kukilabu.data.pack

/**
 * The pack key recovered in the native library (D-196): the masked bytes
 * live in `libkukipackkey.so`'s read-only data and the key is recombined
 * off the JVM heap. Without the library, [PackKeyFallback] decides: debug
 * builds and JVM tests recover it in Kotlin; a release build fails closed.
 */
object NativePackKey {
    private val available: Boolean = try {
        System.loadLibrary("kukipackkey")
        true
    } catch (_: UnsatisfiedLinkError) {
        false
    }

    /**
     * `key = masked XOR HKDF(cert)` for a 32-byte certificate digest; throws
     * [PackFormatException] when the key cannot be recovered.
     */
    fun key(certSha256: ByteArray): ByteArray {
        if (certSha256.size != CERT_BYTES) throw PackFormatException("not a SHA-256 certificate digest")
        if (!available) return PackKeyFallback.key(certSha256)
        return keyFromCert(certSha256) ?: throw PackFormatException("the hymn pack key could not be recovered")
    }

    private const val CERT_BYTES = 32

    @JvmStatic
    private external fun keyFromCert(certSha256: ByteArray): ByteArray?
}
