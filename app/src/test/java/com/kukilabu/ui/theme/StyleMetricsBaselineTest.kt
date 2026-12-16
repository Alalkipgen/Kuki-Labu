package com.kukilabu.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The shared sizes and the hand-set text roles equal the values Liquid
 * Glass was drawn with before they had one source, so moving to them
 * changes no pixel.
 */
class StyleMetricsBaselineTest {
    @Test fun sharedSizesAreLiquidGlassValues() {
        val m = StyleMetrics
        assertEquals(listOf(20.dp, 20.dp, 10.dp, 16.dp), listOf(m.screenTitleStart, m.screenTitleEnd, m.screenTitleTop, m.screenTitleBottom))
        assertEquals(listOf(52.dp, 56.dp, 14.dp, 12.dp, 12.dp, 9.dp, 6.dp), listOf(m.hymnRowMinHeight, m.listRowMinHeight, m.rowInset, m.listRowEndInset, m.hymnRowVertical, m.listRowVertical, m.rowNumberGap))
        assertEquals(
            listOf(24.dp, 5.dp, 6.dp, 3.5.dp, 48.dp, 4.dp, 8.dp, 18.dp, 20.dp, 2.dp),
            listOf(m.dockSideMargin, m.dockVerticalMargin, m.dockInnerHorizontal, m.dockInnerVertical, m.dockItemMinHeight, m.dockItemVertical, m.dockItemVerticalIconOnly, m.dockIcon, m.dockIconIconOnly, m.dockIconLabelGap),
        )
        assertEquals(65.dp, m.dockFootprint)
        // The flat bar: hairline + padding + item = the floating dock's footprint, tabs at the floating dock's x.
        assertEquals(m.dockFootprint, m.flatDockHairline + m.flatDockTop + m.dockItemMinHeight + m.flatDockBottom)
        assertEquals(listOf(0.75.dp, 30.dp, 7.75.dp, 8.5.dp), listOf(m.flatDockHairline, m.flatDockHorizontal, m.flatDockTop, m.flatDockBottom))
        assertEquals(m.dockSideMargin + m.dockInnerHorizontal, m.flatDockHorizontal)
        assertEquals(m.dockVerticalMargin + m.dockInnerVertical, m.flatDockBottom)
        assertEquals(listOf(13.dp, 8.dp, 3.dp, 12.dp, 28.dp, 18.dp), listOf(m.heroHorizontal, m.heroVertical, m.heroLabelGap, m.heroButtonGap, m.heroButton, m.heroButtonIcon))
        assertEquals(
            listOf(64.dp, 12.dp, 10.dp, 44.dp, 24.dp, 22.dp, 12.dp, 10.dp),
            listOf(m.continueMinHeight, m.continueHorizontal, m.continueVertical, m.continueButton, m.continueIcon, m.continuePlayIcon, m.continueGap, m.continueEndGap),
        )
        assertEquals(listOf(24.dp, 13.dp), listOf(m.verseBadge, m.verseBadgeDigits))
    }

    /** Text() with sizes set by hand merged them over the body style it inherits; the roles must give the same style. */
    @Test fun handSetRolesDrawAsBefore() {
        val body = Typography().bodyLarge
        assertEquals(body.merge(TextStyle(fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.9.sp)), AppType.heroLabelOf(body))
        assertEquals(body.merge(TextStyle(fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)), AppType.heroTitleOf(body))
        assertEquals(body.merge(TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium)), AppType.tagLabelOf(body))
        // The line height and tracking they inherit.
        assertEquals(24.sp, AppType.heroTitleOf(body).lineHeight)
        assertEquals(0.5.sp, AppType.heroTitleOf(body).letterSpacing)
    }
}
