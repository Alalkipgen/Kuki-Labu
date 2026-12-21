package com.kukilabu.data.update

import com.kukilabu.data.pack.HymnPack
import com.kukilabu.data.pack.PackBook
import com.kukilabu.data.pack.PackEntry
import com.kukilabu.data.pack.PackSong
import com.kukilabu.data.pack.PackWork
import com.kukilabu.data.pack.TestSeal
import com.kukilabu.domain.HymnDataBook
import com.kukilabu.domain.HymnDataManifest
import com.kukilabu.domain.HymnDataPolicy
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.Signature
import java.security.spec.ECGenParameterSpec
import java.util.Base64

/** The hymn updater against a fake GitHub: signature, policy, download checks, and the store. */
class HymnDataUpdaterTest {
    private val json = Json { ignoreUnknownKeys = true }
    private val dir: File = Files.createTempDirectory("hymn-data").toFile()
    private val store = HymnDataStore(dir, json)
    private val signing = KeyPairGenerator.getInstance("EC").apply { initialize(ECGenParameterSpec("secp256r1")) }
        .generateKeyPair()
    private val publicKey = Base64.getEncoder().encodeToString(signing.public.encoded)
    private val hash = "5e".repeat(32)

    @After
    fun cleanUp() {
        dir.deleteRecursively()
    }

    private fun pack(rights: String = "unsettled", dataVersion: Int = 2, songs: Int = 2) = HymnPack(
        dataVersion = dataVersion,
        contentHash = hash,
        packMode = "dev",
        normalization = mapOf("ṭ" to "t"),
        books = listOf(PackBook("houbungla", "Houbungla", rightsStatus = rights, entries = (1..songs).map { PackEntry(it, "t$it") })),
        songs = (1..songs).map {
            PackSong(id = "t$it", work = PackWork("Hymn $it"), language = "thadou", title = "Hymn $it", firstLine = "Line $it", verses = listOf(listOf("Line $it")), source = "test")
        },
    )

    private fun sealed(p: HymnPack, keyId: String = "test-1", headerVersion: Int = p.dataVersion) = TestSeal.seal(
        json.encodeToString(HymnPack.serializer(), p).toByteArray(),
        TestSeal.header(keyId, headerVersion, hash, "dev"),
    )

    private fun sha256(bytes: ByteArray) = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    private fun manifestFor(packBytes: ByteArray, p: HymnPack = pack(), channel: String = "staging") = HymnDataManifest(
        schema = 1, channel = channel, packFormat = 2, keyId = if (channel == "staging") "test-1" else "prod-1",
        dataVersion = p.dataVersion, contentHash = hash, packMode = p.packMode!!, songCount = p.songs.size,
        books = p.books.map { HymnDataBook(it.id, it.title, it.entries.size) },
        tag = if (channel == "staging") "staging" else "data-v${p.dataVersion}",
        file = "hymns-v${p.dataVersion}-${hash.take(8)}.klp", size = packBytes.size.toLong(), sha256 = sha256(packBytes),
    )

    private fun sign(bytes: ByteArray) = Signature.getInstance("SHA256withECDSA").run {
        initSign(signing.private)
        update(bytes)
        Base64.getEncoder().encodeToString(sign()).toByteArray()
    }

    /** A fake GitHub: URL → bytes, or an exception to throw. */
    private class FakeGitHub(val files: MutableMap<String, Any> = mutableMapOf()) : HymnDataFetcher {
        val requested = mutableListOf<String>()
        override fun fetchBytes(url: String, maxBytes: Long): ByteArray {
            requested += url
            return when (val f = files[url] ?: throw HttpStatusException(404, "not found")) {
                is ByteArray -> if (f.size > maxBytes) throw ResponseTooLargeException("too large") else f
                is Exception -> throw f
                else -> error("bad fake")
            }
        }

        override suspend fun download(url: String, target: File, size: Long, onProgress: (Int) -> Unit): String {
            requested += url
            val bytes = when (val f = files[url] ?: throw HttpStatusException(404, "not found")) {
                is ByteArray -> f
                is Exception -> throw f
                else -> error("bad fake")
            }
            if (bytes.size.toLong() != size) throw DownloadSizeException("size")
            target.writeBytes(bytes)
            onProgress(100)
            return MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
        }
    }

