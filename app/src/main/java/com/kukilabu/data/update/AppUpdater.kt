package com.kukilabu.data.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.Signature
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.annotation.RequiresApi
import androidx.core.content.FileProvider
import androidx.core.content.pm.PackageInfoCompat
import com.kukilabu.domain.FoundUpdate
import com.kukilabu.domain.GitHubReleaseParser
import com.kukilabu.domain.Sha256Sums
import com.kukilabu.domain.UpdateArchiveCheck
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.Locale
import javax.net.ssl.HttpsURLConnection
import kotlin.coroutines.cancellation.CancellationException

/** A non-200 answer from GitHub, with the message to show for it. */
internal class HttpStatusException(val code: Int, message: String) : IOException(message)

sealed interface UpdateCheckResult {
    data object UpToDate : UpdateCheckResult
    data class Available(val update: FoundUpdate) : UpdateCheckResult
    data object Offline : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

sealed interface UpdateDownloadResult {
    data class Ready(val apkFile: File) : UpdateDownloadResult
    data object MissingChecksum : UpdateDownloadResult
    data object Corrupted : UpdateDownloadResult
    data object Offline : UpdateDownloadResult
    data class Failed(val message: String) : UpdateDownloadResult
}

/**
 * Self-contained GitHub Releases updater inspired by YFT:
 * - Zero extra networking dependencies (uses [HttpsURLConnection]).
 * - Enforces HTTPS + GitHub-only host allowlist across all redirects.
 * - Verifies downloaded APK byte size AND SHA-256 against `SHA256SUMS.txt` before installing.
 * - Opens Android's system package installer via [FileProvider] (never silent install).
 */
class AppUpdater(
    private val appContext: Context,
    private val json: Json,
) {
    private val updatesDir: File
        get() = File(appContext.cacheDir, UPDATES_DIR)

    val cachedApkFile: File
        get() = File(updatesDir, APK_FILE_NAME)

    suspend fun checkForUpdate(currentVersionName: String): UpdateCheckResult =
        withContext(Dispatchers.IO) {
            try {
                val body = fetchText(
                    url = GitHubReleaseParser.RELEASES_API_URL,
                    maxBytes = GitHubReleaseParser.MAX_API_BYTES,
                    accept = "application/vnd.github+json",
                ) ?: return@withContext UpdateCheckResult.Error("GitHub Releases sent too much data.")

                val candidate = GitHubReleaseParser.findCandidate(body, currentVersionName, json)
                if (candidate != null) {
                    UpdateCheckResult.Available(candidate)
                } else {
                    UpdateCheckResult.UpToDate
                }
            } catch (e: HttpStatusException) {
                UpdateCheckResult.Error(e.message ?: "GitHub Releases answered HTTP ${e.code}.")
            } catch (_: IOException) {
                UpdateCheckResult.Offline
            } catch (e: SecurityException) {
                UpdateCheckResult.Error(e.message ?: "Blocked untrusted host.")
            } catch (e: CancellationException) {
                throw e // a closed dialog cancels the check; never report it as an error
            } catch (e: Exception) {
                UpdateCheckResult.Error(e.message ?: "Update check failed.")
            }
        }

    suspend fun downloadAndVerify(
        update: FoundUpdate,
        onProgress: (percent: Int) -> Unit,
    ): UpdateDownloadResult = withContext(Dispatchers.IO) {
        val sumsUrl = update.sumsUrl ?: return@withContext UpdateDownloadResult.MissingChecksum
        if (update.apkSize <= 0L || update.apkSize > MAX_APK_BYTES) {
            return@withContext UpdateDownloadResult.Failed("Invalid APK size.")
        }

        // 1. Fetch and parse SHA256SUMS.txt
        val expectedSha256 = try {
            val sumsText = fetchText(sumsUrl, Sha256Sums.MAX_BYTES)
                ?: return@withContext UpdateDownloadResult.MissingChecksum
            Sha256Sums.find(sumsText, update.apkName)
                ?: return@withContext UpdateDownloadResult.MissingChecksum
        } catch (e: HttpStatusException) {
            return@withContext if (e.code == HttpURLConnection.HTTP_NOT_FOUND) {
                UpdateDownloadResult.MissingChecksum
            } else {
                UpdateDownloadResult.Failed(e.message ?: "Checksum fetch failed (HTTP ${e.code}).")
            }
        } catch (_: IOException) {
            return@withContext UpdateDownloadResult.Offline
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return@withContext UpdateDownloadResult.Failed(e.message ?: "Checksum fetch failed.")
        }

        // 2. Download APK to cacheDir/updates/kuki-labu-update.apk while computing SHA-256
        var succeeded = false
        try {
            updatesDir.mkdirs()
            val target = cachedApkFile
            if (target.exists()) target.delete()

            val conn = openAllowedHttpsConnection(update.apkUrl)
            try {
                val code = conn.responseCode
                if (code != HttpURLConnection.HTTP_OK) {
                    return@withContext UpdateDownloadResult.Failed("Download failed: " + httpFailureMessage(conn, code))
                }
                val declared = conn.contentLengthLong
                if (declared > 0L && declared != update.apkSize) {
                    return@withContext UpdateDownloadResult.Corrupted
                }

                val digest = MessageDigest.getInstance("SHA-256")
                val buffer = ByteArray(BUFFER_BYTES)
                var written = 0L
                var lastPercent = -1

                conn.inputStream.use { input ->
                    FileOutputStream(target).use { output ->
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val read = input.read(buffer)
                            if (read == -1) break
                            written += read
                            if (written > update.apkSize) {
                                return@withContext UpdateDownloadResult.Corrupted
                            }
                            digest.update(buffer, 0, read)
                            output.write(buffer, 0, read)
                            val percent = ((written * 100L) / update.apkSize).toInt().coerceIn(0, 100)
                            if (percent != lastPercent) {
                                lastPercent = percent
                                onProgress(percent)
                            }
                        }
                        output.fd.sync()
                    }
                }

                if (written != update.apkSize) {
                    return@withContext UpdateDownloadResult.Corrupted
                }
                val actualSha256 = digest.digest().toUpperHex()
                if (!actualSha256.equals(expectedSha256, ignoreCase = true)) {
                    return@withContext UpdateDownloadResult.Corrupted
                }
                // Same package, newer versionCode, same signer — or the file is discarded.
                archiveProblem(target)?.let { return@withContext UpdateDownloadResult.Failed(it) }
                succeeded = true
                UpdateDownloadResult.Ready(target)
            } finally {
                conn.disconnect()
            }
        } catch (_: IOException) {
            UpdateDownloadResult.Offline
        } catch (e: CancellationException) {
            throw e // cancelled download: the finally block still discards the partial APK
        } catch (e: Exception) {
            UpdateDownloadResult.Failed(e.message ?: "Download failed.")
        } finally {
            if (!succeeded) discardCachedApk()
        }
    }

