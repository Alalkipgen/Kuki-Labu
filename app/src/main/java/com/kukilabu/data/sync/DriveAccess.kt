package com.kukilabu.data.sync

import android.app.PendingIntent
import android.content.Intent

/** The OAuth scope Drive sync asks for: the app's own hidden folder in the reader's Drive, nothing else. */
const val DRIVE_APPDATA_SCOPE = "https://www.googleapis.com/auth/drive.appdata"

/**
 * Google's side of Drive sync's sign-in: the reader picks an account and
 * lets the app use its Drive app folder, then the app gets access tokens
 * for that account without asking again. [GoogleDriveAccess] is the real
 * one; tests use a fake.
 */
interface DriveAccess {
    /** Whether this phone has Google Play services to sign in with. */
    fun available(): Boolean

    /** Asks for the app folder, letting the reader choose the account. */
    suspend fun ask(): Grant

    /** The token from Google's screen once it closes ([Grant.ShowGoogle]); throws [SignInException]. */
    fun granted(resultCode: Int, data: Intent?): String

    /** A token for [email] without showing anything; [SignInException.Reconnect] when the reader must sign in again. */
    suspend fun token(email: String): String

    /** Tells Google to forget [token] (Drive refused it), so the next [token] is a fresh one. */
    suspend fun clearToken(token: String)

    /** Takes the app's access to [email]'s Drive away, as if the reader removed it in their Google account. */
    suspend fun revoke(email: String)

    sealed interface Grant {
        data class Token(val token: String) : Grant

        /** Google needs to show the reader a screen first; the result goes to [granted]. */
        class ShowGoogle(val intent: PendingIntent) : Grant
    }
}

/** Why signing in, or getting a token, did not work. */
sealed class SignInException(message: String) : Exception(message) {
    /** The reader closed Google's screen. */
    class Cancelled : SignInException("Sign-in cancelled")

    /** No Google Play services on this phone. */
    class Unavailable : SignInException("Google Play services missing")

    /** The reader did not allow the app folder. */
    class NoDriveAccess : SignInException("Drive access not allowed")

    /** The reader must sign in again (access removed, password changed). */
    class Reconnect : SignInException("Sign in again")

    /** No internet. */
    class Offline : SignInException("No connection")

    /** This build's signing key or package is not registered with Google (DEVELOPER_ERROR). */
    class NotSetUp : SignInException("Sign-in is not set up for this build")

    class Failed(val code: Int) : SignInException("Sign-in failed ($code)")
}
