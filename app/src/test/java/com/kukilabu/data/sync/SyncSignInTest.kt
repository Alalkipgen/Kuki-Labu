package com.kukilabu.data.sync

import android.content.Intent
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/** Signing in to Drive sync and out, with Google and Drive faked and the real account store. */
class SyncSignInTest {

    private class FakeAccess : DriveAccess {
        var token = "tok"
        var revokeFails = false
        val revoked = mutableListOf<String>()
        val cleared = mutableListOf<String>()
        var issued = 0

        override fun available() = true
        override suspend fun ask(): DriveAccess.Grant = DriveAccess.Grant.Token(token)
        override fun granted(resultCode: Int, data: Intent?): String =
            if (resultCode == -1) token else throw SignInException.Cancelled()
        override suspend fun token(email: String): String = "$email#${++issued}"
        override suspend fun clearToken(token: String) {
            cleared += token
        }
        override suspend fun revoke(email: String) {
            if (revokeFails) throw SignInException.Offline()
            revoked += email
        }
    }

    private val dir: File = Files.createTempDirectory("sync").toFile()
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val store = SyncAccountStore(
        PreferenceDataStoreFactory.create(scope = scope, produceFile = { File(dir, "sync.preferences_pb") }),
    )
    private val access = FakeAccess()
    private var phoneHasRows = true
    private val accounts = mapOf(
        "tok" to DriveAppFolder.Account("id-a", "a@example.com", "Lal Thang"),
        "tok-b" to DriveAppFolder.Account("id-b", "b@example.com", ""),
    )
    private val signIn = SyncSignIn(access, store, { phoneHasRows }) { token ->
        if (token == "api-off") throw DriveAppFolder.DriveException.Failed(403, "accessNotConfigured")
        accounts[token] ?: throw DriveAppFolder.DriveException.Unauthorized()
    }
    private val a = SyncAccount("id-a", "a@example.com", "Lal Thang")
    private val b = SyncAccount("id-b", "b@example.com", "b@example.com")

    @After fun cleanUp() {
        scope.cancel()
        dir.deleteRecursively()
    }

    @Test fun `the first sign-in on a phone merges its rows with the Drive's`() = runBlocking {
        assertEquals(SyncSignIn.Step.SignedIn(a), signIn.start())
        assertEquals(SyncAccountState(a, lastSyncedId = null, start = SyncStart.MERGE, fresh = true), store.current())
    }

    @Test fun `once a sync finished, later syncs start as usual and signing back in keeps that`() = runBlocking {
        signIn.start()
        store.synced("id-a", at = 5)
        assertEquals(SyncAccountState(a, "id-a", SyncStart.USUAL, fresh = false, lastSyncAt = 5), store.current())

        signIn.signOut()
        assertEquals(SyncAccountState(null, "id-a", SyncStart.USUAL), store.current())
        assertEquals(SyncSignIn.Step.SignedIn(a), signIn.finish(-1, null))
        assertEquals(SyncStart.USUAL, store.current().start)
    }

    @Test fun `another account's Drive asks first, and nothing is stored until the reader chooses`() = runBlocking {
        signIn.start()
        store.synced("id-a", at = 5)
        signIn.signOut()
        access.token = "tok-b"

        assertEquals(SyncSignIn.Step.Choose(b), signIn.start())
        assertNull(store.current().account)
        assertEquals(SyncSignIn.Step.SignedIn(b), signIn.choose(b, replace = true))
        assertEquals(SyncAccountState(b, "id-a", SyncStart.REPLACE, fresh = true), store.current())
        signIn.choose(b, replace = false)
        assertEquals(SyncStart.MERGE, store.current().start)
    }

    @Test fun `another account's Drive on a phone with nothing to lose just merges`() = runBlocking {
        signIn.start()
        store.synced("id-a", at = 5)
        signIn.signOut()
        access.token = "tok-b"
        phoneHasRows = false

        assertEquals(SyncSignIn.Step.SignedIn(b), signIn.start())
        assertEquals(SyncStart.MERGE, store.current().start)
    }

    @Test fun `a sync that ends after the reader switched account changes nothing`() = runBlocking {
        signIn.start()
        signIn.signOut()
        access.token = "tok-b"
        signIn.start()
        store.synced("id-a", at = 5)
        store.stopped("id-a", SyncProblem.FAILED)
        assertEquals(SyncAccountState(b, null, SyncStart.MERGE, fresh = true), store.current())
    }

    @Test fun `a token without Drive access is refused, and a closed Google screen signs nobody in`() = runBlocking {
        access.token = "no-drive-scope"
        try {
            signIn.start()
            fail("expected NoDriveAccess")
        } catch (e: SignInException.NoDriveAccess) {
            // expected
        }
        try {
            signIn.finish(0, null)
            fail("expected Cancelled")
        } catch (e: SignInException.Cancelled) {
            // expected
        }
        assertNull(store.current().account)
    }

    @Test fun `signing out with revoke takes the access away, or says it could not`() = runBlocking {
        signIn.start()
        assertTrue(signIn.signOut(revoke = true))
        assertEquals(listOf("a@example.com"), access.revoked)

        signIn.start()
        access.revokeFails = true
        assertFalse(signIn.signOut(revoke = true))
        assertNull(store.current().account)
        assertTrue(signIn.signOut(revoke = true))
    }

    @Test fun `a refused token is forgotten so the next one is fresh`() = runBlocking {
        val token = DriveToken(access, "a@example.com")
        token.renew()
        assertEquals(emptyList<String>(), access.cleared)
        assertEquals("a@example.com#1", token.get())
        token.renew()
        token.renew()
        assertEquals(listOf("a@example.com#1"), access.cleared)
        assertEquals("a@example.com#2", token.get())
    }

    @Test fun `Drive out of reach fails the sign-in without storing anything`() = runBlocking {
        val offline = SyncSignIn(access, store, { true }) { throw IOException("offline") }
        try {
            offline.start()
            fail("expected IOException")
        } catch (e: IOException) {
            // expected
        }
        assertNull(store.current().account)
    }

    @Test fun `Drive refusing the account is a failed sign-in with its code, not no connection`() = runBlocking {
        access.token = "api-off"
        try {
            signIn.start()
            fail("expected Failed")
        } catch (e: SignInException.Failed) {
            assertEquals(403, e.code)
        }
        assertNull(store.current().account)
    }
}
