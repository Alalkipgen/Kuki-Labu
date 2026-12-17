package com.kukilabu.data.sync

import com.kukilabu.data.sync.DriveAppFolder.DriveException
import com.kukilabu.domain.SyncFile
import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import java.net.URLDecoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test

/** The Drive client against a local stand-in for Drive's REST API. */
class DriveAppFolderTest {

    private class Seen(
        val method: String,
        val override: String?,
        val path: String,
        val query: Map<String, String>,
        val auth: String?,
        val contentType: String?,
        val body: String,
    )

    private class Canned(val code: Int, val body: String = "")

    private lateinit var server: HttpServer
    private val seen = mutableListOf<Seen>()
    private val replies = ArrayDeque<Canned>()
    private var tokens = 0

    private fun drive(maxFileBytes: Int = 1_000_000) = DriveAppFolder(
        token = { tokens++; "tok$tokens" },
        apiBase = "http://127.0.0.1:${server.address.port}",
        maxFileBytes = maxFileBytes,
        io = Dispatchers.IO,
    )

    @Before fun start() {
        server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/") { ex ->
            val query = ex.requestURI.rawQuery.orEmpty().split('&').filter { it.isNotEmpty() }.associate {
                val (k, v) = (it.split('=', limit = 2) + "").take(2)
                URLDecoder.decode(k, "UTF-8") to URLDecoder.decode(v, "UTF-8")
            }
            synchronized(seen) {
                seen += Seen(
                    ex.requestMethod,
                    ex.requestHeaders.getFirst("X-HTTP-Method-Override"),
                    ex.requestURI.rawPath,
                    query,
                    ex.requestHeaders.getFirst("Authorization"),
                    ex.requestHeaders.getFirst("Content-Type"),
                    ex.requestBody.readBytes().toString(Charsets.UTF_8),
                )
            }
            val reply = synchronized(replies) { replies.removeFirstOrNull() } ?: Canned(500)
            val bytes = reply.body.toByteArray()
            ex.sendResponseHeaders(reply.code, if (bytes.isEmpty()) -1 else bytes.size.toLong())
            if (bytes.isNotEmpty()) ex.responseBody.use { it.write(bytes) }
            ex.close()
        }
        server.start()
    }

    @After fun stop() = server.stop(0)

    private fun reply(code: Int, body: String = "") = replies.addLast(Canned(code, body))

    private fun error(code: Int, reason: String) =
        reply(code, """{"error":{"code":$code,"errors":[{"domain":"usageLimits","reason":"$reason"}],"message":"x"}}""")

    @Test fun `lists the sync files in the app folder with the bearer token and server time`() = runBlocking {
        reply(200, """{"files":[{"id":"a","version":"7"},{"id":"b","version":"12","name":"ignored"}]}""")
        val before = System.currentTimeMillis()
        val listing = drive().syncFiles()

        assertEquals(listOf(DriveAppFolder.FileInfo("a", 7), DriveAppFolder.FileInfo("b", 12)), listing.files)
        val time = listing.serverTime!!
        assertTrue(time in before - 2_000..System.currentTimeMillis() + 2_000)
        val req = seen.single()
        assertEquals("GET", req.method)
        assertEquals("/drive/v3/files", req.path)
        assertEquals("appDataFolder", req.query["spaces"])
        assertEquals("createdTime", req.query["orderBy"])
        assertEquals("name = '${SyncFile.NAME}' and trashed = false", req.query["q"])
        assertEquals("files(id,version)", req.query["fields"])
        assertEquals("Bearer tok1", req.auth)
    }

    @Test fun `an empty app folder lists no files`() = runBlocking {
        reply(200, "{}")
        assertEquals(emptyList<DriveAppFolder.FileInfo>(), drive().syncFiles().files)
    }

    @Test fun `creates the file in the app folder in one multipart upload`() = runBlocking {
        reply(200, """{"id":"new","version":"1"}""")
        val text = """{"app":"kuki-labu-sync","note":"Pathian a hmangaih"}"""

        assertEquals(DriveAppFolder.FileInfo("new", 1), drive().create(text))
        val req = seen.single()
        assertEquals("POST", req.method)
        assertEquals("/upload/drive/v3/files", req.path)
        assertEquals("multipart", req.query["uploadType"])
        val boundary = req.contentType!!.substringAfter("multipart/related; boundary=")
        assertTrue(boundary.isNotEmpty())
        val parts = req.body.split("--$boundary")
        assertEquals("--\r\n", parts.last())
        assertTrue(parts[1].contains(""""name":"${SyncFile.NAME}""""))
        assertTrue(parts[1].contains(""""parents":["appDataFolder"]"""))
        assertTrue(parts[2].endsWith("\r\n\r\n$text\r\n"))
    }

    @Test fun `overwrites the file's content as a PATCH through the override header`() = runBlocking {
        reply(200, """{"id":"abc","version":"8"}""")

        assertEquals(DriveAppFolder.FileInfo("abc", 8), drive().overwrite("abc", "{\"x\":1}"))
        val req = seen.single()
        assertEquals("POST", req.method)
        assertEquals("PATCH", req.override)
        assertEquals("/upload/drive/v3/files/abc", req.path)
        assertEquals("media", req.query["uploadType"])
        assertTrue(req.contentType!!.startsWith("application/json"))
        assertEquals("{\"x\":1}", req.body)
    }

    @Test fun `reads the file's content as UTF-8`() = runBlocking {
        val text = """{"name":"Ka Pathian — ဘုရားသခင်"}"""
        reply(200, text)

        assertEquals(text, drive().read("abc"))
        val req = seen.single()
        assertEquals("GET", req.method)
        assertEquals("/drive/v3/files/abc", req.path)
        assertEquals("media", req.query["alt"])
    }

    @Test fun `a file bigger than a sync file can be is refused, not read`() = runBlocking {
        reply(200, "12345678901")
        try {
            drive(maxFileBytes = 10).read("abc")
            fail("expected TooLarge")
        } catch (e: DriveException.TooLarge) {
            // expected
        }
        reply(200, "1234567890")
        assertEquals("1234567890", drive(maxFileBytes = 10).read("abc"))
    }

    @Test fun `Drive's refusals become the matching failures`() = runBlocking {
        fun case(setUp: () -> Unit, expected: (DriveException) -> Boolean) = setUp to expected
        val cases = listOf(
            case({ reply(401, """{"error":{"code":401,"status":"UNAUTHENTICATED"}}""") }) { it is DriveException.Unauthorized },
            case({ error(403, "insufficientPermissions") }) { it is DriveException.Unauthorized },
            case({ error(403, "storageQuotaExceeded") }) { it is DriveException.StorageFull },
            case({ error(403, "userRateLimitExceeded") }) { it is DriveException.RateLimited },
            case({ error(403, "rateLimitExceeded") }) { it is DriveException.RateLimited },
            case({ reply(429) }) { it is DriveException.RateLimited },
            case({ error(404, "notFound") }) { it is DriveException.NotFound },
            case({ error(403, "appNotAuthorizedToFile") }) {
                it is DriveException.Failed && it.code == 403 && it.reason == "appNotAuthorizedToFile"
            },
            case({ reply(503, "<html>busy</html>") }) { it is DriveException.Failed && it.code == 503 && it.reason == null },
        )
        cases.forEachIndexed { i, (setUp, expected) ->
            setUp()
            try {
                drive().read("abc")
                fail("case $i: expected a failure")
            } catch (e: DriveException) {
                assertTrue("case $i: got $e", expected(e))
            }
        }
    }

    @Test fun `deleting removes the file, and one already gone counts as deleted`() = runBlocking {
        reply(204)
        drive().delete("abc")
        error(404, "notFound")
        drive().delete("gone")

        assertEquals(listOf("DELETE", "DELETE"), seen.map { it.method })
        assertEquals(listOf("/drive/v3/files/abc", "/drive/v3/files/gone"), seen.map { it.path })
    }

    @Test fun `deleting still fails when Drive refuses for another reason`() = runBlocking {
        reply(401)
        try {
            drive().delete("abc")
            fail("expected Unauthorized")
        } catch (e: DriveException.Unauthorized) {
            // expected
        }
    }

    @Test fun `says whose Drive it is`() = runBlocking {
        reply(
            200,
            """{"user":{"kind":"drive#user","displayName":"Lal Thang","emailAddress":"lal@example.com",""" +
                """"photoLink":"https://lh3.example/p.jpg","permissionId":"0123456789"}}""",
        )

        val account = drive().account()
        assertEquals(DriveAppFolder.Account("0123456789", "lal@example.com", "Lal Thang", "https://lh3.example/p.jpg"), account)
        assertEquals("user(displayName,emailAddress,photoLink,permissionId)", seen.single().query["fields"])
    }

    @Test fun `an account without a photo has none`() = runBlocking {
        reply(200, """{"user":{"permissionId":"9","emailAddress":"a@b.c","displayName":"A"}}""")
        assertNull(drive().account().photoUrl)
    }

    @Test fun `asks for a fresh token on every call`() = runBlocking {
        reply(200, "{}")
        reply(200, "{}")
        val drive = drive()
        drive.syncFiles()
        drive.syncFiles()
        assertEquals(listOf("Bearer tok1", "Bearer tok2"), seen.map { it.auth })
    }
}
