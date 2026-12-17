package com.kukilabu.data

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Backup rules (docs/PLAN.md): the manifest must declare deliberate
 * rules, and the rules must keep what only the user can recreate
 * (user.db — favourites, history, setlists — and the settings
 * DataStore) while leaving out the hymn corpus (hymns.db), which the
 * app re-imports from the bundled pack on first launch. Checked as
 * text, like the golden-search harness reads its TSV: a typo here
 * would otherwise only surface on a phone that died.
 */
class BackupRulesTest {

    private fun repoRoot(): File {
        var dir: File? = File(System.getProperty("user.dir")).absoluteFile
        while (dir != null) {
            if (File(dir, "test-data/golden-search.tsv").isFile) return dir
            dir = dir.parentFile
        }
        throw AssertionError("repo root not found from ${System.getProperty("user.dir")}")
    }

    private fun resXml(root: File, name: String): String {
        val f = File(root, "app/src/main/res/xml/$name")
        assertTrue("missing rules file: ${f.path}", f.isFile)
        return f.readText()
    }

    @Test
    fun manifestDeclaresBothRuleSets() {
        val manifest = File(repoRoot(), "app/src/main/AndroidManifest.xml").readText()
        assertTrue(
            "manifest must point at the data extraction rules",
            manifest.contains("android:dataExtractionRules=\"@xml/data_extraction_rules\""),
        )
        assertTrue(
            "manifest must point at the legacy full-backup rules",
            manifest.contains("android:fullBackupContent=\"@xml/backup_rules\""),
        )
    }

    @Test
    fun rulesKeepUserDataAndLeaveOutTheCorpus() {
        val root = repoRoot()
        for (name in listOf("data_extraction_rules.xml", "backup_rules.xml")) {
            val xml = resXml(root, name)
            assertTrue("$name must include user.db", xml.contains("<include domain=\"database\" path=\"user.db\" />"))
            assertTrue(
                "$name must include the settings DataStore",
                xml.contains("path=\"datastore/settings.preferences_pb\""),
            )
            assertTrue(
                "$name must leave out hymns.db (no rule may name it: an exclude of a path no include covers is a lint error)",
                !xml.contains("path=\"hymns.db\""),
            )
            // Drive sync's account and agreed copy belong to this phone: a restored
            // phone signs in again and its first sync merges.
            assertTrue("$name must leave out Drive sync's own files", !xml.contains("sync"))
        }
    }
}
