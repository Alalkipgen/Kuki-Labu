package com.kukilabu.data.pack

/**
 * Release builds fail closed (D-196): the masked key and its derivation
 * live only in `libkukipackkey.so`, so without the library there is no key
 * and the hymn pack stays shut. The startup import reports the error.
 */
internal object PackKeyFallback {
    fun key(@Suppress("UNUSED_PARAMETER") certSha256: ByteArray): ByteArray =
        throw PackFormatException("the hymn pack key library did not load")
}
