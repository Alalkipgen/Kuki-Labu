package com.kukilabu.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathNode
import androidx.compose.ui.graphics.vector.VectorGroup
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** The badge's size, as a share of a whole icon. */
internal const val HYMN_UPDATES_BADGE_SCALE = 0.55f

/** The badge's centre, x and y, on the 960 grid: the book's lower end. */
internal const val HYMN_UPDATES_BADGE_CENTRE = 720f

/** How far the book is cut back around the badge: its radius (220) and a 50 gap. */
private const val BADGE_ROOM = 400f * HYMN_UPDATES_BADGE_SCALE + 50f

/**
 * The book's clip: the whole icon, less a circle of [BADGE_ROOM] around
 * the badge. The circle runs the other way round to the square, so the
 * clip's non-zero fill leaves it out.
 */
private val BookClip: List<PathNode> = addPathNodes(
    "M0 0H960V960H0Z" +
        "M${HYMN_UPDATES_BADGE_CENTRE - BADGE_ROOM} $HYMN_UPDATES_BADGE_CENTRE" +
        "A$BADGE_ROOM $BADGE_ROOM 0 1 0 ${HYMN_UPDATES_BADGE_CENTRE + BADGE_ROOM} $HYMN_UPDATES_BADGE_CENTRE" +
        "A$BADGE_ROOM $BADGE_ROOM 0 1 0 ${HYMN_UPDATES_BADGE_CENTRE - BADGE_ROOM} ${HYMN_UPDATES_BADGE_CENTRE}Z",
)

/** The one path of a [Symbols] icon, on the font's grid (y from -960 to 0). */
internal fun ImageVector.symbolPath(): List<PathNode> =
    ((root.single() as VectorGroup).single() as VectorPath).pathData

/**
 * Settings › Hymn updates: an open book with a round download badge at
 * its lower end, for new and corrected hymns coming in, so it reads apart
 * from Check for updates (a phone with an arrow) and Sync (two arrows).
 * Drawn from two Material Symbols, import_contacts and arrow_circle_down
 * (filled); the book is cut back around the badge, as Material draws a
 * badge, so the two never touch at any size.
 */
val HymnUpdatesIcon: ImageVector by lazy {
    val badgeShift = HYMN_UPDATES_BADGE_CENTRE - 480f * HYMN_UPDATES_BADGE_SCALE
    ImageVector.Builder(
        name = "HymnUpdates",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 960f,
        viewportHeight = 960f,
    )
        .addGroup(name = "book", clipPathData = BookClip)
        .addGroup(translationY = 960f)
        .addPath(Symbols.ImportContacts.symbolPath(), fill = SolidColor(Color.Black))
        .clearGroup()
        .clearGroup()
        // The badge's own grid centre (480, -480) lands on the book's lower end.
        .addGroup(
            name = "badge",
            scaleX = HYMN_UPDATES_BADGE_SCALE,
            scaleY = HYMN_UPDATES_BADGE_SCALE,
            translationX = badgeShift,
            translationY = HYMN_UPDATES_BADGE_CENTRE + 480f * HYMN_UPDATES_BADGE_SCALE,
        )
        .addPath(Symbols.ArrowCircleDownFilled.symbolPath(), fill = SolidColor(Color.Black))
        .clearGroup()
        .build()
}
