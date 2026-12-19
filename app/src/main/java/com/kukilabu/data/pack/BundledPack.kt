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

    /** Opens and parses the bundled pack with this build's key; throws [PackFormatException] when it cannot. */
    fun read(assets: AssetManager, json: Json): HymnPack {
        val sealed = assets.open(ASSET).use { it.readBytes() }
        return PackCipher.readPack(sealed, PackKeys.key(), PackKeys.KEY_ID, json).second
    }
}
