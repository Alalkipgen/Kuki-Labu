package com.kukilabu.ui.theme

import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathNode
import androidx.compose.ui.graphics.vector.VectorGroup
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.unit.dp
import com.kukilabu.domain.IconPackVariant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SymbolsTest {

    private val symbols: Map<String, ImageVector> = Symbols::class.java.methods
        .filter { it.parameterCount == 0 && it.returnType == ImageVector::class.java }
        .associate { it.name.removePrefix("get") to it.invoke(Symbols) as ImageVector }

    private fun ImageVector.path(): VectorPath = (root.single() as VectorGroup).single() as VectorPath

    /** Every point a path ends a segment on, in the font's own grid. */
    private fun endPoints(nodes: List<PathNode>): List<Pair<Float, Float>> {
        var x = 0f
        var y = 0f
        var startX = 0f
        var startY = 0f
        return nodes.map { node ->
            when (node) {
                is PathNode.MoveTo -> { x = node.x; y = node.y; startX = x; startY = y }
                is PathNode.RelativeMoveTo -> { x += node.dx; y += node.dy; startX = x; startY = y }
                is PathNode.LineTo -> { x = node.x; y = node.y }
                is PathNode.RelativeLineTo -> { x += node.dx; y += node.dy }
                is PathNode.HorizontalTo -> x = node.x
                is PathNode.RelativeHorizontalTo -> x += node.dx
                is PathNode.VerticalTo -> y = node.y
                is PathNode.RelativeVerticalTo -> y += node.dy
                is PathNode.CurveTo -> { x = node.x3; y = node.y3 }
                is PathNode.RelativeCurveTo -> { x += node.dx3; y += node.dy3 }
                is PathNode.ReflectiveCurveTo -> { x = node.x2; y = node.y2 }
                is PathNode.RelativeReflectiveCurveTo -> { x += node.dx2; y += node.dy2 }
                is PathNode.QuadTo -> { x = node.x2; y = node.y2 }
                is PathNode.RelativeQuadTo -> { x += node.dx2; y += node.dy2 }
                is PathNode.ReflectiveQuadTo -> { x = node.x; y = node.y }
                is PathNode.RelativeReflectiveQuadTo -> { x += node.dx; y += node.dy }
                is PathNode.ArcTo -> { x = node.arcStartX; y = node.arcStartY }
                is PathNode.RelativeArcTo -> { x += node.arcStartDx; y += node.arcStartDy }
                PathNode.Close -> { x = startX; y = startY }
            }
            x to y
        }
    }

    @Test
    fun everySymbolIsA24DpIconThatLandsInsideItsBox() {
        assertTrue("found ${symbols.size} icons", symbols.size >= 60)
        symbols.forEach { (key, icon) ->
            assertEquals("Symbols.$key", icon.name)
            assertEquals(24.dp, icon.defaultWidth)
            assertEquals(24.dp, icon.defaultHeight)
            assertEquals(960f, icon.viewportWidth)
            assertEquals(960f, icon.viewportHeight)
            assertEquals(960f, (icon.root.single() as VectorGroup).translationY)
            val points = endPoints(icon.path().pathData)
            assertTrue(key, points.size > 2)
            // The font draws above its baseline (y from -960 to 0); the group's
            // 960 move brings every point into the 0..960 viewport.
            points.forEach { (x, y) ->
                assertTrue("$key x=$x", x in -0.5f..960.5f)
                assertTrue("$key y=$y", y + 960f in -0.5f..960.5f)
            }
        }
    }

    @Test
    fun onlyDirectionalSymbolsMirrorInRightToLeft() {
        val directional = setOf(
            "ArrowBack", "ArrowForward", "AutoStories", "AutoStoriesFilled", "Backspace", "KeyboardArrowRight",
            "MenuBook", "MenuBookFilled", "OpenInNew", "PlaylistAdd", "QueueMusic",
        )
        symbols.forEach { (key, icon) -> assertEquals(key, key in directional, icon.autoMirror) }
    }

    @Test
    fun hymnUpdatesIsAnOpenBookCutBackAroundADownloadBadge() {
        val icon = HymnUpdatesIcon
        assertEquals(24.dp, icon.defaultWidth)
        assertEquals(24.dp, icon.defaultHeight)
        assertEquals(960f, icon.viewportWidth)
        assertEquals(960f, icon.viewportHeight)
        val (book, badge) = icon.root.map { it as VectorGroup }
        assertTrue("the book is cut back around the badge", book.clipPathData.isNotEmpty())
        val page = book.single() as VectorGroup
        assertEquals(960f, page.translationY)
        assertEquals(Symbols.ImportContacts.path().pathData, (page.single() as VectorPath).pathData)
        assertEquals(Symbols.ArrowCircleDownFilled.path().pathData, (badge.single() as VectorPath).pathData)
        // The badge lands inside the icon, its centre on the book's lower end.
        val points = endPoints((badge.single() as VectorPath).pathData)
            .map { (x, y) -> x * badge.scaleX + badge.translationX to y * badge.scaleY + badge.translationY }
        points.forEach { (x, y) ->
            assertTrue("x=$x", x in -0.5f..960.5f)
            assertTrue("y=$y", y in -0.5f..960.5f)
        }
        assertEquals(HYMN_UPDATES_BADGE_CENTRE, 480f * badge.scaleX + badge.translationX, 0.01f)
        assertEquals(HYMN_UPDATES_BADGE_CENTRE, -480f * badge.scaleY + badge.translationY, 0.01f)
    }

    private fun AppIconSet.all(): List<ImageVector> = AppIconSet::class.java.methods
        .filter { it.parameterCount == 0 && it.returnType == ImageVector::class.java && it.name.startsWith("get") }
        .map { it.invoke(this) as ImageVector }

    @Test
    fun everyPackDrawsEveryIconFromMaterialSymbols() {
        IconPackVariant.entries.forEach { pack ->
            val icons = appIconSetFor(pack).all()
            assertEquals(pack.name, 25, icons.size)
            icons.forEach { assertTrue("${pack.name} ${it.name}", it.name.startsWith("Symbols.")) }
        }
    }

    @Test
    fun musicStudioFillsTheSelectedTabAndTheSavedHeart() {
        val icons = appIconSetFor(IconPackVariant.ROUNDED)
        assertSame(Symbols.MenuBookFilled, icons.librarySelected)
        assertSame(Symbols.SearchFilled, icons.searchSelected)
        assertSame(Symbols.BookmarkFilled, icons.savedSelected)
        assertSame(Symbols.SettingsFilled, icons.settingsSelected)
        assertSame(Symbols.MenuBook, icons.library)
        assertSame(Symbols.Bookmark, icons.saved)
        assertSame(Symbols.FavoriteFilled, icons.favourites)
        assertSame(Symbols.Favorite, icons.favouriteBorder)
    }

    @Test
    fun everyPackFillsItsSelectedTabsAndSavedFavourite() {
        IconPackVariant.entries.forEach { pack ->
            val icons = appIconSetFor(pack)
            listOf(
                icons.library to icons.librarySelected,
                icons.search to icons.searchSelected,
                icons.saved to icons.savedSelected,
                icons.settings to icons.settingsSelected,
                icons.favouriteBorder to icons.favourites,
            ).forEach { (outlined, filled) ->
                assertEquals(pack.name, outlined.name + "Filled", filled.name)
            }
        }
    }

    @Test
    fun eachPackHasItsOwnTabsAndSharesTheRest() {
        val sets = IconPackVariant.entries.map { appIconSetFor(it) }
        listOf<(AppIconSet) -> ImageVector>({ it.library }, { it.search }, { it.saved }, { it.settings })
            .forEach { tab -> assertEquals(sets.size, sets.map(tab).toSet().size) }
        sets.forEach { icons ->
            assertSame(Symbols.ArrowBack, icons.arrowBack)
            assertSame(Symbols.QueueMusic, icons.setlists)
            assertSame(Symbols.Share, icons.share)
            assertSame(Symbols.Tune, icons.tune)
        }
    }

    @Test
    fun noCodeUsesMaterialIcons() {
        val sources = File("src/main/java")
        assertTrue(sources.absolutePath, sources.isDirectory)
        val mixed = sources.walk()
            .filter { it.isFile && it.extension == "kt" }
            .filter { "androidx.compose.material.icons" in it.readText() }
            .map { it.name }
            .toList()
        assertEquals("every icon is a Material Symbol", emptyList<String>(), mixed)
        assertFalse("the Material Icons library is gone", "material.icons" in File("build.gradle.kts").readText())
    }
}
