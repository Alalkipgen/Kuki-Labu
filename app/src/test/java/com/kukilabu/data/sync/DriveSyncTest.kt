package com.kukilabu.data.sync

import android.content.Intent
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.kukilabu.data.sync.DriveAppFolder.DriveException
import com.kukilabu.data.sync.DriveSync.Outcome
import com.kukilabu.domain.SyncFile
import com.kukilabu.domain.SyncFile.key
import com.kukilabu.domain.SyncMerge
import java.io.File
import java.io.IOException
import java.nio.file.Files
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Whole syncs between phones sharing one in-memory Drive folder. */
class DriveSyncTest {

    private class FakeFolder : SyncFolder {
        class StoredFile(val id: String, var text: String, var version: Long)

        val files = mutableListOf<StoredFile>()
        var serverTime: Long? = 1_000_000
        var listings = 0
        var reads = 0
        var uploads = 0
        val failNext = mutableMapOf<String, ArrayDeque<Exception>>()
        var onListing: ((Int) -> Unit)? = null
        var token: (suspend () -> String)? = null
        private var nextId = 1

        fun failOn(call: String, vararg errors: Exception) {
            failNext.getOrPut(call) { ArrayDeque() }.addAll(errors)
        }

        private suspend fun maybeFail(call: String) {
            token?.invoke()
            failNext[call]?.removeFirstOrNull()?.let { throw it }
        }

        fun add(text: String) = StoredFile("f${nextId++}", text, 1).also { files += it }

        fun contents(): SyncFile.Contents = (SyncFile.parse(files.single().text) as SyncFile.Decoded.Ok).contents

        override suspend fun syncFiles(): DriveAppFolder.Listing {
            maybeFail("list")
            onListing?.invoke(++listings)
            return DriveAppFolder.Listing(files.map { DriveAppFolder.FileInfo(it.id, it.version) }, serverTime)
        }

        override suspend fun read(id: String): String {
            maybeFail("read")
            reads++
            return files.firstOrNull { it.id == id }?.text ?: throw DriveException.NotFound()
        }

        override suspend fun create(text: String): DriveAppFolder.FileInfo {
            maybeFail("create")
            uploads++
            return add(text).let { DriveAppFolder.FileInfo(it.id, it.version) }
        }

        override suspend fun overwrite(id: String, text: String): DriveAppFolder.FileInfo {
            maybeFail("overwrite")
            uploads++
            val file = files.first { it.id == id }
            file.text = text
            file.version++
            return DriveAppFolder.FileInfo(file.id, file.version)
        }

        override suspend fun delete(id: String) {
            maybeFail("delete")
            files.removeAll { it.id == id }
        }
    }

    /** The phone's rows; [changeOnNextWrite] plays the reader editing mid-sync. */
    private class FakePhone(var rows: SyncFile.Contents) : DriveSync.Phone {
        var changeOnNextWrite: ((SyncFile.Contents) -> SyncFile.Contents)? = null

        override suspend fun read() = rows

        override suspend fun write(read: SyncFile.Contents, changes: SyncMerge.PhoneChanges): Boolean {
            changeOnNextWrite?.let {
                changeOnNextWrite = null
                rows = it(rows)
                return false
            }
            if (rows != read) return false
            val goneFavourites = changes.favouritesRemoved.toSet()
            val savedSetlists = changes.setlistsSaved.map { it.id }.toSet()
            val goneChords = changes.chordsRemoved.toSet() + changes.chordsSaved.map { it.key }
            val goneTimes = changes.autoScrollRemoved.toSet() + changes.autoScrollSaved.map { it.key }
            rows = rows.copy(
                favourites = rows.favourites.filter { it.key !in goneFavourites } + changes.favouritesAdded,
                setlists = rows.setlists.filter { it.id !in changes.setlistsRemoved && it.id !in savedSetlists } +
                    changes.setlistsSaved,
                chords = rows.chords.filter { it.key !in goneChords } + changes.chordsSaved,
                autoScroll = rows.autoScroll.filter { it.key !in goneTimes } + changes.autoScrollSaved,
            )
            return true
        }
    }

    private class FakeAccess : DriveAccess {
        val cleared = mutableListOf<String>()
        val revoked = mutableListOf<String>()
        private var issued = 0

        override fun available() = true
        override suspend fun ask(): DriveAccess.Grant = DriveAccess.Grant.Token("t")
        override fun granted(resultCode: Int, data: Intent?) = "t"
        override suspend fun token(email: String) = "t${++issued}"
        override suspend fun clearToken(token: String) {
            cleared += token
        }
        override suspend fun revoke(email: String) {
            revoked += email
        }
    }

    private val dir: File = Files.createTempDirectory("drive-sync").toFile()
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val folder = FakeFolder()
    private val account = SyncAccount("perm-1", "lal@example.com", "Lal Thang")

