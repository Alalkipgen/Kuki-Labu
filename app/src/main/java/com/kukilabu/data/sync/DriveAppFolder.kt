package com.kukilabu.data.sync

import com.kukilabu.domain.Backup
import com.kukilabu.domain.SyncFile
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.UUID
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * The reader's Google Drive app folder over Drive's REST API (Drive sync;
 * see docs/DECISIONS.md): find, read, write and delete the sync file, and
 * say whose account it is. Everything goes to the app folder under the
 * `drive.appdata` scope. The access token comes from [token] for each
 * call and is never kept here. Plain java.net — no Google library.
 *
 * Failures are [DriveException]s; any other IOException means the network
 * did not get through.
 */
class DriveAppFolder(
    private val token: suspend () -> String,
    private val apiBase: String = "https://www.googleapis.com",
    private val maxFileBytes: Int = Backup.MAX_TEXT_CHARS,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) {
    data class FileInfo(val id: String, val version: Long)

    data class Account(val permissionId: String, val email: String, val name: String, val photoUrl: String?)

    /** The sync files and the server's clock when it listed them (for the sync's clock offset), if it said. */
    data class Listing(val files: List<FileInfo>, val serverTime: Long?)

    sealed class DriveException(message: String) : IOException(message) {
        /** The token expired or the reader took the app's access away: sign in again. */
        class Unauthorized : DriveException("Drive refused the sign-in")
        class StorageFull : DriveException("Google Drive storage is full")
        class RateLimited : DriveException("Drive asked to slow down")
        class NotFound : DriveException("No such file on Drive")
        class TooLarge : DriveException("Drive sent more than a sync file can hold")
        class Failed(val code: Int, val reason: String?) : DriveException("Drive answered $code ${reason.orEmpty()}")
    }

    /** Every sync file in the app folder, oldest first; more than one means two phones created it at once. */
    suspend fun syncFiles(): Listing {
        val q = "name = '${SyncFile.NAME}' and trashed = false"
        val reply = call(
            "GET",
            "/drive/v3/files?spaces=appDataFolder&orderBy=createdTime&pageSize=100" +
                "&fields=${enc("files(id,version)")}&q=${enc(q)}",
        )
        val files = json.decodeFromString(FileList.serializer(), reply.text()).files
        return Listing(files.map { FileInfo(it.id, it.version.toLongOrNull() ?: 0) }, reply.serverTime)
    }

    suspend fun read(id: String): String =
        call("GET", "/drive/v3/files/${enc(id)}?alt=media", maxBytes = maxFileBytes).text()

    suspend fun create(text: String): FileInfo {
        val boundary = "kuki-labu-" + UUID.randomUUID()
        val metadata = """{"name":"${SyncFile.NAME}","parents":["appDataFolder"],"mimeType":"application/json"}"""
        val body = "--$boundary\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n$metadata\r\n" +
            "--$boundary\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n$text\r\n--$boundary--\r\n"
        val reply = call(
            "POST", "/upload/drive/v3/files?uploadType=multipart&fields=id,version",
            body.toByteArray(), "multipart/related; boundary=$boundary",
        )
        return fileInfo(reply)
    }

    suspend fun overwrite(id: String, text: String): FileInfo {
        val reply = call(
            "PATCH", "/upload/drive/v3/files/${enc(id)}?uploadType=media&fields=id,version",
            text.toByteArray(), "application/json; charset=UTF-8",
        )
        return fileInfo(reply)
    }

    /** Deletes the file; one already gone counts as deleted. */
    suspend fun delete(id: String) {
        try {
            call("DELETE", "/drive/v3/files/${enc(id)}")
        } catch (e: DriveException.NotFound) {
            // Already gone: what was asked for.
        }
    }

    suspend fun account(): Account {
        val fields = enc("user(displayName,emailAddress,photoLink,permissionId)")
        val reply = call("GET", "/drive/v3/about?fields=$fields")
        val user = json.decodeFromString(About.serializer(), reply.text()).user
        return Account(user.permissionId, user.emailAddress, user.displayName, user.photoLink)
    }

    private fun fileInfo(reply: Reply): FileInfo {
        val file = json.decodeFromString(DriveFile.serializer(), reply.text())
        return FileInfo(file.id, file.version.toLongOrNull() ?: 0)
    }

    private class Reply(val bytes: ByteArray, val serverTime: Long?) {
        fun text() = bytes.toString(Charsets.UTF_8)
    }

    private suspend fun call(
        method: String,
        path: String,
        body: ByteArray? = null,
        contentType: String? = null,
        maxBytes: Int = MAX_REPLY_BYTES,
    ): Reply {
        val bearer = token()
        return withContext(io) {
            val conn = URL(apiBase + path).openConnection() as HttpURLConnection
            try {
                conn.connectTimeout = CONNECT_TIMEOUT_MS
                conn.readTimeout = READ_TIMEOUT_MS
                conn.useCaches = false
                conn.instanceFollowRedirects = false
                // HttpURLConnection has no PATCH; Google's APIs take the override header.
                if (method == "PATCH") {
                    conn.requestMethod = "POST"
                    conn.setRequestProperty("X-HTTP-Method-Override", "PATCH")
                } else {
                    conn.requestMethod = method
                }
                conn.setRequestProperty("Authorization", "Bearer $bearer")
                conn.setRequestProperty("User-Agent", "Kuki-Labu-Android")
                if (body != null) {
                    conn.doOutput = true
                    conn.setRequestProperty("Content-Type", contentType)
                    conn.setFixedLengthStreamingMode(body.size)
                    conn.outputStream.use { it.write(body) }
                }
                val code = conn.responseCode
                val ok = code in 200..299
                val bytes = (if (ok) conn.inputStream else conn.errorStream)?.use { readAtMost(it, maxBytes) }
                if (!ok) throw failure(code, bytes?.toString(Charsets.UTF_8))
                Reply(bytes ?: throw DriveException.TooLarge(), conn.getHeaderFieldDate("Date", 0L).takeIf { it > 0 })
            } finally {
                conn.disconnect()
            }
        }
    }

    private fun failure(code: Int, text: String?): DriveException {
        val reason = text?.let { runCatching { json.decodeFromString(ErrorReply.serializer(), it).error }.getOrNull() }
            ?.let { it.errors.firstOrNull()?.reason ?: it.status }
        return when {
            // A token without the Drive scope (the reader unticked it) is as good as none.
            code == 401 || reason == "insufficientPermissions" -> DriveException.Unauthorized()
            code == 404 -> DriveException.NotFound()
            code == 429 || reason in RATE_LIMITS -> DriveException.RateLimited()
            reason == "storageQuotaExceeded" -> DriveException.StorageFull()
            else -> DriveException.Failed(code, reason)
        }
    }

    @Serializable private class FileList(val files: List<DriveFile> = emptyList())
    @Serializable private class DriveFile(val id: String, val version: String = "0")
    @Serializable private class About(val user: User)
    @Serializable private class User(
        val permissionId: String,
        val emailAddress: String = "",
        val displayName: String = "",
        val photoLink: String? = null,
    )
    @Serializable private class ErrorReply(val error: ErrorBody)
    @Serializable private class ErrorBody(val status: String? = null, val errors: List<ErrorItem> = emptyList())
    @Serializable private class ErrorItem(val reason: String? = null)

    private companion object {
        const val CONNECT_TIMEOUT_MS = 15_000
        const val READ_TIMEOUT_MS = 30_000
        const val MAX_REPLY_BYTES = 256 * 1024
        val RATE_LIMITS = setOf("userRateLimitExceeded", "rateLimitExceeded", "dailyLimitExceeded")
        val json = Json { ignoreUnknownKeys = true }

        fun enc(s: String): String = URLEncoder.encode(s, "UTF-8")

        /** At most [max] bytes, or null when there are more. */
        fun readAtMost(input: InputStream, max: Int): ByteArray? {
            val out = ByteArrayOutputStream()
            val buf = ByteArray(8 * 1024)
            while (true) {
                val n = input.read(buf)
                if (n < 0) return out.toByteArray()
                if (out.size() + n > max) return null
                out.write(buf, 0, n)
            }
        }
    }
}
