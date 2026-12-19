package com.kukilabu.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SyncFileTest {

    private val full = SyncFile.of(
        favourites = listOf(SyncFile.Favourite("houbungla", 2, 10)),
        setlists = listOf(
            SyncFile.Setlist("a1", "Sunday", 30, listOf(Backup.Entry("houbungla", 2), Backup.Entry("ladeilhen", 3)), 31, 32),
        ),
        chords = listOf(SyncFile.Chords("houbungla", 2, "{key: G}\n[G]Amen\n", 40)),
        autoScroll = listOf(SyncFile.AutoScroll("houbungla", 2, 200, 50)),
    )

    @Test
    fun theFileReadsBackAsItWasWritten() {
        assertEquals(SyncFile.Decoded.Ok(full), SyncFile.parse(SyncFile.encode(full)))
        val wiped = SyncFile.wiped(99)
        assertEquals(SyncFile.Decoded.Ok(wiped), SyncFile.parse(SyncFile.encode(wiped)))
        assertTrue(wiped.isWiped)
        assertFalse(full.isWiped)
    }

    @Test
    fun anyFavouriteSetlistChordOrTimeIsARowToSync() {
        assertTrue(full.hasRows)
        assertFalse(SyncFile.of().hasRows)
        assertFalse(SyncFile.wiped(99).hasRows)
        assertTrue(SyncFile.of(favourites = full.favourites).hasRows)
        assertTrue(SyncFile.of(setlists = full.setlists).hasRows)
        assertTrue(SyncFile.of(chords = full.chords).hasRows)
        assertTrue(SyncFile.of(autoScroll = full.autoScroll).hasRows)
    }

    @Test
    fun otherJsonIsNotTheSyncFile() {
        assertEquals(SyncFile.Decoded.NotASyncFile, SyncFile.parse("not json"))
        assertEquals(SyncFile.Decoded.NotASyncFile, SyncFile.parse("{}"))
        assertEquals(SyncFile.Decoded.NotASyncFile, SyncFile.parse(Backup.encode(Backup.Contents(Backup.APP, Backup.FORMAT))))
    }

    @Test
    fun aNewerFormatOrAHugeFileIsRefused() {
        assertEquals(SyncFile.Decoded.TooNew, SyncFile.parse("""{"app":"kuki-labu-sync","format":3}"""))
        val many = (1..Backup.MAX_ROWS + 1).joinToString(",") { """{"book":"b","number":$it}""" }
        assertEquals(SyncFile.Decoded.TooLarge, SyncFile.parse("""{"app":"kuki-labu-sync","format":1,"favourites":[$many]}"""))
        assertEquals(SyncFile.Decoded.TooLarge, SyncFile.parse(" ".repeat(Backup.MAX_TEXT_CHARS + 1)))
    }

    @Test
    fun cleaningDropsUnusableRowsAndPutsEveryListInOneOrder() {
        val raw = SyncFile.of(
            favourites = listOf(
                SyncFile.Favourite("ladeilhen", 1), SyncFile.Favourite("", 1),
                SyncFile.Favourite("houbungla", 0), SyncFile.Favourite("houbungla", 5), SyncFile.Favourite("houbungla", 5),
            ),
            setlists = listOf(
                SyncFile.Setlist("b", "  Evening  ", createdAt = 2, entries = listOf(Backup.Entry("x", 1), Backup.Entry("x", 1), Backup.Entry("x", 0))),
                SyncFile.Setlist("", "No ID"),
                SyncFile.Setlist("a", "", createdAt = 1),
                SyncFile.Setlist("a", "Repeat", createdAt = 1),
            ),
            chords = listOf(SyncFile.Chords("houbungla", 2, " "), SyncFile.Chords("houbungla", 3, "x".repeat(Backup.MAX_CHORD_CHARS + 1))),
            autoScroll = listOf(SyncFile.AutoScroll("houbungla", 2, 5), SyncFile.AutoScroll("houbungla", 1, 9_999)),
        )
        val clean = SyncFile.clean(raw)
        assertEquals(listOf("houbungla" to 5, "ladeilhen" to 1), clean.favourites.map { it.book to it.number })
        // A setlist without a name is still synced: dropping it would remove it from every phone.
        assertEquals(listOf("a" to "", "b" to "Evening"), clean.setlists.map { it.id to it.name })
        assertEquals(listOf(Backup.Entry("x", 1)), clean.setlists[1].entries)
        assertTrue(clean.chords.isEmpty())
        assertEquals(
            listOf(AutoScrollMath.MAX_DURATION_SEC, AutoScrollMath.MIN_DURATION_SEC),
            clean.autoScroll.map { it.seconds },
        )
    }

    @Test
    fun perHymnTimesAsTheSettingsKeepThemBecomeTheFilesRows() {
        val rows = SyncFile.autoScrollRows(linkedMapOf("houbungla:2" to 200, "old:book:7" to 90, "nonumber" to 60, ":3" to 60, "x:0" to 60))
        assertEquals(listOf(SyncFile.AutoScroll("houbungla", 2, 200), SyncFile.AutoScroll("old:book", 7, 90)), rows)
    }
}