    private inner class Device(name: String, vararg favourites: Int) {
        val phone = FakePhone(SyncFile.of(favourites = favourites.map(::fav)))
        val store = SyncAccountStore(
            PreferenceDataStoreFactory.create(scope = scope, produceFile = { File(dir, "$name.preferences_pb") }),
        )
        val bases = SyncBaseStore(File(dir, "$name-bases"))
        val access = FakeAccess()
        var clock = 0L
        val sync = DriveSync(phone, store, bases, access, { token -> folder.also { it.token = token } }, { clock })

        val favourites get() = phone.rows.favourites.map { it.number }.sorted()

        fun signIn(start: SyncStart = SyncStart.MERGE) = runBlocking { store.signedIn(account, start) }
    }

    private fun fav(n: Int) = SyncFile.Favourite("houbungla", n, 10)
    private fun driveFavourites() = folder.contents().favourites.map { it.number }.sorted()

    @After fun cleanUp() {
        scope.cancel()
        dir.deleteRecursively()
    }

    @Test fun `the first sync uploads the phone's rows and keeps them as the base`() = runBlocking {
        val a = Device("a", 1).apply { signIn() }

        assertEquals(Outcome.Synced, a.sync.run())
        assertEquals(listOf(1), driveFavourites())
        assertEquals(folder.contents(), a.bases.read(account.permissionId)!!.contents)
        assertEquals(SyncAccountState(account, "perm-1", SyncStart.USUAL, lastSyncAt = a.clock), a.store.current())
    }

    @Test fun `phones add up their rows, and a removal on one is a removal on the other`() = runBlocking {
        val a = Device("a", 1).apply { signIn() }
        val b = Device("b", 2).apply { signIn() }
        a.sync.run()
        b.sync.run()
        a.sync.run()
        assertEquals(listOf(1, 2), a.favourites)
        assertEquals(listOf(1, 2), b.favourites)

        a.phone.rows = a.phone.rows.copy(favourites = a.phone.rows.favourites.filter { it.number != 1 })
        a.sync.run()
        b.sync.run()
        assertEquals(listOf(2), b.favourites)
        assertEquals(listOf(2), driveFavourites())
    }

    @Test fun `with nothing changed there is nothing to download or upload`() = runBlocking {
        val a = Device("a", 1).apply { signIn() }
        a.sync.run()
        val reads = folder.reads
        val uploads = folder.uploads

        assertEquals(Outcome.Synced, a.sync.run())
        assertEquals(reads, folder.reads)
        assertEquals(uploads, folder.uploads)
    }

    @Test fun `a file from a newer app stops the sync and touches nothing`() = runBlocking {
        val newer = """{"app":"kuki-labu-sync","format":3}"""
        folder.add(newer)
        val a = Device("a", 1).apply { signIn() }

        assertEquals(Outcome.Stopped(SyncProblem.UPDATE_APP), a.sync.run())
        assertEquals(newer, folder.files.single().text)
        assertEquals(listOf(1), a.favourites)
        assertEquals(SyncProblem.UPDATE_APP, a.store.current().problem)
    }

    @Test fun `deleting the cloud copy signs the other phones out, and they keep their rows`() = runBlocking {
        val a = Device("a", 1).apply { signIn() }
        val b = Device("b", 2).apply { signIn() }
        a.sync.run()
        b.sync.run()
        a.sync.run()

        assertEquals(Outcome.Synced, b.sync.deleteCloudCopy())
        assertTrue(folder.contents().isWiped)
        assertNull(b.store.current().account)
        assertEquals(listOf("lal@example.com"), b.access.revoked)

        assertEquals(Outcome.Stopped(SyncProblem.DELETED_ELSEWHERE), a.sync.run())
        assertNull(a.store.current().account)
        assertEquals(SyncProblem.DELETED_ELSEWHERE, a.store.current().problem)
        assertNull(a.bases.read(account.permissionId))
        assertEquals(listOf(1, 2), a.favourites)
        assertTrue(folder.contents().isWiped)

        a.signIn(SyncStart.USUAL)
        assertEquals(Outcome.Synced, a.sync.run())
        assertEquals(listOf(1, 2), driveFavourites())
    }

    @Test fun `two files made at once become one`() = runBlocking {
        folder.add(SyncFile.encode(SyncFile.of(favourites = listOf(fav(1)))))
        folder.add(SyncFile.encode(SyncFile.of(favourites = listOf(fav(2)))))
        val a = Device("a").apply { signIn() }

        assertEquals(Outcome.Synced, a.sync.run())
        assertEquals("f1", folder.files.single().id)
        assertEquals(listOf(1, 2), driveFavourites())
        assertEquals(listOf(1, 2), a.favourites)
    }

