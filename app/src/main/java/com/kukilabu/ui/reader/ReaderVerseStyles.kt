package com.kukilabu.ui.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.AlignmentLine
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextIndent
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.sp
import com.kukilabu.app.R
import com.kukilabu.domain.ChordPro
import com.kukilabu.domain.LyricsChorusStyle
import com.kukilabu.domain.LyricsVerseStyle
import com.kukilabu.domain.RepeatMarks
import com.kukilabu.domain.RepeatMarks.GroupPart
import com.kukilabu.ui.components.cappedFontSize
import com.kukilabu.ui.theme.FluentSymbols
import com.kukilabu.ui.theme.LocalAppStyle
import com.kukilabu.ui.theme.Symbols
import com.kukilabu.ui.theme.applyGlassOrStyleSurface
import com.kukilabu.ui.theme.styleCardShape
import kotlin.math.roundToInt

/**
 * The default lyrics layout's verses and choruses, in the style picked in
 * Aa › Look and Customize › Lyrics (see docs/DESIGN.md). The other layouts
 * keep their own (ReaderScreen, ReaderVerses.kt).
 */
internal object VerseChorusMetrics {
    /** The lyric face's cap height, as a share of its size. */
    const val LYRIC_CAP = 0.72f

    /** Playfair Display's lining figures, as a share of their size. */
    const val NUMERAL_CAP = 0.71f

    /** The Drop numeral never grows past this, so large text keeps its width. */
    const val DROP_MAX_SP = 64f

    /** A hymn with ten verses or more sets its two-digit numerals smaller. */
    const val TWO_DIGIT_SCALE = 0.78f

    /**
     * The Drop numeral's size: from the first line's cap top to the second
     * line's baseline, at most [DROP_MAX_SP], scaled for two digits.
     */
    fun dropNumeralSp(lyricSp: Float, lineMultiplier: Float, verseCount: Int): Float {
        val twoLines = (lyricSp * (LYRIC_CAP + lineMultiplier) / NUMERAL_CAP).coerceAtMost(DROP_MAX_SP)
        return if (verseCount >= 10) twoLines * TWO_DIGIT_SCALE else twoLines
    }

    /** The Band chorus's text start inside the band, in line with the verse text past the Drop numerals. */
    const val BAND_TEXT_MIN_DP = 42f

    /**
     * Where the Band chorus's lines start inside the band, which reaches
     * [bleedDp] past the lyrics column: [BAND_TEXT_MIN_DP], or in line
     * with the verse text when that starts further in ([verseTextDp],
     * from the column's edge).
     */
    fun bandTextStartDp(verseTextDp: Float, bleedDp: Float): Float = maxOf(verseTextDp + bleedDp, BAND_TEXT_MIN_DP)
}

/** The verse column's side padding in the default layout (ReaderScreen). */
private val VerseColumnPadding = 4.dp

/** The gap between the Drop numeral and the verse. */
private val DropGap = 12.dp

/** The CHORUS label's size (capped at large font sizes). */
private val ChorusTagSize = 13.5.sp

/** The chorus icons (the Card's ♫, the Band's 🔁) and the space after them; ♫ hangs left of the lines when there is room. */
private val ChorusIconSize = 18.dp
private val ChorusIconGap = 6.dp

private val DropNumeralFamily = FontFamily(Font(R.font.playfair_display_regular, FontWeight.Normal))

/** The Drop numeral's size and the column the verse text starts after. */
internal class DropMetrics(val numeralSize: TextUnit, val gutter: Dp)

@Composable
private fun dropNumeralStyle(size: TextUnit): TextStyle = LocalTextStyle.current.merge(
    TextStyle(
        fontSize = size,
        lineHeight = 1.em,
        fontFamily = DropNumeralFamily,
        fontWeight = FontWeight.Normal,
        fontFeatureSettings = "lnum",
        lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
    ),
)

