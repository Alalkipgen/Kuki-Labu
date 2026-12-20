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

    @Test fun twoMapsUsedAtOnceEachNormalizeWithTheirOwn() {
        // A hymn update's import normalizes with the new map while a
        // search still uses the old one: each must get its own result.
        val old = mapOf("aw" to "o")
        val new = mapOf("aw" to "u", "awn" to "an")
        val failures = java.util.concurrent.atomic.AtomicInteger()
        val threads = listOf(old to "on", new to "an").map { (variants, expected) ->
            Thread {
                repeat(10_000) {
                    if (Normalize.text("Awn", variants) != expected) failures.incrementAndGet()
                }
            }
        }
        threads.forEach { it.start() }
        threads.forEach { it.join() }
        assertEquals(0, failures.get())
    }
}
