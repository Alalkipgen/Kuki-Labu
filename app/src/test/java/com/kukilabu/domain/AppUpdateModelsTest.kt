package com.kukilabu.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateModelsTest {

    @Test
    fun releaseVersion_parsesAndOrdersSemverCorrectly() {
        val v010 = ReleaseVersion.parse("0.1.0")
        val v020 = ReleaseVersion.parse("v0.2.0")
        val v100Beta2 = ReleaseVersion.parse("v1.0.0-beta.2")
        val v100Beta10 = ReleaseVersion.parse("v1.0.0-beta.10")
        val v100 = ReleaseVersion.parse("v1.0.0")

        assertNotNull(v010)
        assertNotNull(v020)
        assertNotNull(v100Beta2)
        assertNotNull(v100Beta10)
        assertNotNull(v100)

        assertTrue(v010!! < v020!!)
        assertTrue(v020 < v100Beta2!!)
        assertTrue(v100Beta2 < v100Beta10!!)
        assertTrue(v100Beta10 < v100!!)
        assertEquals("v0.2.0", v020.label)
        assertNull(ReleaseVersion.parse("not-a-version"))
    }

    @Test
    fun sha256Sums_parsesLfCrlfAndRejectsConflictingDuplicates() {
        val hashA = "a".repeat(64)
        val hashB = "b".repeat(64)
        val valid = "$hashA  app-release.apk\r\n$hashB *other.apk\n"
        assertEquals(hashA.uppercase(), Sha256Sums.find(valid, "app-release.apk"))
        assertEquals(hashB.uppercase(), Sha256Sums.find(valid, "other.apk"))
        assertNull(Sha256Sums.find(valid, "missing.apk"))

        val conflicting = "$hashA  app-release.apk\n$hashB  app-release.apk\n"
        assertNull(Sha256Sums.find(conflicting, "app-release.apk"))
    }

    @Test
    fun gitHubReleaseParser_picksHighestStableReleaseWithValidApkAndSums() {
        val json = """
            [
              {
                "tag_name": "v2.0.0",
                "draft": true,
                "prerelease": false,
                "html_url": "https://github.com/Alalkipgen/Kuki-Labu/releases/tag/v2.0.0",
                "body": "Draft release",
                "assets": [
                  {
                    "name": "app-release.apk",
                    "state": "uploaded",
                    "size": 7500000,
                    "browser_download_url": "https://github.com/Alalkipgen/Kuki-Labu/releases/download/v2.0.0/app-release.apk"
                  }
                ]
              },
              {
                "tag_name": "v1.1.0-rc.1",
                "draft": false,
                "prerelease": true,
                "html_url": "https://github.com/Alalkipgen/Kuki-Labu/releases/tag/v1.1.0-rc.1",
                "body": "Prerelease",
                "assets": [
                  {
                    "name": "app-release.apk",
                    "state": "uploaded",
                    "size": 7500000,
                    "browser_download_url": "https://github.com/Alalkipgen/Kuki-Labu/releases/download/v1.1.0-rc.1/app-release.apk"
                  }
                ]
              },
              {
                "tag_name": "v0.2.0",
                "draft": false,
                "prerelease": false,
                "published_at": "2026-12-12T10:00:00Z",
                "html_url": "https://github.com/Alalkipgen/Kuki-Labu/releases/tag/v0.2.0",
                "body": "## What's New\r\n- Fresh UI",
                "assets": [
                  {
                    "name": "app-release.apk",
                    "state": "uploaded",
                    "size": 7506471,
                    "browser_download_url": "https://github.com/Alalkipgen/Kuki-Labu/releases/download/v0.2.0/app-release.apk"
                  },
                  {
                    "name": "SHA256SUMS.txt",
                    "state": "uploaded",
                    "size": 92,
                    "browser_download_url": "https://github.com/Alalkipgen/Kuki-Labu/releases/download/v0.2.0/SHA256SUMS.txt"
                  }
                ]
              }
            ]
        """.trimIndent()

        val found = GitHubReleaseParser.findCandidate(json, "0.1.0")
        assertNotNull(found)
        assertEquals("v0.2.0", found!!.version.label)
        assertEquals("app-release.apk", found.apkName)
        assertEquals(7506471L, found.apkSize)
        assertEquals(
            "https://github.com/Alalkipgen/Kuki-Labu/releases/download/v0.2.0/SHA256SUMS.txt",
            found.sumsUrl,
        )
        assertEquals("## What's New\n- Fresh UI", found.notes)

        // Already on 0.2.0 -> no update
        assertNull(GitHubReleaseParser.findCandidate(json, "0.2.0"))
    }

    /** Review F6: the download URL is parsed, not prefix-matched. */
    @Test
    fun downloadUrl_acceptsOnlyTagSlashAssetUnderTheRepo() {
        val p = GitHubReleaseParser.DOWNLOAD_PREFIX
        assertTrue(GitHubReleaseParser.isAllowedDownloadUrl(p + "v0.2.0/kuki-labu-0.2.0.apk"))
        assertTrue(GitHubReleaseParser.isAllowedDownloadUrl(p + "v0.2.0/SHA256SUMS.txt", "v0.2.0", "SHA256SUMS.txt"))
        val rejected = listOf(
            p + "../../../attacker/repo/releases/download/v9.9.9/evil.apk",
            p + "v0.2.0/../../../../attacker/evil.apk",
            p + "./v0.2.0/app.apk",
            p + "v0.2.0/./app.apk",
            p + "v0.2.0/..",
            p + "%2e%2e/%2e%2e/attacker/app.apk",
            p + "v0.2.0%2fapp.apk",
            p + "v0.2.0/app.apk?x=1",
            p + "v0.2.0/app.apk#frag",
            p + "v0.2.0/app .apk",
            p + "v0.2.0\\app.apk",
            p + "v0.2.0/extra/app.apk",
            p + "v0.2.0/",
            p + "/app.apk",
            "https://github.com/Alalkipgen/Kuki-Labu-evil/releases/download/v0.2.0/app.apk",
            "https://github.com.evil.example/Alalkipgen/Kuki-Labu/releases/download/v0.2.0/app.apk",
            "http://github.com/Alalkipgen/Kuki-Labu/releases/download/v0.2.0/app.apk",
            "https://user@github.com/Alalkipgen/Kuki-Labu/releases/download/v0.2.0/app.apk",
            "",
            null,
        )
        for (url in rejected) assertFalse("accepted: $url", GitHubReleaseParser.isAllowedDownloadUrl(url))
        // Bound to the release entry it came from.
        assertFalse(GitHubReleaseParser.isAllowedDownloadUrl(p + "v0.1.0/app.apk", expectedTag = "v0.2.0"))
        assertFalse(GitHubReleaseParser.isAllowedDownloadUrl(p + "v0.2.0/other.apk", expectedAsset = "app.apk"))
    }

    @Test
    fun releaseWhoseAssetUrlPointsAtAnotherTag_isNotOffered() {
        val json = """
            [{"tag_name": "v0.3.0", "draft": false, "prerelease": false,
              "assets": [{"name": "app-release.apk", "state": "uploaded", "size": 10,
                "browser_download_url": "https://github.com/Alalkipgen/Kuki-Labu/releases/download/v0.1.0/app-release.apk"}]}]
        """.trimIndent()
        assertNull(GitHubReleaseParser.findCandidate(json, "0.2.0"))
    }

    @Test
    fun httpFailureMessage_explainsRateLimits() {
        val now = 1_000_000L
        val limited = GitHubReleaseParser.httpFailureMessage(403, null, "0", (now + 600).toString(), now)
        assertTrue(limited, limited.contains("limiting") && limited.contains("10 min"))
        val retry = GitHubReleaseParser.httpFailureMessage(429, "90", null, null, now)
        assertTrue(retry, retry.contains("2 min"))
        val unknownWait = GitHubReleaseParser.httpFailureMessage(429, null, null, null, now)
        assertTrue(unknownWait, unknownWait.contains("limiting") && unknownWait.contains("later"))
        val forbidden = GitHubReleaseParser.httpFailureMessage(403, null, "42", null, now)
        assertTrue(forbidden, forbidden.contains("403") && !forbidden.contains("limiting"))
        assertTrue(GitHubReleaseParser.httpFailureMessage(500, null, null, null, now).contains("500"))
    }

    @Test
    fun archiveCheck_acceptsOnlyANewerBuildOfThisAppFromTheSameSigner() {
        val key = setOf("AA11")
        fun check(pkg: String? = "com.kukilabu.app", code: Long = 300, signers: Set<String> = key, installed: Set<String> = key) =
            UpdateArchiveCheck.problem("com.kukilabu.app", 200, installed, pkg, code, signers)
        assertNull(check())
        assertNotNull("different package", check(pkg = "com.attacker.app"))
        assertNotNull("unreadable package", check(pkg = null))
        assertNotNull("same versionCode", check(code = 200))
        assertNotNull("downgrade", check(code = 100))
        assertNotNull("different signer", check(signers = setOf("BB22")))
        // Rotation history: one shared certificate is enough.
        assertNull(check(signers = setOf("OLD0", "AA11")))
        // Signer unreadable on old Android: skipped (the system installer still enforces it).
        assertNull(check(signers = emptySet()))
        assertNull(check(installed = emptySet()))
    }

    @Test
    fun displayLabel_neverInventsAVersion() {
        assertEquals("v0.2.0", ReleaseVersion.displayLabel("0.2.0"))
        assertEquals("v0.0.0-dev", ReleaseVersion.displayLabel("0.0.0-dev"))
        assertEquals("unknown", ReleaseVersion.displayLabel("unknown"))
    }

    @Test
    fun releaseVersionCode_matchesTheReleaseWorkflowFormula() {
        // release.yml and app/build.gradle.kts derive versionCode as
        // MAJOR*10000 + MINOR*100 + PATCH; the parser's bounds (major <= 999,
        // minor/patch <= 99) keep that strictly increasing with the version.
        fun code(v: ReleaseVersion) = v.major * 10000 + v.minor * 100 + v.patch
        val ordered = listOf("0.1.0", "0.2.0", "0.2.99", "0.99.0", "1.0.0", "999.99.99")
            .map { ReleaseVersion.parse(it)!! }
        ordered.zipWithNext { a, b -> assertTrue("$a < $b", code(a) < code(b)) }
        assertEquals(200, code(ReleaseVersion.parse("v0.2.0")!!))
        assertNull(ReleaseVersion.parse("v0.2.100"))
    }
}