/** The Drop numerals of a hymn with [verseCount] verses: one size, and a column as wide as the widest. */
@Composable
internal fun rememberDropMetrics(text: LyricTextStyle, verseCount: Int): DropMetrics {
    val size = VerseChorusMetrics.dropNumeralSp(text.fontSize.value, text.lineMultiplier(), verseCount).sp
    val style = dropNumeralStyle(size)
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    return remember(style, verseCount, density) {
        val widest = (1..verseCount.coerceAtLeast(1)).maxOf { measurer.measure(it.toString(), style).size.width }
        DropMetrics(size, with(density) { widest.toDp() } + DropGap)
    }
}

/** Where the verse text starts inside the verse column: after the Drop numerals, else at its edge. */
@Composable
internal fun verseTextStart(style: LyricsVerseStyle, text: LyricTextStyle, verseCount: Int): Dp =
    if (style == LyricsVerseStyle.DROP) rememberDropMetrics(text, verseCount).gutter else 0.dp

/**
 * A verse in the default layout. Inline starts the first line with the
 * bold accent number; Drop sets a serif numeral two lines deep in its own
 * column; Label puts "Verse 2" in italic accent over the lines. TalkBack
 * reads the number as "Verse 2". With chords, the number stays on the
 * first line's words.
 */
@Composable
internal fun StyledVerse(
    style: LyricsVerseStyle,
    number: Int,
    lines: List<String>,
    text: LyricTextStyle,
    accentColor: Color,
    metaColor: Color,
    pageColor: Color,
    verseCount: Int,
    modifier: Modifier = Modifier,
    chords: List<ChordPro.Line>? = null,
) {
    val numberInk = accentOnPage(accentColor, listOf(pageColor), text.color)
    when (style) {
        LyricsVerseStyle.INLINE -> InlineVerse(number, lines, text, numberInk, accentColor, chords, modifier)
        LyricsVerseStyle.DROP -> DropVerse(number, lines, text, accentColor, rememberDropMetrics(text, verseCount), chords, modifier)
        LyricsVerseStyle.LABEL -> LabelVerse(number, lines, text, numberInk, accentColor, chords, modifier)
    }
}

@Composable
private fun InlineVerse(
    number: Int,
    lines: List<String>,
    text: LyricTextStyle,
    numberInk: Color,
    chordColor: Color,
    chords: List<ChordPro.Line>?,
    modifier: Modifier,
) {
    val label = stringResource(R.string.reader_verse, number)
    val lineChords = matchingChords(lines, chords)
    val firstChords = lineChords?.firstOrNull()?.takeIf { it.marks.isNotEmpty() }
    // Line 1 is drawn here and the rest by LyricLines: the group bar is worked out on the whole verse (D-202).
    val firstBar = Modifier.repeatGroupBar(remember(lines) { RepeatMarks.groupParts(lines) }.firstOrNull() ?: GroupPart.NONE, chordColor)
    val numberStyle = LocalTextStyle.current.merge(
        TextStyle(
            fontSize = text.fontSize,
            lineHeight = text.lineHeight,
            fontWeight = FontWeight.Bold,
            color = numberInk,
            fontFeatureSettings = "tnum",
        ),
    )
    // An en space after the number, as in a printed hymnal.
    val gapEm = 0.5f
    Column(modifier.fillMaxWidth()) {
        if (firstChords != null) {
            val metrics = chordRowMetrics(text)
            val gap = with(LocalDensity.current) { (text.fontSize * gapEm).toDp() }
            ChordLyricLine(
                line = firstChords,
                text = text,
                chordColor = chordColor,
                centered = false,
                metrics = metrics,
                modifier = firstBar.padding(bottom = metrics.extraLeading + if (lines.size > 1) metrics.after else 0.dp),
                leading = {
                    Text(
                        text = number.toString(),
                        style = numberStyle.copy(lineHeight = CHORD_LYRIC_LINE.em, lineHeightStyle = ChordLyricLineStyle),
                        maxLines = 1,
                        modifier = Modifier.padding(end = gap),
                    )
                },
                leadingDescription = label,
            )
        } else {
            val measurer = rememberTextMeasurer()
            val density = LocalDensity.current
            val indentEm = remember(number, numberStyle, density) {
                val width = measurer.measure(number.toString(), numberStyle).size.width
                width / with(density) { text.fontSize.toPx() } + gapEm
            }
            val first = repeatLine(lines.firstOrNull().orEmpty(), text.fontSize, chordColor)
            // The number in the first line's indent, on the same baseline (same size and line height).
            Box(firstBar) {
                Text(
                    text = number.toString(),
                    style = numberStyle,
                    maxLines = 1,
                    modifier = Modifier.clearAndSetSemantics { contentDescription = label },
                )
                Text(
                    text = first.text,
                    inlineContent = first.inlineContent,
                    fontSize = text.fontSize,
                    lineHeight = text.lineHeight,
                    color = text.color,
                    fontWeight = text.fontWeight,
                    style = LocalTextStyle.current.copy(textIndent = TextIndent(firstLine = indentEm.em, restLine = 0.6.em)),
                    modifier = Modifier.repeatSemantics(first),
                )
            }
        }
        if (lines.size > 1) {
            LyricLines(lines.drop(1), text, centered = false, chords = lineChords?.drop(1), chordColor = chordColor, stanza = lines, firstIndex = 1)
        }
    }
}

