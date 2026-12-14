package com.kukilabu.ui

import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.view.KeyEvent
import androidx.compose.ui.test.ComposeTimeoutException
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.kukilabu.KukiLabuApp
import com.kukilabu.MainActivity
import com.kukilabu.data.prefs.UiStyle
import com.kukilabu.domain.model.EntryKey
import com.kukilabu.ui.components.DesignSample
import com.kukilabu.ui.components.DesignSample.CloseStyle
import com.kukilabu.ui.components.DesignSample.Dialogs
import com.kukilabu.ui.components.DesignSample.LargeText
import com.kukilabu.ui.components.DesignSample.Selector
import com.kukilabu.ui.components.DesignSample.Sheets
import com.kukilabu.ui.components.HYMN_ROW_TEST_TAG
import com.kukilabu.ui.library.NUMBER_FAB_TEST_TAG
import com.kukilabu.ui.library.numpadKeyTestTag
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import org.junit.FixMethodOrder
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.Description
import org.junit.runner.RunWith
import org.junit.runners.MethodSorters
import org.junit.runners.model.Statement

/** The options one test draws (see [DesignSample]); 0 = today's chip height. */
@Retention(AnnotationRetention.RUNTIME)
@Target(AnnotationTarget.FUNCTION)
annotation class Sample(
    val selector: Selector = Selector.TODAY,
    val chipHeight: Float = 0f,
    val largeText: LargeText = LargeText.TODAY,
    val sheets: Sheets = Sheets.TODAY,
    val dialogs: Dialogs = Dialogs.TODAY,
    val fontScale: Float = 1.0f,
    val close: CloseStyle = CloseStyle.TODAY,
    val centredTitles: Boolean = false,
)

/**
 * SAMPLE BRANCH ONLY: pictures of the options for the owner's Step 2
 * decisions, drawn by the real app (switches in [DesignSample]). Runs
 * like the screenshot tour, with `tour=true`.
 */
@RunWith(AndroidJUnit4::class)
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
class DesignSamples {

    private val composeRule = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(SampleSetup()).around(composeRule)

    private val arguments get() = InstrumentationRegistry.getArguments()
    private val container get() = ApplicationProvider.getApplicationContext<KukiLabuApp>().container
    private val label get() = arguments.getString("tourLabel")?.takeIf { it.isNotBlank() } ?: "samples"
    private val dir get() = "$TOUR_DIR/$label"

    private inner class SampleSetup : TestRule {
        override fun apply(base: Statement, description: Description): Statement = object : Statement() {
            override fun evaluate() {
                assumeTrue("Design samples: run with -e tour true", arguments.getString("tour") == "true")
                val sample = description.getAnnotation(Sample::class.java)
                shell("mkdir -p $dir")
                DesignSample.reset()
                if (sample != null) {
                    DesignSample.selector = sample.selector
                    DesignSample.chipHeightDp = sample.chipHeight.takeIf { it > 0f }
                    DesignSample.largeText = sample.largeText
                    DesignSample.sheets = sample.sheets
                    DesignSample.dialogs = sample.dialogs
                    DesignSample.closeStyle = sample.close
                    DesignSample.centredTitles = sample.centredTitles
                }
                applyFontScale(sample?.fontScale ?: 1.0f)
                runBlocking {
                    container.settingsStore.setUiStyle(UiStyle.LIQUID_GLASS)
                    container.awaitStartupImport()
                    seed()
                }
                try {
                    base.evaluate()
                } finally {
                    DesignSample.reset()
                    applyFontScale(1.0f)
                }
            }
        }
    }

    private suspend fun seed() {
        val repository = container.repository
        if (repository.setlists().first().any { it.name == SETLIST }) return
        FAVOURITE_SEED.forEach { repository.setFavourite(it, true) }
        HISTORY_SEED.forEach { repository.recordView(it) }
        val setlist = repository.createSetlist(SETLIST)
        SETLIST_HYMNS.forEach { repository.addToSetlist(setlist, it) }
        RECENT_SEARCHES.forEach { container.settingsStore.recordRecentSearch(it) }
    }

