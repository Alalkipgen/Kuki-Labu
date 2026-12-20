package com.kukilabu.ui

import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.view.KeyEvent
import androidx.compose.ui.test.ComposeTimeoutException
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.kukilabu.KukiLabuApp
import com.kukilabu.MainActivity
import com.kukilabu.data.prefs.UiStyle
import com.kukilabu.data.prefs.UserSettings
import com.kukilabu.domain.BookBarHeight
import com.kukilabu.domain.BookBarStyle
import com.kukilabu.domain.HymnListLayout
import com.kukilabu.domain.ReadingFormat
import com.kukilabu.domain.model.EntryKey
import com.kukilabu.ui.components.HYMN_ROW_TEST_TAG
import com.kukilabu.ui.library.NUMBER_FAB_TEST_TAG
import com.kukilabu.ui.library.NUMPAD_BACKSPACE_TEST_TAG
import com.kukilabu.ui.library.numpadKeyTestTag
import com.kukilabu.ui.reader.READER_END_TEST_TAG
import com.kukilabu.ui.theme.ReaderLineHeights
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

/**
 * The screenshot tour (docs/ARCHITECTURE.md §8): not a test of behaviour but a
 * walk through every screen, sheet and dialog of the real app, saving a
 * full-screen PNG of each, so the owner can review the look of all of
 * them at once — the design-consistency review, before and after a
 * change. Run by the Screenshot tour workflow
 * (`.github/workflows/screenshot-tour.yml`, `tool/screenshot_tour.sh`)
 * with the instrumentation argument `tour=true`; every other run skips
 * it before the app even starts, so the normal ui-tests jobs stay as
 * fast as before.
 *
 * The PNGs go to `/data/local/tmp/kuki-tour/<tourLabel>/` (taken with
 * `screencap` through UiAutomation, so sheets, dialogs, menus and the
 * system bars are in the picture exactly as on a phone); the script
 * pulls them after the run. `tourStyle` (a UiStyle name) tours another
 * style; without it the tour shows the default style. `tourOptions`
 * (comma-separated, see [TOUR_OPTIONS]) tours the owner's layout choices:
 * `cards` (hymn lists as separate cards), `pills` and `compact` (the book
 * bar), `text90` / `text115` / `text130` (Settings › App text size).
 *
 * The tests run in name order: the first shows the empty states of a
 * fresh install, the rest seed favourites, history, a setlist and recent
 * searches first. Waits that only make a picture nicer are best-effort
 * ([await]); a step that cannot find what it must tap fails its test, so
 * a broken step is reported while the other tests still take theirs.
 * A short pause before each picture lets the glass blur and images
 * draw their next frame — the one place a sleep is the right tool.
 */
@RunWith(AndroidJUnit4::class)
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
class ScreenshotTour {

    private val composeRule = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(TourSetup()).around(composeRule)

    private val arguments get() = InstrumentationRegistry.getArguments()
    private val container get() = ApplicationProvider.getApplicationContext<KukiLabuApp>().container
    private val label get() = arguments.getString("tourLabel")?.takeIf { it.isNotBlank() } ?: "default"
    private val dir get() = "$TOUR_DIR/$label"

    /** Skips the tour unless asked for; sets the style and seeds the sample data before the app starts. */
    private inner class TourSetup : TestRule {
        override fun apply(base: Statement, description: Description): Statement = object : Statement() {
            override fun evaluate() {
                assumeTrue("Screenshot tour: run with -e tour true", arguments.getString("tour") == "true")
                shell("mkdir -p $dir")
                runBlocking {
                    val style = arguments.getString("tourStyle")?.takeIf { it.isNotBlank() }
                    container.settingsStore.setUiStyle(style?.let { UiStyle.valueOf(it) } ?: UiStyle.LIQUID_GLASS)
                    applyOptions()
                    container.awaitStartupImport()
                    if (!description.methodName.startsWith(EMPTY_STATES_PREFIX)) seed()
                }
                base.evaluate()
            }
        }
    }