    private fun updater(fake: FakeGitHub, channel: String = "staging", keyId: String = "test-1", key: String = publicKey) =
        HymnDataUpdater(store, fake, json, channel, keyId, { TestSeal.KEY.copyOf() }, key)

    /** Publishes [m] (signed unless [signature] is given) and [packBytes] on the fake. */
    private fun publish(fake: FakeGitHub, m: HymnDataManifest, packBytes: ByteArray, signature: ByteArray? = null, channel: String = m.channel) {
        val text = json.encodeToString(HymnDataManifest.serializer(), m).toByteArray()
        fake.files[HymnDataPolicy.manifestUrl(channel)!!] = text
        fake.files[HymnDataPolicy.signatureUrl(channel)!!] = signature ?: sign(text)
        fake.files["https://github.com/${HymnDataPolicy.REPO}/releases/download/${m.tag}/${m.file}"] = packBytes
    }

    private fun check(u: HymnDataUpdater, installed: Int = 1) = runBlocking { u.check(installed, null, 100) }

    @Test
    fun debugBuildsGetNoUpdatesAndNeverTouchTheNetwork() {
        val fake = FakeGitHub()
        assertEquals(HymnDataCheck.Unavailable, check(updater(fake, channel = "dev")))
        assertEquals(HymnDataCheck.Unavailable, check(updater(fake, key = "")))
        assertTrue(fake.requested.isEmpty())
    }

    @Test
    fun signedNewerUpdateDownloadsVerifiesAndStores() = runBlocking {
        val p = pack()
        val bytes = sealed(p)
        val m = manifestFor(bytes, p)
        val fake = FakeGitHub().also { publish(it, m, bytes) }
        val u = updater(fake)
        val available = u.check(1, null, 100) as HymnDataCheck.Available
        assertEquals(m, available.manifest)
        val ready = u.download(available.manifest, available.packUrl) {} as HymnDataDownload.Ready
        assertEquals(p, ready.update.pack)
        assertEquals(2, ready.update.meta.dataVersion)
        assertEquals(mapOf("ṭ" to "t"), ready.update.meta.normalization)
        assertTrue(ready.update.part.isFile)

        store.save(ready.update.part, ready.update.meta)
        assertFalse(ready.update.part.exists())
        assertEquals(ready.update.meta, store.stored("test-1"))
        assertNull(store.stored("prod-1"))
        assertEquals(p, store.read(TestSeal.KEY, "test-1"))
        assertEquals(HymnDataCheck.UpToDate, u.check(2, hash, 100))
    }

    @Test
    fun sameVersionOrNoReleaseIsUpToDate() {
        val p = pack()
        val bytes = sealed(p)
        val fake = FakeGitHub().also { publish(it, manifestFor(bytes, p), bytes) }
        assertEquals(HymnDataCheck.UpToDate, check(updater(fake), installed = 2))
        assertEquals(HymnDataCheck.UpToDate, check(updater(FakeGitHub())))
    }

    @Test
    fun unsignedOrWronglySignedManifestIsRefused() {
        val p = pack()
        val bytes = sealed(p)
        val m = manifestFor(bytes, p)
        val fake = FakeGitHub().also { publish(it, m, bytes, signature = "AAAA".toByteArray()) }
        assertEquals(HymnDataProblem.NOT_SIGNED, (check(updater(fake)) as HymnDataCheck.Refused).problem)
        val other = KeyPairGenerator.getInstance("EC").apply { initialize(ECGenParameterSpec("secp256r1")) }.generateKeyPair()
        publish(fake, m, bytes)
        val otherKey = Base64.getEncoder().encodeToString(other.public.encoded)
        assertEquals(HymnDataProblem.NOT_SIGNED, (check(updater(fake, key = otherKey)) as HymnDataCheck.Refused).problem)
        assertTrue(fake.requested.none { it.endsWith(".klp") })
    }

    @Test
    fun missingSignatureIsRefused() {
        val p = pack()
        val bytes = sealed(p)
        val fake = FakeGitHub().also { publish(it, manifestFor(bytes, p), bytes) }
        fake.files.remove(HymnDataPolicy.signatureUrl("staging")!!)
        val refused = check(updater(fake)) as HymnDataCheck.Refused
        assertEquals(HymnDataProblem.NOT_SIGNED, refused.problem)
        assertTrue(fake.requested.none { it.endsWith(".klp") })
        // Any other failure fetching the signature stays an error.
        fake.files[HymnDataPolicy.signatureUrl("staging")!!] = HttpStatusException(503, "GitHub is down")
        assertEquals(HymnDataCheck.Error("GitHub is down"), check(updater(fake)))
    }

