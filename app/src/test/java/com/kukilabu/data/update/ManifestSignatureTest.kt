package com.kukilabu.data.update

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.KeyPairGenerator
import java.security.Signature
import java.security.spec.ECGenParameterSpec
import java.util.Base64

/**
 * manifest-vector.json was signed by tool/PackSeal.java with a throwaway
 * key whose public half is manifest-vector.pub: the app must accept what
 * the tool signs.
 */
class ManifestSignatureTest {
    private fun resource(name: String): ByteArray =
        requireNotNull(javaClass.classLoader?.getResourceAsStream(name)) { "missing test resource $name" }.use { it.readBytes() }

    private val manifest = resource("manifest-vector.json")
    private val signature = String(resource("manifest-vector.json.sig"), Charsets.US_ASCII)
    private val publicKey = String(resource("manifest-vector.pub"), Charsets.US_ASCII)

    @Test
    fun packSealSignatureVerifies() {
        assertTrue(ManifestSignature.verify(manifest, signature, publicKey))
    }

    @Test
    fun changedManifestFails() {
        val changed = manifest.copyOf().also { it[it.size / 2] = (it[it.size / 2].toInt() xor 1).toByte() }
        assertFalse(ManifestSignature.verify(changed, signature, publicKey))
        assertFalse(ManifestSignature.verify(manifest + ' '.code.toByte(), signature, publicKey))
    }

    @Test
    fun otherKeyOrGarbageFails() {
        val gen = KeyPairGenerator.getInstance("EC").apply { initialize(ECGenParameterSpec("secp256r1")) }
        val other = gen.generateKeyPair()
        assertFalse(ManifestSignature.verify(manifest, signature, Base64.getEncoder().encodeToString(other.public.encoded)))
        val otherSig = Signature.getInstance("SHA256withECDSA").run {
            initSign(other.private)
            update(manifest)
            Base64.getEncoder().encodeToString(sign())
        }
        assertFalse(ManifestSignature.verify(manifest, otherSig, publicKey))
        assertFalse(ManifestSignature.verify(manifest, "bm90IGEgc2lnbmF0dXJl", publicKey))
        assertFalse(ManifestSignature.verify(manifest, "%%%", publicKey))
        assertFalse(ManifestSignature.verify(manifest, signature, ""))
        assertFalse(ManifestSignature.verify(manifest, "", publicKey))
    }
}
