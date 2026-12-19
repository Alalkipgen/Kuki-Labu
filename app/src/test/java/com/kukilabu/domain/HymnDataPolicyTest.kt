package com.kukilabu.domain

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HymnDataPolicyTest {
    private val hash = "ab".repeat(32)
    private val prod = HymnDataManifest(
        schema = 1, channel = "prod", packFormat = 2, keyId = "prod-1", dataVersion = 3, contentHash = hash,
        packMode = "release", songCount = 10, books = listOf(HymnDataBook("houbungla", "Houbungla", 10)),
        tag = "data-v3", file = "hymns-v3-abababab.klp", size = 2048, sha256 = "cd".repeat(32),
    )
    private val staging = prod.copy(channel = "staging", keyId = "test-1", packMode = "dev", tag = "staging")

    private fun check(m: HymnDataManifest, channel: String = m.channel, keyId: String = m.keyId, installed: Int = 2, hash: String? = null, app: Long = 100) =
        HymnDataPolicy.check(m, channel, keyId, installed, hash, app)

    @Test
    fun channelUrls() {
        assertEquals("https://github.com/Alalkipgen/Kuki-Labu-hymns/releases/latest/download/manifest.json", HymnDataPolicy.manifestUrl("prod"))
        assertEquals("https://github.com/Alalkipgen/Kuki-Labu-hymns/releases/download/staging/manifest.json.sig", HymnDataPolicy.signatureUrl("staging"))
        assertNull(HymnDataPolicy.manifestUrl("dev"))
    }

    @Test
    fun newerDataIsAvailableAtItsReleaseUrl() {
        assertEquals(
            ManifestVerdict.Available(prod, "https://github.com/Alalkipgen/Kuki-Labu-hymns/releases/download/data-v3/hymns-v3-abababab.klp"),
            check(prod),
        )
        val s = check(staging)
        assertTrue(s is ManifestVerdict.Available && s.packUrl.endsWith("/download/staging/hymns-v3-abababab.klp"))
    }

    @Test
    fun sameOrOlderDataIsUpToDate() {
        assertEquals(ManifestVerdict.UpToDate, check(prod, installed = 3))
        assertEquals(ManifestVerdict.UpToDate, check(prod, installed = 9))
        assertEquals(ManifestVerdict.UpToDate, check(prod, installed = 1, hash = hash))
    }

    @Test
    fun tooOldAppNeedsAnAppUpdate() {
        assertEquals(ManifestVerdict.NeedsAppUpdate(prod.copy(minAppVersionCode = 200)), check(prod.copy(minAppVersionCode = 200)))
    }

    @Test
    fun manifestsNotForThisBuildAreInvalid() {
        val bad = listOf(
            prod.copy(schema = 2),
            prod.copy(packFormat = 3),
            prod.copy(keyId = "Prod 1"),
            prod.copy(contentHash = "AB".repeat(32)),
            prod.copy(sha256 = "short"),
            prod.copy(packMode = "beta"),
            prod.copy(packMode = "dev"), // production updates carry settled books only
            prod.copy(tag = "staging"),
            prod.copy(tag = "data-v4"),
            prod.copy(tag = "v1.0.0"),
            prod.copy(file = "../hymns-v3-abababab.klp"),
            prod.copy(file = "hymns-v3-cdcdcdcd.klp"),
            prod.copy(file = "hymns-v2-abababab.klp"),
            prod.copy(size = 0),
            prod.copy(size = HymnDataPolicy.MAX_PACK_BYTES + 1),
            prod.copy(songCount = 0),
            prod.copy(books = emptyList()),
            prod.copy(books = listOf(HymnDataBook("a b", "A", 1))),
            prod.copy(books = listOf(HymnDataBook("a", "A", 1), HymnDataBook("a", "A", 1))),
            staging.copy(tag = "data-v3"),
        )
        bad.forEach { m -> assertTrue("$m", check(m) is ManifestVerdict.Invalid) }
        assertTrue(check(prod, channel = "staging") is ManifestVerdict.Invalid)
        assertTrue(check(prod, keyId = "test-1") is ManifestVerdict.Invalid)
    }

    @Test
    fun parseReadsAManifestAndRefusesOtherJson() {
        val json = Json { ignoreUnknownKeys = true }
        val text = json.encodeToString(HymnDataManifest.serializer(), prod)
        assertEquals(prod, HymnDataPolicy.parse(text, json))
        assertNull(HymnDataPolicy.parse("""{"schema":1}""", json))
        assertNull(HymnDataPolicy.parse("not json", json))
    }

    @Test
    fun packMustMatchItsManifest() {
        val books = listOf("houbungla" to 10)
        assertNull(HymnDataPolicy.packProblem(prod, books, listOf("public-domain"), 10))
        assertTrue(HymnDataPolicy.packProblem(prod, listOf("ladeilhen" to 10), listOf("permission"), 10) != null)
        assertTrue(HymnDataPolicy.packProblem(prod, listOf("houbungla" to 9), listOf("permission"), 10) != null)
        assertTrue(HymnDataPolicy.packProblem(prod, books, listOf("permission"), 11) != null)
        // The release rule, again on the phone: a production pack with an unsettled book is refused.
        assertTrue(HymnDataPolicy.packProblem(prod, books, listOf("unsettled"), 10) != null)
        // A book published by the owner's decision, with credit, is settled too.
        assertNull(HymnDataPolicy.packProblem(prod, books, listOf("owner-decision"), 10))
        assertNull(HymnDataPolicy.packProblem(staging, books, listOf("unsettled"), 10))
    }
}
