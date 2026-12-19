package com.kukilabu.data.update

import java.security.GeneralSecurityException
import java.security.KeyFactory
import java.security.Signature
import java.security.spec.X509EncodedKeySpec
import kotlin.io.encoding.Base64

/**
 * Checks a hymn update manifest's signature: ECDSA P-256 with SHA-256 over
 * the manifest's exact bytes, base64 in manifest.json.sig, against the
 * channel's public key (X.509, base64; tool/keys/, built into PackKeys).
 * Written by `java tool/PackSeal.java sign`.
 */
object ManifestSignature {
    fun verify(data: ByteArray, signatureText: String, publicKeyBase64: String): Boolean = try {
        val key = KeyFactory.getInstance("EC").generatePublic(X509EncodedKeySpec(decode(publicKeyBase64)))
        Signature.getInstance("SHA256withECDSA").run {
            initVerify(key)
            update(data)
            verify(decode(signatureText))
        }
    } catch (_: GeneralSecurityException) {
        false
    } catch (_: IllegalArgumentException) {
        false
    }

    private fun decode(text: String): ByteArray = Base64.Default.decode(text.filterNot { it.isWhitespace() })
}
