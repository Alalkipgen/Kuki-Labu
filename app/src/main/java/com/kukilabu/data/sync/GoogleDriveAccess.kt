package com.kukilabu.data.sync

import android.accounts.Account
import android.app.Activity
import android.content.Context
import android.content.Intent
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.ClearTokenRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.auth.api.identity.RevokeAccessRequest
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.common.api.Scope
import com.google.android.gms.tasks.Task
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

/**
 * [DriveAccess] through Google Play services' AuthorizationClient (Drive
 * sync; see docs/DECISIONS.md). One step: the reader chooses an account
 * and allows the app folder; no ID token, no web client, no client
 * secret — Google knows the app by its package and signing key.
 */
class GoogleDriveAccess(context: Context) : DriveAccess {
    private val context = context.applicationContext
    private val client by lazy { Identity.getAuthorizationClient(this.context) }
    private val scopes = listOf(Scope(DRIVE_APPDATA_SCOPE))

    override fun available(): Boolean =
        GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(context) == ConnectionResult.SUCCESS

    override suspend fun ask(): DriveAccess.Grant {
        if (!available()) throw SignInException.Unavailable()
        val request = AuthorizationRequest.builder()
            .setRequestedScopes(scopes)
            .setPrompt(AuthorizationRequest.Prompt.SELECT_ACCOUNT)
            .build()
        val result = authorize(request)
        val intent = result.pendingIntent
        return if (result.hasResolution() && intent != null) DriveAccess.Grant.ShowGoogle(intent)
        else DriveAccess.Grant.Token(tokenOf(result))
    }

    override fun granted(resultCode: Int, data: Intent?): String {
        if (resultCode != Activity.RESULT_OK || data == null) throw SignInException.Cancelled()
        val result = try {
            client.getAuthorizationResultFromIntent(data)
        } catch (e: ApiException) {
            throw failure(e)
        }
        return tokenOf(result)
    }

    override suspend fun token(email: String): String {
        if (!available()) throw SignInException.Unavailable()
        val request = AuthorizationRequest.builder()
            .setRequestedScopes(scopes)
            .setAccount(Account(email, GOOGLE_ACCOUNT_TYPE))
            .build()
        val result = authorize(request)
        if (result.hasResolution()) throw SignInException.Reconnect()
        return tokenOf(result)
    }

    override suspend fun clearToken(token: String) {
        call { client.clearToken(ClearTokenRequest.builder().setToken(token).build()) }
    }

    override suspend fun revoke(email: String) {
        val request = RevokeAccessRequest.builder()
            .setAccount(Account(email, GOOGLE_ACCOUNT_TYPE))
            .setScopes(scopes)
            .build()
        call { client.revokeAccess(request) }
    }

    private suspend fun authorize(request: AuthorizationRequest): AuthorizationResult =
        call { client.authorize(request) }

    private fun tokenOf(result: AuthorizationResult): String {
        if (DRIVE_APPDATA_SCOPE !in result.grantedScopes) throw SignInException.NoDriveAccess()
        return result.accessToken ?: throw SignInException.Failed(CommonStatusCodes.ERROR)
    }

    private suspend fun <T> call(task: () -> Task<T>): T = try {
        task().await()
    } catch (e: ApiException) {
        throw failure(e)
    }

    private fun failure(e: ApiException): SignInException = when (e.statusCode) {
        CommonStatusCodes.CANCELED -> SignInException.Cancelled()
        CommonStatusCodes.NETWORK_ERROR, CommonStatusCodes.TIMEOUT -> SignInException.Offline()
        CommonStatusCodes.DEVELOPER_ERROR -> SignInException.NotSetUp()
        CommonStatusCodes.SIGN_IN_REQUIRED, CommonStatusCodes.RESOLUTION_REQUIRED -> SignInException.Reconnect()
        else -> SignInException.Failed(e.statusCode)
    }

    private companion object {
        const val GOOGLE_ACCOUNT_TYPE = "com.google"
    }
}

/** A Play services task as a suspend call (the library's adapter comes only transitively, so not relied on). */
private suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { cont ->
    addOnCompleteListener { task ->
        val error = task.exception
        when {
            error != null -> cont.resumeWithException(error)
            task.isCanceled -> cont.cancel()
            else -> cont.resume(task.result)
        }
    }
}