@Composable
private fun DropVerse(
    number: Int,
    lines: List<String>,
    text: LyricTextStyle,
    accentColor: Color,
    drop: DropMetrics,
    chords: List<ChordPro.Line>?,
    modifier: Modifier,
) {
    val label = stringResource(R.string.reader_verse, number)
    val density = LocalDensity.current
    val numeralStyle = dropNumeralStyle(drop.numeralSize).copy(color = accentColor)
    val firstChorded = matchingChords(lines, chords)?.firstOrNull()?.marks?.isNotEmpty() == true
    // With chords, the first lyric's baseline sits under its chord row.
    val chordedBaseline: Int? = if (firstChorded) {
        val metrics = chordRowMetrics(text)
        val measurer = rememberTextMeasurer()
        val lyricStyle = LocalTextStyle.current.merge(
            TextStyle(
                fontSize = text.fontSize,
                lineHeight = CHORD_LYRIC_LINE.em,
                fontWeight = text.fontWeight,
                lineHeightStyle = ChordLyricLineStyle,
            ),
        )
        val baseline = remember(lyricStyle, density) { measurer.measure("H", lyricStyle).firstBaseline }
        (with(density) { metrics.chordRow.toPx() } + baseline).roundToInt()
    } else {
        null
    }
    val lyricPx = with(density) { text.fontSize.toPx() }
    val numeralPx = with(density) { drop.numeralSize.toPx() }
    Layout(
        modifier = modifier.fillMaxWidth(),
        content = {
            Text(
                text = number.toString(),
                style = numeralStyle,
                maxLines = 1,
                modifier = Modifier.clearAndSetSemantics { contentDescription = label },
            )
            LyricLines(lines, text, centered = false, chords = chords, chordColor = accentColor)
        },
    ) { measurables, constraints ->
        val gutter = drop.gutter.roundToPx()
        val numeral = measurables[0].measure(Constraints())
        val body = measurables[1].measure(
            constraints.copy(minWidth = 0, maxWidth = (constraints.maxWidth - gutter).coerceAtLeast(0)),
        )
        val numeralBaseline = numeral[FirstBaseline].takeIf { it != AlignmentLine.Unspecified } ?: numeral.height
        val bodyBaseline = chordedBaseline ?: body[FirstBaseline].takeIf { it != AlignmentLine.Unspecified } ?: 0
        // The numeral's cap top on the first line's cap top; it may reach up
        // into the gap above the verse but never pushes the verse down.
        val numeralY = (bodyBaseline - (VerseChorusMetrics.LYRIC_CAP * lyricPx).roundToInt()) -
            (numeralBaseline - (VerseChorusMetrics.NUMERAL_CAP * numeralPx).roundToInt())
        val height = maxOf(body.height, numeralY + numeralBaseline)
        val width = if (constraints.hasBoundedWidth) constraints.maxWidth else gutter + body.width
        layout(width, height) {
            numeral.placeRelative(gutter - DropGap.roundToPx() - numeral.width, numeralY)
            body.placeRelative(gutter, 0)
        }
    }
}

