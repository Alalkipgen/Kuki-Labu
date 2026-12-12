package com.kukilabu.data.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.kukilabu.domain.FoundUpdate
import com.kukilabu.domain.GitHubReleaseParser
import com.kukilabu.domain.Sha256Sums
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
                ) ?: return@withContext UpdateCheckResult.Error("Could not read GitHub Releases.")

                val candidate = GitHubReleaseParser.findCandidate(body, currentVersionName, json)
                if (candidate != null) {
                    UpdateCheckResult.Available(candidate)
                } else {
                    UpdateCheckResult.UpToDate
                }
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
                    return@withContext UpdateDownloadResult.Failed("Download failed (HTTP $code).")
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
            if (conn.responseCode != HttpURLConnection.HTTP_OK) return null
            readCappedUtf8(conn.inputStream, maxBytes)
        } finally {
            conn.disconnect()
        }
    }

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
