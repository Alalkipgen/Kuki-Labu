package com.kukilabu.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * Icons from Microsoft's Fluent UI System Icons (filled, 24 px grid),
 * where Material Symbols has no match. Copyright (c) 2020 Microsoft
 * Corporation, MIT License; credited in About › Open-source licences.
 */
object FluentSymbols {
    /** "Music Note 2": the two beamed notes of the chorus card's label. */
    val MusicNote2: ImageVector by lazy {
        ImageVector.Builder(
            name = "FluentSymbols.MusicNote2",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        )
            .addPath(
                addPathNodes(
                    "M20 2.75a.75.75 0 0 0-.97-.72l-10 3a.75.75 0 0 0-.53.72v9.88a3.5 3.5 0 1 0 1.5 2.62v-7.94" +
                        "l8.5-2.55v5.87a3.5 3.5 0 1 0 1.5 2.62z",
                ),
                fill = SolidColor(Color.Black),
            )
            .build()
    }
}
