package com.kukilabu.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * [StyleShapes] gives exactly the shapes the screens built by hand before
 * the table existed. The expected values below are a frozen copy of those
 * per-screen tables; they must not be edited to match a change.
 */
class StyleShapesCharacterizationTest {
    private fun old(kind: SurfaceKind, swiss: Shape, brutal: Shape, cyber: Shape, other: Shape): Shape = when (kind) {
        SurfaceKind.SWISS_GRID -> swiss
        SurfaceKind.BRUTAL -> brutal
        SurfaceKind.CYBER_CUT -> cyber
        else -> other
    }

    private fun r(radius: Dp) = RoundedCornerShape(radius)
    private fun c(radius: Dp) = CutCornerShape(radius)

    @Test fun surfaceShapesMatchTheOldTables() {
        for (kind in SurfaceKind.entries) {
            val s = StyleShapes(kind, DockKind.GLASS_PILL)
            val k = kind.name
            assertEquals("chip $k", old(kind, r(4.dp), r(6.dp), c(8.dp), RoundedCornerShape(50)), s.chip())
            assertEquals("track $k", old(kind, r(4.dp), r(8.dp), c(10.dp), RoundedCornerShape(50)), s.track())
            assertEquals("segment $k", old(kind, r(2.dp), r(6.dp), c(8.dp), RoundedCornerShape(50)), s.segment())
            assertEquals("sheetIcon $k", old(kind, r(4.dp), r(8.dp), c(8.dp), CircleShape), s.sheetIcon())
            assertEquals("circleButton $k", old(kind, r(4.dp), r(6.dp), c(6.dp), CircleShape), s.circleButton())
            val oldCircleRadius = when (kind) {
                SurfaceKind.SWISS_GRID -> 4.dp
                SurfaceKind.BRUTAL -> 6.dp
                SurfaceKind.CYBER_CUT -> 6.dp
                else -> 34.dp / 2
            }
            assertEquals("circleButtonRadius $k", oldCircleRadius, s.circleButtonRadius(34.dp))
            assertEquals("valuePill $k", old(kind, r(4.dp), r(6.dp), c(6.dp), RoundedCornerShape(50)), s.valuePill())
            assertEquals("bookTag $k", old(kind, r(3.dp), r(4.dp), c(4.dp), RoundedCornerShape(50)), s.bookTag())
            assertEquals("fab $k", old(kind, r(6.dp), r(10.dp), c(12.dp), CircleShape), s.fab())
            assertEquals("searchField $k", old(kind, r(4.dp), r(8.dp), c(10.dp), RoundedCornerShape(50)), s.searchField())
            val oldKeyRadius = when (kind) {
                SurfaceKind.SWISS_GRID -> 6.dp
                SurfaceKind.BRUTAL -> 10.dp
                SurfaceKind.CYBER_CUT -> 10.dp
                else -> 18.dp
            }
            assertEquals("keyRadius $k", oldKeyRadius, s.keyRadius(18.dp))
            val oldKey = if (kind == SurfaceKind.CYBER_CUT) c(10.dp) else r(oldKeyRadius)
            assertEquals("key $k", oldKey, s.key(18.dp))
            val oldTile = when (kind) {
                SurfaceKind.SWISS_GRID, SurfaceKind.BRUTAL -> r(6.dp)
                SurfaceKind.CYBER_CUT -> c(8.dp)
                else -> r(12.dp)
            }
            assertEquals("settingsTile $k", oldTile, s.settingsTile())
            assertEquals("actionButton $k", old(kind, r(4.dp), r(8.dp), c(10.dp), RoundedCornerShape(50)), s.actionButton())
            assertEquals("verseBadge $k", old(kind, r(3.dp), r(5.dp), c(5.dp), CircleShape), s.verseBadge())
        }
    }

    @Test fun panelSegmentsMatchTheOldTable() {
        val radius = 20.dp
        for (kind in SurfaceKind.entries) {
            for (position in PanelPosition.entries) {
                val top = if (position.roundsTop) radius else 0.dp
                val bottom = if (position.roundsBottom) radius else 0.dp
                val expected = if (kind == SurfaceKind.CYBER_CUT) {
                    CutCornerShape(topStart = top, topEnd = top, bottomEnd = bottom, bottomStart = bottom)
                } else {
                    RoundedCornerShape(topStart = top, topEnd = top, bottomEnd = bottom, bottomStart = bottom)
                }
                assertEquals("$kind $position", expected, StyleShapes(kind, DockKind.GLASS_PILL).panelSegment(position, radius))
            }
        }
    }

    @Test fun dockShapesMatchTheOldTables() {
        for (kind in DockKind.entries) {
            val s = StyleShapes(SurfaceKind.GLASS, kind)
            val oldDock = when (kind) {
                DockKind.SWISS_TECH -> r(4.dp)
                DockKind.BRUTAL_BOX -> r(8.dp)
                DockKind.CYBER_CHAMFER -> c(12.dp)
                DockKind.LINEAR_SLIM -> r(14.dp)
                else -> r(28.dp)
            }
            val oldRadius = when (kind) {
                DockKind.SWISS_TECH -> 4.dp
                DockKind.BRUTAL_BOX -> 8.dp
                DockKind.CYBER_CHAMFER -> 12.dp
                DockKind.LINEAR_SLIM -> 14.dp
                else -> 28.dp
            }
            val oldItem = when (kind) {
                DockKind.SWISS_TECH -> r(2.dp)
                DockKind.BRUTAL_BOX -> r(6.dp)
                DockKind.CYBER_CHAMFER -> c(8.dp)
                DockKind.LINEAR_SLIM -> r(10.dp)
                else -> r(22.dp)
            }
            assertEquals("dock $kind", oldDock, s.dock())
            assertEquals("dockRadius $kind", oldRadius, s.dockRadius())
            assertEquals("dockItem $kind", oldItem, s.dockItem())
        }
    }

    /** Surface shapes follow the surface only, dock shapes the dock only. */
    @Test fun eachShapeReadsOnlyItsOwnKind() {
        for (surface in SurfaceKind.entries) {
            for (dock in DockKind.entries) {
                val s = StyleShapes(surface, dock)
                assertEquals(StyleShapes(surface, DockKind.GLASS_PILL).chip(), s.chip())
                assertEquals(StyleShapes(SurfaceKind.GLASS, dock).dock(), s.dock())
                assertEquals(StyleShapes(SurfaceKind.GLASS, dock).dockItem(), s.dockItem())
            }
        }
    }
}
