package com.kukilabu.ui.settings

import com.kukilabu.data.sync.SyncAccount
import com.kukilabu.data.sync.SyncAccountState
import com.kukilabu.data.sync.SyncActivity
import com.kukilabu.data.sync.SyncProblem

/** What Settings' Account card shows for Drive sync (see docs/DECISIONS.md). */
sealed interface AccountStatus {
    /** No Google Play services: sync cannot be offered. */
    data object NoPlayServices : AccountStatus

    /** The pitch and Sign in; [deletedElsewhere] when another phone's Delete cloud backup signed this one out. */
    data class SignedOut(val deletedElsewhere: Boolean) : AccountStatus

    data class SignedIn(val account: SyncAccount, val line: Line, val lastSyncAt: Long?) : AccountStatus {
        /** Reconnect replaces Sync now when Google needs the reader again. */
        val reconnect: Boolean get() = line == Line.RECONNECT
    }

    enum class Line { SYNCING, WAITING, SYNCED, NOT_YET, RECONNECT, UPDATE_APP, STORAGE_FULL, FAILED }

    companion object {
        /**
         * A sync under way shows as such; then what the reader must do
         * (reconnect, update); then a sync waiting for internet; then why
         * the last one stopped; then when it last worked.
         */
        fun of(state: SyncAccountState, activity: SyncActivity, playServices: Boolean): AccountStatus {
            val account = state.account
                ?: return if (playServices) SignedOut(state.problem == SyncProblem.DELETED_ELSEWHERE) else NoPlayServices
            val line = when {
                activity == SyncActivity.SYNCING -> Line.SYNCING
                state.problem == SyncProblem.RECONNECT -> Line.RECONNECT
                state.problem == SyncProblem.UPDATE_APP -> Line.UPDATE_APP
                activity == SyncActivity.WAITING -> Line.WAITING
                state.problem == SyncProblem.STORAGE_FULL -> Line.STORAGE_FULL
                state.problem == SyncProblem.FAILED -> Line.FAILED
                state.lastSyncAt != null -> Line.SYNCED
                else -> Line.NOT_YET
            }
            return SignedIn(account, line, state.lastSyncAt)
        }
    }
}
