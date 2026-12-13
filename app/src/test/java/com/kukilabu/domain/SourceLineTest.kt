package com.kukilabu.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class SourceLineTest {

    @Test
    fun dropsTheBracketedNote() {
        assertEquals("Houbungla, hymn 2", SourceLine.display("Houbungla, hymn 2 (owner-provided JSON, 2026-12-02)"))
        assertEquals("Lachom, hymn 14", SourceLine.display("Lachom, hymn 14 (owner-provided JSON, 2026-12-02)"))
    }

    @Test
    fun keepsALineWithoutANote() {
        assertEquals("Ladeilhen, hymn 7", SourceLine.display("  Ladeilhen, hymn 7 "))
    }

    @Test
    fun keepsABracketOnlyLineAsWritten() {
        assertEquals("(unknown)", SourceLine.display("(unknown)"))
    }
}