@Composable
private fun LabelVerse(
    number: Int,
    lines: List<String>,
    text: LyricTextStyle,
    numberInk: Color,
    accentColor: Color,
    chords: List<ChordPro.Line>?,
    modifier: Modifier,
) {
    // "Verse 2" in italic (Inter has no italic file, so the face is slanted), 0.84 × the lyric size.
    Column(modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.reader_verse, number),
            fontSize = text.fontSize * 0.84f,
            lineHeight = 1.25.em,
            fontStyle = FontStyle.Italic,
            fontWeight = FontWeight.SemiBold,
            color = numberInk,
            maxLines = 1,
        )
        Spacer(Modifier.height(1.dp))
        LyricLines(lines, text, centered = false, chords = chords, chordColor = accentColor, modifier = Modifier.fillMaxWidth())
    }
}

/** "CHORUS" in spaced accent capitals, with ♫ before it on the Card chorus. TalkBack reads "Chorus". */
@Composable
private fun ChorusTag(label: String, ink: Color, icon: Boolean, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.clearAndSetSemantics { contentDescription = label },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon) {
            Icon(FluentSymbols.MusicNote2, contentDescription = null, tint = ink, modifier = Modifier.size(ChorusIconSize))
            Spacer(Modifier.width(ChorusIconGap))
        }
        Text(
            text = label.uppercase(),
            fontSize = cappedFontSize(ChorusTagSize),
            letterSpacing = 1.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = ink,
            maxLines = 1,
        )
    }
}

/**
 * A folded repeat: "CHORUS   first line… ⌄" at 0.82 × the lyric size in
 * a 48 dp row; [tag] false leaves "CHORUS" to the caller (the Card's ♫ row).
 */
@Composable
private fun FoldedChorusLine(
    label: String,
    firstLine: String,
    text: LyricTextStyle,
    tagInk: Color,
    metaColor: Color,
    modifier: Modifier,
    tag: Boolean = true,
) {
    val tagSize = cappedFontSize(ChorusTagSize)
    val preview = remember(label, firstLine, tagInk, tagSize, tag) {
        buildAnnotatedString {
            if (tag) {
                withStyle(SpanStyle(color = tagInk, fontWeight = FontWeight.SemiBold, letterSpacing = 1.5.sp, fontSize = tagSize)) {
                    append(label.uppercase())
                }
                append("   ")
            }
            // Folded, the chorus shows its words only: no repeat marks (D-202).
            append(RepeatMarks.strip(firstLine).trimEnd(',', '.', ';', ':', ' ') + "…")
        }
    }
    Row(modifier.heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = preview,
            fontSize = text.fontSize * 0.82f,
            color = metaColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Icon(
            imageVector = Symbols.KeyboardArrowDown,
            contentDescription = null,
            tint = metaColor,
            modifier = Modifier.padding(start = 8.dp, end = 10.dp).size(22.dp),
        )
    }
}

