package com.kukilabu.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kukilabu.ui.theme.AppStyleSpec
import com.kukilabu.ui.theme.AppType

/*
 * The one set of controls inside a sheet (D-162): the Aa sheet's step
 * buttons, chips, choices and tiles, and every sheet's segmented
 * choices (App text size, Line spacing, Start delay, Major / Minor).
 * One height, one label size, the theme's own shapes, and calm fills:
 * the accent fill marks the one chosen option only.
 */

/**
 * A sheet control's drawn height. Compose still takes a touch up to
 * 48 dp tall around anything smaller, so the touch size stays 48 dp.
 */
val SheetControlHeight = 40.dp

/** The Neo-Brutal ink rim's width on a sheet control. */
private val BrutalRim = 2.dp

/** A sheet control's label: 14.5 sp, Medium (SemiBold when chosen), even-width digits. */
@Composable
@ReadOnlyComposable
fun sheetControlLabel(chosen: Boolean = false): TextStyle = AppType.label.copy(
    fontSize = 14.5.sp,
    fontWeight = if (chosen) FontWeight.SemiBold else FontWeight.Medium,
    fontFeatureSettings = "tnum",
)

/**
 * The fill of a sheet control that is not chosen: the theme's text
 * colour at 6 % (9 % on a dark theme), so it reads on any sheet and is
 * never a white box on a dark one. Neo-Brutal keeps its white card.
 */
@Composable
@ReadOnlyComposable
fun AppStyleSpec.sheetControlFill(): Color =
    if (brutalShadow != null) cardBg
    else MaterialTheme.colorScheme.onSurface.copy(alpha = if (isDark) 0.09f else 0.06f)

/** The chosen sheet control's fill: the accent; Neo-Brutal its yellow (the dock's chosen tab). */
val AppStyleSpec.sheetChosenFill: Color
    get() = if (brutalShadow != null) navActiveBg else pillActiveBg

/** The label on [sheetChosenFill]. */
val AppStyleSpec.sheetChosenText: Color
    get() = if (brutalShadow != null) navActiveTint else pillActiveText

/**
 * A sheet control's surface in [shape]: [sheetChosenFill] with a soft
 * accent glow when [chosen] (Neo-Brutal: its hard shadow), else
 * [sheetControlFill]; Neo-Brutal draws its ink rim on both.
 */
@Composable
fun Modifier.sheetControlSurface(style: AppStyleSpec, shape: Shape, chosen: Boolean): Modifier {
    val hardShadow = style.brutalShadow
    val fill = if (chosen) style.sheetChosenFill else style.sheetControlFill()
    return this
        .then(
            when {
                !chosen -> Modifier
                hardShadow != null -> Modifier.drawBehind {
                    translate(3.dp.toPx(), 3.dp.toPx()) {
                        drawOutline(shape.createOutline(size, layoutDirection, this), hardShadow)
                    }
                }
                else -> Modifier.shadow(
                    elevation = 5.dp,
                    shape = shape,
                    clip = false,
                    ambientColor = style.pillActiveBg,
                    spotColor = style.pillActiveBg,
                )
            },
        )
        .clip(shape)
        .background(fill)
        .then(if (hardShadow != null) Modifier.border(BrutalRim, style.cardBorder, shape) else Modifier)
}

/**
 * An on / off control's surface (a Show chip): on, the accent at 13 %
 * with a fine accent rim; off, [sheetControlFill]. Neo-Brutal: its
 * white card and ink rim, the accent tint added when on.
 */
@Composable
fun Modifier.sheetToggleSurface(style: AppStyleSpec, shape: Shape, on: Boolean): Modifier {
    val accent = MaterialTheme.colorScheme.primary
    val brutal = style.brutalShadow != null
    return this
        .clip(shape)
        .then(if (brutal) Modifier.background(style.cardBg) else Modifier)
        .background(if (on) accent.copy(alpha = 0.13f) else if (brutal) Color.Transparent else style.sheetControlFill())
        .then(
            when {
                brutal -> Modifier.border(BrutalRim, style.cardBorder, shape)
                on -> Modifier.border(1.dp, accent.copy(alpha = 0.32f), shape)
                else -> Modifier
            },
        )
}

/**
 * A picture tile's surface (the Look card's header and theme tiles):
 * chosen, the accent at 9 % inside a 2 dp accent rim; else
 * [sheetControlFill] with no rim. Neo-Brutal: its white card and ink
 * rim, the chosen one with its hard shadow and the accent tint.
 */
@Composable
fun Modifier.sheetTileSurface(style: AppStyleSpec, shape: Shape, chosen: Boolean): Modifier {
    val accent = MaterialTheme.colorScheme.primary
    val hardShadow = style.brutalShadow
    return this
        .then(
            if (chosen && hardShadow != null) {
                Modifier.drawBehind {
                    translate(3.dp.toPx(), 3.dp.toPx()) {
                        drawOutline(shape.createOutline(size, layoutDirection, this), hardShadow)
                    }
                }
            } else {
                Modifier
            },
        )
        .clip(shape)
        .then(if (hardShadow != null) Modifier.background(style.cardBg) else Modifier)
        .background(if (chosen) accent.copy(alpha = 0.09f) else if (hardShadow != null) Color.Transparent else style.sheetControlFill())
        .then(
            when {
                hardShadow != null -> Modifier.border(BrutalRim, style.cardBorder, shape)
                chosen -> Modifier.border(2.dp, accent, shape)
                else -> Modifier
            },
        )
}