    @Test fun `another phone writing mid-sync makes it start over`() = runBlocking {
        val a = Device("a", 1).apply { signIn() }
        a.sync.run()
        a.phone.rows = a.phone.rows.copy(favourites = a.phone.rows.favourites + fav(3))
        val checkBeforeUpload = folder.listings + 2
        folder.onListing = { n ->
            if (n == checkBeforeUpload) {
                val file = folder.files.single()
                file.text = SyncFile.encode(folder.contents().copy(favourites = folder.contents().favourites + fav(2)))
                file.version++
            }
        }

        assertEquals(Outcome.Synced, a.sync.run())
        assertEquals(listOf(1, 2, 3), driveFavourites())
        assertEquals(listOf(1, 2, 3), a.favourites)
    }

    @Test fun `the reader changing something mid-sync makes it start over`() = runBlocking {
        val a = Device("a", 1).apply { signIn() }
        a.phone.changeOnNextWrite = { it.copy(favourites = it.favourites + fav(4)) }

        assertEquals(Outcome.Synced, a.sync.run())
        assertEquals(listOf(1, 4), driveFavourites())
    }

    @Test fun `an expired token is renewed once, and refused again means signing in again`() = runBlocking {
        val a = Device("a", 1).apply { signIn() }
        folder.failOn("list", DriveException.Unauthorized())
        assertEquals(Outcome.Synced, a.sync.run())
        assertEquals(1, a.access.cleared.size)

        folder.failOn("list", DriveException.Unauthorized(), DriveException.Unauthorized())
        assertEquals(Outcome.Stopped(SyncProblem.RECONNECT), a.sync.run())
        assertEquals(SyncProblem.RECONNECT, a.store.current().problem)
    }

    @Test fun `no connection means trying later with nothing saved, and a full Drive stops`() = runBlocking {
        val a = Device("a", 1).apply { signIn() }
        folder.failOn("list", IOException("offline"))
        assertEquals(Outcome.Retry, a.sync.run())
        folder.failOn("create", DriveException.Failed(503, null))
        assertEquals(Outcome.Retry, a.sync.run())
        assertNull(a.store.current().lastSyncAt)
        assertNull(a.bases.read(account.permissionId))

        folder.failOn("create", DriveException.StorageFull())
        assertEquals(Outcome.Stopped(SyncProblem.STORAGE_FULL), a.sync.run())
        assertEquals(Outcome.Synced, a.sync.run())
        assertNull(a.store.current().problem)
    }

    @Test fun `replace makes the phone a copy of the account's Drive`() = runBlocking {
        val b = Device("b", 2).apply { signIn() }
        b.sync.run()
        val a = Device("a", 1).apply { signIn(SyncStart.REPLACE) }

        assertEquals(Outcome.Synced, a.sync.run())
        assertEquals(listOf(2), a.favourites)
        assertEquals(listOf(2), driveFavourites())
    }

    @Test fun `a damaged base reads as none, so the sync only adds up`() = runBlocking {
        val a = Device("a", 1).apply { signIn() }
        a.sync.run()
        File(dir, "a-bases").listFiles()!!.single().writeText("{ not json")
        a.phone.rows = SyncFile.of()

        assertEquals(Outcome.Synced, a.sync.run())
        assertEquals(listOf(1), a.favourites)
    }

    @Test fun `stamps come from Drive's clock, not a phone set to the wrong time`() = runBlocking {
        folder.serverTime = 5_000_000
        val a = Device("a").apply { signIn() }
        a.clock = 1_000 // A phone whose clock is far behind Drive's.
        a.phone.rows = SyncFile.of(autoScroll = listOf(SyncFile.AutoScroll("houbungla", 2, 200, 0)))

        a.sync.run()
        assertEquals(5_000_000L, folder.contents().autoScroll.single().at)
        // When it last synced is the phone's own time: the Account card and the
        // 15-minute check on opening the app compare it with the phone's clock.
        assertEquals(1_000L, a.store.current().lastSyncAt)
    }

    @Test fun `the phone has changes to send until they are synced`() = runBlocking {
        val a = Device("a", 1)
        assertEquals(false, a.sync.phoneChanged())
        a.signIn()
        assertEquals(true, a.sync.phoneChanged())
        a.sync.run()
        assertEquals(false, a.sync.phoneChanged())
        a.phone.rows = a.phone.rows.copy(favourites = a.phone.rows.favourites + fav(2))
        assertEquals(true, a.sync.phoneChanged())
    }

    @Test fun `signed out, nothing happens`() = runBlocking {
        val a = Device("a", 1)
        assertEquals(Outcome.NotSignedIn, a.sync.run())
        assertEquals(Outcome.NotSignedIn, a.sync.deleteCloudCopy())
        assertEquals(0, folder.listings)
    }
}