    fun canRequestPackageInstalls(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
            appContext.packageManager.canRequestPackageInstalls()

    fun createUnknownSourcesIntent(): Intent =
        Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
            data = Uri.parse("package:${appContext.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    fun createInstallIntent(apkFile: File): Intent {
        val uri = FileProvider.getUriForFile(
            appContext,
            "${appContext.packageName}.fileprovider",
            apkFile,
        )
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, APK_MIME_TYPE)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    /** The [UpdateArchiveCheck] verdict on a downloaded APK, read with the package manager. */
    private fun archiveProblem(apk: File): String? {
        val pm = appContext.packageManager
        val archive = PackageReader.archiveInfo(pm, apk)
            ?: return "The downloaded file is not a readable Android app. It was deleted."
        val installed = PackageReader.installedInfo(pm, appContext.packageName)
        return UpdateArchiveCheck.problem(
            expectedPackage = appContext.packageName,
            installedVersionCode = PackageInfoCompat.getLongVersionCode(installed),
            installedSigners = PackageReader.signerDigests(installed),
            archivePackage = archive.packageName,
            archiveVersionCode = PackageInfoCompat.getLongVersionCode(archive),
            archiveSigners = PackageReader.signerDigests(archive),
        )
    }

    fun discardCachedApk() {
        cachedApkFile.delete()
    }

    private fun fetchText(
        url: String,
        maxBytes: Long,
        accept: String? = null,
    ): String? {
        val conn = openAllowedHttpsConnection(url, accept)
        return try {
            val code = conn.responseCode
            if (code != HttpURLConnection.HTTP_OK) throw HttpStatusException(code, httpFailureMessage(conn, code))
            readCappedUtf8(conn.inputStream, maxBytes)
        } finally {
            conn.disconnect()
        }
    }

    private fun httpFailureMessage(conn: HttpURLConnection, code: Int): String =
        GitHubReleaseParser.httpFailureMessage(
            code = code,
            retryAfterSeconds = conn.getHeaderField("Retry-After"),
            rateLimitRemaining = conn.getHeaderField("X-RateLimit-Remaining"),
            rateLimitResetEpochSeconds = conn.getHeaderField("X-RateLimit-Reset"),
            nowEpochSeconds = System.currentTimeMillis() / 1000L,
        )

    private fun openAllowedHttpsConnection(
        initialUrl: String,
        accept: String? = null,
    ): HttpsURLConnection {
        var currentUrl = initialUrl
        repeat(MAX_REDIRECTS + 1) {
            val parsed = URL(currentUrl)
            if (!parsed.protocol.equals("https", ignoreCase = true)) {
                throw SecurityException("Only HTTPS update URLs are allowed.")
            }
            val host = parsed.host.lowercase(Locale.ROOT)
            if (host !in ALLOWED_HOSTS) {
                throw SecurityException("Untrusted update host: $host")
            }
            // No credentials in the URL and no non-default port, on the
            // first request and on every redirect hop.
            if (parsed.userInfo != null || (parsed.port != -1 && parsed.port != 443)) {
                throw SecurityException("Untrusted update URL.")
            }
            val conn = (parsed.openConnection() as HttpsURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                useCaches = false
                setRequestProperty("User-Agent", "Kuki-Labu-Android")
                if (accept != null) setRequestProperty("Accept", accept)
            }
            val code = conn.responseCode
            if (code in REDIRECT_CODES) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (location.isNullOrBlank()) {
                    throw IOException("Empty redirect location.")
                }
                currentUrl = URL(parsed, location).toString()
            } else {
                return conn
            }
        }
        throw IOException("Too many redirects.")
    }

