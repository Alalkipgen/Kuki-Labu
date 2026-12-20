package com.kukilabu.ui.settings

import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Test

/** A sheet shows a download's progress only while the download runs. */
class DownloadProgressTest {
    @Test
    fun progressShowsWhileTheDownloadRuns() = runBlocking {
        val shown = mutableListOf<Int>()
        val download = launch { awaitCancellation() }
        val report = progressWhileActive(this, download) { shown += it }
        report(10)
        report(20)
        yield()
        assertEquals(listOf(10, 20), shown)
        download.cancel()
    }

    @Test
    fun progressAfterCancelIsDropped() = runBlocking {
        val shown = mutableListOf<Int>()
        val download = launch { awaitCancellation() }
        val report = progressWhileActive(this, download) { shown += it }
        report(10)
        yield()
        // On its way from the download's thread when Cancel is tapped.
        report(40)
        download.cancel()
        report(70)
        yield()
        assertEquals(listOf(10), shown)
    }
}