    @Test
    fun signedManifestForAnotherChannelOrKeyIsRefused() {
        val p = pack()
        val bytes = sealed(p)
        val fake = FakeGitHub()
        // A production manifest served where the staging one should be.
        publish(fake, manifestFor(bytes, p, channel = "prod").copy(packMode = "release"), bytes, channel = "staging")
        assertEquals(HymnDataProblem.INVALID, (check(updater(fake)) as HymnDataCheck.Refused).problem)
        publish(fake, manifestFor(bytes, p), bytes)
        assertEquals(HymnDataProblem.INVALID, (check(updater(fake, keyId = "test-2")) as HymnDataCheck.Refused).problem)
    }

    @Test
    fun networkFailuresAreOfflineOrErrors() {
        val fake = FakeGitHub()
        fake.files[HymnDataPolicy.manifestUrl("staging")!!] = IOException("no route")
        assertEquals(HymnDataCheck.Offline, check(updater(fake)))
        fake.files[HymnDataPolicy.manifestUrl("staging")!!] = HttpStatusException(503, "GitHub is down")
        assertEquals(HymnDataCheck.Error("GitHub is down"), check(updater(fake)))
        fake.files[HymnDataPolicy.manifestUrl("staging")!!] = ByteArray((HymnDataPolicy.MAX_MANIFEST_BYTES + 1).toInt())
        assertTrue(check(updater(fake)) is HymnDataCheck.Error)
    }

    @Test
    fun tamperedOrMismatchedPacksAreRefusedAndDeleted() = runBlocking {
        val p = pack()
        val good = sealed(p)
        val cases = mapOf(
            "changed byte" to good.copyOf().also { it[it.size - 3] = (it[it.size - 3].toInt() xor 1).toByte() },
            "header names another version" to sealed(p, headerVersion = 3),
            "sealed for another key id" to sealed(p, keyId = "prod-1"),
            "fewer hymns than listed" to sealed(pack(songs = 1)),
        )
        for ((name, bytes) in cases) {
            // The manifest is honest about the bytes' size and digest; the pack itself is wrong.
            val m = manifestFor(bytes, p)
            val fake = FakeGitHub().also { publish(it, m, bytes) }
            val u = updater(fake)
            val available = u.check(1, null, 100) as HymnDataCheck.Available
            val result = u.download(available.manifest, available.packUrl) {}
            assertEquals(name, HymnDataProblem.CORRUPTED, (result as HymnDataDownload.Refused).problem)
            assertFalse(name, store.partFile.exists())
        }
        // A digest that does not match the manifest.
        val m = manifestFor(good, p).copy(sha256 = "00".repeat(32))
        val fake = FakeGitHub().also { publish(it, m, good) }
        val result = updater(fake).download(m, "https://github.com/${HymnDataPolicy.REPO}/releases/download/staging/${m.file}") {}
        assertEquals(HymnDataProblem.CORRUPTED, (result as HymnDataDownload.Refused).problem)
        assertFalse(store.partFile.exists())
    }

    @Test
    fun productionPackWithAnUnsettledBookIsRefused() = runBlocking {
        val p = pack(rights = "unsettled").copy(packMode = "release")
        val bytes = TestSeal.seal(json.encodeToString(HymnPack.serializer(), p).toByteArray(), TestSeal.header("prod-1", 2, hash, "release"))
        val m = manifestFor(bytes, p, channel = "prod")
        val fake = FakeGitHub().also { publish(it, m, bytes) }
        val u = updater(fake, channel = "prod", keyId = "prod-1")
        val available = u.check(1, null, 100) as HymnDataCheck.Available
        val result = u.download(available.manifest, available.packUrl) {}
        assertEquals(HymnDataProblem.CORRUPTED, (result as HymnDataDownload.Refused).problem)
    }

    @Test
    fun interruptedDownloadIsOfflineAndDeleted() = runBlocking {
        val p = pack()
        val bytes = sealed(p)
        val m = manifestFor(bytes, p)
        val fake = FakeGitHub().also { publish(it, m, bytes) }
        val url = "https://github.com/${HymnDataPolicy.REPO}/releases/download/staging/${m.file}"
        fake.files[url] = IOException("connection reset")
        assertEquals(HymnDataDownload.Offline, updater(fake).download(m, url) {})
        assertFalse(store.partFile.exists())
    }

