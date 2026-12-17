package com.kukilabu.ui.settings

import com.kukilabu.data.sync.SyncAccount
import com.kukilabu.data.sync.SyncAccountState
import com.kukilabu.data.sync.SyncActivity
import com.kukilabu.data.sync.SyncProblem
import com.kukilabu.data.sync.SyncStart
import com.kukilabu.ui.settings.AccountStatus.Line
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AccountStatusTest {

    private val account = SyncAccount("perm-1", "lal@example.com", "Lal Thang")

    private fun signedIn(problem: SyncProblem? = null, lastSyncAt: Long? = 5) =
        SyncAccountState(account, "perm-1", SyncStart.USUAL, lastSyncAt = lastSyncAt, problem = problem)

    private fun line(state: SyncAccountState, activity: SyncActivity = SyncActivity.IDLE) =
        (AccountStatus.of(state, activity, playServices = true) as AccountStatus.SignedIn).line

    @Test
    fun signedOutOffersSignInOnlyWithPlayServices() {
        val out = SyncAccountState(null, null, SyncStart.USUAL)
        assertEquals(AccountStatus.SignedOut(deletedElsewhere = false), AccountStatus.of(out, SyncActivity.IDLE, true))
        assertEquals(AccountStatus.NoPlayServices, AccountStatus.of(out, SyncActivity.IDLE, false))
        assertEquals(
            AccountStatus.SignedOut(deletedElsewhere = true),
            AccountStatus.of(out.copy(problem = SyncProblem.DELETED_ELSEWHERE), SyncActivity.IDLE, true),
        )
    }

    @Test
    fun aSyncUnderWayShowsFirstThenWhatTheReaderMustDo() {
        assertEquals(Line.SYNCING, line(signedIn(SyncProblem.RECONNECT), SyncActivity.SYNCING))
        assertEquals(Line.RECONNECT, line(signedIn(SyncProblem.RECONNECT), SyncActivity.WAITING))
        assertEquals(Line.UPDATE_APP, line(signedIn(SyncProblem.UPDATE_APP), SyncActivity.WAITING))
        assertEquals(Line.WAITING, line(signedIn(SyncProblem.FAILED), SyncActivity.WAITING))
        assertEquals(Line.STORAGE_FULL, line(signedIn(SyncProblem.STORAGE_FULL)))
        assertEquals(Line.FAILED, line(signedIn(SyncProblem.FAILED)))
        assertEquals(Line.SYNCED, line(signedIn()))
        assertEquals(Line.NOT_YET, line(signedIn(lastSyncAt = null)))
    }

    @Test
    fun reconnectReplacesSyncNowOnlyWhenGoogleNeedsTheReader() {
        val needs = AccountStatus.of(signedIn(SyncProblem.RECONNECT), SyncActivity.IDLE, true) as AccountStatus.SignedIn
        val fine = AccountStatus.of(signedIn(), SyncActivity.IDLE, true) as AccountStatus.SignedIn
        assertTrue(needs.reconnect)
        assertFalse(fine.reconnect)
        assertEquals(5L, fine.lastSyncAt)
    }
}
