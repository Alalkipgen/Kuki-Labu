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
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.kukilabu.app.R
import com.kukilabu.domain.ChordPro
import com.kukilabu.domain.RepeatMarks
import com.kukilabu.domain.RepeatMarks.GroupPart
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
internal const val CHORD_LYRIC_LINE = 1.25f

/** More space after a chorded line, before the next line's chords. */
private const val CHORD_AFTER = 0.30f

/** The gap between the rows of a chorded line that wraps. */
private const val CHORD_WRAP_GAP = 0.35f

internal val ChordLyricLineStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None)

/** The line height as a share of the lyric size, whether it is given in em or in sp. */
internal fun LyricTextStyle.lineMultiplier(): Float = when {
    lineHeight.isEm -> lineHeight.value
    lineHeight.isSp && fontSize.isSp && fontSize.value > 0f -> lineHeight.value / fontSize.value
    else -> 1.5f
}

/** The chords of each line when they match the lines one for one (D-64), else none. */
internal fun matchingChords(lines: List<String>, chords: List<ChordPro.Line>?): List<ChordPro.Line>? =
    chords?.takeIf { it.size == lines.size }

/** The heights of a chorded line's parts, in dp as drawn. */
internal class ChordRowMetrics(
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
internal fun chordRowMetrics(text: LyricTextStyle): ChordRowMetrics = with(LocalDensity.current) {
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
    /** The accent of the chords and the ×n repeat pills. */
    chordColor: Color = text.color,
    /** The whole stanza and where [lines] start in it, when they are its rest (the Inline verse draws line 1). */
    stanza: List<String> = lines,
    firstIndex: Int = 0,
) {
    // A line gets a chord row only when it has chords; the others keep the plain spacing.
    val lineChords = matchingChords(lines, chords)
    // A repeated group's lines carry a bar beside them (D-202).
    val groupParts = remember(stanza) { RepeatMarks.groupParts(stanza) }
    val indentStyle = LocalTextStyle.current.copy(
        textIndent = if (centered) TextIndent.None else TextIndent(restLine = 0.6.em),
    )
    val metrics = if (lineChords != null) chordRowMetrics(text) else null
    Column(
        modifier = modifier,
        horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
    ) {
        lines.forEachIndexed { i, line ->
            val bar = Modifier.repeatGroupBar(groupParts.getOrElse(firstIndex + i) { GroupPart.NONE }, chordColor)
            val chordLine = lineChords?.get(i)?.takeIf { it.marks.isNotEmpty() }
            if (chordLine != null && metrics != null) {
                val below = metrics.extraLeading + if (i < lines.lastIndex) metrics.after else 0.dp
                ChordLyricLine(chordLine, text, chordColor, centered, metrics, bar.padding(bottom = below))
                return@forEachIndexed
            }
            val shown = repeatLine(line, text.fontSize, chordColor)
            Text(
                text = shown.text,
                inlineContent = shown.inlineContent,
                fontSize = text.fontSize,
                lineHeight = text.lineHeight,
                color = text.color,
                fontWeight = text.fontWeight,
                textAlign = if (centered) TextAlign.Center else TextAlign.Start,
                style = indentStyle,
                modifier = bar.then(if (centered) Modifier.fillMaxWidth() else Modifier).repeatSemantics(shown),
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
internal fun ChordLyricLine(
    line: ChordPro.Line,
    text: LyricTextStyle,
    chordColor: Color,
    centered: Boolean,
    metrics: ChordRowMetrics,
    modifier: Modifier = Modifier,
    /** Set before the words on the lyric row, under an empty chord row (the Inline verse number). */
    leading: (@Composable () -> Unit)? = null,
    /** What TalkBack reads before the line ("Verse 2"), when [leading] says it. */
    leadingDescription: String? = null,
) {
    val words = remember(line) { ChordPro.words(line) }
    val chordSize = text.fontSize * CHORD_SCALE
    // Repeat marks (D-202): a mark is a ×n pill under an empty chord row, a group's braces are not drawn.
    val read = remember(line.text) { RepeatMarks.parse(line.text) }
    val inGroup = read.opensGroup || read.groupTimes != null
    val repeatWords = rememberRepeatWords()
    val spoken = if (read.hasMarks) repeatWords.spoken(line.text) else line.text
    FlowRow(
        modifier = modifier
            .then(if (centered) Modifier.fillMaxWidth() else Modifier)
            .clearAndSetSemantics {
                contentDescription = if (leadingDescription != null) "$leadingDescription, $spoken" else spoken
            },
        horizontalArrangement = if (centered) Arrangement.Center else Arrangement.Start,
        verticalArrangement = Arrangement.spacedBy(metrics.wrapGap),
    ) {
        if (leading != null) {
            Column {
                Text(
                    text = "\u00A0",
                    fontSize = chordSize,
                    lineHeight = CHORD_LINE.em,
                    maxLines = 1,
                    modifier = Modifier.pullUp(metrics.pull),
                )
                leading()
            }
        }
        words.forEach { word ->
            val mark = if (read.hasMarks) MARK_WORD.matchEntire(word.joinToString("") { it.text }.trim()) else null
            if (mark != null) {
                RepeatWord(
                    label = repeatWords.badge(mark.groupValues[1].toInt()),
                    after = mark.groupValues[2],
                    chord = word.firstNotNullOfOrNull { it.chord },
                    text = text,
                    chordColor = chordColor,
                    metrics = metrics,
                )
                return@forEach
            }
            Row {
                word.forEach { piece ->
                    val pieceText = if (inGroup) piece.text.replace("{", "").replace("}", "") else piece.text
                    if (pieceText.isEmpty() && piece.chord == null) return@forEach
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
                            text = pieceText,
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

/** A repeat mark standing as a word of a chorded line: "(2)", "(2).", "}(2)". */
private val MARK_WORD = Regex("""^\}?\(([2-9])\)([.,;:!?]*)$""")

/** A mark in a chorded line: its ×n pill on the lyric row, any chord over it, then punctuation after it. */
@Composable
private fun RepeatWord(label: String, after: String, chord: String?, text: LyricTextStyle, chordColor: Color, metrics: ChordRowMetrics) {
    val (width, height) = with(LocalDensity.current) {
        (text.fontSize * REPEAT_BADGE_WIDTH).toDp() to (text.fontSize * REPEAT_BADGE_HEIGHT).toDp()
    }
    Column {
        Text(
            text = chord ?: "\u00A0",
            fontSize = text.fontSize * CHORD_SCALE,
            lineHeight = CHORD_LINE.em,
            fontWeight = FontWeight.Bold,
            color = chordColor,
            maxLines = 1,
            modifier = Modifier.padding(end = 4.dp).pullUp(metrics.pull),
        )
        Row(Modifier.height(metrics.lyricBox), verticalAlignment = Alignment.CenterVertically) {
            RepeatBadge(label, text.fontSize, chordColor, Modifier.size(width, height))
            Text(
                text = after + " ",
                fontSize = text.fontSize,
                lineHeight = CHORD_LYRIC_LINE.em,
                color = text.color,
                fontWeight = text.fontWeight,
                style = LocalTextStyle.current.copy(lineHeightStyle = ChordLyricLineStyle),
            )
        }
    }
}

/** Lays out [amount] shorter at the bottom, so what follows moves up into its empty leading. */
private fun Modifier.pullUp(amount: Dp): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    val height = (placeable.height - amount.roundToPx()).coerceAtLeast(0)
    layout(placeable.width, height) { placeable.place(0, 0) }
}

/** Where the chorus band's text starts: in line with the verse text (badge column + gap). */
private val ChorusTextStart = 42.dp

/** How far the chorus band reaches past the lyrics column on each side. */
internal val ChorusBleed = 6.dp

/** Widens a full-width item by [bleed] on both sides (the lyrics list clips only top and bottom). */
internal fun Modifier.bleed(bleed: Dp): Modifier = layout { measurable, constraints ->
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
)

private fun Modifier.chorusSurface(look: ChorusLook, shape: Shape): Modifier =
    clip(shape)
        .background(look.fillColor)
        .then(if (look.borderWidth > 0.dp) Modifier.border(look.borderWidth, look.borderColor, shape) else Modifier)

/**
 * The chorus in full in the other lyrics layouts (the default layout's
 * three are in ReaderVerseStyles.kt): a soft band reaching a little past
 * the verses, 🔁 in the verse-number column and a small "CHORUS" over
 * lines that start where the verse text does. [onFold] adds a ⌃ button for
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
                    ChorusFoldButton(onFold, accentColor, text.color)
                }
            }
            Spacer(Modifier.height(2.dp))
            LyricLines(lines = lines, text = text, centered = centered, chords = chords, chordColor = accentColor)
        }
    }
}

/** ⌃ on a repeat the reader opened from its fold (TalkBack "Fold chorus"): a 32 dp disc in a 44 dp target. */
@Composable
internal fun ChorusFoldButton(onFold: () -> Unit, accentColor: Color, textColor: Color) {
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
                tint = textColor.copy(alpha = 0.75f),
                modifier = Modifier.size(22.dp),
            )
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
            // Folded, the chorus shows its words only: no repeat marks (D-202).
            append(RepeatMarks.strip(firstLine).trimEnd(',', '.', ';', ':', ' ') + "…")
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
