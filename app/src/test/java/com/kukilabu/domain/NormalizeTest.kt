package com.kukilabu.domain

import org.junit.Test
import org.junit.Assert.assertEquals

class NormalizeTest {
    @Test fun lowercasesAndStripsPunctuation() {
        assertEquals("pakai taona", Normalize.text("Pakai, Taona!", emptyMap()))
    }

    @Test fun collapsesWhitespace() {
        assertEquals("a b c", Normalize.text("  a   b	c ", emptyMap()))
    }

    @Test fun keepsApostrophes() {
        assertEquals("ka'hin", Normalize.text("Ka'hin", emptyMap()))
    }

    @Test fun foldsTypographicApostrophes() {
        // Corpus titles use ’ (U+2019); queries typed with a straight
        // apostrophe must land on the same normalized form.
        assertEquals("semkit'uvin", Normalize.text("Semkit’uvin", emptyMap()))
        assertEquals("semkit'uvin", Normalize.text("Semkit'uvin", emptyMap()))
        assertEquals("gam'a", Normalize.text("Gam‘a", emptyMap()))
    }

    @Test fun appliesVariantsLongestFirst() {
        val variants = mapOf("aw" to "o", "awn" to "on")
        assertEquals("on", Normalize.text("Awn", variants))
        assertEquals("o", Normalize.text("Aw", variants))
    }
}