/** The folded repeat's tap: opens it in place. TalkBack: "Chorus (folded)", action "Show chorus". */
@Composable
private fun Modifier.foldedChorusClick(onExpand: () -> Unit): Modifier {
    val foldedLabel = stringResource(R.string.reader_chorus_folded)
    val showLabel = stringResource(R.string.reader_chorus_show)
    return clickable(role = Role.Button, onClickLabel = showLabel, onClick = onExpand)
        .clearAndSetSemantics {
            contentDescription = foldedLabel
            role = Role.Button
            onClick(label = showLabel) { onExpand(); true }
        }
}

/** A thin accent [ down the start of the chorus, [lineX] from its start edge (negative: in the gutter). */
private fun Modifier.chorusBracket(color: Color, lineX: Dp): Modifier = drawBehind {
    val stroke = 1.75.dp.toPx()
    val hook = 9.dp.toPx()
    val rtl = layoutDirection == LayoutDirection.Rtl
    val x = if (rtl) size.width - lineX.toPx() else lineX.toPx()
    val toward = if (rtl) -hook else hook
    val top = stroke / 2
    val bottom = size.height - stroke / 2
    val path = Path().apply {
        moveTo(x + toward, top)
        lineTo(x, top)
        lineTo(x, bottom)
        lineTo(x + toward, bottom)
    }
    drawPath(path, color, style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

/**
 * The chorus in full in the default layout. Band sets it on the accent's
 * light tint, a little wider than the lyrics, with a 4 dp accent bar down
 * its start edge and 🔁 before "CHORUS"; Bracket draws a thin [ beside
 * plain lines; Card puts it in the theme's card (the setlist card's
 * colours off the theme's own page, [pageCard]) under "♫ CHORUS".
 * [verseTextStart] is where the verse text starts in the verse column.
 * [onFold] adds ⌃ to a repeat the reader opened from its fold.
 */
@Composable
internal fun StyledChorus(
    style: LyricsChorusStyle,
    label: String,
    lines: List<String>,
    text: LyricTextStyle,
    accentColor: Color,
    pageColor: Color,
    verseTextStart: Dp,
    pageCard: PageCardColors?,
    onFold: (() -> Unit)?,
    modifier: Modifier = Modifier,
    chords: List<ChordPro.Line>? = null,
) {
    val tagInk = accentOnPage(accentColor, listOf(chorusBackdrop(style, accentColor, pageColor, pageCard)), text.color)
    when (style) {
        LyricsChorusStyle.BAND -> {
            val textStart = bandTextStart(verseTextStart)
            Column(
                modifier
                    .fillMaxWidth()
                    .chorusBand(styleCardShape(LocalAppStyle.current, 20.dp), accentColor, pageColor)
                    .padding(end = 12.dp, top = 10.dp, bottom = 14.dp),
            ) {
                Row(Modifier.fillMaxWidth().heightIn(min = 30.dp), verticalAlignment = Alignment.CenterVertically) {
                    BandRepeatMark(textStart, tagInk)
                    ChorusTag(label, tagInk, icon = false)
                    if (onFold != null) {
                        Spacer(Modifier.weight(1f))
                        ChorusFoldButton(onFold, accentColor, text.color)
                    }
                }
                Spacer(Modifier.height(2.dp))
                LyricLines(
                    lines = lines,
                    text = text,
                    centered = false,
                    modifier = Modifier.padding(start = textStart),
                    chords = chords,
                    chordColor = accentColor,
                )
            }
        }
        LyricsChorusStyle.BRACKET -> {
            val (textAt, lineX) = bracketChorusPlace(verseTextStart)
            Box(modifier.fillMaxWidth().padding(start = textAt, end = VerseColumnPadding)) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .chorusBracket(accentColor, lineX - textAt)
                        .padding(top = 2.dp, bottom = 8.dp),
                ) {
                    ChorusTagRow(label, tagInk, icon = false, hang = false, onFold, accentColor, text.color)
                    Spacer(Modifier.height(4.dp))
                    LyricLines(lines, text, centered = false, chords = chords, chordColor = accentColor)
                }
            }
        }
        LyricsChorusStyle.CARD -> ChorusCardFrame(pageCard, modifier) { surface ->
            val padStart = cardChorusStart(verseTextStart)
            Column(
                Modifier
                    .fillMaxWidth()
                    .then(surface)
                    .padding(start = padStart, end = 14.dp, top = 12.dp, bottom = 14.dp),
            ) {
                ChorusTagRow(label, tagInk, icon = true, hang = cardIconHangs(padStart), onFold, accentColor, text.color)
                Spacer(Modifier.height(4.dp))
                LyricLines(lines, text, centered = false, chords = chords, chordColor = accentColor)
            }
        }
    }
}

