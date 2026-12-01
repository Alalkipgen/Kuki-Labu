package com.kukilabu.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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

    @Test fun noMatchReturnsNull() {
        assertNull(Snippet.find(lines, "zanzibar", emptyMap()))
    }

    @Test fun shortQueryReturnsNull() {
        assertNull(Snippet.find(lines, "si", emptyMap()))
    }
}
