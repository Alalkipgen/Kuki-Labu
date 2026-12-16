package com.kukilabu.ui.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kukilabu.app.R
import com.kukilabu.domain.BookBarHeight
import com.kukilabu.domain.BookBarStyle
import com.kukilabu.domain.HymnListLayout
import com.kukilabu.ui.theme.AppType
import com.kukilabu.ui.theme.LocalAppStyle
import com.kukilabu.ui.theme.optionTileBorder
import com.kukilabu.ui.theme.styleCardShape

/** How tall a layout choice's sketch is, the height of the list density tiles' bars. */
private val SketchHeight: Dp = 42.dp

/**
 * A Customizer layout choice: a small sketch over its name, picked like
 * the list density tiles (the theme's card, an accent frame when chosen).
 * The sketch is a picture only; the name is what a screen reader reads.
 */
@Composable
internal fun SketchOptionTile(
    label: String,
    selected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
    sketch: @Composable (selected: Boolean) -> Unit,
) {
    val style = LocalAppStyle.current
    val shape = styleCardShape(style, 14.dp)
    Surface(
        modifier = modifier
            .clip(shape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect),
        shape = shape,
        color = if (selected) style.chorusBg else style.cardBg,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else style.optionTileBorder(),
        ),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(SketchHeight)
                    .clearAndSetSemantics { },
                contentAlignment = Alignment.Center,
            ) {
                sketch(selected)
            }
            Spacer(Modifier.height(7.dp))
            Text(
                text = label,
                style = AppType.label,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@StringRes
internal fun hymnListLayoutLabel(layout: HymnListLayout): Int = when (layout) {
    HymnListLayout.ONE_PANEL -> R.string.customizer_hymn_list_one_panel
    HymnListLayout.SEPARATE_CARDS -> R.string.customizer_hymn_list_separate_cards
}

@StringRes
internal fun bookBarStyleLabel(barStyle: BookBarStyle): Int = when (barStyle) {
    BookBarStyle.BAR -> R.string.customizer_book_bar_bar
    BookBarStyle.PILLS -> R.string.customizer_book_bar_pills
}

/** The lines and marks of a sketch: the accent when its choice is picked. */
@Composable
private fun sketchInk(selected: Boolean): Color =
    if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)

/** The faint card a sketch draws its rows on. */
@Composable
private fun sketchCard(): Color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.10f)

/** Three hymn rows: on one panel with hairlines between them, or on three cards with gaps. */
@Composable
internal fun HymnListSketch(layout: HymnListLayout, selected: Boolean) {
    val ink = sketchInk(selected)
    val card = sketchCard()
    val corner = RoundedCornerShape(6.dp)
    when (layout) {
        HymnListLayout.ONE_PANEL -> Column(
            Modifier
                .fillMaxWidth()
                .clip(corner)
                .background(card),
        ) {
            repeat(3) { i ->
                SketchRow(ink, Modifier.height(12.dp))
                if (i < 2) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp)
                            .height(1.dp)
                            .background(ink.copy(alpha = ink.alpha * 0.5f)),
                    )
                }
            }
        }
        HymnListLayout.SEPARATE_CARDS -> Column(
            Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            repeat(3) {
                SketchRow(
                    ink,
                    Modifier
                        .clip(corner)
                        .background(card)
                        .height(11.dp),
                )
            }
        }
    }
}

/** One sketched hymn row: a number mark and a title line. */
@Composable
private fun SketchRow(ink: Color, modifier: Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .width(8.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(ink),
        )
        Spacer(Modifier.width(5.dp))
        Box(
            Modifier
                .weight(1f)
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(ink.copy(alpha = ink.alpha * 0.7f)),
        )
    }
}

/**
 * Three books: in one track with the middle one picked, or as three
 * pills with gaps. [height] is how tall the sketch draws the bar, so the
 * height choice can show 48 dp against 40 dp in the picked design.
 */
@Composable
internal fun BookBarSketch(barStyle: BookBarStyle, selected: Boolean, height: Dp = 20.dp) {
    val ink = sketchInk(selected)
    val card = sketchCard()
    val pill = RoundedCornerShape(percent = 50)
    when (barStyle) {
        BookBarStyle.BAR -> Row(
            Modifier
                .fillMaxWidth()
                .height(height)
                .clip(pill)
                .background(card)
                .padding(2.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            repeat(3) { i ->
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(pill)
                        .background(if (i == 1) ink else Color.Transparent),
                )
            }
        }
        BookBarStyle.PILLS -> Row(
            Modifier
                .fillMaxWidth()
                .height(height),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            repeat(3) { i ->
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(pill)
                        .background(if (i == 1) ink else card),
                )
            }
        }
    }
}

/** The book bar in the picked design, drawn as tall as [barHeight] in proportion. */
@Composable
internal fun BookBarHeightSketch(barHeight: BookBarHeight, barStyle: BookBarStyle, selected: Boolean) {
    BookBarSketch(barStyle, selected, height = (barHeight.heightDp / 2f).dp)
}
