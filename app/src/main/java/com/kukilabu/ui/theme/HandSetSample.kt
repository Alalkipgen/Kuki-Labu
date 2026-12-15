package com.kukilabu.ui.theme

import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/**
 * SAMPLES ONLY (never merge): which proposal for the sizes still set by
 * hand to draw. A = as now, B = the nearest text role, C = the other
 * candidate where there is a real choice.
 */
object HandSetSample {
    var variant: String = "A"
    val isA: Boolean get() = variant != "B" && variant != "C"
    val isB: Boolean get() = variant == "B"
    val isC: Boolean get() = variant == "C"

    /** Today's style: the inherited one with a hand-set size. */
    @Composable
    fun now(size: Float, weight: FontWeight? = null): TextStyle =
        LocalTextStyle.current.copy(fontSize = size.sp, fontWeight = weight ?: LocalTextStyle.current.fontWeight)

    /** 12/16 sp Medium (Material's labelMedium), the app's font, no added spacing. */
    @Composable
    fun smallLabel(): TextStyle = AppType.caption.copy(fontWeight = FontWeight.Medium)

    /** The bottom bar's label: [size] Medium, growing with the font size only up to 20 dp (today's size at 200 %). */
    @Composable
    fun navLabel(size: Float): TextStyle = with(LocalDensity.current) {
        val wanted = size.sp
        val drawn = if (wanted.toDp() <= 20.dp) wanted else 20.dp.toSp()
        AppType.caption.copy(fontSize = drawn, lineHeight = (16f / size).em, fontWeight = FontWeight.Medium)
    }
}
