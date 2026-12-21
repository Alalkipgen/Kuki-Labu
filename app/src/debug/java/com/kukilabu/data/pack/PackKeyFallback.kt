package com.kukilabu.data.pack

/**
 * Debug builds and JVM unit tests: without the native library, recover the
 * key in Kotlin from this variant's [PackKeys.MASKED] (D-196). Release
 * builds have neither (src/release/.../PackKeyFallback.kt).
 */
internal object PackKeyFallback {
    fun key(certSha256: ByteArray): ByteArray = PackKeyMask.unmask(PackKeys.MASKED, certSha256)
}
