package com.kukilabu.data.pack

import android.content.Context

/**
 * This build's pack key, recovered at runtime from the app's own signing
 * certificate (D-195) through [NativePackKey] (D-196). The certificate
 * digest is read once; every call returns a fresh key copy the caller may
 * wipe.
 */
class CertBoundPackKey(context: Context) {
    private val appContext = context.applicationContext
    private val certSha256: ByteArray by lazy { AppSigningCert.sha256(appContext) }

    /** The 32-byte AES pack key; a fresh copy on every call (native when present, D-196). */
    fun key(): ByteArray = NativePackKey.key(certSha256)
}
