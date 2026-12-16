package com.kukilabu.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Every theme's control shapes in one table. Shapes are part of a theme's
 * look and stay per theme: small squares on Swiss, blocks on Neo-Brutal,
 * chamfers on Cyber, round ends everywhere else. A shape changes how a
 * control is painted, never its size. See docs/DESIGN.md.
 */
@Immutable
class StyleShapes internal constructor(private val surface: SurfaceKind, private val dock: DockKind) {
    /** Filter and choice chips. */
    fun chip(): Shape = bySurface(swiss = 4.dp, brutal = 6.dp, cyber = 8.dp)

    /** A segmented control's track. */
    fun track(): Shape = bySurface(swiss = 4.dp, brutal = 8.dp, cyber = 10.dp)

    /** The selected segment inside a [track]. */
    fun segment(): Shape = bySurface(swiss = 2.dp, brutal = 6.dp, cyber = 8.dp)

    /** An icon button in a sheet's title bar. */
    fun sheetIcon(): Shape = bySurface(swiss = 4.dp, brutal = 8.dp, cyber = 8.dp)

    /** A round icon button. */
    fun circleButton(): Shape = bySurface(swiss = 4.dp, brutal = 6.dp, cyber = 6.dp)

    /** The corner radius of a [circleButton] of [size], for surfaces drawn by hand. */
    fun circleButtonRadius(size: Dp): Dp = when (surface) {
        SurfaceKind.SWISS_GRID -> 4.dp
        SurfaceKind.BRUTAL, SurfaceKind.CYBER_CUT -> 6.dp
        else -> size / 2
    }

    /** A small value pill (a setting's current value). */
    fun valuePill(): Shape = bySurface(swiss = 4.dp, brutal = 6.dp, cyber = 6.dp)

    /** A hymn's book tag. */
    fun bookTag(): Shape = bySurface(swiss = 3.dp, brutal = 4.dp, cyber = 4.dp)

    /** The floating "jump to number" button. */
    fun fab(): Shape = bySurface(swiss = 6.dp, brutal = 10.dp, cyber = 12.dp)

    /** The search field. */
    fun searchField(): Shape = bySurface(swiss = 4.dp, brutal = 8.dp, cyber = 10.dp)

    /** A number pad key; [round] is the radius on themes without their own corner. */
    fun key(round: Dp): Shape =
        if (surface == SurfaceKind.CYBER_CUT) CutCornerShape(10.dp) else RoundedCornerShape(keyRadius(round))

    /** The corner radius of a [key]. */
    fun keyRadius(round: Dp): Dp = when (surface) {
        SurfaceKind.SWISS_GRID -> 6.dp
        SurfaceKind.BRUTAL, SurfaceKind.CYBER_CUT -> 10.dp
        else -> round
    }

    /** The soft accent tile at the start of a settings row. */
    fun settingsTile(): Shape = bySurface(swiss = 6.dp, brutal = 6.dp, cyber = 8.dp, other = RoundedCornerShape(12.dp))

    /** A full-width action button (the Customizer's Reset and Apply). */
    fun actionButton(): Shape = bySurface(swiss = 4.dp, brutal = 8.dp, cyber = 10.dp)

    /** The reader's verse number disc. */
    fun verseBadge(): Shape = bySurface(swiss = 3.dp, brutal = 5.dp, cyber = 5.dp)

    /** The floating tab dock. */
    fun dock(): Shape =
        if (dock == DockKind.CYBER_CHAMFER) CutCornerShape(dockRadius()) else RoundedCornerShape(dockRadius())

    /** The corner radius of the [dock]. */
    fun dockRadius(): Dp = when (dock) {
        DockKind.SWISS_TECH -> 4.dp
        DockKind.BRUTAL_BOX -> 8.dp
        DockKind.CYBER_CHAMFER -> 12.dp
        DockKind.LINEAR_SLIM -> 14.dp
        else -> 28.dp
    }

    /** The selected tab inside the [dock]. */
    fun dockItem(): Shape = when (dock) {
        DockKind.SWISS_TECH -> RoundedCornerShape(2.dp)
        DockKind.BRUTAL_BOX -> RoundedCornerShape(6.dp)
        DockKind.CYBER_CHAMFER -> CutCornerShape(8.dp)
        DockKind.LINEAR_SLIM -> RoundedCornerShape(10.dp)
        else -> RoundedCornerShape(22.dp)
    }

    /** One slice of a grouped panel: [radius] on the outer corners only. */
    fun panelSegment(position: PanelPosition, radius: Dp): Shape {
        val top = if (position.roundsTop) radius else 0.dp
        val bottom = if (position.roundsBottom) radius else 0.dp
        return if (surface == SurfaceKind.CYBER_CUT) {
            CutCornerShape(topStart = top, topEnd = top, bottomEnd = bottom, bottomStart = bottom)
        } else {
            RoundedCornerShape(topStart = top, topEnd = top, bottomEnd = bottom, bottomStart = bottom)
        }
    }

    /** Swiss, Neo-Brutal and Cyber corners; [other] (round ends by default) on every other surface. */
    private fun bySurface(swiss: Dp, brutal: Dp, cyber: Dp, other: Shape = CircleShape): Shape = when (surface) {
        SurfaceKind.SWISS_GRID -> RoundedCornerShape(swiss)
        SurfaceKind.BRUTAL -> RoundedCornerShape(brutal)
        SurfaceKind.CYBER_CUT -> CutCornerShape(cyber)
        else -> other
    }
}

/** This spec's control shapes, after any Card or Dock style override. */
val AppStyleSpec.shapes: StyleShapes get() = StyleShapes(surfaceKind, dockKind)
