package com.kukilabu.data.pack

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Hymn data schema 2 (D-198): a song has no language field and is named
 * "<book>-<number>". Songs written before it — kept hymn-database rows,
 * a kept hymn update — still carry language and must still read.
 */
class PackSongSchemaTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun schemaTwoSongReads() {
        val song = json.decodeFromString<PackSong>(
            """{"id":"houbungla-001","work":{"title":"Pathen"},"title":"Pathen","firstLine":"Pathen ka phat e",""" +
                """"verses":[["Pathen ka phat e (2)"]],"source":"test"}""",
        )
        assertEquals("houbungla-001", song.id)
        assertEquals("Pathen ka phat e (2)", song.verses.single().single())
    }

    @Test
    fun schemaOneSongWithLanguageStillReads() {
        val song = json.decodeFromString<PackSong>(
            """{"id":"t0001","work":{"title":"Pathen"},"language":"kuki","title":"Pathen",""" +
                """"firstLine":"Pathen ka phat e","verses":[["Pathen ka phat e"]],"source":"test"}""",
        )
        assertEquals("t0001", song.id)
        assertEquals("Pathen", song.title)
    }
}
