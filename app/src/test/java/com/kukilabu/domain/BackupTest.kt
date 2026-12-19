package com.kukilabu.domain

import com.kukilabu.domain.model.EntryKey
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupTest {

    private val full = Backup.Contents(
        app = Backup.APP,
        format = Backup.FORMAT,
        createdAt = 1_000,
        favourites = listOf(Backup.Favourite("houbungla", 2, 10)),
        history = listOf(Backup.Viewed("houbungla", 7, 20)),
        setlists = listOf(Backup.Setlist("Sunday", 30, listOf(Backup.Entry("houbungla", 2), Backup.Entry("ladeilhen", 3)))),
        chords = listOf(Backup.Chords("houbungla", 2, "{key: G}\n[G]Amen\n", 40)),
        settings = mapOf("theme" to JsonPrimitive("DARK"), "keep_screen_on" to JsonPrimitive(false)),
        collections = listOf(Backup.Collection("Christmas", 50, listOf(Backup.Entry("houbungla", 2)))),
    )

    @Test
    fun aBackupReadsBackAsItWasWritten() {
        assertEquals(Backup.Decoded.Ok(full), Backup.parse(Backup.encode(full)))
    }

    @Test
    fun collectionsNeedFormat2AndABackupWithoutThemStaysReadableByOlderApps() {
        assertEquals(2, Backup.formatFor(full.collections))
        assertEquals(1, Backup.formatFor(emptyList()))
        val counts = Backup.countsOf(full)
        assertEquals(1, counts.collections)
        assertTrue(!Backup.Restored(collections = 1).noRows)
        val old = """{"app":"kuki-labu","format":1,"favourites":[{"book":"houbungla","number":2}]}"""
        val parsed = Backup.parse(old) as Backup.Decoded.Ok
        assertTrue(parsed.contents.collections.isEmpty())
        val blank = """{"app":"kuki-labu","format":2,"collections":[{"name":"  "},{"name":"Youth","entries":[{"book":"","number":1},{"book":"b","number":1},{"book":"b","number":1}]}]}"""
        val cleaned = (Backup.parse(blank) as Backup.Decoded.Ok).contents.collections
        assertEquals(listOf(Backup.Collection("Youth", 0, listOf(Backup.Entry("b", 1)))), cleaned)
    }

    @Test
    fun otherJsonIsNotABackup() {
        assertEquals(Backup.Decoded.NotABackup, Backup.parse("not json"))
        assertEquals(Backup.Decoded.NotABackup, Backup.parse("{}"))
        assertEquals(Backup.Decoded.NotABackup, Backup.parse(SetlistShare.encode("Sunday", listOf(EntryKey("houbungla", 2)))))
        assertEquals(Backup.Decoded.NotABackup, Backup.parse("""{"app":"other","format":1}"""))
    }

    @Test
    fun aNewerFormatOrAHugeFileIsRefused() {
        assertEquals(Backup.Decoded.TooNew, Backup.parse("""{"app":"kuki-labu","format":3}"""))
        val many = (1..Backup.MAX_ROWS + 1).joinToString(",") { """{"book":"b","number":$it}""" }
        assertEquals(Backup.Decoded.TooLarge, Backup.parse("""{"app":"kuki-labu","format":1,"favourites":[$many]}"""))
        assertEquals(Backup.Decoded.TooLarge, Backup.parse(" ".repeat(Backup.MAX_TEXT_CHARS + 1)))
    }

    @Test
    fun unusableRowsAreDroppedAndUnknownFieldsIgnored() {
        val text = """
            {"app":"kuki-labu","format":1,"later":true,
             "favourites":[{"book":"houbungla","number":2},{"book":"","number":3},{"book":"houbungla","number":2}],
             "setlists":[{"name":"  ","entries":[]},{"name":" Youth ","entries":[{"book":"x","number":0},{"book":"x","number":1}]}],
             "chords":[{"book":"houbungla","number":2,"chordPro":"  "}]}
        """
        val contents = (Backup.parse(text) as Backup.Decoded.Ok).contents
        assertEquals(listOf(Backup.Favourite("houbungla", 2)), contents.favourites)
        assertEquals(listOf(Backup.Setlist("Youth", 0, listOf(Backup.Entry("x", 1)))), contents.setlists)
        assertTrue(contents.chords.isEmpty())
    }

    @Test
    fun settingsKeepTheirTypes() {
        val stored = mapOf<String, Any>("theme" to "DARK", "reader_text_step" to 3, "keep_screen_on" to false, "odd" to 1.5f)
        val back = Backup.settingValues(Backup.settingsOf(stored))
        assertEquals(stored - "odd", back)
        assertEquals("1", Backup.settingValues(mapOf("n" to JsonPrimitive("1")))["n"])
    }

    @Test
    fun aSetlistThePhoneHasIsNotAddedTwice() {
        val sunday = full.setlists.single()
        val reordered = sunday.copy(entries = sunday.entries.reversed())
        assertEquals(listOf(reordered), Backup.setlistsToAdd(listOf(sunday), listOf(sunday, reordered, reordered)))
    }

    @Test
    fun aNewerChordSheetWins() {
        val sheet = Backup.Chords("houbungla", 2, "[G]Amen", updatedAt = 50)
        val other = Backup.Chords("houbungla", 9, "[C]Amen", updatedAt = 5)
        val phone = mapOf(EntryKey("houbungla", 2) to 60L)
        assertEquals(listOf(other), Backup.chordsToSave(phone, listOf(sheet, other)))
        assertEquals(listOf(sheet, other), Backup.chordsToSave(mapOf(EntryKey("houbungla", 2) to 40L), listOf(sheet, other)))
    }

    @Test
    fun aHymnsOwnAutoScrollTimeOnThePhoneStays() {
        val phone = linkedMapOf("houbungla:2" to 120, "houbungla:7" to 200)
        val backup = linkedMapOf("houbungla:2" to 300, "ladeilhen:3" to 90)
        val merged = Backup.mergedPerSong(phone, backup)
        assertEquals(mapOf("houbungla:2" to 120, "houbungla:7" to 200, "ladeilhen:3" to 90), merged)
        // The backup's hymns come first, so the phone's own are the most recent and kept longest.
        assertEquals(listOf("ladeilhen:3", "houbungla:2", "houbungla:7"), merged.keys.toList())
    }

    @Test
    fun savedThemesAreAddedByNameUpToTheLimit() {
        fun theme(id: String, name: String) = SavedCustomTheme(id, name, "LIQUID_GLASS", UiVariantOverrides())
        val phone = listOf(theme("a", "Choir"))
        val backup = listOf(theme("b", " choir"), theme("c", "Youth"), theme("d", "Night"))
        assertEquals(listOf("a", "c"), Backup.mergedThemes(phone, backup, max = 2).map { it.id })
    }

    @Test
    fun recentSearchesKeepThePhonesFirst() {
        assertEquals(listOf("amen", "lungdam", "pathen"), Backup.mergedSearches(listOf("amen", "lungdam"), listOf("pathen", "amen", ""), 5))
        assertEquals(listOf("amen"), Backup.mergedSearches(listOf("amen", "lungdam"), listOf("pathen"), 1))
    }

    @Test
    fun countsSayWhatAFileHolds() {
        val counts = Backup.countsOf(full)
        assertEquals(Backup.Restored(favourites = 1, history = 1, setlists = 1, chords = 1, settings = 2, collections = 1), counts)
        assertTrue(!counts.noRows)
        assertTrue(Backup.Restored(settings = 3).noRows)
    }

    @Test
    fun theFileIsNamedByDate() {
        assertEquals("Kuki-Labu backup 2026-12-17.json", Backup.fileName("2026-12-17"))
    }
}
