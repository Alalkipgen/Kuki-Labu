package com.kukilabu.ui.share

import org.junit.Assert.assertEquals
import org.junit.Test

class LyricCardLayoutTest {

    @Test
    fun `sizes are 1080 wide in the three shapes`() {
        assertEquals(1350, LyricCardAspect.PORTRAIT.height)
        assertEquals(1920, LyricCardAspect.STORY.height)
        assertEquals(1080, LyricCardAspect.SQUARE.height)
        LyricCardAspect.entries.forEach { assertEquals(1080, it.width) }
    }

    @Test
    fun `story keeps clear of the story app chrome`() {
        val story = LyricCardLayout.metrics(LyricCardAspect.STORY)
        assertEquals(230f, story.padTop)
        assertEquals(190f, story.padBottom)
        assertEquals(76, story.startLyricPx)
        assertEquals(66, LyricCardLayout.metrics(LyricCardAspect.PORTRAIT).startLyricPx)
        assertEquals(58, LyricCardLayout.metrics(LyricCardAspect.SQUARE).startLyricPx)
    }

    @Test
    fun `lyrics shrink two pixels at a time and stop at 34`() {
        assertEquals(66, LyricCardLayout.fitLyricPx(66) { true })
        assertEquals(60, LyricCardLayout.fitLyricPx(66) { it <= 60 })
        assertEquals(34, LyricCardLayout.fitLyricPx(66) { false })
        assertEquals(34, LyricCardLayout.fitLyricPx(76) { it < 30 })
    }

    @Test
    fun `subtitle is book then section in capitals`() {
        assertEquals("HOUBUNGLA · VERSE 1", LyricCardLayout.subtitle("Houbungla", "Verse 1"))
        assertEquals("CHORUS", LyricCardLayout.subtitle(null, "Chorus"))
        assertEquals("CHORUS", LyricCardLayout.subtitle(" ", "Chorus"))
    }

    @Test
    fun `three digit numbers get the smaller badge text`() {
        assertEquals(50f, LyricCardLayout.badgeTextPx("#2"))
        assertEquals(50f, LyricCardLayout.badgeTextPx("#99"))
        assertEquals(42f, LyricCardLayout.badgeTextPx("#247"))
    }

    @Test
    fun `stored choice falls back to Ocean and 4 to 5`() {
        assertEquals(LyricCardStyle.SPOTIFY_OCEAN, LyricCardLayout.storedStyle(null))
        assertEquals(LyricCardStyle.SPOTIFY_OCEAN, LyricCardLayout.storedStyle("GONE"))
        assertEquals(LyricCardStyle.PAPER, LyricCardLayout.storedStyle("PAPER"))
        assertEquals(LyricCardAspect.PORTRAIT, LyricCardLayout.storedAspect(null))
        assertEquals(LyricCardAspect.PORTRAIT, LyricCardLayout.storedAspect("WIDE"))
        assertEquals(LyricCardAspect.STORY, LyricCardLayout.storedAspect("STORY"))
    }

    @Test
    fun `all eight colours are offered`() {
        assertEquals(
            listOf("Ocean", "Midnight", "Emerald", "Sunset", "Rose", "Velvet", "Parchment", "Neon"),
            LyricCardStyle.entries.map { it.label },
        )
    }
}
