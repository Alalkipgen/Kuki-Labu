package com.kukilabu.domain

import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull

class NumberJumpTest {
    @Test fun bareNumber() {
        assertEquals(JumpTarget(null, 145), NumberJump.parse("145"))
    }

    @Test fun bookCodeAndNumber() {
        assertEquals(JumpTarget("hb", 145), NumberJump.parse("HB 145"))
        assertEquals(JumpTarget("houbungla", 3), NumberJump.parse("Houbungla 3"))
    }

    @Test fun rejectsNonJumps() {
        assertNull(NumberJump.parse("abc"))
        assertNull(NumberJump.parse("12a"))
        assertNull(NumberJump.parse("0"))
        assertNull(NumberJump.parse("morning praise"))
        assertNull(NumberJump.parse(""))
    }
}
