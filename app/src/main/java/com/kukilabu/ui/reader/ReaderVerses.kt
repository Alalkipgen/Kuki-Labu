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
import androidx.compose.ui.text.style.LineHeightStyle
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
import com.kukilabu.ui.theme.Symbols

/** How the lyric text is set: size, line height, colour and weight. */
internal data class LyricTextStyle(
    val fontSize: TextUnit,
    val lineHeight: TextUnit,
    val color: Color,
    val fontWeight: FontWeight,
)

/** Chord names are drawn at this share of the lyric size, bold, in the accent. */
private const val CHORD_SCALE = 0.72f

// A chorded line's spacing, in em of the lyric size (docs/DESIGN.md, chords):
// the chord sits just over its syllable and the space opens after the lyric,
// so each chord and its words read as one unit.

/** The chord row's line height, in chord sizes. */
private const val CHORD_LINE = 1.15f

/** How far the chord row reaches down into the lyric's top leading. */
private const val CHORD_PULL = 0.12f

/** A chorded lyric's own line box (a plain line keeps the chosen line height). */
private const val CHORD_LYRIC_LINE = 1.25f

/** More space after a chorded line, before the next line's chords. */
private const val CHORD_AFTER = 0.30f

/** The gap between the rows of a chorded line that wraps. */
private const val CHORD_WRAP_GAP = 0.35f

private val ChordLyricLineStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None)

/** The line height as a share of the lyric size, whether it is given in em or in sp. */
private fun LyricTextStyle.lineMultiplier(): Float = when {
    lineHeight.isEm -> lineHeight.value
    lineHeight.isSp && fontSize.isSp && fontSize.value > 0f -> lineHeight.value / fontSize.value
    else -> 1.5f
}

/** The chords of each line when they match the lines one for one (D-64), else none. */
private fun matchingChords(lines: List<String>, chords: List<ChordPro.Line>?): List<ChordPro.Line>? =
    chords?.takeIf { it.size == lines.size }

/** The heights of a chorded line's parts, in dp as drawn. */
private class ChordRowMetrics(
    /** The chord row, less what it reaches into the lyric's leading. */
    val chordRow: Dp,
    val lyricBox: Dp,
    val wrapGap: Dp,
    /** The lyric's chosen line height beyond its own box (bottom space for every chorded line). */
    val extraLeading: Dp,
    val after: Dp,
    val pull: Dp,
)

