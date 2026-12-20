package com.kukilabu.data.update

import com.kukilabu.domain.GitHubReleaseParser
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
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

/** A non-200 answer from GitHub, with the message to show for it. */
internal class HttpStatusException(val code: Int, message: String) : IOException(message)

/** An answer larger than the caller allows; not an I/O failure, so never shown as "offline". */
class ResponseTooLargeException(message: String) : Exception(message)

/** A download that is not the size it was announced as. */
class DownloadSizeException(message: String) : Exception(message)

/**
 * What the hymn data updater needs from the network; [GitHubHttps] in the
 * app, a fake in tests.
 */
interface HymnDataFetcher {
    /** GETs [url], at most [maxBytes] (else [ResponseTooLargeException]); non-200 answers throw an IOException. */
    fun fetchBytes(url: String, maxBytes: Long): ByteArray

    /**
     * Streams [url] into [target]: exactly [size] bytes, else
     * [DownloadSizeException]. Reports whole percents to [onProgress] and
     * returns the lowercase SHA-256 of what was written.
     */
    suspend fun download(url: String, target: File, size: Long, onProgress: (Int) -> Unit): String
}

/**
 * HTTPS to GitHub only, shared by the app updater and the hymn data
 * updater: no networking library ([HttpsURLConnection]); every request and
 * every redirect hop must be HTTPS to an allowed GitHub host on the
 * default port with no credentials in the URL; answers are size-capped.
 */
internal object GitHubHttps : HymnDataFetcher {
    private const val CONNECT_TIMEOUT_MS = 15_000
    private const val READ_TIMEOUT_MS = 30_000
    private const val MAX_REDIRECTS = 5
    private const val BUFFER_BYTES = 64 * 1024
    private val REDIRECT_CODES = setOf(301, 302, 303, 307, 308)
    private val ALLOWED_HOSTS = setOf(
        "api.github.com",
        "github.com",
        "objects.githubusercontent.com",
        "release-assets.githubusercontent.com",
        "github-releases.githubusercontent.com",
    )

    /** The body of [url] as UTF-8, or null when it is larger than [maxBytes]. */
    fun fetchText(url: String, maxBytes: Long, accept: String? = null): String? =
        fetchCapped(url, maxBytes, accept)?.toString(Charsets.UTF_8.name())

    override fun fetchBytes(url: String, maxBytes: Long): ByteArray =
        fetchCapped(url, maxBytes, null)?.toByteArray()
            ?: throw ResponseTooLargeException("GitHub sent more than $maxBytes bytes.")

    private fun fetchCapped(url: String, maxBytes: Long, accept: String?): ByteArrayOutputStream? {
        val conn = openAllowedHttpsConnection(url, accept)
        return try {
            val code = conn.responseCode
            if (code != HttpURLConnection.HTTP_OK) throw HttpStatusException(code, httpFailureMessage(conn, code))
            readCapped(conn.inputStream, maxBytes)
        } finally {
            conn.disconnect()
        }
    }

    override suspend fun download(url: String, target: File, size: Long, onProgress: (Int) -> Unit): String {
        val conn = openAllowedHttpsConnection(url)
        try {
            val code = conn.responseCode
            if (code != HttpURLConnection.HTTP_OK) throw HttpStatusException(code, httpFailureMessage(conn, code))
            val declared = conn.contentLengthLong
            if (declared > 0L && declared != size) throw DownloadSizeException("announced $declared bytes, expected $size")
            val digest = MessageDigest.getInstance("SHA-256")
            val buffer = ByteArray(BUFFER_BYTES)
            var written = 0L
            var lastPercent = -1
            conn.inputStream.use { input ->
                FileOutputStream(target).use { output ->
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val read = input.read(buffer)
                        // A read can block for seconds: a download cancelled
                        // meanwhile writes and reports nothing more.
                        currentCoroutineContext().ensureActive()
                        if (read == -1) break
                        written += read
                        if (written > size) throw DownloadSizeException("more than the expected $size bytes")
                        digest.update(buffer, 0, read)
                        output.write(buffer, 0, read)
                        val percent = ((written * 100L) / size).toInt().coerceIn(0, 100)
                        if (percent != lastPercent) {
                            lastPercent = percent
                            onProgress(percent)
                        }
                    }
                    output.fd.sync()
                }
            }
            if (written != size) throw DownloadSizeException("got $written bytes, expected $size")
            return digest.digest().joinToString("") { "%02x".format(Locale.ROOT, it) }
        } finally {
            conn.disconnect()
        }
    }

    fun httpFailureMessage(conn: HttpURLConnection, code: Int): String =
        GitHubReleaseParser.httpFailureMessage(
            code = code,
            retryAfterSeconds = conn.getHeaderField("Retry-After"),
            rateLimitRemaining = conn.getHeaderField("X-RateLimit-Remaining"),
            rateLimitResetEpochSeconds = conn.getHeaderField("X-RateLimit-Reset"),
            nowEpochSeconds = System.currentTimeMillis() / 1000L,
        )

    fun openAllowedHttpsConnection(initialUrl: String, accept: String? = null): HttpsURLConnection {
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

    private fun readCapped(input: InputStream, maxBytes: Long): ByteArrayOutputStream? {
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
        return out
    }
}
