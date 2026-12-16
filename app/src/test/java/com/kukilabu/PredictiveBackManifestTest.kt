package com.kukilabu

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Predictive back: the manifest opts in, so on Android 13–15 the Back
 * gesture previews where it goes — the screen before sliding back along
 * with the finger (the app's own predictive transitions), or the home
 * screen. Android 16 does this by default for an app targeting it.
 * Checked as text, like the backup rules.
 */
class PredictiveBackManifestTest {

    private fun repoRoot(): File {
        var dir: File? = File(System.getProperty("user.dir")).absoluteFile
        while (dir != null) {
            if (File(dir, "test-data/golden-search.tsv").isFile) return dir
            dir = dir.parentFile
        }
        throw AssertionError("repo root not found from ${System.getProperty("user.dir")}")
    }

    @Test
    fun theAppOptsIntoPredictiveBack() {
        val manifest = File(repoRoot(), "app/src/main/AndroidManifest.xml").readText()
        val application = manifest.substringAfter("<application").substringBefore(">")
        assertTrue(
            "the <application> element must set android:enableOnBackInvokedCallback=\"true\"",
            application.contains("android:enableOnBackInvokedCallback=\"true\""),
        )
    }
}
