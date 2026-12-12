package com.kukilabu.domain

import org.junit.Assert.assertEquals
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