/** A repeat of the chorus, folded, in the default layout's chorus style; tapping it opens it in place. */
@Composable
internal fun StyledFoldedChorus(
    style: LyricsChorusStyle,
    label: String,
    firstLine: String,
    text: LyricTextStyle,
    accentColor: Color,
    metaColor: Color,
    pageColor: Color,
    verseTextStart: Dp,
    pageCard: PageCardColors?,
    onExpand: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tagInk = accentOnPage(accentColor, listOf(chorusBackdrop(style, accentColor, pageColor, pageCard)), text.color)
    when (style) {
        LyricsChorusStyle.BAND -> Row(
            modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .chorusBand(styleCardShape(LocalAppStyle.current, 24.dp), accentColor, pageColor)
                .foldedChorusClick(onExpand),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BandRepeatMark(bandTextStart(verseTextStart), tagInk)
            FoldedChorusLine(label, firstLine, text, tagInk, metaColor, Modifier.weight(1f))
        }
        LyricsChorusStyle.BRACKET -> {
            val (textAt, lineX) = bracketChorusPlace(verseTextStart)
            Box(
                modifier
                    .fillMaxWidth()
                    .foldedChorusClick(onExpand)
                    .padding(start = textAt, end = VerseColumnPadding),
            ) {
                FoldedChorusLine(
                    label, firstLine, text, tagInk, metaColor,
                    Modifier
                        .fillMaxWidth()
                        .chorusBracket(accentColor, lineX - textAt)
                        .padding(vertical = 2.dp),
                )
            }
        }
        LyricsChorusStyle.CARD -> ChorusCardFrame(pageCard, modifier) { surface ->
            val padStart = cardChorusStart(verseTextStart)
            Row(
                Modifier
                    .fillMaxWidth()
                    .then(surface)
                    .foldedChorusClick(onExpand)
                    .heightIn(min = 48.dp)
                    .padding(start = if (cardIconHangs(padStart)) padStart - ChorusIconSize - ChorusIconGap else padStart),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(FluentSymbols.MusicNote2, contentDescription = null, tint = tagInk, modifier = Modifier.size(ChorusIconSize))
                Spacer(Modifier.width(ChorusIconGap))
                FoldedChorusLine(label, firstLine, text, tagInk, metaColor, Modifier.weight(1f), tag = true)
            }
        }
    }
}

/** What the CHORUS label sits on: the Band's tint or the Card chorus's card over the page, or the page. */
@Composable
private fun chorusBackdrop(
    style: LyricsChorusStyle,
    accentColor: Color,
    pageColor: Color,
    pageCard: PageCardColors?,
): Color = when (style) {
    LyricsChorusStyle.BAND -> bandChorusFill(accentColor, pageColor).compositeOver(pageColor)
    LyricsChorusStyle.BRACKET -> pageColor
    LyricsChorusStyle.CARD -> (pageCard?.fill ?: LocalAppStyle.current.cardBg).compositeOver(pageColor)
}

/**
 * The Band chorus's surface, [ChorusBleed] wider than the lyrics column:
 * the accent's light tint in [shape] with a 4 dp accent bar down its start
 * edge (mirrored right to left).
 */
