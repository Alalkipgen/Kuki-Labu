package com.kukilabu.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kukilabu.app.R
import com.kukilabu.data.prefs.ThemeChoice
import com.kukilabu.data.prefs.UiStyle
import com.kukilabu.domain.CardStyleOverride
import com.kukilabu.domain.DockStyleOverride
import com.kukilabu.domain.UiVariantOverrides
import com.kukilabu.domain.model.HymnSummary
import com.kukilabu.ui.components.HymnPanelRow
import com.kukilabu.ui.components.PanelListRow
import com.kukilabu.ui.components.ScreenTitle
import com.kukilabu.ui.components.SheetTitleBar
import com.kukilabu.ui.components.StyledSegmentedTrack
import com.kukilabu.ui.library.ContinueCard
import com.kukilabu.ui.library.DailyHymnHeroCard
import com.kukilabu.ui.reader.VerseBadge
import com.kukilabu.ui.theme.KukiLabuTheme
import com.kukilabu.ui.theme.LocalAppIcons
import com.kukilabu.ui.theme.PanelPosition
import dev.chrisbanes.haze.rememberHazeState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.math.abs

/**
 * Every theme shares Liquid Glass's standard layer: titles, rows, the
 * segmented track, the dock, the Hymn of the Day and Continue cards, the
 * sheet title and the verse disc sit where Liquid Glass puts them and are
 * as tall, within half a dp, at font scale 1 and 2. A theme may change
 * how a box is painted, never the box. Text widths are not compared: a
 * theme may use a monospace number font.
 */
