package com.kukilabu.ui.components

import androidx.compose.ui.unit.dp
import com.kukilabu.domain.ListDensityVariant
import com.kukilabu.ui.theme.BadgeKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The number badge's label and box, and list density's row padding (D-91). */
class HymnBadgeTest {
    @Test fun tagAndTextBadgesPadTheNumber() {
        assertEquals("[07]", badgeLabel(BadgeKind.MONOSPACE_TAG, "7"))
        assertEquals("[1234]", badgeLabel(BadgeKind.MONOSPACE_TAG, "1234"))
        assertEquals("[07]", badgeLabel(BadgeKind.CYBER_CHAMFER, "7"))
        assertEquals("07", badgeLabel(BadgeKind.TYPO_ONLY, "7"))
        assertEquals("7", badgeLabel(BadgeKind.PILL_FILLED, "7"))
        assertEquals("7", badgeLabel(BadgeKind.OUTLINE_RING, "7"))
    }

    @Test fun everyBadgeHasAMinimumBox() {
        for (kind in BadgeKind.entries) assertTrue("$kind", badgeMinWidth(kind) >= 32.dp)
    }

    /** Library's rows keep 8/12/16 dp; Search, Saved and setlist rows move the same 4 dp from their 9 dp. */
    @Test fun densityMovesRowPaddingByTheSameStep() {
        assertEquals(listOf(8.dp, 12.dp, 16.dp), ListDensityVariant.entries.map { 12.dp + it.rowPaddingDelta() })
        assertEquals(listOf(5.dp, 9.dp, 13.dp), ListDensityVariant.entries.map { 9.dp + it.rowPaddingDelta() })
    }
}
