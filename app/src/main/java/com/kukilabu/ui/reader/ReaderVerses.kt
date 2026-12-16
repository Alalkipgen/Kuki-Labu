package com.kukilabu.ui.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextIndent
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.kukilabu.app.R
import com.kukilabu.domain.ChordPro
import com.kukilabu.ui.theme.StyleMetrics

/** How the lyric text is set: size, line height, colour and weight. */
internal data class LyricTextStyle(
    val fontSize: TextUnit,
    val lineHeight: TextUnit,
    val color: Color,
    val fontWeight: FontWeight,
)

/**
 * A stanza's lines. A line that wraps hangs 0.6 em in, so the start of
 * every sung line stays easy to find at large sizes without losing much
 * width. Centred layouts skip the indent (it would push the centre off).
 */
@Composable
internal fun LyricLines(
    lines: List<String>,
    text: LyricTextStyle,
    centered: Boolean,
    modifier: Modifier = Modifier,
    /** The stanza's chords, line for line, when the reader shows chords (D-64). */
    chords: List<ChordPro.Line>? = null,
    chordColor: Color = text.color,
) {
    if (chords != null && chords.size == lines.size) {
        Column(
            modifier = modifier,
            horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
        ) {
            chords.forEach { line -> ChordLyricLine(line, text, chordColor, centered) }
        }
        return
    }
    val indentStyle = LocalTextStyle.current.copy(
        textIndent = if (centered) TextIndent.None else TextIndent(restLine = 0.6.em),
    )
    Column(
        modifier = modifier,
        horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
    ) {
        lines.forEach { line ->
            Text(
                text = line,
                fontSize = text.fontSize,
                lineHeight = text.lineHeight,
                color = text.color,
                fontWeight = text.fontWeight,
                textAlign = if (centered) TextAlign.Center else TextAlign.Start,
                style = indentStyle,
                modifier = if (centered) Modifier.fillMaxWidth() else Modifier,
            )
        }
    }
}

/** Chord names are drawn at this share of the lyric size, bold, in the accent. */
private const val CHORD_SCALE = 0.72f

/**
 * One lyric line with its chords over the words (D-64): each word is a row
 * of chord-over-syllable columns, and whole words wrap like text. A chord
 * wider than its syllable widens that column, as in a printed chord sheet.
 * TalkBack reads the lyric line only, never the chord names.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChordLyricLine(line: ChordPro.Line, text: LyricTextStyle, chordColor: Color, centered: Boolean) {
    val words = remember(line) { ChordPro.words(line) }
    val chordSize = text.fontSize * CHORD_SCALE
    FlowRow(
        modifier = Modifier
            .then(if (centered) Modifier.fillMaxWidth() else Modifier)
            .clearAndSetSemantics { contentDescription = line.text },
        horizontalArrangement = if (centered) Arrangement.Center else Arrangement.Start,
    ) {
        words.forEach { word ->
            Row {
                word.forEach { piece ->
                    Column {
                        Text(
                            // A no-break space keeps the chord row's height over unchorded words.
                            text = piece.chord ?: "\u00A0",
                            fontSize = chordSize,
                            lineHeight = chordSize * 1.15f,
                            fontWeight = FontWeight.Bold,
                            color = chordColor,
                            maxLines = 1,
                            modifier = Modifier.padding(end = 4.dp),
                        )
                        Text(
                            text = piece.text,
                            fontSize = text.fontSize,
                            lineHeight = text.lineHeight,
                            color = text.color,
                            fontWeight = text.fontWeight,
                        )
                    }
                }
            }
        }
    }
}

/** The verse number's disc, and the gap between it and the verse. */
internal val VerseBadgeSize = StyleMetrics.verseBadge
internal val VerseBadgeGap = 8.dp

/** Where the chorus band's text starts: in line with the verse text (badge column + gap). */
private val ChorusTextStart = 42.dp

/** How far the chorus band reaches past the lyrics column on each side. */
private val ChorusBleed = 6.dp

/**
 * The verse number: a soft 24 dp accent disc beside the first line, the
 * digit in [ink] (the accent where it reads on the disc, see
 * [accentOnOwnTint]). TalkBack reads "Verse 2". The digits keep their
 * size at large font scales so they stay inside the disc.
 */
@Composable
internal fun VerseBadge(number: Int, accentColor: Color, ink: Color, modifier: Modifier = Modifier) {
    val label = stringResource(R.string.reader_verse, number)
    val digitSize = with(LocalDensity.current) { StyleMetrics.verseBadgeDigits.toSp() }
    Box(
        modifier = modifier
            .size(VerseBadgeSize)
            .clip(CircleShape)
            .background(accentColor.copy(alpha = CARDED_BADGE_TINT))
            .clearAndSetSemantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = number.toString(),
            fontSize = digitSize,
            lineHeight = digitSize,
            fontWeight = FontWeight.Bold,
            color = ink,
            maxLines = 1,
        )
    }
}

/** Widens a full-width item by [bleed] on both sides (the lyrics list clips only top and bottom). */
private fun Modifier.bleed(bleed: Dp): Modifier = layout { measurable, constraints ->
    val extra = (bleed * 2).roundToPx()
    if (!constraints.hasBoundedWidth) {
        val placeable = measurable.measure(constraints)
        return@layout layout(placeable.width, placeable.height) { placeable.place(0, 0) }
    }
    val wide = constraints.copy(
        minWidth = (constraints.minWidth + extra).coerceAtMost(constraints.maxWidth + extra),
        maxWidth = constraints.maxWidth + extra,
    )
    val placeable = measurable.measure(wide)
    layout((placeable.width - extra).coerceAtLeast(0), placeable.height) { placeable.place(-extra / 2, 0) }
}

