package com.kukilabu.data.sync

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.work.WorkInfo.State
import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

/** When syncs are asked for, with a recording scheduler and the real account store. */
class SyncTriggersTest {

    private class Recorder : SyncScheduler {
        val asked = mutableListOf<String>()
        override fun syncSoon() {
            asked += "soon"
        }
        override fun syncNow() {
            asked += "now"
        }
        override fun keepDaily() {
            asked += "daily"
        }
        override fun stop() {
            asked += "stop"
        }
    }

    private val dir: File = Files.createTempDirectory("triggers").toFile()
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val store = SyncAccountStore(
        PreferenceDataStoreFactory.create(scope = scope, produceFile = { File(dir, "sync.preferences_pb") }),
    )
    private val scheduler = Recorder()
    private var changed = false
    private var now = 100 * 60_000L
    private val triggers = SyncTriggers(store, scheduler, { changed }, { now })
    private val account = SyncAccount("perm-1", "lal@example.com", "Lal")

    @After fun cleanUp() {
        scope.cancel()
        dir.deleteRecursively()
    }

    @Test fun `signed out, opening and leaving the app ask for nothing`() = runBlocking {
        changed = true
        triggers.appOpened()
        triggers.appLeft()
        assertEquals(emptyList<String>(), scheduler.asked)
    }

    @Test fun `opening the app syncs when the last sync is over 15 minutes old`() = runBlocking {
        store.signedIn(account, SyncStart.MERGE)
        triggers.appOpened()
        assertEquals(listOf("daily", "soon"), scheduler.asked)

        store.synced("perm-1", now - 14 * 60_000L)
        scheduler.asked.clear()
        triggers.appOpened()
        assertEquals(listOf("daily"), scheduler.asked)

        now += 60_000L
        scheduler.asked.clear()
        triggers.appOpened()
        assertEquals(listOf("daily", "soon"), scheduler.asked)
    }

    @Test fun `leaving the app syncs only when the phone changed something`() = runBlocking {
        store.signedIn(account, SyncStart.MERGE)
        triggers.appLeft()
        assertEquals(emptyList<String>(), scheduler.asked)
        changed = true
        triggers.appLeft()
        assertEquals(listOf("soon"), scheduler.asked)
    }

    @Test fun `while the reader must act, only Sync now runs`() = runBlocking {
        store.signedIn(account, SyncStart.MERGE)
        changed = true
        for (problem in listOf(SyncProblem.RECONNECT, SyncProblem.UPDATE_APP)) {
            store.stopped("perm-1", problem)
            triggers.appOpened()
            triggers.appLeft()
        }
        assertEquals(emptyList<String>(), scheduler.asked)
        triggers.syncNow()
        assertEquals(listOf("now"), scheduler.asked)

        store.stopped("perm-1", SyncProblem.STORAGE_FULL)
        triggers.appLeft()
        assertEquals(listOf("now", "soon"), scheduler.asked)
    }

    @Test fun `signing in syncs at once and daily, signing out stops both`() {
        triggers.signedIn()
        triggers.signedOut()
        assertEquals(listOf("daily", "now", "stop"), scheduler.asked)
    }

    @Test fun `the Account card sees a running sync as syncing and an asked one as waiting`() {
        assertEquals(SyncActivity.IDLE, WorkSyncScheduler.activityOf(emptyList(), emptyList()))
        assertEquals(SyncActivity.IDLE, WorkSyncScheduler.activityOf(listOf(State.SUCCEEDED), listOf(State.ENQUEUED)))
        assertEquals(SyncActivity.WAITING, WorkSyncScheduler.activityOf(listOf(State.ENQUEUED), listOf(State.ENQUEUED)))
        assertEquals(SyncActivity.SYNCING, WorkSyncScheduler.activityOf(listOf(State.RUNNING), emptyList()))
        assertEquals(SyncActivity.SYNCING, WorkSyncScheduler.activityOf(listOf(State.ENQUEUED), listOf(State.RUNNING)))
    }
}