    // ---- Helpers (as in ScreenshotTour) ----

    private fun shell(command: String) {
        val output = InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommand(command)
        ParcelFileDescriptor.AutoCloseInputStream(output).use { it.readBytes() }
    }

    /** Sets the system font scale and waits until the app has really picked it up. */
    private fun applyFontScale(scale: Float) {
        val resources = ApplicationProvider.getApplicationContext<KukiLabuApp>().resources
        repeat(3) {
            shell("settings put system font_scale $scale")
            val deadline = SystemClock.uptimeMillis() + FONT_SCALE_WAIT_MS
            while (SystemClock.uptimeMillis() < deadline) {
                if (kotlin.math.abs(resources.configuration.fontScale - scale) < 0.01f) {
                    SystemClock.sleep(FONT_SCALE_SETTLE_MS)
                    return
                }
                SystemClock.sleep(200)
            }
        }
        android.util.Log.w("DesignSamples", "Font scale $scale did not apply")
    }

    private fun shot(name: String) {
        composeRule.waitForIdle()
        SystemClock.sleep(SETTLE_MS)
        shell("screencap -p $dir/$name.png")
    }

    private fun await(matcher: SemanticsMatcher, timeoutMs: Long = AWAIT_MS) {
        try {
            composeRule.waitUntilAtLeastOneExists(matcher, timeoutMs)
        } catch (notYet: ComposeTimeoutException) {
            // Best effort.
        }
    }

    private fun tap(matcher: SemanticsMatcher) {
        composeRule.waitUntilAtLeastOneExists(matcher, TIMEOUT_MS)
        composeRule.onAllNodes(matcher).onFirst().performClick()
    }

    private fun tapText(text: String) = tap(hasText(text) and hasClickAction())

    /** A book chip or tab, drawn full or short (a short one keeps the full name for TalkBack). */
    private fun tapBook(name: String) = tap((hasText(name) or hasContentDescription(name)) and isSelectable())

    private fun scrollAndTap(text: String) {
        composeRule.waitUntilAtLeastOneExists(hasText(text), TIMEOUT_MS)
        composeRule.onAllNodes(hasText(text)).onFirst().performScrollToAboveDock(composeRule).performClick()
    }

    private fun scrollTo(text: String) {
        composeRule.waitUntilAtLeastOneExists(hasText(text), TIMEOUT_MS)
        composeRule.onAllNodes(hasText(text)).onFirst().performScrollTo()
    }

