package com.kukilabu.data.pack

/**
 * The pack key recovered in the native library (D-196): the masked bytes
 * live in `libkukipackkey.so`'s read-only data and the key is recombined
 * off the JVM heap. Falls back to [PackKeyMask] when the library is absent
 * (JVM unit tests), so behaviour is identical, only less exposed.
 */
object NativePackKey {
    private val available: Boolean = try {
        System.loadLibrary("kukipackkey")
        true
    } catch (_: UnsatisfiedLinkError) {
        false
    }

    /** `key = masked XOR HKDF(cert)`, in C when the library is present. */
    fun key(certSha256: ByteArray): ByteArray =
        if (available) keyFromCert(certSha256) else PackKeyMask.unmask(PackKeys.MASKED, certSha256)

    @JvmStatic
    private external fun keyFromCert(certSha256: ByteArray): ByteArray
}
