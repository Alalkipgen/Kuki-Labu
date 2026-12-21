package com.kukilabu.data.pack

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.content.pm.Signature
import android.os.Build
import java.security.MessageDigest

/**
 * The SHA-256 of this app's signing certificate (the APK's v2/v3 signer),
 * the same digest `apksigner verify --print-certs` prints and the value
 * the build bound the pack key to (see docs/DECISIONS.md, docs/DATA.md).
 *
 * The pack key is recombined from this at runtime, so an APK re-signed
 * with another certificate derives the wrong key and the sealed pack
 * fails its integrity check: obfuscation that raises the cost of a
 * re-signed clone, not a secret.
 */
object AppSigningCert {
    /** The first APK-contents signer's certificate, SHA-256 of its DER bytes. */
    fun sha256(context: Context): ByteArray {
        val signature = currentSigner(context)
            ?: throw IllegalStateException("the app has no signing certificate")
        return MessageDigest.getInstance("SHA-256").digest(signature.toByteArray())
    }

    private fun currentSigner(context: Context): Signature? {
        val pm = context.packageManager
        val name = context.packageName
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val info = pm.getPackageInfo(name, PackageManager.GET_SIGNING_CERTIFICATES)
            val signing = info.signingInfo ?: return null
            // apkContentsSigners is the certificate the APK is signed with now
            // (the current one after any v3 key rotation); the build binds to
            // the same current certificate.
            return signing.apkContentsSigners?.firstOrNull()
        }
        // Android 7–8: GET_SIGNATURES. Its old fake-ID flaw was fixed in
        // Android 4.4, and minSdk is 24; a spoofed answer only derives a
        // wrong key, so the pack stays shut rather than opening.
        @SuppressLint("PackageManagerGetSignatures")
        @Suppress("DEPRECATION")
        val info = pm.getPackageInfo(name, PackageManager.GET_SIGNATURES)
        @Suppress("DEPRECATION")
        return info.signatures?.firstOrNull()
    }
}
