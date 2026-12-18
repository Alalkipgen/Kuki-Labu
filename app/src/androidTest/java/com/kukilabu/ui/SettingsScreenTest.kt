package com.kukilabu.ui

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kukilabu.KukiLabuApp
import com.kukilabu.MainActivity
import com.kukilabu.data.prefs.ThemeChoice
import com.kukilabu.data.prefs.UiStyle
import com.kukilabu.data.prefs.UserSettings
import com.kukilabu.domain.AccentColorVariant
import com.kukilabu.domain.BookBarHeight
import com.kukilabu.domain.BookBarStyle
import com.kukilabu.domain.CornerRadiusVariant
import com.kukilabu.domain.HymnListLayout
import com.kukilabu.domain.ListDensityVariant
import com.kukilabu.domain.LyricsHeaderStyle
import com.kukilabu.domain.UiVariantOverrides
import com.kukilabu.domain.model.EntryKey
import kotlin.math.abs
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The Settings tab (see docs/DECISIONS.md D-49): the Text & spacing and
 * Auto-scroll sheets change the setting at once and the Reading rows
 * show it, About opens the offline licence texts, and Reset to default
 * puts the reading settings back while favourites, setlists and history
 * stay, and the screen has no Preview card. Rows are scrolled clear of the floating tab dock before a tap
 * (D-52). Settings and user.db persist on a reused emulator, so each test
 * restores what it changed. No sleeps — every step waits on semantics
 * or on the settings store.
 */
