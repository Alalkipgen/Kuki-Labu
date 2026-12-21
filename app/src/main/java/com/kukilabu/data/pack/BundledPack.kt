package com.kukilabu.data.pack

import android.content.res.AssetManager
import kotlinx.serialization.json.Json

/**
 * The hymn pack inside the APK, built per variant by the pack<Variant>Hymns
 * Gradle tasks: the sealed pack and its plain sidecar (see docs/DATA.md).
 */
object BundledPack {
    const val ASSET = "hymns-pack.klp"
    const val META_ASSET = "hymns-pack.meta.json"

    /**
     * Opens and parses the bundled pack with [key] (this build's pack key,
     * from [CertBoundPackKey]); throws [PackFormatException] when it cannot.
     * The key is wiped afterwards.
     */
    fun read(assets: AssetManager, json: Json, key: ByteArray): HymnPack {
        val sealed = assets.open(ASSET).use { it.readBytes() }
        try {
            return PackCipher.readPack(sealed, key, PackKeys.KEY_ID, json).second
        } finally {
            key.fill(0)
        }
    }
}
