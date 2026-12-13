package com.kukilabu.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReadingFormatTest {

    @Test
    fun lineSpacingShowsOneDecimalWithADot() {
        assertEquals("1.3", ReadingFormat.lineSpacing(1.3f))
        assertEquals("1.5", ReadingFormat.lineSpacing(1.5f))
        assertEquals("1.8", ReadingFormat.lineSpacing(1.8f))
        assertEquals("2.0", ReadingFormat.lineSpacing(2f))
    }

    @Test
    fun textSizeInputTakesUpToTwoDigits() {
        assertTrue(ReadingFormat.acceptsTextSizeInput(""))
        assertTrue(ReadingFormat.acceptsTextSizeInput("4"))
        assertTrue(ReadingFormat.acceptsTextSizeInput("40"))
        assertFalse(ReadingFormat.acceptsTextSizeInput("400"))
        assertFalse(ReadingFormat.acceptsTextSizeInput("1a"))
        assertFalse(ReadingFormat.acceptsTextSizeInput("-1"))
    }

    @Test
    fun parsedTextSizeMustBeInsideTheRange() {
        val range = 10..40
        assertEquals(10, ReadingFormat.parseTextSize("10", range))
        assertEquals(40, ReadingFormat.parseTextSize("40", range))
        assertEquals(16, ReadingFormat.parseTextSize(" 16 ", range))
        assertNull(ReadingFormat.parseTextSize("9", range))
        assertNull(ReadingFormat.parseTextSize("41", range))
        assertNull(ReadingFormat.parseTextSize("", range))
    }
}