    private fun back() {
        val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
        val now = SystemClock.uptimeMillis()
        automation.injectInputEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BACK, 0), true)
        automation.injectInputEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_BACK, 0), true)
        composeRule.waitForIdle()
        SystemClock.sleep(SETTLE_MS)
    }

    private fun libraryReady() {
        composeRule.waitUntilAtLeastOneExists((hasText(BOOK) or hasContentDescription(BOOK)) and isSelectable(), TIMEOUT_MS)
        await(hasText(FIRST_TITLE) and hasTestTag(HYMN_ROW_TEST_TAG))
        // The Continue card loads a moment later; wait so every picture has it.
        await(hasText("Continue", substring = true), timeoutMs = 3_000L)
        // A Continue card that loads late lands above the first row; scroll back to the top.
        repeat(composeRule.onAllNodes(hasScrollToIndexAction()).fetchSemanticsNodes().size) { index ->
            runCatching { composeRule.onAllNodes(hasScrollToIndexAction())[index].performScrollToIndex(0) }
        }
        composeRule.waitForIdle()
    }

    private fun openTab(label: String) {
        tap(hasAnyAncestor(hasTestTag(TAB_DOCK_TEST_TAG)) and hasClickAction() and hasContentDescription(label))
    }

    private fun openReader() {
        libraryReady()
        tap(hasText(FIRST_TITLE) and hasTestTag(HYMN_ROW_TEST_TAG))
        composeRule.waitUntilAtLeastOneExists(hasText("1. $FIRST_TITLE"), TIMEOUT_MS)
    }

    private fun openSettings() {
        libraryReady()
        openTab(SETTINGS)
        composeRule.waitUntilAtLeastOneExists(hasText("PREVIEW"), TIMEOUT_MS)
    }

    private fun openKeypad() {
        tap(hasTestTag(NUMBER_FAB_TEST_TAG))
        await(hasTestTag(numpadKeyTestTag(9)))
        tap(hasTestTag(numpadKeyTestTag(9)))
        tap(hasTestTag(numpadKeyTestTag(3)))
    }

    /** Library, keypad, Search and Saved: every place a book is chosen. */
    private fun bookSelectors(prefix: String, ladeilhenToo: Boolean = false) {
        libraryReady()
        shot("${prefix}_1_library")
        openKeypad()
        shot("${prefix}_2_keypad")
        back()
        openTab(SEARCH)
        await(hasText("Recently opened"))
        shot("${prefix}_3_search_all")
        if (ladeilhenToo) {
            tapBook(OTHER_BOOK)
            shot("${prefix}_4_search_ladeilhen")
        }
        openTab(SAVED)
        tap(hasText("Favourites") and isSelectable())
        await(hasText("Tip:", substring = true))
        shot("${prefix}_5_saved")
    }

    private fun sheets(prefix: String) {
        libraryReady()
        openKeypad()
        shot("${prefix}_1_keypad")
        back()
        openReader()
        tap(hasContentDescription("Reading settings"))
        await(hasText("Line spacing"))
        shot("${prefix}_2_reading")
        scrollTo("Page colour")
        composeRule.onAllNodes(hasContentDescription("Night")).onFirst().performScrollTo()
        if (DesignSample.sharedSheets && DesignSample.closeButtons) scrollTo("Done")
        shot("${prefix}_3_reading_end")
        back()
        tap(hasContentDescription("More options"))
        await(hasText("Lyric card"))
        shot("${prefix}_4_more")
        back()
        back()
        openSettings()
        scrollAndTap("Text & spacing")
        await(hasText("Line spacing"))
        shot("${prefix}_5_text_spacing")
        back()
        scrollAndTap("About")
        await(hasText("Open-source licences"))
        shot("${prefix}_6_about")
        back()
        scrollAndTap("Check for updates")
        await(hasText("Updates come from GitHub Releases"), timeoutMs = UPDATE_MS)
        shot("${prefix}_7_app_update")
    }

    private fun dialogs(prefix: String) {
        libraryReady()
        openTab(SAVED)
        tap(hasText(SETLISTS) and isSelectable())
        tapText("New setlist")
        await(hasText("Create"))
        shot("${prefix}_1_new_setlist")
        tapText("Cancel")
        tapText(SETLIST)
        scrollAndTap("Delete")
        await(hasText("The list goes away", substring = true))
        shot("${prefix}_2_delete_setlist")
        tapText("Cancel")
        openTab(SETTINGS)
        composeRule.waitUntilAtLeastOneExists(hasText("PREVIEW"), TIMEOUT_MS)
        scrollAndTap("Reset to default")
        await(hasText("Reset to default?"))
        shot("${prefix}_3_reset")
        tapText("Cancel")
        scrollAndTap("Text & spacing")
        tap(hasContentDescription("Type a size", substring = true))
        await(hasText("Custom text size"))
        shot("${prefix}_4_custom_text_size")
    }

    // ---- Q1: how a book is chosen (font scale 1.0) ----

    @Test @Sample
    fun q1_0_today() = bookSelectors("q1_0_today")

    @Test @Sample(selector = Selector.BAR_EVERYWHERE)
    fun q1_A_bar() = bookSelectors("q1_A_bar")

    @Test @Sample(selector = Selector.PILLS_EVERYWHERE)
    fun q1_B_pills() = bookSelectors("q1_B_pills")

    @Test @Sample(selector = Selector.BY_ROLE)
    fun q1_C_by_role() = bookSelectors("q1_C_by_role")

    // ---- Q2: chip height (today's components) ----

    @Test @Sample(chipHeight = 34f)
    fun q2_A_34dp() = bookSelectors("q2_A_34dp")

    @Test @Sample(chipHeight = 40f)
    fun q2_B_40dp() = bookSelectors("q2_B_40dp")

    // Q2 again with the chosen book selector (by role): all 40 dp vs all 48 dp.
    @Test @Sample(selector = Selector.BY_ROLE, chipHeight = 40f)
    fun q2_C_by_role_40dp() = bookSelectors("q2_C_by_role_40dp")

    @Test @Sample(selector = Selector.BY_ROLE, chipHeight = 48f)
    fun q2_D_by_role_48dp() = bookSelectors("q2_D_by_role_48dp")

    // Q1 = joined bar everywhere, all 48 dp.
    @Test @Sample(selector = Selector.BAR_EVERYWHERE, chipHeight = 48f)
    fun q2_E_bar_48dp() = bookSelectors("q2_E_bar_48dp")

    // ---- Q3 again with the chosen bar everywhere at 48 dp ----

    @Test @Sample(selector = Selector.BAR_EVERYWHERE, chipHeight = 48f, largeText = LargeText.CAPPED, fontScale = 1.3f)
    fun q3x_A_capped_fs13() = bookSelectors("q3x_A_capped_fs1.3", ladeilhenToo = true)

    @Test @Sample(selector = Selector.BAR_EVERYWHERE, chipHeight = 48f, largeText = LargeText.GROW_SHORT, fontScale = 1.3f)
    fun q3x_B_short_fs13() = bookSelectors("q3x_B_grow_short_fs1.3", ladeilhenToo = true)

    @Test @Sample(selector = Selector.BAR_EVERYWHERE, chipHeight = 48f, largeText = LargeText.GROW_SCROLL, fontScale = 1.3f)
    fun q3x_C_scroll_fs13() = bookSelectors("q3x_C_grow_scroll_fs1.3", ladeilhenToo = true)

    @Test @Sample(selector = Selector.BAR_EVERYWHERE, chipHeight = 48f, largeText = LargeText.CAPPED, fontScale = 2.0f)
    fun q3x_A_capped_fs20() = bookSelectors("q3x_A_capped_fs2.0", ladeilhenToo = true)

    @Test @Sample(selector = Selector.BAR_EVERYWHERE, chipHeight = 48f, largeText = LargeText.GROW_SHORT, fontScale = 2.0f)
    fun q3x_B_short_fs20() = bookSelectors("q3x_B_grow_short_fs2.0", ladeilhenToo = true)

    @Test @Sample(selector = Selector.BAR_EVERYWHERE, chipHeight = 48f, largeText = LargeText.GROW_SCROLL, fontScale = 2.0f)
    fun q3x_C_scroll_fs20() = bookSelectors("q3x_C_grow_scroll_fs2.0", ladeilhenToo = true)

    // ---- Q3: large text (today's components) ----

    @Test @Sample(largeText = LargeText.CAPPED, fontScale = 1.3f)
    fun q3_A_capped_fs13() = bookSelectors("q3_A_capped_fs1.3", ladeilhenToo = true)

    @Test @Sample(largeText = LargeText.GROW_SHORT, fontScale = 1.3f)
    fun q3_B_short_fs13() = bookSelectors("q3_B_grow_short_fs1.3", ladeilhenToo = true)

    @Test @Sample(largeText = LargeText.GROW_SCROLL, fontScale = 1.3f)
    fun q3_C_scroll_fs13() = bookSelectors("q3_C_grow_scroll_fs1.3", ladeilhenToo = true)

    @Test @Sample(largeText = LargeText.CAPPED, fontScale = 2.0f)
    fun q3_A_capped_fs20() = bookSelectors("q3_A_capped_fs2.0", ladeilhenToo = true)

    @Test @Sample(largeText = LargeText.GROW_SHORT, fontScale = 2.0f)
    fun q3_B_short_fs20() = bookSelectors("q3_B_grow_short_fs2.0", ladeilhenToo = true)

    @Test @Sample(largeText = LargeText.GROW_SCROLL, fontScale = 2.0f)
    fun q3_C_scroll_fs20() = bookSelectors("q3_C_grow_scroll_fs2.0", ladeilhenToo = true)

    // ---- Q4: sheets ----

    @Test @Sample
    fun q4_0_today_fs10() = sheets("q4_0_today_fs1.0")

    @Test @Sample(sheets = Sheets.SHARED_WITH_BUTTON)
    fun q4_A_shared_button_fs10() = sheets("q4_A_shared_button_fs1.0")

    @Test @Sample(sheets = Sheets.SHARED_NO_CLOSE_BUTTON)
    fun q4_B_shared_no_close_fs10() = sheets("q4_B_shared_no_close_fs1.0")

    @Test @Sample(fontScale = 2.0f)
    fun q4_0_today_fs20() = sheets("q4_0_today_fs2.0")

    @Test @Sample(sheets = Sheets.SHARED_WITH_BUTTON, fontScale = 2.0f)
    fun q4_A_shared_button_fs20() = sheets("q4_A_shared_button_fs2.0")

    @Test @Sample(sheets = Sheets.SHARED_NO_CLOSE_BUTTON, fontScale = 2.0f)
    fun q4_B_shared_no_close_fs20() = sheets("q4_B_shared_no_close_fs2.0")

    // ---- Q5: one set of dialogs in each of today's three styles ----

    @Test @Sample(dialogs = Dialogs.PLAIN_M3)
    fun q5_A_plain_fs10() = dialogs("q5_A_plain_fs1.0")

    @Test @Sample(dialogs = Dialogs.FROSTED_TEXT_BUTTONS)
    fun q5_B_frosted_text_fs10() = dialogs("q5_B_frosted_text_fs1.0")

    @Test @Sample(dialogs = Dialogs.FROSTED_PILL_BUTTONS)
    fun q5_C_frosted_pills_fs10() = dialogs("q5_C_frosted_pills_fs1.0")

    @Test @Sample(dialogs = Dialogs.PLAIN_M3, fontScale = 2.0f)
    fun q5_A_plain_fs20() = dialogs("q5_A_plain_fs2.0")

    @Test @Sample(dialogs = Dialogs.FROSTED_TEXT_BUTTONS, fontScale = 2.0f)
    fun q5_B_frosted_text_fs20() = dialogs("q5_B_frosted_text_fs2.0")

    @Test @Sample(dialogs = Dialogs.FROSTED_PILL_BUTTONS, fontScale = 2.0f)
    fun q5_C_frosted_pills_fs20() = dialogs("q5_C_frosted_pills_fs2.0")

    // ---- Q4 and Q5 again with the chosen bar everywhere, 48 dp, grow + short names ----

    @Test @Sample(selector = Selector.BAR_EVERYWHERE, chipHeight = 48f, largeText = LargeText.GROW_SHORT)
    fun q4x_0_today_fs10() = sheets("q4x_0_today_fs1.0")

    @Test @Sample(selector = Selector.BAR_EVERYWHERE, chipHeight = 48f, largeText = LargeText.GROW_SHORT, sheets = Sheets.SHARED_WITH_BUTTON)
    fun q4x_A_shared_button_fs10() = sheets("q4x_A_shared_button_fs1.0")

    @Test @Sample(selector = Selector.BAR_EVERYWHERE, chipHeight = 48f, largeText = LargeText.GROW_SHORT, sheets = Sheets.SHARED_NO_CLOSE_BUTTON)
    fun q4x_B_shared_no_close_fs10() = sheets("q4x_B_shared_no_close_fs1.0")

    @Test @Sample(selector = Selector.BAR_EVERYWHERE, chipHeight = 48f, largeText = LargeText.GROW_SHORT, fontScale = 2.0f)
    fun q4x_0_today_fs20() = sheets("q4x_0_today_fs2.0")

    @Test @Sample(selector = Selector.BAR_EVERYWHERE, chipHeight = 48f, largeText = LargeText.GROW_SHORT, sheets = Sheets.SHARED_WITH_BUTTON, fontScale = 2.0f)
    fun q4x_A_shared_button_fs20() = sheets("q4x_A_shared_button_fs2.0")

    @Test @Sample(selector = Selector.BAR_EVERYWHERE, chipHeight = 48f, largeText = LargeText.GROW_SHORT, sheets = Sheets.SHARED_NO_CLOSE_BUTTON, fontScale = 2.0f)
    fun q4x_B_shared_no_close_fs20() = sheets("q4x_B_shared_no_close_fs2.0")

    @Test @Sample(selector = Selector.BAR_EVERYWHERE, chipHeight = 48f, largeText = LargeText.GROW_SHORT, dialogs = Dialogs.PLAIN_M3)
    fun q5x_A_plain_fs10() = dialogs("q5x_A_plain_fs1.0")

    @Test @Sample(selector = Selector.BAR_EVERYWHERE, chipHeight = 48f, largeText = LargeText.GROW_SHORT, dialogs = Dialogs.FROSTED_TEXT_BUTTONS)
    fun q5x_B_frosted_text_fs10() = dialogs("q5x_B_frosted_text_fs1.0")

    @Test @Sample(selector = Selector.BAR_EVERYWHERE, chipHeight = 48f, largeText = LargeText.GROW_SHORT, dialogs = Dialogs.FROSTED_PILL_BUTTONS)
    fun q5x_C_frosted_pills_fs10() = dialogs("q5x_C_frosted_pills_fs1.0")

    @Test @Sample(selector = Selector.BAR_EVERYWHERE, chipHeight = 48f, largeText = LargeText.GROW_SHORT, dialogs = Dialogs.PLAIN_M3, fontScale = 2.0f)
    fun q5x_A_plain_fs20() = dialogs("q5x_A_plain_fs2.0")

    @Test @Sample(selector = Selector.BAR_EVERYWHERE, chipHeight = 48f, largeText = LargeText.GROW_SHORT, dialogs = Dialogs.FROSTED_TEXT_BUTTONS, fontScale = 2.0f)
    fun q5x_B_frosted_text_fs20() = dialogs("q5x_B_frosted_text_fs2.0")

    @Test @Sample(selector = Selector.BAR_EVERYWHERE, chipHeight = 48f, largeText = LargeText.GROW_SHORT, dialogs = Dialogs.FROSTED_PILL_BUTTONS, fontScale = 2.0f)
    fun q5x_C_frosted_pills_fs20() = dialogs("q5x_C_frosted_pills_fs2.0")

    // ---- Every choice together: bar everywhere, 48 dp, short names, shared sheets
    // without close-only buttons, pill dialogs, centred titles; two close buttons ----

    @Test @Sample(selector = Selector.BAR_EVERYWHERE, chipHeight = 48f, largeText = LargeText.GROW_SHORT, sheets = Sheets.SHARED_NO_CLOSE_BUTTON, dialogs = Dialogs.FROSTED_PILL_BUTTONS, centredTitles = true, close = CloseStyle.STRONG_ROUND)
    fun fin_round_books_fs10() = bookSelectors("fin_round_books_fs1.0")

    @Test @Sample(selector = Selector.BAR_EVERYWHERE, chipHeight = 48f, largeText = LargeText.GROW_SHORT, sheets = Sheets.SHARED_NO_CLOSE_BUTTON, dialogs = Dialogs.FROSTED_PILL_BUTTONS, centredTitles = true, close = CloseStyle.STRONG_ROUND, fontScale = 2.0f)
    fun fin_round_books_fs20() = bookSelectors("fin_round_books_fs2.0", ladeilhenToo = true)

    @Test @Sample(selector = Selector.BAR_EVERYWHERE, chipHeight = 48f, largeText = LargeText.GROW_SHORT, sheets = Sheets.SHARED_NO_CLOSE_BUTTON, dialogs = Dialogs.FROSTED_PILL_BUTTONS, centredTitles = true, close = CloseStyle.STRONG_ROUND)
    fun fin_round_sheets_fs10() = sheets("fin_round_sheets_fs1.0")

    @Test @Sample(selector = Selector.BAR_EVERYWHERE, chipHeight = 48f, largeText = LargeText.GROW_SHORT, sheets = Sheets.SHARED_NO_CLOSE_BUTTON, dialogs = Dialogs.FROSTED_PILL_BUTTONS, centredTitles = true, close = CloseStyle.STRONG_ROUND, fontScale = 2.0f)
    fun fin_round_sheets_fs20() = sheets("fin_round_sheets_fs2.0")

    @Test @Sample(selector = Selector.BAR_EVERYWHERE, chipHeight = 48f, largeText = LargeText.GROW_SHORT, sheets = Sheets.SHARED_NO_CLOSE_BUTTON, dialogs = Dialogs.FROSTED_PILL_BUTTONS, centredTitles = true, close = CloseStyle.CLOSE_CHIP)
    fun fin_chip_sheets_fs10() = sheets("fin_chip_sheets_fs1.0")

    @Test @Sample(selector = Selector.BAR_EVERYWHERE, chipHeight = 48f, largeText = LargeText.GROW_SHORT, sheets = Sheets.SHARED_NO_CLOSE_BUTTON, dialogs = Dialogs.FROSTED_PILL_BUTTONS, centredTitles = true, close = CloseStyle.CLOSE_CHIP, fontScale = 2.0f)
    fun fin_chip_sheets_fs20() = sheets("fin_chip_sheets_fs2.0")

    @Test @Sample(selector = Selector.BAR_EVERYWHERE, chipHeight = 48f, largeText = LargeText.GROW_SHORT, sheets = Sheets.SHARED_NO_CLOSE_BUTTON, dialogs = Dialogs.FROSTED_PILL_BUTTONS, centredTitles = true, close = CloseStyle.STRONG_ROUND)
    fun fin_round_dialogs_fs10() = dialogs("fin_round_dialogs_fs1.0")

    @Test @Sample(selector = Selector.BAR_EVERYWHERE, chipHeight = 48f, largeText = LargeText.GROW_SHORT, sheets = Sheets.SHARED_NO_CLOSE_BUTTON, dialogs = Dialogs.FROSTED_PILL_BUTTONS, centredTitles = true, close = CloseStyle.STRONG_ROUND, fontScale = 2.0f)
    fun fin_round_dialogs_fs20() = dialogs("fin_round_dialogs_fs2.0")

    private companion object {
        const val TOUR_DIR = "/data/local/tmp/kuki-tour"
        const val TIMEOUT_MS = 15_000L
        const val AWAIT_MS = 5_000L
        const val UPDATE_MS = 10_000L
        const val SETTLE_MS = 500L
        const val FONT_SCALE_SETTLE_MS = 1_500L
        const val FONT_SCALE_WAIT_MS = 6_000L
        const val BOOK = "Houbungla"
        const val OTHER_BOOK = "Ladeilhen"
        const val FIRST_TITLE = "Leiset Chunga Cheng Mijousen"
        const val SEARCH = "Search"
        const val SAVED = "Saved"
        const val SETTINGS = "Settings"
        const val SETLISTS = "Setlists"
        const val SETLIST = "Sunday service"
        val FAVOURITE_SEED = listOf(
            EntryKey("houbungla", 1),
            EntryKey("houbungla", 7),
            EntryKey("houbungla", 93),
            EntryKey("ladeilhen", 1),
            EntryKey("lachom", 1),
        )
        val HISTORY_SEED = listOf(
            EntryKey("lachom", 2),
            EntryKey("ladeilhen", 5),
            EntryKey("houbungla", 93),
            EntryKey("houbungla", 1),
        )
        val SETLIST_HYMNS = listOf(
            EntryKey("houbungla", 1),
            EntryKey("houbungla", 93),
            EntryKey("ladeilhen", 1),
        )
        val RECENT_SEARCHES = listOf("Calvary", "Hallelujah", "Pathen")
    }
}
