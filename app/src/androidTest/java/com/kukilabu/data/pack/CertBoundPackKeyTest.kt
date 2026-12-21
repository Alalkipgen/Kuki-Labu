package com.kukilabu.data.pack

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.serialization.json.Json
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * On a phone (API 24 reads GET_SIGNATURES, API 28+ GET_SIGNING_CERTIFICATES):
 * the app recovers its pack key from its own signing certificate and opens
 * the bundled pack, and a key derived from any other certificate — a
 * re-signed clone — does not open it (D-195).
 */
@RunWith(AndroidJUnit4::class)
class CertBoundPackKeyTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun theAppsOwnCertificateOpensTheBundledPack() {
        val cert = AppSigningCert.sha256(context)
        assertEquals(32, cert.size)
        assertArrayEquals("the digest is stable", cert, AppSigningCert.sha256(context))
        val pack = BundledPack.read(context.assets, json, CertBoundPackKey(context).key())
        assertTrue(pack.books.isNotEmpty())
    }

    @Test
    fun anotherCertificateCannotOpenTheBundledPack() {
        val key = CertBoundPackKey(context).key()
        val cert = AppSigningCert.sha256(context)
        // What the APK stores: the key under this certificate's mask.
        val mask = PackKeyMask.forCertSha256(cert)
        val masked = ByteArray(32) { (key[it].toInt() xor mask[it].toInt()).toByte() }
        val clone = cert.copyOf().also { it[31] = (it[31].toInt() xor 1).toByte() }
        val sealed = context.assets.open(BundledPack.ASSET).use { it.readBytes() }
        assertThrows(PackFormatException::class.java) {
            PackCipher.open(sealed, PackKeyMask.unmask(masked, clone), PackKeys.KEY_ID)
        }
    }
}
