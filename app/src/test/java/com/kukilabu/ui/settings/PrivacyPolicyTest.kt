package com.kukilabu.ui.settings

import com.kukilabu.data.sync.DRIVE_APPDATA_SCOPE
import com.kukilabu.domain.GitHubReleaseParser
import com.kukilabu.domain.HymnDataPolicy
import com.kukilabu.domain.SyncFile
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

/**
 * About › Privacy policy and Google's consent screen link to the page the
 * Website workflow publishes from `site/` with GitHub Pages; the owner's
 * setup guide gives Google the same addresses. Read as text, like the
 * backup rules: a wrong address would otherwise only show as a broken
 * link on a phone or a refused consent screen.
 */
class PrivacyPolicyTest {

    private fun repoRoot(): File {
        var dir: File? = File(System.getProperty("user.dir")).absoluteFile
        while (dir != null) {
            if (File(dir, "AGENTS.md").isFile && File(dir, "docs/DRIVE-SYNC-SETUP.md").isFile) return dir
            dir = dir.parentFile
        }
        throw AssertionError("repo root not found from ${System.getProperty("user.dir")}")
    }

    /** github.com/Owner/Repo → https://owner.github.io/Repo/ — where GitHub Pages puts a project site. */
    private val pagesHome: String = run {
        val (owner, repo) = GitHubReleaseParser.REPO_PAGE_URL.removePrefix("https://github.com/").split('/')
        "https://${owner.lowercase()}.github.io/$repo/"
    }

    @Test
    fun aboutLinksToThePolicyOnThisRepositorysPagesSite() {
        assertEquals("${pagesHome}privacy.html", PRIVACY_POLICY_URL)
    }

    @Test
    fun theSetupGuideGivesGoogleTheSameAddressesScopeAndPackage() {
        val guide = File(repoRoot(), "docs/DRIVE-SYNC-SETUP.md").readText()
        assertTrue(guide.contains("`$pagesHome`"))
        assertTrue(guide.contains("`$PRIVACY_POLICY_URL`"))
        assertTrue(guide.contains("`${pagesHome.removePrefix("https://").substringBefore('/')}`"))
        assertTrue(guide.contains(DRIVE_APPDATA_SCOPE))
        val gradle = File(repoRoot(), "app/build.gradle.kts").readText()
        val appId = Regex("""applicationId\s*=\s*"([^"]+)"""").find(gradle)!!.groupValues[1]
        assertTrue(guide.contains("package `$appId`"))
    }

    /** The page itself lives in `site/` (its own checks: tool/test_site.py); here it must name what the code uses. */
    @Test
    fun thePolicyPageNamesTheSyncFileAndScopeTheCodeUses() {
        val page = File(repoRoot(), "site/privacy.html")
        assumeTrue("site/ is not on this branch yet", page.isFile)
        val text = page.readText()
        assertTrue(text.contains(SyncFile.NAME))
        assertTrue(text.contains(DRIVE_APPDATA_SCOPE.substringAfterLast('/')))
        assertTrue(text.contains("Limited Use"))
    }

    /** Hymn updates download from their own public repository; the policy names it. */
    @Test
    fun thePolicyPageNamesTheHymnUpdatesRepository() {
        val page = File(repoRoot(), "site/privacy.html")
        assumeTrue("site/ is not on this branch yet", page.isFile)
        assertTrue(page.readText().contains("github.com/${HymnDataPolicy.REPO}"))
    }
}