/** The chorus band's repeat mark (🔁, sung again), centred under the verse badges. */
@Composable
private fun ChorusMark(accentColor: Color, modifier: Modifier = Modifier) {
    Box(modifier.width(ChorusTextStart), contentAlignment = Alignment.CenterStart) {
        Icon(
            imageVector = Icons.Rounded.Repeat,
            contentDescription = null,
            tint = accentColor,
            modifier = Modifier.padding(start = 16.dp).size(20.dp),
        )
    }
}

/** The chorus's look in the current lyrics page layout ([foldedShape] for a folded repeat). */
internal data class ChorusLook(
    val shape: Shape,
    val foldedShape: Shape,
    val fillColor: Color,
    val borderColor: Color,
    val borderWidth: Dp,
    /** A 4 dp bar down the chorus's start edge; transparent = none. */
    val barColor: Color = Color.Transparent,
)

private val ChorusBarWidth = 4.dp

private fun Modifier.chorusSurface(look: ChorusLook, shape: Shape): Modifier =
    clip(shape)
        .background(look.fillColor)
        .then(
            if (look.barColor.alpha > 0f) {
                Modifier.drawBehind {
                    val w = ChorusBarWidth.toPx()
                    val x = if (layoutDirection == LayoutDirection.Ltr) 0f else size.width - w
                    drawRect(look.barColor, topLeft = Offset(x, 0f), size = Size(w, size.height))
                }
            } else {
                Modifier
            },
        )
        .then(if (look.borderWidth > 0.dp) Modifier.border(look.borderWidth, look.borderColor, shape) else Modifier)

/**
 * The chorus in full: a soft band reaching a little past the verses,
 * a 4 dp accent bar down its start edge in the default layout, 🔁 in
 * the verse-number column and a small "CHORUS" over lines
 * that start where the verse text does. [onFold] adds a ⌃ button for
 * a repeat the reader opened from its folded pill.
 */
@Composable
internal fun ChorusCard(
    label: String,
    lines: List<String>,
    text: LyricTextStyle,
    accentColor: Color,
    centered: Boolean,
    look: ChorusLook,
    onFold: (() -> Unit)?,
    modifier: Modifier = Modifier,
    chords: List<ChordPro.Line>? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .bleed(ChorusBleed)
            .chorusSurface(look, look.shape)
            .padding(end = 12.dp, top = 10.dp, bottom = 14.dp),
    ) {
        ChorusMark(accentColor, Modifier.height(28.dp))
        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 28.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = if (centered && onFold == null) Arrangement.Center else Arrangement.Start,
            ) {
                Text(
                    text = label.uppercase(),
                    fontSize = 12.sp,
                    lineHeight = 14.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp,
                    color = accentColor,
                    maxLines = 1,
                    modifier = Modifier.clearAndSetSemantics { contentDescription = label },
                )
                if (onFold != null) {
                    Spacer(Modifier.weight(1f))
                    val foldLabel = stringResource(R.string.reader_chorus_fold)
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .clickable(role = Role.Button, onClick = onFold)
                            .clearAndSetSemantics {
                                contentDescription = foldLabel
                                role = Role.Button
                                onClick { onFold(); true }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(accentColor.copy(alpha = 0.10f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowUp,
                                contentDescription = null,
                                tint = text.color.copy(alpha = 0.75f),
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(2.dp))
            LyricLines(lines = lines, text = text, centered = centered, chords = chords, chordColor = accentColor)
        }
    }
}

/**
 * A repeat of the chorus, folded: "🔁 Chorus · first line… ⌄" in a
 * 48 dp band like the full chorus. Tapping it opens the chorus in place.
 */
@Composable
internal fun FoldedChorus(
    label: String,
    firstLine: String,
    accentColor: Color,
    metaColor: Color,
    look: ChorusLook,
    onExpand: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val foldedLabel = stringResource(R.string.reader_chorus_folded)
    val showLabel = stringResource(R.string.reader_chorus_show)
    val preview = remember(label, firstLine, accentColor) {
        buildAnnotatedString {
            withStyle(SpanStyle(color = accentColor, fontWeight = FontWeight.Bold)) { append(label) }
            append(" · ")
            append(firstLine.trimEnd(',', '.', ';', ':', ' ') + "…")
        }
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .bleed(ChorusBleed)
            .heightIn(min = 48.dp)
            .chorusSurface(look, look.foldedShape)
            .clickable(role = Role.Button, onClickLabel = showLabel, onClick = onExpand)
            .clearAndSetSemantics {
                contentDescription = foldedLabel
                role = Role.Button
                onClick(label = showLabel) { onExpand(); true }
            }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ChorusMark(accentColor)
        Text(
            text = preview,
            fontSize = 15.5.sp,
            color = metaColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Icon(
            imageVector = Icons.Rounded.KeyboardArrowDown,
            contentDescription = null,
            tint = metaColor,
            modifier = Modifier.padding(horizontal = 14.dp).size(22.dp),
        )
    }
}
