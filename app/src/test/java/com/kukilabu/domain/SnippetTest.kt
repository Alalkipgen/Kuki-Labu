package com.kukilabu.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SnippetTest {
    private val lines = listOf(
        "Morning Praise (Sample)",
        "Wake the morning with a song",
        "Sing, sing, the day is new,",
        "Heaven's mercy shines on you.",
    )

    @Test fun phraseMatchHighlightsThePhrase() {
        val r = Snippet.find(lines, "day is new", emptyMap())
        assertEquals("Sing, sing, the day is new,", r?.line)
        assertEquals(listOf(16..25), r?.spans)
    }

    @Test fun punctuationFallsBackToTokenSpans() {
        // The normalized query is "sing sing"; the raw line has commas,
        // so the phrase itself is not a substring — tokens are located.
        val r = Snippet.find(lines, "sing sing", emptyMap())
        assertEquals("Sing, sing, the day is new,", r?.line)
        assertEquals(listOf(0..3, 6..9), r?.spans)
    }

    @Test fun firstMatchingLineWins() {
        val r = Snippet.find(lines, "morning", emptyMap())
        assertEquals("Morning Praise (Sample)", r?.line)
    }

    /** D-42: a later line with the whole phrase beats an earlier line with one word of it. */
    @Test fun wholePhraseLineBeatsAnEarlierTokenLine() {
        val r = Snippet.find(listOf("Ka Lal lenna gam", "Pakai vetan ka lennau gam"), "ka lenna", emptyMap())
        assertEquals("Pakai vetan ka lennau gam", r?.line)
        assertEquals(listOf(12..19), r?.spans)
        val token = Snippet.find(listOf("Ka Lal lenna gam", "Other line"), "ka lenna", emptyMap())
        assertEquals("Ka Lal lenna gam", token?.line)
    }

    @Test fun noMatchReturnsNull() {
        assertNull(Snippet.find(lines, "zanzibar", emptyMap()))
    }

    /** Review F4: corpus lines use ’ while users type '; the word must still be highlighted. */
    @Test fun typographicApostropheIsHighlighted() {
        val r = Snippet.find(listOf("Ka’n lungset nangma"), "ka'n lungset", emptyMap())
        assertEquals("Ka’n lungset nangma", r?.line)
        assertEquals(listOf(0..11), r?.spans)
        val token = Snippet.find(listOf("Ka’n lungset nangma"), "ka'n", emptyMap())
        assertEquals(listOf(0..3), token?.spans)
    }

    @Test fun highlightFoldKeepsOffsets() {
        val raw = "Ka’N ‘Lungset’ Pa"
        assertEquals(raw.length, Snippet.foldForHighlight(raw).length)
        assertEquals("ka'n 'lungset' pa", Snippet.foldForHighlight(raw))
    }

    @Test fun shortQueryReturnsNull() {
        assertNull(Snippet.find(lines, "si", emptyMap()))
    }

    @Test
    fun windowStartsNearALateMatchAtAWordStart() {
        val line = "Lungset nangma lhaget jeng a ka lenna gamthip"
        val i = line.indexOf("ka lenna")
        val w = Snippet.window(line, listOf(i until i + 8))
        assertTrue(w.line, w.line.startsWith("…"))
        assertEquals("ka lenna", w.line.substring(w.spans.single()))
        assertTrue(w.line, w.line.length < line.length)
        // An early match keeps the whole line.
        val early = Snippet.window("Ka lenna gamthip", listOf(0..7))
        assertEquals("Ka lenna gamthip", early.line)
        assertEquals(listOf(0..7), early.spans)
        assertEquals("abc", Snippet.window("abc", emptyList()).line)
    }
}