@Composable
private fun chordRowMetrics(text: LyricTextStyle): ChordRowMetrics = with(LocalDensity.current) {
    val drawn = text.fontSize.toDp()
    val chordDrawn = (text.fontSize * CHORD_SCALE).toDp()
    ChordRowMetrics(
        chordRow = chordDrawn * CHORD_LINE - drawn * CHORD_PULL,
        lyricBox = drawn * CHORD_LYRIC_LINE,
        wrapGap = drawn * CHORD_WRAP_GAP,
        extraLeading = drawn * (text.lineMultiplier() - CHORD_LYRIC_LINE).coerceAtLeast(0f),
        after = drawn * CHORD_AFTER,
        pull = drawn * CHORD_PULL,
    )
}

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
    // A line gets a chord row only when it has chords; the others keep the plain spacing.
    val lineChords = matchingChords(lines, chords)
    val indentStyle = LocalTextStyle.current.copy(
        textIndent = if (centered) TextIndent.None else TextIndent(restLine = 0.6.em),
    )
    val metrics = if (lineChords != null) chordRowMetrics(text) else null
    Column(
        modifier = modifier,
        horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
    ) {
        lines.forEachIndexed { i, line ->
            val chordLine = lineChords?.get(i)?.takeIf { it.marks.isNotEmpty() }
            if (chordLine != null && metrics != null) {
                val below = metrics.extraLeading + if (i < lines.lastIndex) metrics.after else 0.dp
                ChordLyricLine(chordLine, text, chordColor, centered, metrics, Modifier.padding(bottom = below))
                return@forEachIndexed
            }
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

/**
 * One lyric line with its chords over the words (D-64): each word is a row
 * of chord-over-syllable columns, and whole words wrap like text. A chord
 * wider than its syllable widens that column, as in a printed chord sheet.
 * The chord hugs its syllable and the space opens after the lyric (and
 * between wrapped rows). TalkBack reads the lyric line only, never the
 * chord names.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChordLyricLine(
    line: ChordPro.Line,
    text: LyricTextStyle,
    chordColor: Color,
    centered: Boolean,
    metrics: ChordRowMetrics,
    modifier: Modifier = Modifier,
) {
    val words = remember(line) { ChordPro.words(line) }
    val chordSize = text.fontSize * CHORD_SCALE
    FlowRow(
        modifier = modifier
            .then(if (centered) Modifier.fillMaxWidth() else Modifier)
            .clearAndSetSemantics { contentDescription = line.text },
        horizontalArrangement = if (centered) Arrangement.Center else Arrangement.Start,
        verticalArrangement = Arrangement.spacedBy(metrics.wrapGap),
    ) {
        words.forEach { word ->
            Row {
                word.forEach { piece ->
                    Column {
                        Text(
                            // A no-break space keeps the chord row's height over unchorded words.
                            text = piece.chord ?: "\u00A0",
                            fontSize = chordSize,
                            lineHeight = CHORD_LINE.em,
                            fontWeight = FontWeight.Bold,
                            color = chordColor,
                            maxLines = 1,
                            modifier = Modifier
                                .padding(end = 4.dp)
                                .pullUp(metrics.pull),
                        )
                        Text(
                            text = piece.text,
                            fontSize = text.fontSize,
                            lineHeight = CHORD_LYRIC_LINE.em,
                            color = text.color,
                            fontWeight = text.fontWeight,
                            style = LocalTextStyle.current.copy(lineHeightStyle = ChordLyricLineStyle),
                        )
                    }
                }
            }
        }
    }
}

/** Lays out [amount] shorter at the bottom, so what follows moves up into its empty leading. */
private fun Modifier.pullUp(amount: Dp): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    val height = (placeable.height - amount.roundToPx()).coerceAtLeast(0)
    layout(placeable.width, height) { placeable.place(0, 0) }
}

/**
 * The default layout's verse: the verse disc beside the stanza, centred
 * on the first sung line — on its words, under the chord row, when that
 * line has chords.
 */
@Composable
internal fun CardedVerse(
    number: Int,
    lines: List<String>,
    text: LyricTextStyle,
    accentColor: Color,
    badgeInk: Color,
    modifier: Modifier = Modifier,
    chords: List<ChordPro.Line>? = null,
) {
    val firstChorded = matchingChords(lines, chords)?.firstOrNull()?.marks?.isNotEmpty() == true
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        if (firstChorded) {
            val metrics = chordRowMetrics(text)
            val centre = metrics.chordRow + metrics.lyricBox / 2
            VerseBadge(
                number,
                accentColor,
                badgeInk,
                Modifier.padding(top = (centre - VerseBadgeSize / 2).coerceAtLeast(0.dp)),
            )
        } else {
            val firstLine = with(LocalDensity.current) { text.fontSize.toDp() } * text.lineMultiplier()
            Box(
                modifier = Modifier.height(firstLine.coerceAtLeast(VerseBadgeSize)),
                contentAlignment = Alignment.Center,
            ) {
                VerseBadge(number, accentColor, badgeInk)
            }
        }
        Spacer(Modifier.width(VerseBadgeGap))
        LyricLines(lines, text, chords = chords, chordColor = accentColor, centered = false, modifier = Modifier.weight(1f))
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
            imageVector = Symbols.Repeat,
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
                                imageVector = Symbols.KeyboardArrowUp,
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
            imageVector = Symbols.KeyboardArrowDown,
            contentDescription = null,
            tint = metaColor,
            modifier = Modifier.padding(horizontal = 14.dp).size(22.dp),
        )
    }
}
