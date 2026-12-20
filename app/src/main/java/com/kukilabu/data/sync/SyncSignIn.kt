package com.kukilabu.data.sync

import android.app.PendingIntent
import android.content.Intent
import java.io.IOException

/**
 * Signing in to Drive sync and out again. Signing in asks Google for the
 * app folder (the reader picks the account), then asks Drive whose
 * account it is. When the phone last synced with another account and
 * still holds rows, the reader chooses whether to merge them into this
 * account's Drive or replace them with it ([Step.Choose]); nothing is
 * stored until then, so backing out of that question signs nobody in.
 */
class SyncSignIn(
    private val access: DriveAccess,
    private val store: SyncAccountStore,
    private val phoneHasRows: suspend () -> Boolean,
    private val accountOf: suspend (token: String) -> DriveAppFolder.Account =
        { token -> DriveAppFolder({ token }).account() },
) {
    sealed interface Step {
        /** Show Google's screen, then pass what it returns to [finish]. */
        class ShowGoogle(val intent: PendingIntent) : Step

        /** Ask whether the phone's rows merge into [account]'s Drive or are replaced by it, then [choose]. */
        data class Choose(val account: SyncAccount) : Step

        data class SignedIn(val account: SyncAccount) : Step
    }

    /** Whether this phone can sign in at all (Google Play services). */
    fun available(): Boolean = access.available()

    /** Throws [SignInException], or an IOException when Drive could not be reached (or asked to slow down). */
    suspend fun start(): Step = when (val grant = access.ask()) {
        is DriveAccess.Grant.Token -> signInWith(grant.token)
        is DriveAccess.Grant.ShowGoogle -> Step.ShowGoogle(grant.intent)
    }

    suspend fun finish(resultCode: Int, data: Intent?): Step = signInWith(access.granted(resultCode, data))

    suspend fun choose(account: SyncAccount, replace: Boolean): Step.SignedIn =
        choose(account, if (replace) SyncStart.REPLACE else SyncStart.MERGE)

    /**
     * Signs out; the phone keeps its rows. With [revoke] the app's access
     * to the Drive is taken away too, when Google can be reached: false
     * when it could not, and the reader is signed out all the same.
     */
    suspend fun signOut(revoke: Boolean = false): Boolean {
        val account = store.current().account ?: return true
        store.signedOut()
        if (!revoke) return true
        return try {
            access.revoke(account.email)
            true
        } catch (e: SignInException) {
            false
        } catch (e: IOException) {
            false
        }
    }

    private suspend fun signInWith(token: String): Step {
        val drive = try {
            accountOf(token)
        } catch (e: DriveAppFolder.DriveException.Unauthorized) {
            throw SignInException.NoDriveAccess()
        } catch (e: DriveAppFolder.DriveException.Failed) {
            // Drive answered, so this is not "offline": for example 403 when
            // the Drive API is off in the Cloud project.
            throw SignInException.Failed(e.code)
        }
        val account = SyncAccount(drive.permissionId, drive.email, drive.name.ifBlank { drive.email })
        val last = store.current().lastSyncedId
        return when {
            last == account.permissionId -> choose(account, SyncStart.USUAL)
            last != null && phoneHasRows() -> Step.Choose(account)
            else -> choose(account, SyncStart.MERGE)
        }
    }

    private suspend fun choose(account: SyncAccount, start: SyncStart): Step.SignedIn {
        store.signedIn(account, start)
        return Step.SignedIn(account)
    }
}

/**
 * Access tokens for the signed-in account, for [DriveAppFolder]. After
 * Drive refuses one, [renew] makes Google forget it so the next [get]
 * is fresh rather than the same cached token.
 */
class DriveToken(private val access: DriveAccess, private val email: String) {
    @Volatile private var last: String? = null

    suspend fun get(): String = access.token(email).also { last = it }

    suspend fun renew() {
        val token = last ?: return
        last = null
        access.clearToken(token)
    }
}
