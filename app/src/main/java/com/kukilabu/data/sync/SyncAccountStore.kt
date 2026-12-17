package com.kukilabu.data.sync

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** The Google account Drive sync uses: Drive's ID for it, and what the Account card shows. */
data class SyncAccount(val permissionId: String, val email: String, val name: String)

/** How the next sync treats the copy this phone and Drive last agreed on. */
enum class SyncStart {
    /** Use it: what changed on either side since then is a change. */
    USUAL,

    /** Ignore it: put the phone's and Drive's rows together (a first sync, or another account's Drive). */
    MERGE,

    /** Make the phone a copy of this account's Drive, the reader's choice when switching account. */
    REPLACE,
}

/** Why syncing stopped until the reader does something (or a later try works). */
enum class SyncProblem {
    /** Google needs the reader to sign in again. */
    RECONNECT,
    STORAGE_FULL,

    /** Drive holds a file from a newer version of the app. */
    UPDATE_APP,

    /** The reader deleted the cloud backup on another phone, which signed this one out. */
    DELETED_ELSEWHERE,
    FAILED,
}

data class SyncAccountState(
    val account: SyncAccount?,
    /** The account this phone last finished a sync with, kept after signing out. */
    val lastSyncedId: String?,
    val start: SyncStart,
    /** Signed in and not yet synced since: a deleted cloud backup on Drive is what the reader is replacing. */
    val fresh: Boolean = false,
    val lastSyncAt: Long? = null,
    val problem: SyncProblem? = null,
)

private val Context.syncDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "sync",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

/**
 * Drive sync's own small state, apart from the settings (and from Android
 * backup, which names only the files it keeps): who is signed in, which
 * account the phone last synced with, and how the next sync starts.
 */
class SyncAccountStore(private val store: DataStore<Preferences>) {
    constructor(context: Context) : this(context.applicationContext.syncDataStore)

    private object Keys {
        val permissionId = stringPreferencesKey("account_id")
        val email = stringPreferencesKey("account_email")
        val name = stringPreferencesKey("account_name")
        val lastSyncedId = stringPreferencesKey("last_synced_id")
        val start = stringPreferencesKey("start")
        val fresh = booleanPreferencesKey("fresh")
        val lastSyncAt = longPreferencesKey("last_sync_at")
        val problem = stringPreferencesKey("problem")
    }

    val state: Flow<SyncAccountState> = store.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { p ->
            val id = p[Keys.permissionId]
            SyncAccountState(
                account = id?.let { SyncAccount(it, p[Keys.email].orEmpty(), p[Keys.name].orEmpty()) },
                lastSyncedId = p[Keys.lastSyncedId],
                start = p[Keys.start]?.let { s -> SyncStart.entries.firstOrNull { it.name == s } } ?: SyncStart.USUAL,
                fresh = p[Keys.fresh] ?: false,
                lastSyncAt = p[Keys.lastSyncAt],
                problem = p[Keys.problem]?.let { s -> SyncProblem.entries.firstOrNull { it.name == s } },
            )
        }

    suspend fun current(): SyncAccountState = state.first()

    suspend fun signedIn(account: SyncAccount, start: SyncStart) {
        store.edit { p ->
            p[Keys.permissionId] = account.permissionId
            p[Keys.email] = account.email
            p[Keys.name] = account.name
            p[Keys.start] = start.name
            p[Keys.fresh] = true
            p.remove(Keys.lastSyncAt)
            p.remove(Keys.problem)
        }
    }

    /** A sync with [permissionId] finished [at]: later syncs start as usual. Ignored if the reader switched meanwhile. */
    suspend fun synced(permissionId: String, at: Long) {
        store.edit { p ->
            if (p[Keys.permissionId] != permissionId) return@edit
            p[Keys.lastSyncedId] = permissionId
            p[Keys.start] = SyncStart.USUAL.name
            p.remove(Keys.fresh)
            p[Keys.lastSyncAt] = at
            p.remove(Keys.problem)
        }
    }

    /** Syncing with [permissionId] stopped for [problem]. Ignored if the reader switched meanwhile. */
    suspend fun stopped(permissionId: String, problem: SyncProblem) {
        store.edit { p ->
            if (p[Keys.permissionId] == permissionId) p[Keys.problem] = problem.name
        }
    }

    /**
     * Forgets the account; the phone keeps its rows and remembers which
     * account it last synced with. [problem] says why, when the app did it.
     */
    suspend fun signedOut(problem: SyncProblem? = null) {
        store.edit { p ->
            p.remove(Keys.permissionId)
            p.remove(Keys.email)
            p.remove(Keys.name)
            p.remove(Keys.start)
            p.remove(Keys.fresh)
            p.remove(Keys.lastSyncAt)
            if (problem == null) p.remove(Keys.problem) else p[Keys.problem] = problem.name
        }
    }
}
