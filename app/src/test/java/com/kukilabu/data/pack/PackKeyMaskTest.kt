package com.kukilabu.data.pack

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The pack key bound to the signing certificate (D-195): the mask is
 * HKDF-SHA256 as pinned by vectors computed outside this code, the key
 * round-trips for the right certificate, and a clone re-signed with
 * another certificate cannot open the pack.
 */
class PackKeyMaskTest {

    private fun hex(s: String) = ByteArray(s.length / 2) { s.substring(it * 2, it * 2 + 2).toInt(16).toByte() }

    @Test
    fun maskMatchesIndependentVectors() {
        // Python hmac/hashlib HKDF, salt = info = "kuki-labu-pack-key/v2".
        assertArrayEquals(
            hex("e59a583c8d981ca478968089b6294b673ff43fbbfbda35b20ba0e6f2c6ee2d45"),
            PackKeyMask.forCertSha256(ByteArray(32) { it.toByte() }),
        )
        assertArrayEquals(
            hex("40d1bb149427e799770df256a65af6e765500b21779fc23c0c268b82a9310ffc"),
            PackKeyMask.forCertSha256(ByteArray(32) { 0xff.toByte() }),
        )
    }

    @Test
    fun keyRoundTripsForItsCertificateOnly() {
        val cert = ByteArray(32) { (it * 7).toByte() }
        val mask = PackKeyMask.forCertSha256(cert)
        val masked = ByteArray(32) { (TestSeal.KEY[it].toInt() xor mask[it].toInt()).toByte() }
        assertArrayEquals(TestSeal.KEY, PackKeyMask.unmask(masked, cert))
        val other = cert.copyOf().also { it[0] = (it[0] + 1).toByte() }
        assertFalse(TestSeal.KEY.contentEquals(PackKeyMask.unmask(masked, other)))
    }

    @Test
    fun aReSignedCloneCannotOpenThePack() {
        val header = TestSeal.header("dev-1", 1, "a".repeat(64), "dev")
        val sealed = TestSeal.seal("""{"dataVersion":1}""".toByteArray(), header)
        val cert = ByteArray(32) { (it * 3).toByte() }
        val mask = PackKeyMask.forCertSha256(cert)
        val masked = ByteArray(32) { (TestSeal.KEY[it].toInt() xor mask[it].toInt()).toByte() }

        val (opened, _) = PackCipher.open(sealed, PackKeyMask.unmask(masked, cert), "dev-1")
        assertEquals("dev-1", opened.keyId)

        val clone = ByteArray(32) { 0x42 }
        assertThrows(PackFormatException::class.java) {
            PackCipher.open(sealed, PackKeyMask.unmask(masked, clone), "dev-1")
        }
    }

    /**
     * The build's PackKeys for this variant opens the pack it sealed when
     * unmasked with the certificate the build bound it to: the Gradle mask
     * and [PackKeyMask] agree, and no plain key is in the generated class.
     */
    @Test
    fun generatedPackKeysOpenThisVariantsPack() {
        val cert = hex(java.io.File(System.getProperty("kukilabu.packCert")!!).readText().trim())
        val sealed = java.io.File(System.getProperty("kukilabu.sealedPack")!!).readBytes()
        val (header, _) = PackCipher.open(sealed, PackKeyMask.unmask(PackKeys.MASKED, cert), PackKeys.KEY_ID)
        assertEquals(PackKeys.KEY_ID, header.keyId)
        assertThrows(PackFormatException::class.java) {
            PackCipher.open(sealed, PackKeys.MASKED.copyOf(), PackKeys.KEY_ID)
        }
    }

    /** hymn-decrypt-key.json beside the pack holds the owner's notice and never the key (D-197). */
    @Test
    fun theNoticeBesideThePackHoldsNoKey() {
        val cert = hex(java.io.File(System.getProperty("kukilabu.packCert")!!).readText().trim())
        val notice = java.io.File(System.getProperty("kukilabu.sealedPack")!!)
            .resolveSibling("hymn-decrypt-key.json").readText()
        assertTrue(notice.contains("Kuki Baptist Convention (KBC)"))
        val key = PackKeyMask.unmask(PackKeys.MASKED, cert)
        val forms = listOf(
            java.util.Base64.getEncoder().encodeToString(key),
            key.joinToString("") { "%02x".format(it) },
        )
        forms.forEach { assertFalse(notice.contains(it, ignoreCase = true)) }
    }
}