    /** The `tourOptions` choices; every test sets them all, so a test that changed one cannot leak it. */
    private suspend fun applyOptions() {
        val options = arguments.getString("tourOptions").orEmpty().split(',').map { it.trim() }.filter { it.isNotEmpty() }
        val unknown = options - TOUR_OPTIONS.toSet()
        require(unknown.isEmpty()) { "Unknown tourOptions $unknown; known: $TOUR_OPTIONS" }
        val store = container.settingsStore
        val overrides = store.settings.first().variantOverrides
        store.setVariantOverrides(
            overrides.copy(
                hymnListLayout = if ("cards" in options) HymnListLayout.SEPARATE_CARDS else HymnListLayout.ONE_PANEL,
                bookBarStyle = if ("pills" in options) BookBarStyle.PILLS else BookBarStyle.BAR,
                bookBarHeight = if ("compact" in options) BookBarHeight.COMPACT else BookBarHeight.REGULAR,
            ),
        )
        val textStep = options.firstOrNull { it.startsWith(TEXT_OPTION) }?.removePrefix(TEXT_OPTION)?.toInt()
        store.setAppTextScalePercent(textStep ?: UserSettings.DEFAULT_APP_TEXT_SCALE)
    }

    private suspend fun seed() {
        val repository = container.repository
        if (repository.setlists().first().any { it.name == SETLIST }) return
        FAVOURITE_SEED.forEach { repository.setFavourite(it, true) }
        HISTORY_SEED.forEach { repository.recordView(it) }
        val setlist = repository.createSetlist(SETLIST)
        SETLIST_HYMNS.forEach { repository.addToSetlist(setlist, it) }
        val collection = repository.createCollection(COLLECTION)!!
        COLLECTION_HYMNS.forEach { repository.addToCollection(collection, it) }
        RECENT_SEARCHES.forEach { container.settingsStore.recordRecentSearch(it) }
    }

    // ---- Helpers ----

    private fun shell(command: String) {
        val output = InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommand(command)
        ParcelFileDescriptor.AutoCloseInputStream(output).use { it.readBytes() }
    }

    /** Saves the whole screen as `<name>.png`. */
    private fun shot(name: String) {
        composeRule.waitForIdle()
        SystemClock.sleep(SETTLE_MS)
        shell("screencap -p $dir/$name.png")
    }

    /** Waits for [matcher] if it comes; a picture is still taken if it does not. */
    private fun await(matcher: SemanticsMatcher, timeoutMs: Long = AWAIT_MS) {
        try {
            composeRule.waitUntilAtLeastOneExists(matcher, timeoutMs)
        } catch (notYet: ComposeTimeoutException) {
            // Best effort: the picture shows whatever is there.
        }
    }

    /** Waits for [matcher] and taps the first node it finds. */
    private fun tap(matcher: SemanticsMatcher) {
        composeRule.waitUntilAtLeastOneExists(matcher, TIMEOUT_MS)
        composeRule.onAllNodes(matcher).onFirst().performClick()
    }

    private fun tapText(text: String) = tap(hasText(text) and hasClickAction())

    private fun tapDescription(description: String) = tap(hasContentDescription(description))

    /** Scrolls a screen's row [text] into view, clear of the floating dock, and taps it. */
    private fun scrollAndTap(text: String) {
        composeRule.waitUntilAtLeastOneExists(hasText(text), TIMEOUT_MS)
        composeRule.onAllNodes(hasText(text)).onFirst().performScrollToAboveDock(composeRule).performClick()
    }

    /**
     * Scrolls the innermost lazy list showing [listShowing] to its [text]
     * item — at the largest text sizes that item is not composed until
     * then — and taps it clear of the dock.
     */
    private fun scrollListAndTap(text: String, listShowing: String) {
        val list = hasScrollToNodeAction() and hasAnyDescendant(hasText(listShowing))
        composeRule.waitUntil(TIMEOUT_MS) { exists(hasText(text)) || exists(list) }
        if (!exists(hasText(text))) {
            // Held by its id: [listShowing] scrolls out of the list on the way.
            val id = composeRule.onAllNodes(list).onLast().fetchSemanticsNode().id
            composeRule.onNode(SemanticsMatcher("list #$id") { it.id == id }).performScrollToNode(hasText(text))
        }
        scrollAndTap(text)
    }