    @Test
    fun storeDropsAnUpdateWhoseSidecarDisagreesWithThePack() = runBlocking {
        val p = pack()
        val bytes = sealed(p)
        val m = manifestFor(bytes, p)
        val fake = FakeGitHub().also { publish(it, m, bytes) }
        val u = updater(fake)
        val available = u.check(1, null, 100) as HymnDataCheck.Available
        val ready = u.download(available.manifest, available.packUrl) {} as HymnDataDownload.Ready
        store.save(ready.update.part, ready.update.meta.copy(dataVersion = 5))
        assertNull(store.stored("test-1"))
        assertTrue(store.hasFiles())
        store.clear()
        assertFalse(store.hasFiles())
    }

    @Test
    fun startupPrefersOnlyAStrictlyNewerStoredUpdate() {
        assertTrue(HymnDataStore.prefersStored(bundledDataVersion = 2, storedDataVersion = 3))
        assertFalse(HymnDataStore.prefersStored(bundledDataVersion = 3, storedDataVersion = 3))
        assertFalse(HymnDataStore.prefersStored(bundledDataVersion = 4, storedDataVersion = 3))
        assertTrue(HymnDataStore.prefersStored(bundledDataVersion = null, storedDataVersion = 1))
    }

    /** Puts a stored update of [p] in place, as a finished download would. */
    private fun storeUpdate(p: HymnPack, keyId: String = "test-1") {
        dir.mkdirs()
        store.partFile.writeBytes(sealed(p, keyId))
        store.save(store.partFile, StoredPackMeta(keyId, "staging", p.dataVersion, hash, "dev", p.normalization, p.songs.size))
    }

    private fun startup(bundled: Int?, failStored: Boolean = false): Pair<String, List<Exception>> = runBlocking {
        val dropped = mutableListOf<Exception>()
        val used = store.importNewest(
            keyId = "test-1",
            packKey = { TestSeal.KEY.copyOf() },
            bundledDataVersion = bundled,
            useStored = { meta, readPack ->
                val p = readPack()
                if (failStored) throw IllegalStateException("import failed")
                "stored v${meta.dataVersion} with ${p.songs.size} songs"
            },
            useBundled = { "bundled" },
            onDropped = { dropped += it },
        )
        used to dropped
    }

    @Test
    fun startupImportsANewerStoredUpdateAndKeepsIt() {
        storeUpdate(pack(dataVersion = 3))
        assertEquals("stored v3 with 2 songs" to emptyList<Exception>(), startup(bundled = 2))
        assertTrue(store.stored("test-1") != null)
    }

    @Test
    fun startupDropsAStoredUpdateTheBundledPackHasCaughtUpWith() {
        storeUpdate(pack(dataVersion = 3))
        assertEquals("bundled", startup(bundled = 3).first)
        assertFalse(store.hasFiles())
        storeUpdate(pack(dataVersion = 3))
        assertEquals("bundled", startup(bundled = 4).first)
        assertFalse(store.hasFiles())
    }

    @Test
    fun startupFallsBackToTheBundledPackWhenTheStoredUpdateBreaks() {
        // The pack no longer opens: its sidecar and header still agree, the sealed body does not.
        storeUpdate(pack(dataVersion = 3))
        val packFile = File(dir, HymnDataStore.PACK)
        val bytes = packFile.readBytes()
        bytes[bytes.size - 1] = (bytes[bytes.size - 1].toInt() xor 1).toByte()
        packFile.writeBytes(bytes)
        val (used, dropped) = startup(bundled = 2)
        assertEquals("bundled", used)
        assertEquals(1, dropped.size)
        assertFalse(store.hasFiles())

        // It opens, but importing it fails.
        storeUpdate(pack(dataVersion = 3))
        val (used2, dropped2) = startup(bundled = 2, failStored = true)
        assertEquals("bundled", used2)
        assertEquals("import failed", dropped2.single().message)
        assertFalse(store.hasFiles())
    }

    @Test
    fun startupDropsAStoredUpdateSealedForAnotherBuild() {
        storeUpdate(pack(dataVersion = 3), keyId = "prod-1")
        assertEquals("bundled", startup(bundled = 2).first)
        assertFalse(store.hasFiles())
        assertEquals("bundled", startup(bundled = null).first)
    }
}