private fun Modifier.chorusBand(shape: Shape, accentColor: Color, pageColor: Color): Modifier =
    bleed(ChorusBleed)
        .clip(shape)
        .background(bandChorusFill(accentColor, pageColor))
        .drawBehind {
            val w = BandBarWidth.toPx()
            val x = if (layoutDirection == LayoutDirection.Ltr) 0f else size.width - w
            drawRect(accentColor, topLeft = Offset(x, 0f), size = Size(w, size.height))
        }

private val BandBarWidth = 4.dp

/** Where the Band chorus's lines start inside the band. */
private fun bandTextStart(verseTextStart: Dp): Dp =
    VerseChorusMetrics.bandTextStartDp((VerseColumnPadding + verseTextStart).value, ChorusBleed.value).dp

/** The Band chorus's 🔁 (sung again), ending [ChorusIconGap] + 2 dp before the text at [textStart]. */
@Composable
private fun BandRepeatMark(textStart: Dp, tint: Color) {
    Box(Modifier.width(textStart), contentAlignment = Alignment.CenterEnd) {
        Icon(
            imageVector = Symbols.Repeat,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.padding(end = ChorusIconGap + 2.dp).size(ChorusIconSize),
        )
    }
}

/** Where the Bracket chorus's text starts and where its [ stands, from the lyrics column's edge. */
private fun bracketChorusPlace(verseTextStart: Dp): Pair<Dp, Dp> =
    if (verseTextStart > 0.dp) {
        // In the Drop numerals' column, its text in line with the verses'.
        val textAt = VerseColumnPadding + verseTextStart
        textAt to textAt - 14.dp
    } else {
        // Verses that start at the edge: the chorus is set in a little past the [.
        (VerseColumnPadding + 18.dp) to 5.dp
    }

/** The Card chorus's text start inside the card (the card reaches [ChorusBleed] past the column). */
private fun cardChorusStart(verseTextStart: Dp): Dp = max(VerseColumnPadding + verseTextStart + ChorusBleed, 18.dp)

/** With the Drop numerals' column there is room to hang ♫ left, so CHORUS and the lines share an edge. */
private fun cardIconHangs(padStart: Dp): Boolean = padStart >= 36.dp

@Composable
private fun ChorusTagRow(
    label: String,
    tagInk: Color,
    icon: Boolean,
    hang: Boolean,
    onFold: (() -> Unit)?,
    accentColor: Color,
    textColor: Color,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        ChorusTag(
            label, tagInk, icon,
            if (hang) Modifier.offset(x = -(ChorusIconSize + ChorusIconGap)) else Modifier,
        )
        if (onFold != null) {
            Spacer(Modifier.weight(1f))
            ChorusFoldButton(onFold, accentColor, textColor)
        }
    }
}

/**
 * The Card chorus's card, a little wider than the lyrics column: the
 * theme's card (glass, clay, Neo-Brutal's border and hard shadow) on its
 * own page, the setlist card's colours elsewhere. [content] draws the
 * card's surface with the modifier it is given.
 */
@Composable
private fun ChorusCardFrame(pageCard: PageCardColors?, modifier: Modifier, content: @Composable (Modifier) -> Unit) {
    val appStyle = LocalAppStyle.current
    val shape = styleCardShape(appStyle, appStyle.cardRadius)
    val brutalShadow = appStyle.brutalShadow.takeIf { pageCard == null }
    Box(modifier.fillMaxWidth().bleed(ChorusBleed)) {
        if (brutalShadow != null) {
            Box(
                Modifier
                    .matchParentSize()
                    .offset(x = 3.5.dp, y = 3.5.dp)
                    .clip(shape)
                    .background(brutalShadow),
            )
        }
        val surface = if (pageCard == null) {
            Modifier.applyGlassOrStyleSurface(style = appStyle, shape = shape)
        } else {
            Modifier
                .clip(shape)
                .background(pageCard.fill)
                .border(1.dp, pageCard.border, shape)
        }
        content(surface)
    }
}
