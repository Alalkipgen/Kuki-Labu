package com.kukilabu.domain

import com.kukilabu.domain.model.BookInfo
import org.junit.Assert.assertEquals
import org.junit.Test

class BookOrderTest {
    private fun book(id: String, title: String) = BookInfo(id, title, null, "permission", 1)

    @Test fun houbunglaLadeilhenLachomThenTheRestByTitle() {
        val books = listOf(
            book("lachom", "Lachom"),
            book("zeta", "Zeta"),
            book("houbungla", "Houbungla"),
            book("alpha", "Alpha"),
            book("ladeilhen", "Ladeilhen"),
        )
        assertEquals(
            listOf("houbungla", "ladeilhen", "lachom", "alpha", "zeta"),
            BookOrder.sorted(books).map { it.id },
        )
    }

    @Test fun matchesOnTitleWhenTheIdDiffers() {
        assertEquals(0, BookOrder.rank(book("hb", "Houbungla Thah")))
        assertEquals(3, BookOrder.rank(book("x", "Other")))
    }
}
