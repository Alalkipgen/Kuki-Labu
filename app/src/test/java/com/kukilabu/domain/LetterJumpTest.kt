package com.kukilabu.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LetterJumpTest {

    @Test
    fun letterOfSkipsLeadingPunctuation() {
        assertEquals("K", LetterJump.letterOf("\"ka pathen\""))
        assertEquals("A", LetterJump.letterOf("(a) lungset"))
        assertEquals("#", LetterJump.letterOf("123"))
        assertEquals("#", LetterJump.letterOf(""))
    }

    @Test
    fun lettersInListsEachInitialOnce() {
        val letters = LetterJump.lettersIn(listOf("Ka pathen", "kei", "Jesu", "\"Lungset\"", "99"))
        assertEquals(setOf("K", "J", "L", "#"), letters)
        assertFalse("F" in letters)
    }

    @Test
    fun firstIndexOfFindsTheFirstTitleWithThatLetter() {
        val titles = listOf("Aw Pathen", "Ehe", "Jesu", "ka dinge", "Ka Pathen", "Lungset")
        assertEquals(3, LetterJump.firstIndexOf("K", titles))
        assertEquals(0, LetterJump.firstIndexOf("A", titles))
        assertEquals(-1, LetterJump.firstIndexOf("F", titles))
    }

    @Test
    fun alphabetIsAToZ() {
        assertEquals(26, LetterJump.ALPHABET.size)
        assertEquals("A", LetterJump.ALPHABET.first())
        assertEquals("Z", LetterJump.ALPHABET.last())
        assertTrue(LetterJump.ALPHABET.all { it.length == 1 })
    }
}
