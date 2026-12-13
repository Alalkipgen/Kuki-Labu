package com.kukilabu.domain

import com.kukilabu.domain.model.EntryKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CollectionsMoveTest {
    private fun k(n: Int, book: String = "houbungla") = EntryKey(book, n)

    @Test fun findsTheSetlistWithTheSameNameIgnoringCase() {
        val setlists = listOf(1L to "Sunday Service", 2L to "Youth Night")
        assertEquals(2L, CollectionsMove.targetFor("youth night", setlists))
        assertEquals(2L, CollectionsMove.targetFor("  Youth Night ", setlists))
        assertNull(CollectionsMove.targetFor("Acoustic", setlists))
    }

    @Test fun addsOnlyMissingHymnsInCollectionOrder() {
        val present = listOf(k(93), k(1, "ladeilhen"))
        val incoming = listOf(k(7), k(93), k(8), k(7), k(1, "ladeilhen"), k(1))
        assertEquals(listOf(k(7), k(8), k(1)), CollectionsMove.entriesToAdd(present, incoming))
    }

    @Test fun aSecondRunAddsNothing() {
        val incoming = listOf(k(2), k(93), k(1, "lachom"))
        val afterFirstRun = CollectionsMove.entriesToAdd(emptyList(), incoming)
        assertEquals(incoming, afterFirstRun)
        assertEquals(emptyList<EntryKey>(), CollectionsMove.entriesToAdd(afterFirstRun, incoming))
    }
}
