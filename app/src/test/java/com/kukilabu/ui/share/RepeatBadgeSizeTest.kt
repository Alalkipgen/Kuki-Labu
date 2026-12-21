package com.kukilabu.ui.share

import com.kukilabu.ui.reader.BADGE_TEXT
import com.kukilabu.ui.reader.CHORD_LYRIC_LINE
import com.kukilabu.ui.reader.REPEAT_BADGE_HEIGHT
import com.kukilabu.ui.reader.REPEAT_BADGE_WIDTH
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The ×n repeat pill (D-205): the lyric card draws it as the reader does, and it fits a lyric line. */
class RepeatBadgeSizeTest {

    @Test
    fun `the card's repeat pill is the reader's`() {
        assertEquals(REPEAT_BADGE_WIDTH, LyricCardLayout.REPEAT_BADGE_WIDTH, 0f)
        assertEquals(REPEAT_BADGE_HEIGHT, LyricCardLayout.REPEAT_BADGE_HEIGHT, 0f)
        assertEquals(BADGE_TEXT, LyricCardLayout.REPEAT_BADGE_TEXT, 0f)
    }

    @Test
    fun `the pill is no taller than a lyric line and its label fits inside it`() {
        assertTrue(REPEAT_BADGE_HEIGHT <= CHORD_LYRIC_LINE)
        assertTrue(REPEAT_BADGE_HEIGHT <= LyricCardLayout.LYRIC_LINE_HEIGHT)
        assertTrue(BADGE_TEXT < REPEAT_BADGE_HEIGHT)
        assertTrue(REPEAT_BADGE_WIDTH > REPEAT_BADGE_HEIGHT)
    }
}