    private fun readCappedUtf8(input: InputStream, maxBytes: Long): String? {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8 * 1024)
        var total = 0L
        input.use { stream ->
            while (true) {
                val read = stream.read(buf)
                if (read == -1) break
                total += read
                if (total > maxBytes) return null
                out.write(buf, 0, read)
            }
        }
        return out.toString(Charsets.UTF_8.name())
    }

    private fun ByteArray.toUpperHex(): String =
        joinToString(separator = "") { b -> "%02X".format(Locale.ROOT, b) }

    companion object {
        private const val UPDATES_DIR = "updates"
        private const val APK_FILE_NAME = "kuki-labu-update.apk"
        private const val APK_MIME_TYPE = "application/vnd.android.package-archive"
        private const val MAX_APK_BYTES = 100L * 1024L * 1024L
        private const val BUFFER_BYTES = 64 * 1024
        private const val CONNECT_TIMEOUT_MS = 15_000
        private const val READ_TIMEOUT_MS = 30_000
        private const val MAX_REDIRECTS = 5
        private val REDIRECT_CODES = setOf(301, 302, 303, 307, 308)
        private val ALLOWED_HOSTS = setOf(
            "api.github.com",
            "github.com",
            "objects.githubusercontent.com",
            "release-assets.githubusercontent.com",
            "github-releases.githubusercontent.com",
        )
    }
}

/**
 * Package-manager reads for the archive check. Calls that exist only on
 * newer Android versions live in their own `@RequiresApi` objects, so the
 * updater itself never references a class missing on API 24.
 */
private object PackageReader {
    fun archiveInfo(pm: PackageManager, apk: File): PackageInfo? = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> Api33.archiveInfo(pm, apk.path, signingFlags())
        else -> @Suppress("DEPRECATION") pm.getPackageArchiveInfo(apk.path, signingFlags())
    }

    fun installedInfo(pm: PackageManager, packageName: String): PackageInfo = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> Api33.installedInfo(pm, packageName, signingFlags())
        else -> @Suppress("DEPRECATION") pm.getPackageInfo(packageName, signingFlags())
    }

    /** SHA-256 digests of the signing certificates; empty when Android did not report them. */
    fun signerDigests(info: PackageInfo): Set<String> {
        val signatures: Array<Signature>? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            Api28.signatures(info)
        } else {
            @Suppress("DEPRECATION")
            info.signatures
        }
        return signatures.orEmpty()
            .map { sig ->
                MessageDigest.getInstance("SHA-256").digest(sig.toByteArray())
                    .joinToString(separator = "") { b -> "%02X".format(Locale.ROOT, b) }
            }
            .toSet()
    }

    private fun signingFlags(): Int = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        PackageManager.GET_SIGNING_CERTIFICATES
    } else {
        @Suppress("DEPRECATION")
        PackageManager.GET_SIGNATURES
    }

    @RequiresApi(Build.VERSION_CODES.P)
    private object Api28 {
        fun signatures(info: PackageInfo): Array<Signature>? {
            val signing = info.signingInfo ?: return null
            return if (signing.hasMultipleSigners()) signing.apkContentsSigners else signing.signingCertificateHistory
        }
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private object Api33 {
        fun archiveInfo(pm: PackageManager, path: String, flags: Int): PackageInfo? =
            pm.getPackageArchiveInfo(path, PackageManager.PackageInfoFlags.of(flags.toLong()))

        fun installedInfo(pm: PackageManager, packageName: String, flags: Int): PackageInfo =
            pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(flags.toLong()))
    }
}