    private fun exists(matcher: SemanticsMatcher) = composeRule.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty()

    /** Scrolls the sheet or screen until [text] is in view. */
    private fun scrollTo(text: String, substring: Boolean = false) {
        composeRule.waitUntilAtLeastOneExists(hasText(text, substring = substring), TIMEOUT_MS)
        composeRule.onAllNodes(hasText(text, substring = substring)).onFirst().performScrollTo()
    }

    /** Scrolls a sheet's [text] into view and taps it (a sheet covers the dock). */
    private fun scrollAndTapInSheet(text: String) {
        scrollTo(text)
        composeRule.onAllNodes(hasText(text)).onFirst().performClick()
    }

    /** System Back, through UiAutomation (see LibraryReaderSmokeTest). */
    private fun back() {
        val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
        val now = SystemClock.uptimeMillis()
        automation.injectInputEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BACK, 0), true)
        automation.injectInputEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_BACK, 0), true)
        composeRule.waitForIdle()
    }

    private fun libraryReady() {
        composeRule.waitUntilAtLeastOneExists(hasText(BOOK) and isSelectable(), TIMEOUT_MS)
        await(hasText(FIRST_TITLE) and hasTestTag(HYMN_ROW_TEST_TAG))
    }

    /** Taps the floating dock's [label] tab. */
    private fun openTab(label: String) {
        tap(hasAnyAncestor(hasTestTag(TAB_DOCK_TEST_TAG)) and hasClickAction() and hasText(label))
    }

    private fun openSavedTab(tab: String) {
        libraryReady()
        openTab(SAVED)
        tap(hasText(tab) and isSelectable())
    }

    private fun openReader() {
        libraryReady()
        tap(hasText(FIRST_TITLE) and hasTestTag(HYMN_ROW_TEST_TAG))
        composeRule.waitUntilAtLeastOneExists(hasText("1. $FIRST_TITLE"), TIMEOUT_MS)
    }

    private fun openSettings() {
        libraryReady()
        openTab(SETTINGS)
        composeRule.waitUntilAtLeastOneExists(hasText("APPEARANCE"), TIMEOUT_MS)
    }

    private fun search(query: String) {
        composeRule.onNode(hasSetTextAction()).performClick()
        composeRule.onNode(hasSetTextAction()).performTextReplacement(query)
        // Search on the keyboard closes it, so the picture shows the results.
        composeRule.onNode(hasSetTextAction()).performImeAction()
    }

    private fun scrollReaderToEnd() {
        composeRule.onAllNodes(hasScrollToNodeAction()).onFirst().performScrollToNode(hasTestTag(READER_END_TEST_TAG))
    }

    // ---- The tour, in name order ----

    @Test
    fun t00_emptyStates() {
        libraryReady()
        shot("00a_library_first_launch")
        openTab(SEARCH)
        await(hasText(SEARCH_START_HINT))
        shot("00b_search_first_launch")
        openTab(SAVED)
        await(hasText("No favourites yet"))
        shot("00c_saved_favourites_empty")
        tap(hasText(SETLISTS) and isSelectable())
        await(hasText("No setlists yet"))
        shot("00d_saved_setlists_empty")
        tap(hasText(HISTORY) and isSelectable())
        await(hasText("Nothing opened yet"))
        shot("00e_saved_history_empty")
    }

    @Test
    fun t01_library() {
        libraryReady()
        await(hasText("Continue", substring = true))
        shot("01a_library")
        tapDescription("Sort by title")
        shot("01b_library_a_to_z")
        tapDescription("Sort by number")
        tap(hasText(OTHER_BOOK) and isSelectable())
        shot("01c_library_ladeilhen")
    }

    @Test
    fun t02_keypad() {
        libraryReady()
        tap(hasTestTag(NUMBER_FAB_TEST_TAG))
        await(hasTestTag(numpadKeyTestTag(9)))
        shot("02a_keypad")
        tap(hasTestTag(numpadKeyTestTag(9)))
        tap(hasTestTag(numpadKeyTestTag(3)))
        shot("02b_keypad_93")
        tap(hasTestTag(NUMPAD_BACKSPACE_TEST_TAG))
        tap(hasTestTag(NUMPAD_BACKSPACE_TEST_TAG))
        repeat(3) { tap(hasTestTag(numpadKeyTestTag(9))) }
        shot("02c_keypad_no_hymn")
    }

    @Test
    fun t03_reader() {
        openReader()
        shot("03a_reader")
        scrollReaderToEnd()
        shot("03b_reader_end")
    }

    @Test
    fun t04_readerKeypad() {
        openReader()
        tapDescription("Hymn 1, go to number")
        await(hasTestTag(numpadKeyTestTag(9)))
        shot("04a_reader_keypad")
    }

    @Test
    fun t05_readerReadingSheet() {
        openReader()
        tapDescription("Reading settings")
        await(hasText("Tight"))
        shot("05a_reader_aa_sheet")
        scrollTo("Start delay")
        shot("05b_reader_aa_sheet_middle")
        scrollTo("Look")
        shot("05c_reader_aa_sheet_end")
    }

    @Test
    fun t06_readerMoreSheet() {
        openReader()
        tapDescription("More options")
        await(hasText("Lyric card"))
        shot("06a_reader_more_sheet")
        tapDescription("Add to setlist")
        await(hasText(SETLIST))
        shot("06b_reader_add_to_setlist")
        back()
        tapDescription("More options")
        tapDescription("Add to collection")
        await(hasText(COLLECTION))
        shot("06c_reader_add_to_collection")
    }

    @Test
    fun t07_readerLyricCard() {
        openReader()
        tapDescription("More options")
        tapDescription("Lyric card")
        await(hasText("Post"))
        shot("07a_reader_lyric_card")
        scrollTo("Size")
        shot("07b_reader_lyric_card_options")
    }

    @Test
    fun t08_readerVerseSheet() {
        openReader()
        composeRule.waitUntilAtLeastOneExists(hasText(FIRST_VERSE_LINE, substring = true), TIMEOUT_MS)
        composeRule.onAllNodes(hasText(FIRST_VERSE_LINE, substring = true)).onFirst().performTouchInput { longClick() }
        await(hasContentDescription("Share this section"))
        shot("08a_reader_verse_sheet")
    }

    @Test
    fun t09_readerFocusMode() {
        openReader()
        tapDescription("Focus mode")
        shot("09a_reader_focus_mode")
    }

    @Test
    fun t10_readerAutoScroll() {
        openReader()
        // A running page asks for every frame, so waiting for idle would
        // play the whole run out first: hold the clock and step it by hand.
        composeRule.mainClock.autoAdvance = false
        try {
            tapDescription("Start auto-scroll")
            composeRule.mainClock.advanceTimeBy(RUN_MS)
            shot("10a_reader_auto_scroll")
            tapDescription("Pause auto-scroll")
            composeRule.mainClock.advanceTimeBy(RUN_MS)
            shot("10b_reader_auto_scroll_paused")
        } finally {
            composeRule.mainClock.autoAdvance = true
        }
    }

    @Test
    fun t11_setlistRun() {
        openSavedTab(SETLISTS)
        tapText(SETLIST)
        tapText("Play")
        await(hasText("1 of ${SETLIST_HYMNS.size} · $SETLIST"))
        shot("11a_reader_setlist_run")
        scrollReaderToEnd()
        shot("11b_reader_setlist_next")
    }

    @Test
    fun t12_search() {
        libraryReady()
        openTab(SEARCH)
        await(hasText("Recently opened"))
        shot("12a_search_recent")
        search("pathen")
        await(hasText("In lyrics", substring = true, ignoreCase = true))
        shot("12b_search_results")
        tap(hasText(OTHER_BOOK) and isSelectable())
        shot("12c_search_results_ladeilhen")
        tap(hasText("All") and isSelectable())
        search("93")
        await(hasText("Hymn number", substring = true, ignoreCase = true))
        shot("12d_search_number")
        search("mijousan")
        await(hasText("Did you mean", substring = true))
        shot("12e_search_did_you_mean")
        search("ab")
        shot("12f_search_keep_typing")
    }

    @Test
    fun t13_searchUndo() {
        libraryReady()
        openTab(SEARCH)
        tapText("Clear")
        await(hasText("Recent searches cleared"))
        shot("13a_search_recent_cleared_undo")
        tapText("Undo")
    }

    @Test
    fun t14_savedFavourites() {
        openSavedTab(FAVOURITES)
        await(hasText("Tip:", substring = true))
        shot("14a_saved_favourites")
        tap(hasText(OTHER_BOOK) and isSelectable())
        shot("14b_saved_favourites_ladeilhen")
        tap(hasText("All") and isSelectable())
        tap(hasContentDescription("Remove from favourites"))
        await(hasText("Removed from favourites"))
        shot("14c_saved_favourite_removed_undo")
        tapText("Undo")
        tap(hasText(COLLECTION) and hasClickAction())
        await(hasContentDescription("Remove from $COLLECTION"))
        shot("14d_saved_collection")
        composeRule.onNode(hasText(COLLECTION) and hasClickAction()).performTouchInput { longClick() }
        await(hasText("Delete collection"))
        shot("14e_saved_collection_menu")
        back()
    }

    @Test
    fun t15_savedSetlists() {
        openSavedTab(SETLISTS)
        await(hasText(SETLIST))
        shot("15a_saved_setlists")
        tapText(SETLIST)
        await(hasText("All setlists"))
        shot("15b_saved_setlist_open")
        tap(hasContentDescription("Move or remove", substring = true))
        await(hasText("Move down"))
        shot("15c_saved_setlist_entry_menu")
    }

    @Test
    fun t16_setlistDialogs() {
        openSavedTab(SETLISTS)
        tapText("New setlist")
        await(hasText("Create"))
        shot("16a_dialog_new_setlist")
        tapText("Cancel")
        tapText("Import")
        await(hasText("Import setlist"))
        shot("16b_dialog_import_setlist")
        tapText("Cancel")
        tapText(SETLIST)
        // At large font scales these buttons sit under the dock, or further down the list.
        scrollListAndTap("Rename", listShowing = "All setlists")
        await(hasText("Save"))
        shot("16c_dialog_rename_setlist")
        tapText("Cancel")
        scrollListAndTap("Delete", listShowing = "All setlists")
        await(hasText("The list goes away", substring = true))
        shot("16d_dialog_delete_setlist")
        tapText("Cancel")
    }

    @Test
    fun t17_savedHistory() {
        openSavedTab(HISTORY)
        await(hasText("Today"))
        shot("17a_saved_history")
        tapText("Clear history")
        await(hasText("History cleared"))
        shot("17b_saved_history_cleared_undo")
        tapText("Undo")
    }

    @Test
    fun t18_settings() {
        openSettings()
        shot("18a_settings")
        scrollTo("Reset to default")
        shot("18b_settings_end")
    }

    @Test
    fun t18c_settingsAppTextSize() {
        openSettings()
        scrollAndTap("App text size")
        await(hasText("130%") and isSelectable())
        shot("18c_settings_app_text_size_sheet")
    }

    @Test
    fun t19_settingsTextAndSpacing() {
        openSettings()
        scrollAndTap("Text & spacing")
        await(hasText("Line spacing"))
        shot("19a_settings_text_spacing_sheet")
        // Line spacing is a row of "1.3×" steps (no words since the Aa sheet's cards): scroll to the widest.
        scrollTo(ReadingFormat.lineSpacing(ReaderLineHeights.last()) + "×")
        shot("19b_settings_text_spacing_sheet_end")
        tap(hasContentDescription("Type a size", substring = true))
        await(hasText("Custom size"))
        shot("19c_dialog_custom_text_size")
    }

    @Test
    fun t20_settingsAutoScroll() {
        openSettings()
        scrollAndTap("Auto-scroll")
        await(hasText("Start delay"))
        shot("20a_settings_auto_scroll_sheet")
        scrollTo(AUTO_ADVANCE_CAPTION, substring = true)
        shot("20b_settings_auto_scroll_sheet_end")
    }

    @Test
    fun t21_settingsFont() {
        openSettings()
        scrollAndTap("Font")
        shot("21a_settings_font_sheet")
    }

    @Test
    fun t22_settingsTheme() {
        openSettings()
        scrollAndTap("Theme")
        await(hasText("Material 3 Expressive"))
        shot("22a_theme")
        scrollTo("Retro Arcade Y2K")
        shot("22b_theme_end")
    }

    @Test
    fun t23_styleCustomizer() {
        openSettings()
        scrollAndTap("Customize theme")
        await(hasText("Customize"))
        CUSTOMIZER_TABS.forEachIndexed { i, tab ->
            tap(hasText(tab) and isSelectable())
            shot("23${'a' + i}_style_customizer_${tab.lowercase()}")
        }
        tap(hasText("Sliders") and isSelectable())
        scrollTo("BOOK BAR HEIGHT") // Customizer card titles are in capitals
        shot("23e_style_customizer_sliders_layout")
    }

    @Test
    fun t24_settingsAbout() {
        openSettings()
        scrollAndTap("About")
        await(hasText("Open-source licences"))
        shot("24a_about_sheet")
        scrollAndTapInSheet("Open-source licences")
        await(hasText("Read licence"))
        shot("24b_licences_sheet")
        scrollAndTapInSheet("Read licence")
        await(hasText("SIL OPEN FONT LICENSE", substring = true))
        shot("24c_licence_text")
    }

    @Test
    fun t25_settingsAppUpdate() {
        openSettings()
        scrollAndTap("Check for updates")
        await(hasText("Updates come from GitHub Releases"), timeoutMs = UPDATE_MS)
        shot("25a_app_update_sheet")
    }

    @Test
    fun t26_settingsReset() {
        openSettings()
        scrollAndTap("Reset to default")
        await(hasText("Reset settings?"))
        shot("26a_dialog_reset")
        tapText("Cancel")
    }

    private companion object {
        const val AUTO_ADVANCE_CAPTION = "In a setlist, when auto-scroll reaches the end"
        const val TOUR_DIR = "/data/local/tmp/kuki-tour"
        const val EMPTY_STATES_PREFIX = "t00"
        const val TIMEOUT_MS = 15_000L
        const val AWAIT_MS = 5_000L
        const val UPDATE_MS = 10_000L
        const val SETTLE_MS = 400L
        const val RUN_MS = 4_000L
        const val BOOK = "Houbungla"
        const val OTHER_BOOK = "Ladeilhen"
        const val FIRST_TITLE = "Leiset Chunga Cheng Mijousen" // Houbungla 1, in Title Case
        const val FIRST_VERSE_LINE = "Leiset chunga cheng mijousen"
        const val SEARCH = "Search"
        const val SAVED = "Saved"
        const val SETTINGS = "Settings"
        const val FAVOURITES = "Favourites"
        const val SETLISTS = "Setlists"
        const val HISTORY = "History"
        const val SEARCH_START_HINT = "Type a number, a title, or any lyric line to search."
        const val SETLIST = "Sunday service"
        const val COLLECTION = "Christmas"
        val COLLECTION_HYMNS = listOf(EntryKey("houbungla", 7), EntryKey("houbungla", 93))
        val FAVOURITE_SEED = listOf(
            EntryKey("houbungla", 1),
            EntryKey("houbungla", 7),
            EntryKey("houbungla", 93),
            EntryKey("ladeilhen", 1),
            EntryKey("lachom", 1),
        )
        // Oldest first: the last one is the Continue card's.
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
        val CUSTOMIZER_TABS = listOf("Surface", "Sliders", "Icons", "Lyrics")
        const val TEXT_OPTION = "text"
        val TOUR_OPTIONS = listOf("cards", "pills", "compact") + UserSettings.APP_TEXT_SCALES.map { "$TEXT_OPTION$it" }
    }
}