@RunWith(AndroidJUnit4::class)
class SettingsScreenTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private val container get() = (composeRule.activity.application as KukiLabuApp).container

    private fun settingsNow(): UserSettings = runBlocking { container.settingsStore.settings.first() }

    @Test
    fun lineSpacingInTheTextAndSpacingSheetUpdatesTheRow() {
        val before = settingsNow().readerLineHeightStep
        try {
            openSettings()
            composeRule.onNodeWithText(TEXT_SPACING).performScrollToAboveDock(composeRule).performClick()
            composeRule.waitUntilExactlyOneExists(hasText(LINE_SPACING), TIMEOUT_MS)
            // No close-only button: the header's × closes the sheet.
            composeRule.onAllNodes(hasText(DONE) and hasClickAction()).assertCountEquals(0)

            composeRule.onNodeWithText("1.8×").performScrollTo().performClick()
            composeRule.waitUntil(TIMEOUT_MS) { settingsNow().readerLineHeightStep == 2 }
            // The sheet's preview and the Reading row behind it both say so.
            composeRule.waitUntilAtLeastOneExists(hasText(" sp · 1.8×", substring = true), TIMEOUT_MS)

            composeRule.onNodeWithText("1.3×").performScrollTo().performClick()
            composeRule.waitUntil(TIMEOUT_MS) { settingsNow().readerLineHeightStep == 0 }

            composeRule.onNode(hasContentDescription(CLOSE) and hasClickAction()).performClick()
            composeRule.waitUntilDoesNotExist(hasText(LINE_SPACING), TIMEOUT_MS)
            // The Preview caption and the Text & spacing row.
            composeRule.waitUntilAtLeastOneExists(hasText(" sp · 1.3×", substring = true), TIMEOUT_MS)
        } finally {
            runBlocking { container.settingsStore.setLineHeightStep(before) }
        }
    }

    /**
     * Reading › App text size, just after Text & spacing: its sheet saves
     * the step and stays open as the app's text grows, and the row shows it.
     */
    @Test
    fun appTextSizeSheetSavesTheStep() {
        val before = settingsNow().appTextScalePercent
        val store = container.settingsStore
        try {
            runBlocking { store.setAppTextScalePercent(100) }
            openSettings()
            // Unclipped: with the Account card above, both rows can start below the screen's edge,
            // where clipped bounds flatten them to the same top.
            val spacing = composeRule.onNodeWithText(TEXT_SPACING).getUnclippedBoundsInRoot().top
            val appText = composeRule.onNodeWithText(APP_TEXT_SIZE).getUnclippedBoundsInRoot().top
            assertTrue("Text & spacing at $spacing, App text size at $appText", spacing < appText)
            composeRule.onNodeWithText(APP_TEXT_SIZE).performScrollToAboveDock(composeRule).performClick()
            composeRule.waitUntilExactlyOneExists(hasText(APP_TEXT_LARGEST) and isSelectable(), TIMEOUT_MS)
            composeRule.onNode(hasText(APP_TEXT_LARGEST) and isSelectable()).performClick()
            composeRule.waitUntil(TIMEOUT_MS) { settingsNow().appTextScalePercent == 130 }
            composeRule.onNode(hasContentDescription(CLOSE) and hasClickAction()).performClick()
            composeRule.waitUntilAtLeastOneExists(hasText(APP_TEXT_LARGEST), TIMEOUT_MS)
        } finally {
            runBlocking { store.setAppTextScalePercent(before) }
        }
    }

    @Test
    fun startDelayInTheAutoScrollSheetUpdatesTheRow() {
        val before = settingsNow().autoScrollDelaySec
        try {
            runBlocking { container.settingsStore.setAutoScrollDelaySec(0) }
            openSettings()
            // Auto-scroll is a row in Reading now, not a group of its own.
            composeRule.onNodeWithText(AUTO_SCROLL_GROUP).assertDoesNotExist()
            composeRule.onNodeWithText(AUTO_SCROLL).performScrollToAboveDock(composeRule).performClick()
            composeRule.waitUntilExactlyOneExists(hasText(START_DELAY), TIMEOUT_MS)

            composeRule.onNodeWithText("10s").performScrollTo().performClick()
            composeRule.waitUntil(TIMEOUT_MS) { settingsNow().autoScrollDelaySec == 10 }

            composeRule.onNode(hasContentDescription(CLOSE) and hasClickAction()).performClick()
            composeRule.waitUntilDoesNotExist(hasText(START_DELAY), TIMEOUT_MS)
            composeRule.waitUntilExactlyOneExists(hasText(" · 10s delay", substring = true), TIMEOUT_MS)
        } finally {
            runBlocking { container.settingsStore.setAutoScrollDelaySec(before) }
        }
    }

    @Test
    fun setlistAutoAdvanceSwitchInTheAutoScrollSheetSaves() {
        val before = settingsNow().setlistAutoAdvance
        try {
            runBlocking { container.settingsStore.setSetlistAutoAdvance(false) }
            openSettings()
            composeRule.onNodeWithText(AUTO_SCROLL).performScrollToAboveDock(composeRule).performClick()
            composeRule.waitUntilExactlyOneExists(hasText(START_DELAY), TIMEOUT_MS)

            // Off by default (D-62); the whole row is the switch.
            composeRule.onNodeWithText(AUTO_ADVANCE).performScrollTo().performClick()
            composeRule.waitUntil(TIMEOUT_MS) { settingsNow().setlistAutoAdvance }
            composeRule.onNodeWithText(AUTO_ADVANCE).performScrollTo().performClick()
            composeRule.waitUntil(TIMEOUT_MS) { !settingsNow().setlistAutoAdvance }
        } finally {
            runBlocking { container.settingsStore.setSetlistAutoAdvance(before) }
        }
    }

    @Test
    fun aboutOpensTheOfflineLicenceTexts() {
        openSettings()
        composeRule.onNodeWithText(ABOUT).performScrollToAboveDock(composeRule).performClick()
        composeRule.waitUntilExactlyOneExists(hasText(LICENCES), TIMEOUT_MS)
        composeRule.onAllNodes(hasText(CLOSE) and hasClickAction()).assertCountEquals(0)
        // Credits say where the hymn texts come from.
        composeRule.onNodeWithText(CREDITS_INTRO, substring = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(LICENCES).performScrollTo().performClick()

        // The fonts card starts open; its Read licence shows the OFL text.
        composeRule.waitUntilAtLeastOneExists(hasText(READ_LICENCE), TIMEOUT_MS)
        composeRule.onAllNodesWithText(READ_LICENCE).onFirst().performScrollTo().performClick()
        composeRule.waitUntilExactlyOneExists(hasText(OFL_HEADING, substring = true), TIMEOUT_MS)

        // ← goes back to the list, and ← again back to About.
        composeRule.onNodeWithContentDescription(BACK_TO_LIST).performClick()
        composeRule.waitUntilDoesNotExist(hasText(OFL_HEADING, substring = true), TIMEOUT_MS)
        composeRule.waitUntilAtLeastOneExists(hasText(READ_LICENCE), TIMEOUT_MS)
        composeRule.onNodeWithContentDescription(BACK_TO_ABOUT).performClick()
        composeRule.waitUntilExactlyOneExists(hasText(SOURCE_CODE), TIMEOUT_MS)
    }

    @Test
    fun resetKeepsFavouritesSetlistsAndHistory() {
        composeRule.waitUntilExactlyOneExists(hasText(BOOK_TITLE), TIMEOUT_MS)
        val repo = container.repository
        val store = container.settingsStore
        val key = EntryKey(BOOK_ID, 1)
        val setlistName = "Reset keeps ${System.currentTimeMillis()}"
        val wasFavourite = runBlocking { repo.isFavourite(key).first() }
        val setlistId = runBlocking {
            repo.setFavourite(key, true)
            repo.recordView(key)
            store.setLineHeightStep(2)
            repo.createSetlist(setlistName).also { repo.addToSetlist(it, key) }
        }
        try {
            openSettings()
            composeRule.onNodeWithText(RESET_BUTTON).performScrollToAboveDock(composeRule).performClick()
            composeRule.waitUntilExactlyOneExists(hasText(RESET_PROMISE, substring = true), TIMEOUT_MS)
            composeRule.onNodeWithText(RESET_ACTION).performClick()
            composeRule.waitUntil(TIMEOUT_MS) {
                runBlocking { store.settings.first().readerLineHeightStep } == UserSettings().readerLineHeightStep
            }

            runBlocking {
                assertTrue(repo.favouriteKeys().first().contains(key))
                assertTrue(repo.historyKeys().first().contains(key))
                val setlist = repo.setlists().first().single { it.id == setlistId }
                assertEquals(setlistName, setlist.name)
                assertEquals(listOf(key), repo.setlistEntries(setlistId).first())
            }
        } finally {
            runBlocking {
                repo.deleteSetlist(setlistId)
                repo.setFavourite(key, wasFavourite)
            }
        }
    }

    @Test
    fun customizeThemeRowSitsUnderThemeAndOpensTheCustomizer() {
        openSettings()
        val theme = composeRule.onNodeWithText(THEME).getUnclippedBoundsInRoot().top
        val customize = composeRule.onNodeWithText(CUSTOMIZE_THEME).getUnclippedBoundsInRoot().top
        val font = composeRule.onNodeWithText(FONT).getUnclippedBoundsInRoot().top
        // Appearance reads Theme → Customize theme → Font (unclipped: rows below the edge compare too).
        assertTrue("Theme at $theme, Customize at $customize, Font at $font", theme < customize && customize < font)

        composeRule.onNodeWithText(CUSTOMIZE_THEME).performScrollToAboveDock(composeRule).performClick()
        composeRule.waitUntilExactlyOneExists(hasText(CUSTOMIZER_TITLE), TIMEOUT_MS)
        // The title and each card's title are headings for TalkBack (D-92).
        composeRule.onNode(hasText(CUSTOMIZER_TITLE) and isHeading()).assertExists()
        assertTrue(composeRule.onAllNodes(isHeading()).fetchSemanticsNodes().size > 1)
    }

    /**
     * Customizer tiles only select (a second tap keeps the choice); the
     * card's "Use preset default" clears it; Back with unapplied changes
     * asks first, and Discard leaves without saving (D-89).
     */
    @Test
    fun customizerTilesSelectAndBackAsksBeforeDiscarding() {
        val before = settingsNow().variantOverrides
        try {
            runBlocking { container.settingsStore.setVariantOverrides(UiVariantOverrides()) }
            openSettings()
            composeRule.onNodeWithText(CUSTOMIZE_THEME).performScrollToAboveDock(composeRule).performClick()
            composeRule.waitUntilExactlyOneExists(hasText(CUSTOMIZER_TITLE), TIMEOUT_MS)

            composeRule.onNodeWithText(SHARP_CORNERS).performScrollTo().performClick()
            composeRule.waitUntilExactlyOneExists(hasText(USE_PRESET_DEFAULT), TIMEOUT_MS)
            // A changed theme says "Custom", the word Settings uses (D-94).
            assertTrue(composeRule.onAllNodesWithText(CUSTOM_PILL).fetchSemanticsNodes().isNotEmpty())
            composeRule.onAllNodesWithText(OLD_MODIFIED_PILL).assertCountEquals(0)
            // Tapping the chosen tile again keeps it chosen.
            composeRule.onNodeWithText(SHARP_CORNERS).performScrollTo().performClick()
            composeRule.waitUntilExactlyOneExists(hasText(USE_PRESET_DEFAULT), TIMEOUT_MS)
            composeRule.onNodeWithText(USE_PRESET_DEFAULT).performScrollTo().performClick()
            composeRule.waitUntilDoesNotExist(hasText(USE_PRESET_DEFAULT), TIMEOUT_MS)

            composeRule.onNodeWithText(SHARP_CORNERS).performScrollTo().performClick()
            composeRule.waitUntilExactlyOneExists(hasText(USE_PRESET_DEFAULT), TIMEOUT_MS)
            composeRule.onAllNodes(hasContentDescription(BACK) and hasClickAction()).onFirst().performClick()
            composeRule.waitUntilExactlyOneExists(hasText(DISCARD_TITLE), TIMEOUT_MS)
            composeRule.onNodeWithText(KEEP_EDITING).performClick()
            composeRule.waitUntilDoesNotExist(hasText(DISCARD_TITLE), TIMEOUT_MS)
            composeRule.waitUntilExactlyOneExists(hasText(CUSTOMIZER_TITLE), TIMEOUT_MS)

            composeRule.onAllNodes(hasContentDescription(BACK) and hasClickAction()).onFirst().performClick()
            composeRule.waitUntilExactlyOneExists(hasText(DISCARD_TITLE), TIMEOUT_MS)
            composeRule.onNodeWithText(DISCARD).performClick()
            composeRule.waitUntilDoesNotExist(hasText(CUSTOMIZER_TITLE), TIMEOUT_MS)
            assertEquals(UiVariantOverrides(), settingsNow().variantOverrides)
        } finally {
            runBlocking { container.settingsStore.setVariantOverrides(before) }
        }
    }

    /**
     * Customize has no preview card; Apply is quiet until something
     * changes, saves without leaving, goes quiet again, and Back then
     * leaves without asking (D-161).
     */
    @Test
    fun customizerApplySavesAndStays() {
        val before = settingsNow().variantOverrides
        try {
            runBlocking { container.settingsStore.setVariantOverrides(UiVariantOverrides()) }
            openSettings()
            composeRule.onNodeWithText(CUSTOMIZE_THEME).performScrollToAboveDock(composeRule).performClick()
            composeRule.waitUntilExactlyOneExists(hasText(CUSTOMIZER_TITLE), TIMEOUT_MS)
            composeRule.onAllNodesWithText(OLD_PREVIEW_CAPS).assertCountEquals(0)
            composeRule.onAllNodesWithText(OLD_EXAMPLE_HYMN).assertCountEquals(0)
            composeRule.onNodeWithText(APPLY).assertIsNotEnabled()

            composeRule.onNodeWithText(SHARP_CORNERS).performScrollTo().performClick()
            composeRule.onNodeWithText(APPLY).assertIsEnabled().performClick()
            composeRule.waitUntil(TIMEOUT_MS) { settingsNow().variantOverrides != UiVariantOverrides() }
            composeRule.waitUntil(TIMEOUT_MS) {
                runCatching { composeRule.onNodeWithText(APPLY).assertIsNotEnabled() }.isSuccess
            }
            composeRule.onNode(hasText(CUSTOMIZER_TITLE) and isHeading()).assertExists()

            composeRule.onAllNodes(hasContentDescription(BACK) and hasClickAction()).onFirst().performClick()
            composeRule.waitUntilDoesNotExist(hasText(CUSTOMIZER_TITLE) and isHeading(), TIMEOUT_MS)
            composeRule.onAllNodesWithText(DISCARD_TITLE).assertCountEquals(0)
        } finally {
            runBlocking { container.settingsStore.setVariantOverrides(before) }
        }
    }

    /**
     * After Apply the next pick still works: it is drawn at once and
     * turns Apply blue, and Apply saves it — round after round, on two
     * tabs, without leaving Customize (D-163). It once stopped after the
     * first Apply.
     */
    @Test
    fun customizerPicksAfterApplyKeepWorking() {
        val before = settingsNow().variantOverrides
        try {
            runBlocking { container.settingsStore.setVariantOverrides(UiVariantOverrides()) }
            openCustomizerTab(SURFACE_TAB)
            fun pickAndApply(label: String, saved: (UiVariantOverrides) -> Boolean) {
                composeRule.onNodeWithText(APPLY).assertIsNotEnabled()
                composeRule.onNodeWithText(label).performScrollTo().performClick()
                composeRule.onNodeWithText(APPLY).assertIsEnabled().performClick()
                composeRule.waitUntil(TIMEOUT_MS) { saved(settingsNow().variantOverrides) }
                composeRule.waitUntil(TIMEOUT_MS) {
                    runCatching { composeRule.onNodeWithText(APPLY).assertIsNotEnabled() }.isSuccess
                }
            }
            pickAndApply(SHARP_CORNERS) { it.cornerRadius == CornerRadiusVariant.SHARP }
            pickAndApply(SOFT_CORNERS) { it.cornerRadius == CornerRadiusVariant.SOFT }
            pickAndApply(SHARP_CORNERS) { it.cornerRadius == CornerRadiusVariant.SHARP }
            composeRule.onNode(hasText(SLIDERS_TAB) and isSelectable()).performClick()
            pickAndApply(PILLS) { it.bookBarStyle == BookBarStyle.PILLS }
            pickAndApply(COMPACT_BAR) { it.bookBarHeight == BookBarHeight.COMPACT && it.cornerRadius == CornerRadiusVariant.SHARP }
            composeRule.onNode(hasText(CUSTOMIZER_TITLE) and isHeading()).assertExists()
        } finally {
            runBlocking { container.settingsStore.setVariantOverrides(before) }
        }
    }

    /**
     * A card on its preset default shows the preset's own choice as the
     * chosen tile, with no note and no Use preset default button; a flat
     * theme has no blur slider.
     */
    @Test
    fun customizerShowsThePresetsOwnChoiceChosen() {
        val before = settingsNow()
        val store = container.settingsStore
        try {
            runBlocking {
                store.setUiStyle(UiStyle.NORDIC_ZEN)
                store.setVariantOverrides(UiVariantOverrides())
            }
            openSettings()
            composeRule.onNodeWithText(CUSTOMIZE_THEME).performScrollToAboveDock(composeRule).performClick()
            composeRule.waitUntilExactlyOneExists(hasText(CUSTOMIZER_TITLE), TIMEOUT_MS)
            composeRule.onNode(hasText(NORDIC_CARD_STYLE) and isSelectable()).assertIsSelected()
            composeRule.onAllNodesWithText(OLD_PRESET_NOTE, substring = true).assertCountEquals(0)
            composeRule.onAllNodesWithText(USE_PRESET_DEFAULT).assertCountEquals(0)
            composeRule.onAllNodesWithText(GLASS_BLUR, ignoreCase = true).assertCountEquals(0)
        } finally {
            runBlocking {
                store.setUiStyle(before.uiStyle)
                store.setVariantOverrides(before.variantOverrides)
            }
        }
    }

    @Test
    fun themeScreenIsTheStyleGridWithoutACustomizeCard() {
        openSettings()
        composeRule.onNodeWithText(THEME).performScrollToAboveDock(composeRule).performClick()
        composeRule.waitUntilExactlyOneExists(hasText(SECOND_STYLE), TIMEOUT_MS)
        // Customize is reached from Settings only, never from inside Theme.
        assertTrue(composeRule.onAllNodesWithText(OLD_CUSTOMIZE_CARD).fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText(OLD_CUSTOMIZE_BODY).fetchSemanticsNodes().isEmpty())
    }

    /**
     * In the theme grid, the theme in use changes nothing when tapped
     * again; another theme resets the customizations but keeps the list
     * density and the reading choices, and its snackbar's Undo brings
     * the old theme and customizations back.
     */
    @Test
    fun pickingAnotherThemeResetsCustomizationsWithUndo() {
        val before = settingsNow()
        val store = container.settingsStore
        val custom = UiVariantOverrides(
            accentColor = AccentColorVariant.CORAL,
            listDensity = ListDensityVariant.COMPACT,
            lyricsHeaderStyle = LyricsHeaderStyle.CLASSIC,
        )
        try {
            runBlocking {
                store.setTheme(ThemeChoice.SYSTEM)
                store.setUiStyle(UiStyle.SOFT_CLAY)
                store.setVariantOverrides(custom)
            }
            openSettings()
            composeRule.onNodeWithText(THEME).performScrollToAboveDock(composeRule).performClick()
            composeRule.waitUntilExactlyOneExists(hasText(SECOND_STYLE), TIMEOUT_MS)

            composeRule.onNodeWithText(UiStyle.SOFT_CLAY.label).performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onAllNodesWithText(CUSTOMIZATIONS_RESET).assertCountEquals(0)
            assertEquals(custom, settingsNow().variantOverrides)

            composeRule.onNodeWithText(UiStyle.NORDIC_ZEN.label).performScrollTo().performClick()
            composeRule.waitUntilExactlyOneExists(hasText(CUSTOMIZATIONS_RESET), TIMEOUT_MS)
            val after = settingsNow()
            assertEquals(UiStyle.NORDIC_ZEN, after.uiStyle)
            assertEquals(ListDensityVariant.COMPACT, after.variantOverrides.listDensity)
            assertEquals(LyricsHeaderStyle.CLASSIC, after.variantOverrides.lyricsHeaderStyle)
            assertNull(after.variantOverrides.accentColor)

            composeRule.onNodeWithText(UNDO).performClick()
            composeRule.waitUntil(TIMEOUT_MS) { settingsNow().uiStyle == UiStyle.SOFT_CLAY }
            assertEquals(custom, settingsNow().variantOverrides)
            composeRule.waitUntilDoesNotExist(hasText(CUSTOMIZATIONS_RESET), TIMEOUT_MS)
        } finally {
            runBlocking {
                store.setUiStyle(before.uiStyle)
                store.setVariantOverrides(before.variantOverrides)
                store.setTheme(before.theme)
            }
        }
    }

    @Test
    fun hapticFeedbackSwitchEndsAppearanceAndSaves() {
        val before = settingsNow().hapticsEnabled
        try {
            openSettings()
            val font = composeRule.onNodeWithText(FONT).getUnclippedBoundsInRoot().top
            val haptics = composeRule.onNodeWithText(HAPTICS).getUnclippedBoundsInRoot().top
            val reading = composeRule.onNodeWithText(READING_GROUP).getUnclippedBoundsInRoot().top
            // Appearance ends Font → Haptic feedback, then the Reading group (unclipped, as above).
            assertTrue("Font at $font, Haptics at $haptics, Reading at $reading", font < haptics && haptics < reading)

            composeRule.onNodeWithText(HAPTICS).performScrollToAboveDock(composeRule).performClick()
            composeRule.waitUntil(TIMEOUT_MS) { settingsNow().hapticsEnabled == !before }
            composeRule.onNodeWithText(HAPTICS).performScrollToAboveDock(composeRule).performClick()
            composeRule.waitUntil(TIMEOUT_MS) { settingsNow().hapticsEnabled == before }
        } finally {
            runBlocking { container.settingsStore.setHapticsEnabled(before) }
        }
    }

    /**
     * Reading's Show & hide row opens one sheet of switches: a LYRICS PAGE
     * card (Keep screen on, Show sol-fa, Show chords, Full chorus) over a
     * HOME card (Show Hymn of the Day, Show Continue card); each saves at
     * once.
     */
    @Test
    fun showHideSheetGroupsTheSwitchesAndSaves() {
        val before = settingsNow()
        val store = container.settingsStore
        try {
            openSettings()
            composeRule.onNodeWithText(SHOW_HIDE).performScrollToAboveDock(composeRule).performClick()
            composeRule.waitUntilExactlyOneExists(hasText(SHOW_CONTINUE_CARD) and isToggleable(), TIMEOUT_MS)
            // Unclipped tops at one scroll position, top to bottom.
            fun top(text: String) = composeRule.onNodeWithText(text).getUnclippedBoundsInRoot().top
            val order = listOf(
                LYRICS_PAGE_CAPS, KEEP_SCREEN_ON, SHOW_SOLFA, SHOW_CHORDS, FULL_CHORUS,
                HOME_CAPS, SHOW_HYMN_OF_DAY, SHOW_CONTINUE_CARD,
            ).map(::top)
            assertEquals(order.sorted(), order)

            fun flip(title: String, now: () -> Boolean) {
                val was = now()
                composeRule.onNode(hasText(title) and isToggleable()).performSemanticsAction(SemanticsActions.OnClick)
                composeRule.waitUntil(TIMEOUT_MS) { now() == !was }
            }
            flip(SHOW_CHORDS) { settingsNow().showChords }
            flip(FULL_CHORUS) { settingsNow().repeatChorusFull }
            flip(SHOW_HYMN_OF_DAY) { settingsNow().variantOverrides.showHymnOfDay }
            flip(SHOW_CONTINUE_CARD) { settingsNow().variantOverrides.showContinueCard }
        } finally {
            runBlocking {
                store.setShowChords(before.showChords)
                store.setRepeatChorusFull(before.repeatChorusFull)
                store.setVariantOverrides(before.variantOverrides)
            }
        }
    }

    @Test
    fun backupRowsSitBetweenReadingAndApp() {
        openSettings()
        // One scrolling column lays out every row; unclipped bounds at one scroll position compare
        // rows above, under and behind the dock alike.
        fun top(text: String) = composeRule.onNodeWithText(text).getUnclippedBoundsInRoot().top
        val reading = top(SHOW_HIDE)
        val save = top(SAVE_BACKUP)
        val restore = top(RESTORE_BACKUP)
        val app = top(ABOUT)
        // Reading › Show & hide, then Backup › Save a backup · Restore a backup, then App.
        assertTrue(reading < save && save < restore && restore < app)
    }

    @Test
    fun resetRowIsTheTitleAloneAtTheRowsHeight() {
        openSettings()
        val about = composeRule.onNodeWithText(ABOUT).performScrollToAboveDock(composeRule)
            .getUnclippedBoundsInRoot().height
        val row = composeRule.onNodeWithText(RESET_BUTTON).performScrollToAboveDock(composeRule)
        // One line, no caption, and as tall as the one-line rows above it.
        assertTrue(composeRule.onAllNodesWithText(OLD_RESET_CAPTION).fetchSemanticsNodes().isEmpty())
        val height = row.getUnclippedBoundsInRoot().height
        assertTrue("Reset row is $height tall, About $about", height >= 62.dp && abs((height - about).value) <= 1f)
    }

    @Test
    fun settingsHasNoPreviewCard() {
        openSettings()
        // The Text & spacing sheet keeps its own preview; the screen has none.
        composeRule.onAllNodesWithText("PREVIEW").assertCountEquals(0)
        composeRule.onAllNodesWithText(PREVIEW_LINE, substring = true).assertCountEquals(0)
    }

    /** Customizer › Sliders › Hymn list: Separate cards is saved by Apply, on a theme with cards. */
    @Test
    fun customizerHymnListChoiceIsSavedByApply() {
        val before = settingsNow()
        val store = container.settingsStore
        try {
            runBlocking {
                store.setUiStyle(UiStyle.LIQUID_GLASS)
                store.setVariantOverrides(UiVariantOverrides())
            }
            openCustomizerTab(SLIDERS_TAB)
            composeRule.onNodeWithText(SEPARATE_CARDS).performScrollTo().performClick()
            composeRule.onNode(hasText(APPLY) and hasClickAction()).performClick()
            composeRule.waitUntil(TIMEOUT_MS) {
                settingsNow().variantOverrides.hymnListLayout == HymnListLayout.SEPARATE_CARDS
            }
        } finally {
            runBlocking {
                store.setUiStyle(before.uiStyle)
                store.setVariantOverrides(before.variantOverrides)
            }
        }
    }

    /** Customizer › Sliders › Book bar design and height: Pills and 40 dp are saved by Apply. */
    @Test
    fun customizerBookBarChoicesAreSavedByApply() {
        val before = settingsNow()
        val store = container.settingsStore
        try {
            runBlocking { store.setVariantOverrides(UiVariantOverrides()) }
            openCustomizerTab(SLIDERS_TAB)
            composeRule.onNodeWithText(PILLS).performScrollTo().performClick()
            composeRule.onNodeWithText(COMPACT_BAR).performScrollTo().performClick()
            composeRule.onNode(hasText(APPLY) and hasClickAction()).performClick()
            composeRule.waitUntil(TIMEOUT_MS) {
                val saved = settingsNow().variantOverrides
                saved.bookBarStyle == BookBarStyle.PILLS && saved.bookBarHeight == BookBarHeight.COMPACT
            }
        } finally {
            runBlocking { store.setVariantOverrides(before.variantOverrides) }
        }
    }

    private fun openCustomizerTab(tab: String) {
        openSettings()
        composeRule.onNodeWithText(CUSTOMIZE_THEME).performScrollToAboveDock(composeRule).performClick()
        composeRule.waitUntilExactlyOneExists(hasText(CUSTOMIZER_TITLE), TIMEOUT_MS)
        composeRule.onNode(hasText(tab) and isSelectable()).performClick()
    }

    private fun openSettings() {
        composeRule.waitUntilExactlyOneExists(hasText(BOOK_TITLE), TIMEOUT_MS)
        composeRule.onNodeWithText("Settings").performClick()
        composeRule.waitUntilExactlyOneExists(hasText(APPEARANCE), TIMEOUT_MS)
    }

    private companion object {
        const val TIMEOUT_MS = 15_000L
        const val BOOK_ID = "houbungla"
        const val BOOK_TITLE = "Houbungla"
        const val APPEARANCE = "APPEARANCE"
        const val PREVIEW_LINE = "Kipah un Pathena nomun"
        const val RESET_BUTTON = "Reset to default"
        const val RESET_PROMISE = "Your favourites, setlists and history stay."
        const val RESET_ACTION = "Reset"
        const val THEME = "Theme"
        const val CUSTOMIZE_THEME = "Customize theme"
        const val SECOND_STYLE = "Material 3 Expressive"
        const val CUSTOMIZATIONS_RESET = "Customizations reset"
        const val NORDIC_CARD_STYLE = "Editorial Book"
        const val OLD_PRESET_NOTE = "Preset default"
        const val GLASS_BLUR = "Glass blur intensity"
        const val UNDO = "Undo"
        const val OLD_CUSTOMIZE_CARD = "Customize"
        const val OLD_CUSTOMIZE_BODY = "Cards, sliders, icons and the lyrics header for this theme"
        const val FONT = "Font"
        const val HAPTICS = "Haptic feedback"
        const val READING_GROUP = "READING"
        const val OLD_RESET_CAPTION = "Theme, font and reading settings"
        const val CUSTOMIZER_TITLE = "Customize"
        const val SLIDERS_TAB = "Sliders"
        const val SEPARATE_CARDS = "Separate cards"
        const val PILLS = "Pills"
        const val COMPACT_BAR = "40 dp"
        const val APPLY = "Apply"
        const val OLD_PREVIEW_CAPS = "PREVIEW"
        const val OLD_EXAMPLE_HYMN = "Example hymn"
        const val SHARP_CORNERS = "Sharp"
        const val SOFT_CORNERS = "Soft"
        const val SURFACE_TAB = "Surface"
        const val USE_PRESET_DEFAULT = "Use preset default"
        const val CUSTOM_PILL = "Custom"
        const val OLD_MODIFIED_PILL = "MODIFIED"
        const val BACK = "Back"
        const val DISCARD_TITLE = "Discard theme changes?"
        const val KEEP_EDITING = "Keep editing"
        const val DISCARD = "Discard"
        const val TEXT_SPACING = "Text & spacing"
        const val SHOW_HIDE = "Show & hide"
        const val LYRICS_PAGE_CAPS = "LYRICS PAGE"
        const val KEEP_SCREEN_ON = "Keep screen on"
        const val SHOW_SOLFA = "Show sol-fa"
        const val SHOW_CHORDS = "Show chords"
        const val FULL_CHORUS = "Full chorus"
        const val HOME_CAPS = "HOME"
        const val SHOW_HYMN_OF_DAY = "Show Hymn of the Day"
        const val SHOW_CONTINUE_CARD = "Show Continue card"
        const val SAVE_BACKUP = "Save a backup"
        const val RESTORE_BACKUP = "Restore a backup"
        const val APP_TEXT_SIZE = "App text size"
        const val APP_TEXT_LARGEST = "130%"
        const val LINE_SPACING = "Line spacing"
        const val AUTO_SCROLL = "Auto-scroll"
        const val AUTO_SCROLL_GROUP = "AUTO-SCROLL"
        const val START_DELAY = "Start delay"
        const val AUTO_ADVANCE = "Next hymn automatically"
        const val CLOSE = "Close"
        const val DONE = "Done"
        const val ABOUT = "About"
        const val LICENCES = "Open-source licences"
        const val READ_LICENCE = "Read licence"
        const val OFL_HEADING = "SIL OPEN FONT LICENSE Version 1.1"
        const val BACK_TO_LIST = "Back to Licences"
        const val BACK_TO_ABOUT = "Back to About"
        const val CREDITS_INTRO = "digitised from KBC's printed church hymnbooks"
        const val SOURCE_CODE = "Source code on GitHub"
    }
}