@RunWith(AndroidJUnit4::class)
class PresetMetricsParityTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private data class Case(val name: String, val preset: UiStyle, val overrides: UiVariantOverrides = UiVariantOverrides())

    private val reference = Case("LIQUID_GLASS", UiStyle.LIQUID_GLASS)

    private val cases = UiStyle.entries.map { Case(it.name, it) } + listOf(
        Case("Liquid Glass + Editorial Book cards", UiStyle.LIQUID_GLASS, UiVariantOverrides(cardStyle = CardStyleOverride.EDITORIAL_FLAT)),
        Case("Liquid Glass + Neo-Brutal cards", UiStyle.LIQUID_GLASS, UiVariantOverrides(cardStyle = CardStyleOverride.BRUTAL)),
        Case("Liquid Glass + Cyber Cut cards", UiStyle.LIQUID_GLASS, UiVariantOverrides(cardStyle = CardStyleOverride.CYBER_CUT)),
        Case("Liquid Glass + Flat Bar dock", UiStyle.LIQUID_GLASS, UiVariantOverrides(dockStyle = DockStyleOverride.FLAT_EDITORIAL)),
    )

    private var case by mutableStateOf(reference)
    private var fontScale by mutableStateOf(1f)

    @Test
    fun everyThemeSharesLiquidGlassMetricsAtFontScale1() = checkAt(1f)

    @Test
    fun everyThemeSharesLiquidGlassMetricsAtFontScale2() = checkAt(2f)

    private fun checkAt(scale: Float) {
        composeRule.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.FontScale(fontScale)) {
                KukiLabuTheme(
                    uiStyle = case.preset,
                    choice = ThemeChoice.LIGHT,
                    systemDark = false,
                    variantOverrides = case.overrides,
                ) { Fixture() }
            }
        }
        fontScale = scale
        val expected = measure(reference)
        val failures = mutableListOf<String>()
        for (c in cases) {
            val got = measure(c)
            for ((key, want) in expected) {
                val have = got.getValue(key)
                if (abs(have - want) > TOLERANCE_DP) failures += "${c.name} @ $scale: $key = %.2f dp, Liquid Glass %.2f dp".format(have, want)
            }
            // A chosen tab's icon sits level with the others.
            assertEquals("${c.name} @ $scale: chosen tab icon", got.getValue("dock.icon.otherTop"), got.getValue("dock.icon.chosenTop"), TOLERANCE_DP)
        }
        assertTrue(failures.joinToString("\n"), failures.isEmpty())
    }

    /** Every metric of the fixture under [c], in dp; positions are relative to their own card or bar. */
    private fun measure(c: Case): Map<String, Float> {
        case = c
        composeRule.waitForIdle()
        val m = linkedMapOf<String, Float>()
        val title = text(SCREEN_TITLE)
        m["title.left"] = dp(title.left)
        m["title.height"] = dp(title.height)

        val hymnRow = node(hasTestTag(com.kukilabu.ui.components.HYMN_ROW_TEST_TAG))
        m["hymnRow.height"] = dp(hymnRow.height)
        m["hymnRow.titleStart"] = dp(text(ROW_HYMN).left - hymnRow.left)
        val listRow = bounds(node(hasTestTag(LIST_ROW_TAG)))
        m["listRow.height"] = dp(listRow.height)
        m["listRow.textStart"] = dp(text(ROW_LABEL).left - listRow.left)

        val chosenSegment = bounds(node(isSelectable() and isSelected() and hasText(SEGMENT_CHOSEN)))
        m["track.height"] = dp(chosenSegment.height)
        m["track.chosenLabelCentre"] = dp(text(SEGMENT_CHOSEN).center.x - chosenSegment.center.x)

        val dock = bounds(node(hasTestTag(TAB_DOCK_TEST_TAG)))
        m["dock.height"] = dp(dock.height)
        val tabs = composeRule.onAllNodes(hasAnyAncestor(hasTestTag(TAB_DOCK_TEST_TAG)) and isSelectable())
            .fetchSemanticsNodes().sortedBy { it.boundsInRoot.left }
        assertEquals(c.name, TAB_LABELS.size, tabs.size)
        val icons = composeRule.onAllNodes(hasTestTag(DOCK_ICON_TEST_TAG), useUnmergedTree = true)
            .fetchSemanticsNodes().map { it.boundsInRoot }.sortedBy { it.left }
        tabs.forEachIndexed { i, t ->
            val r = t.boundsInRoot
            m["dock.tab$i.left"] = dp(r.left - dock.left)
            m["dock.tab$i.right"] = dp(r.right - dock.left)
            m["dock.tab$i.bottomAboveDockBottom"] = dp(dock.bottom - r.bottom)
            m["dock.tab$i.height"] = dp(r.height)
            m["dock.tab$i.iconTop"] = dp(icons[i].top - r.top)
            m["dock.tab$i.labelTop"] = dp(text(TAB_LABELS[i]).top - r.top)
        }
        m["dock.icon.chosenTop"] = dp(icons[CHOSEN_TAB].top - tabs[CHOSEN_TAB].boundsInRoot.top)
        m["dock.icon.otherTop"] = dp(icons[0].top - tabs[0].boundsInRoot.top)

        val hero = bounds(node(hasTestTag(HERO_TAG)))
        val heroLabel = text(heroLabel())
        val heroTitle = text(HERO_TITLE)
        m["hero.labelStart"] = dp(heroLabel.left - hero.left)
        m["hero.labelTop"] = dp(heroLabel.top - hero.top)
        m["hero.labelHeight"] = dp(heroLabel.height)
        m["hero.titleStart"] = dp(heroTitle.left - hero.left)
        m["hero.titleHeight"] = dp(heroTitle.height)
        m["hero.height"] = dp(hero.height)

        val cont = bounds(node(hasTestTag(CONTINUE_TAG)))
        m["continue.titleStart"] = dp(text(CONTINUE_TITLE).left - cont.left)
        m["continue.height"] = dp(cont.height)

        val sheet = bounds(node(hasTestTag(SHEET_TAG)))
        val sheetTitle = text(SHEET_TITLE)
        m["sheet.titleStart"] = dp(sheetTitle.left - sheet.left)
        m["sheet.titleTop"] = dp(sheetTitle.top - sheet.top)

        val badge = bounds(node(hasTestTag(VERSE_TAG)))
        m["verse.width"] = dp(badge.width)
        m["verse.height"] = dp(badge.height)
        return m
    }

    @androidx.compose.runtime.Composable
    private fun Fixture() {
        val icons = LocalAppIcons.current
        Column(Modifier.verticalScroll(rememberScrollState())) {
            ScreenTitle(SCREEN_TITLE)
            Column(Modifier.padding(horizontal = 16.dp)) {
                HymnPanelRow(HymnSummary("t", "b", 7, ROW_HYMN, ""), PanelPosition.FIRST, numberWidth = 40.dp, onClick = {})
                PanelListRow(PanelPosition.LAST, onClick = {}, modifier = Modifier.testTag(LIST_ROW_TAG)) { Text(ROW_LABEL) }
                Spacer(Modifier.height(12.dp))
                StyledSegmentedTrack(
                    options = listOf(SEGMENT_FIRST, SEGMENT_CHOSEN, SEGMENT_LAST),
                    selected = SEGMENT_CHOSEN,
                    labelOf = { it },
                    onSelect = {},
                )
                Spacer(Modifier.height(12.dp))
                Column(Modifier.testTag(HERO_TAG)) { DailyHymnHeroCard(HymnSummary("h", "b", 7, HERO_TITLE, ""), onClick = {}) }
                Spacer(Modifier.height(12.dp))
                ContinueCard(HymnSummary("c", "b", 93, CONTINUE_TITLE, ""), bookTitle = null, onClick = {}, modifier = Modifier.testTag(CONTINUE_TAG))
                Spacer(Modifier.height(12.dp))
                Column(Modifier.testTag(SHEET_TAG)) { SheetTitleBar(SHEET_TITLE, closeDescription = "Close", onClose = {}) }
                Spacer(Modifier.height(12.dp))
                VerseBadge(3, accentColor = Color(0xFF3355AA), ink = Color.Black, modifier = Modifier.testTag(VERSE_TAG))
            }
            Spacer(Modifier.height(24.dp))
            StyledBottomDock(
                style = com.kukilabu.ui.theme.LocalAppStyle.current,
                hazeState = rememberHazeState(),
                tabs = listOf(
                    Tab(TAB_ROUTES[0], R.string.tab_library, icons.library),
                    Tab(TAB_ROUTES[1], R.string.tab_search, icons.search),
                    Tab(TAB_ROUTES[2], R.string.tab_saved, icons.saved),
                    Tab(TAB_ROUTES[3], R.string.tab_settings, icons.settings),
                ),
                currentRoute = TAB_ROUTES[CHOSEN_TAB],
                onSelectTab = {},
            )
        }
    }

    private fun node(matcher: androidx.compose.ui.test.SemanticsMatcher): SemanticsNode =
        composeRule.onNode(matcher).fetchSemanticsNode()

    private fun bounds(node: SemanticsNode): Rect = node.boundsInRoot

    private fun text(value: String): Rect =
        composeRule.onNode(hasText(value), useUnmergedTree = true).fetchSemanticsNode().boundsInRoot

    private fun heroLabel(): String =
        "${composeRule.activity.getString(R.string.library_hymn_of_day).uppercase()} · 7"

    private fun dp(px: Float): Float = with(composeRule.density) { px.toDp().value }

    private val SemanticsNode.left get() = boundsInRoot.left
    private val SemanticsNode.height get() = boundsInRoot.height

    private companion object {
        const val TOLERANCE_DP = 0.5f
        const val SCREEN_TITLE = "Favourites"
        const val ROW_HYMN = "Morning Light"
        const val ROW_LABEL = "Quiet Waters"
        const val SEGMENT_FIRST = "Hymns"
        const val SEGMENT_CHOSEN = "Songs"
        const val SEGMENT_LAST = "Psalms"
        const val HERO_TITLE = "Evening Rest"
        const val CONTINUE_TITLE = "Still Small Voice"
        const val SHEET_TITLE = "Go to hymn"
        const val LIST_ROW_TAG = "parity_list_row"
        const val HERO_TAG = "parity_hero"
        const val CONTINUE_TAG = "parity_continue"
        const val SHEET_TAG = "parity_sheet"
        const val VERSE_TAG = "parity_verse"
        const val CHOSEN_TAB = 1
        val TAB_ROUTES = listOf("t0", "t1", "t2", "t3")
        val TAB_LABELS = listOf("Library", "Search", "Saved", "Settings")
    }
}
