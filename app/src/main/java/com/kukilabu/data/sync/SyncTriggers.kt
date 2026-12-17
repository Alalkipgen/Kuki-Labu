package com.kukilabu.data.sync

/**
 * When a sync is asked for (see docs/DECISIONS.md): signing in and Sync
 * now at once; leaving the app when the phone changed something since its
 * last sync; opening it when the last sync is over 15 minutes old, to
 * bring in other phones' changes; and about once a day. Nothing runs
 * while signed out, and the automatic ones wait while the reader must
 * act first (sign in again, update the app).
 */
class SyncTriggers(
    private val store: SyncAccountStore,
    private val scheduler: SyncScheduler,
    private val phoneChanged: suspend () -> Boolean,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    suspend fun appOpened() {
        val state = store.current()
        if (!automatic(state)) return
        scheduler.keepDaily()
        val last = state.lastSyncAt
        if (last == null || clock() - last >= STALE_MS) scheduler.syncSoon()
    }

    suspend fun appLeft() {
        if (automatic(store.current()) && phoneChanged()) scheduler.syncSoon()
    }

    fun signedIn() {
        scheduler.keepDaily()
        scheduler.syncNow()
    }

    fun signedOut() = scheduler.stop()

    fun syncNow() = scheduler.syncNow()

    private fun automatic(state: SyncAccountState) =
        state.account != null && state.problem != SyncProblem.RECONNECT && state.problem != SyncProblem.UPDATE_APP

    private companion object {
        const val STALE_MS = 15 * 60 * 1000L
    }
}
