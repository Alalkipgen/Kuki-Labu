package com.kukilabu.data

import com.kukilabu.data.pack.PackImporter
import com.kukilabu.data.pack.PackPerson
import com.kukilabu.data.pack.PackSong
import com.kukilabu.data.pack.PackWork
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PackImporterSearchTextTest {
    @Test
    fun searchBodyIncludesWriterAndComposerAliases() {
        val song = PackSong(
            id = "test-song",
            work = PackWork(
                title = "Test Work",
                writer = PackPerson("Writer Name", listOf("Writer Alias")),
                composer = PackPerson("Composer Name", listOf("Composer Alias")),
            ),
            title = "Printed Title",
            firstLine = "First line",
            verses = listOf(listOf("Verse line")),
            source = "test",
        )

        val body = PackImporter.searchBodyText(song)

        assertTrue(body.contains("Writer Name"))
        assertTrue(body.contains("Writer Alias"))
        assertTrue(body.contains("Composer Name"))
        assertTrue(body.contains("Composer Alias"))
    }

    @Test
    fun searchBodyLeavesRepeatMarksOut() {
        val song = PackSong(
            id = "test-song",
            work = PackWork(title = "Test Work"),
            title = "Printed Title",
            firstLine = "Hossana Chungnung pen'a",
            verses = listOf(
                listOf("Hossana (3) Chungnung pen'a (2)", "{Hiche Pathen nipha hi,", "Van tonsot ol kihetna.} (2)"),
            ),
            chorus = listOf("Pathen Amen (2)."),
            source = "test",
        )

        val body = PackImporter.normalizedSearchBody(song, emptyMap())

        assertTrue(body.contains("hossana chungnung pen'a hiche pathen"))
        assertTrue(body.contains("kihetna pathen amen"))
        assertFalse(body.any { it.isDigit() })
        val unmarked = song.copy(
            verses = listOf(listOf("Hossana Chungnung pen'a", "Hiche Pathen nipha hi,", "Van tonsot ol kihetna.")),
            chorus = listOf("Pathen Amen."),
        )
        assertEquals(PackImporter.normalizedSearchBody(unmarked, emptyMap()), body)
    }
}
