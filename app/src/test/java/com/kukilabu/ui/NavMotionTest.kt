package com.kukilabu.ui

import org.junit.Assert.assertEquals
import org.junit.Test

/** Which way the app moves between screens: slides to open and go back, a fade for tabs and hymns. */
class NavMotionTest {

    private fun move(from: String?, to: String, pop: Boolean, tabTap: Pair<String?, String?>? = null) =
        NavMotion.move(from, to, pop, tabTap)

    @Test fun openingTheLyricsPageOrASubScreenSlidesIn() {
        assertEquals(NavMove.OPEN, move(Routes.LIBRARY, Routes.READER, pop = false))
        assertEquals(NavMove.OPEN, move(Routes.SEARCH, Routes.READER, pop = false))
        assertEquals(NavMove.OPEN, move(Routes.SETTINGS, Routes.UI_STYLE_STUDIO, pop = false))
        assertEquals(NavMove.OPEN, move(Routes.SETTINGS, Routes.STYLE_CUSTOMIZER, pop = false))
    }

    @Test fun backFromTheLyricsPageOrASubScreenSlidesBack() {
        assertEquals(NavMove.BACK, move(Routes.READER, Routes.LIBRARY, pop = true))
        assertEquals(NavMove.BACK, move(Routes.READER, Routes.FAVOURITES, pop = true))
        assertEquals(NavMove.BACK, move(Routes.UI_STYLE_STUDIO, Routes.SETTINGS, pop = true))
    }

    @Test fun backFromATabToTheLibrarySlidesBack() {
        assertEquals(NavMove.BACK, move(Routes.SETTINGS, Routes.LIBRARY, pop = true))
        // The last tap went the other way: this pop is Back.
        assertEquals(
            NavMove.BACK,
            move(Routes.SETTINGS, Routes.LIBRARY, pop = true, tabTap = Routes.LIBRARY to Routes.SETTINGS),
        )
    }

    @Test fun aTapOnATabFades() {
        assertEquals(NavMove.TAB, move(Routes.LIBRARY, Routes.SETTINGS, pop = false, tabTap = Routes.LIBRARY to Routes.SETTINGS))
        assertEquals(NavMove.TAB, move(Routes.SEARCH, Routes.FAVOURITES, pop = false, tabTap = Routes.SEARCH to Routes.FAVOURITES))
        // Tapping Library pops back to it, but it is still a tap.
        assertEquals(NavMove.TAB, move(Routes.SETTINGS, Routes.LIBRARY, pop = true, tabTap = Routes.SETTINGS to Routes.LIBRARY))
    }

    @Test fun oneHymnToAnotherFades() {
        assertEquals(NavMove.HYMN, move(Routes.READER, Routes.READER, pop = false))
    }

    @Test fun theTabsAreTheBottomBars() {
        assertEquals(
            setOf(Routes.LIBRARY, Routes.SEARCH, Routes.FAVOURITES, Routes.SETTINGS),
            NavMotion.tabRoutes,
        )
    }
}
