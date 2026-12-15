package com.kukilabu.ui

/** The ways the app moves from one screen to another. */
internal enum class NavMove {
    /** A screen opens over the one before: it slides in from the end edge. */
    OPEN,

    /** Back: the screen slides out to the end edge, the one before slides back in. */
    BACK,

    /** A tap on a bottom bar tab: a quick cross-fade. */
    TAB,

    /** One hymn's page to another's: a short fade, a swipe having slid it into place already. */
    HYMN,
}

/**
 * How the app moves between screens (see docs/DECISIONS.md). Opening a
 * screen and going back slide the two pages side by side, so they never
 * show on top of each other; Back — the key, the gesture or the ← —
 * always slides, even from a tab to the Library; only a tap on a tab
 * cross-fades.
 */
internal object NavMotion {
    /** Opening a screen and going back, in milliseconds. */
    const val SLIDE_MS = 300

    /** A tap on a tab. */
    const val TAB_FADE_MS = 150

    /** One hymn's page to another's. */
    const val HYMN_FADE_MS = 200

    /** The bottom bar's tabs. */
    val tabRoutes: Set<String?> = setOf(Routes.LIBRARY, Routes.SEARCH, Routes.FAVOURITES, Routes.SETTINGS)

    /**
     * The move from route [from] to route [to]. [pop] is set when the
     * screen left is taken off the back stack — by Back, or by a tap on
     * a tab, which pops back to the Library first; [tabTap] is the last
     * tab tap's from and to, which tells the two apart.
     */
    fun move(from: String?, to: String?, pop: Boolean, tabTap: Pair<String?, String?>?): NavMove {
        val betweenTabs = from in tabRoutes && to in tabRoutes
        return when {
            from == Routes.READER && to == Routes.READER -> NavMove.HYMN
            betweenTabs && (!pop || tabTap == (from to to)) -> NavMove.TAB
            pop -> NavMove.BACK
            else -> NavMove.OPEN
        }
    }
}
