package com.kukilabu.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DidYouMeanTest {
    private val vocab = setOf(
        "morning", "praise", "evening", "prayer", "river", "song",
        "wake", "the", "with", "flow", "on", "day", "is", "done",
    )

    @Test fun transposedLettersAreCorrected() {
        assertEquals("morning", DidYouMean.suggest("mornign", vocab, emptyMap()))
    }

    @Test fun onlyTheUnknownTokenIsCorrected() {
        assertEquals("morning praise", DidYouMean.suggest("mornign praise", vocab, emptyMap()))
    }

    @Test fun knownWordsYieldNoSuggestion() {
        assertNull(DidYouMean.suggest("morning praise", vocab, emptyMap()))
    }

    @Test fun unrelatedWordYieldsNoSuggestion() {
        assertNull(DidYouMean.suggest("zanzibar", vocab, emptyMap()))
    }

    @Test fun editDistanceBasics() {
        assertEquals(0, DidYouMean.editDistance("river", "river"))
        assertEquals(1, DidYouMean.editDistance("river", "rivers"))
        assertEquals(2, DidYouMean.editDistance("mornign", "morning"))
        assertEquals(3, DidYouMean.editDistance("", "abc"))
    }
}
