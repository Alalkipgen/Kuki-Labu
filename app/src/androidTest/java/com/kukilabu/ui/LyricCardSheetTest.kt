package com.kukilabu.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kukilabu.data.prefs.ThemeChoice
import com.kukilabu.ui.reader.LyricCardSheet
import com.kukilabu.ui.reader.LyricSection
import com.kukilabu.ui.share.LyricCardAspect
import com.kukilabu.ui.share.LyricCardRenderer
import com.kukilabu.ui.share.LyricCardStyle
import com.kukilabu.ui.theme.KukiLabuTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The lyric card sheet (D-48): the preview follows section, colour and
 * size; the eight colours are cards to swipe through, with a dot each
 * to jump to; all three sizes are offered; Share image hands back
 * exactly what the preview showed. The renderer draws every size
 * at 1080 wide, and the preview is the same image scaled.
 */
@RunWith(AndroidJUnit4::class)
class LyricCardSheetTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private var shared: Triple<LyricSection, LyricCardStyle, LyricCardAspect>? = null

    private val sections = listOf(
        LyricSection("Verse 1", listOf("First line of the verse", "Second line of the verse")),
        LyricSection("Chorus", listOf("The chorus line")),
        LyricSection("Verse 2", listOf("Another verse")),
    )

    private fun showSheet(style: LyricCardStyle = LyricCardStyle.SPOTIFY_OCEAN, aspect: LyricCardAspect = LyricCardAspect.PORTRAIT) {
        composeRule.setContent {
            KukiLabuTheme(choice = ThemeChoice.LIGHT, systemDark = false) {
                LyricCardSheet(
                    number = 2,
                    title = "A Title Long Enough To Need Two Lines On The Card",
                    bookTitle = "Houbungla",
                    solfa = "Doh is C · m",
                    sections = sections,
                    initialSection = 0,
                    initialStyle = style,
                    initialAspect = aspect,
                    onShare = { section, s, a -> shared = Triple(section, s, a) },
                    onDismiss = {},
                )
            }
        }
    }

    private fun dot(colour: String) = hasContentDescription(colour) and isSelectable()

    private fun preview(section: String, colour: String, size: String) =
        hasContentDescription("Lyric card preview: $section, $colour, $size")

    @Test
    fun choicesUpdateThePreviewAndShareHandsThemBack() {
        showSheet()
        composeRule.waitUntilExactlyOneExists(preview("Verse 1", "Ocean", "4:5"), TIMEOUT_MS)

        composeRule.onNodeWithContentDescription("9:16 Story").performScrollTo().performClick()
        composeRule.waitUntilExactlyOneExists(preview("Verse 1", "Ocean", "9:16"), TIMEOUT_MS)

        composeRule.onNode(hasText("Chorus") and isSelectable()).performScrollTo().performClick()
        composeRule.onNode(dot("Rose")).performScrollTo().performClick()
        composeRule.waitUntilExactlyOneExists(preview("Chorus", "Rose", "9:16"), TIMEOUT_MS)

        assertNull(shared)
        composeRule.onNodeWithContentDescription("Share image").performScrollTo().performClick()
        composeRule.waitUntil(TIMEOUT_MS) { shared != null }
        assertEquals("Chorus", shared!!.first.label)
        assertEquals(LyricCardStyle.SAKURA_ROSE, shared!!.second)
        assertEquals(LyricCardAspect.STORY, shared!!.third)
    }

    @Test
    fun opensWithTheLastSharedColourAndSizeAndOffersAllEight() {
        showSheet(style = LyricCardStyle.PAPER, aspect = LyricCardAspect.SQUARE)
        composeRule.waitUntilExactlyOneExists(preview("Verse 1", "Parchment", "1:1"), TIMEOUT_MS)
        val names = listOf("Ocean", "Midnight", "Emerald", "Sunset", "Rose", "Velvet", "Parchment", "Neon")
        assertEquals(names, LyricCardStyle.entries.map { composeRule.activity.getString(it.nameRes) })
        names.forEach { name -> composeRule.onNode(dot(name)).performScrollTo() }
        composeRule.onNode(dot("Parchment")).assertIsSelected()
    }

    @Test
    fun swipingTheCardsPicksTheColour() {
        showSheet()
        composeRule.waitUntilExactlyOneExists(preview("Verse 1", "Ocean", "4:5"), TIMEOUT_MS)
        composeRule.onNodeWithTag("lyric_card_preview").performTouchInput { swipeLeft() }
        composeRule.waitUntilExactlyOneExists(preview("Verse 1", "Midnight", "4:5"), TIMEOUT_MS)
        composeRule.onNode(dot("Midnight")).assertIsSelected()
        composeRule.onNode(dot("Ocean")).assertIsNotSelected()
        composeRule.onNode(dot("Midnight")).assertHeightIsAtLeast(48.dp)

        composeRule.onNodeWithContentDescription("Share image").performScrollTo().performClick()
        composeRule.waitUntil(TIMEOUT_MS) { shared != null }
        assertEquals(LyricCardStyle.MIDNIGHT, shared!!.second)
    }

    @Test
    fun sectionChipsAreFullTouchTargets() {
        showSheet()
        sections.forEach { section ->
            composeRule.onNode(hasText(section.label) and isSelectable()).assertHeightIsAtLeast(48.dp)
        }
    }

    @Test
    fun rendererDrawsEachSizeAt1080WideAndScalesThePreview() {
        LyricCardAspect.entries.forEach { aspect ->
            val full = LyricCardRenderer.renderBitmap(
                lyricLines = (1..20).joinToString("\n") { "A long lyric line that has to wrap on the card $it" },
                hymnTitle = "A Title Long Enough To Need Two Lines On The Card, And Then Some More Words",
                subtitle = "Houbungla · Verse 1",
                solfa = null,
                style = LyricCardStyle.PAPER,
                aspect = aspect,
                hymnNumber = 247,
            )
            assertEquals(1080, full.width)
            assertEquals(aspect.height, full.height)
            full.recycle()
            val small = LyricCardRenderer.renderBitmap(
                lyricLines = "One line",
                hymnTitle = "Short",
                subtitle = "Lachom · Chorus",
                solfa = "Doh is E♭ · d",
                style = LyricCardStyle.OBSIDIAN_NEON,
                aspect = aspect,
                hymnNumber = 2,
                scale = 0.5f,
            )
            assertEquals(540, small.width)
            assertEquals(aspect.height / 2, small.height)
            small.recycle()
        }
    }

    private companion object {
        const val TIMEOUT_MS = 15_000L
    }
}
