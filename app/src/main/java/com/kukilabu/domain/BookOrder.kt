package com.kukilabu.domain

import com.kukilabu.domain.model.BookInfo

/**
 * The books' order everywhere — the Library, the keypad (from the
 * Library or the lyrics page), Search and Saved: Houbungla, Ladeilhen,
 * Lachom, then any other book by title. The repository hands the books
 * out in it.
 */
object BookOrder {
    private val leading = listOf("houbung", "ladeilhen", "lachom")

    fun rank(book: BookInfo): Int {
        val id = book.id.lowercase()
        val title = book.title.lowercase()
        val i = leading.indexOfFirst { id.startsWith(it) || title.startsWith(it) }
        return if (i < 0) leading.size else i
    }

    fun sorted(books: List<BookInfo>): List<BookInfo> =
        books.sortedWith(compareBy<BookInfo> { rank(it) }.thenBy { it.title.lowercase() })
}
