package com.kukilabu.ui.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.kukilabu.app.R
import com.kukilabu.domain.RepeatMarks
import com.kukilabu.domain.RepeatMarks.GroupPart

// Repeat marks as the reader draws them (D-199, D-202): "(n)" in a lyric
// line is a ×n pill in the accent where the mark stands; a group of lines
// has a bar beside it, from its first line to its last, and the pill after
// its last line. TalkBack says "repeat 2 times". Copied and shared text
// keeps "(n)" as written (ShareText).

/** The pill, in em of the lyric size: room for "×9" (D-205). Kept equal to LyricCardLayout's. */
internal const val REPEAT_BADGE_WIDTH = 1.45f
internal const val REPEAT_BADGE_HEIGHT = 1.0f
internal const val BADGE_TEXT = 0.75f
private const val BADGE_FILL = 0.14f

/** The group bar: its width and its gap before the text, in the stanza's start gutter. */
private val GroupBarWidth = 3.dp
private val GroupBarGap = 5.dp
private const val GROUP_BAR_ALPHA = 0.55f

/** The words for marks: the pill's "×%d", and what TalkBack says for a mark, a group's start and its end. */
@Immutable
internal class RepeatWords(private val badge: String, private val times: String, private val start: String, private val end: String) {
    fun badge(n: Int): String = badge.format(n)
    fun times(n: Int): String = times.format(n)
    fun spoken(line: String): String = RepeatMarks.spoken(line, { times.format(it) }, start) { end.format(it) }
}

@Composable
internal fun rememberRepeatWords(): RepeatWords {
    val badge = stringResource(R.string.reader_repeat_badge)
    val times = stringResource(R.string.reader_repeat_times)
    val start = stringResource(R.string.reader_repeat_group_start)
    val end = stringResource(R.string.reader_repeat_group_end)
    return remember(badge, times, start, end) { RepeatWords(badge, times, start, end) }
}

/** A lyric line ready to draw: the words with each mark as a pill, and what TalkBack reads (null: the text as it is). */
@Immutable
internal class RepeatLine(val text: AnnotatedString, val inlineContent: Map<String, InlineTextContent>, val spoken: String?)

/** [line] with its marks as ×n pills at [fontSize] in [color]; a line without marks is its text. */
@Composable
internal fun repeatLine(line: String, fontSize: TextUnit, color: Color): RepeatLine {
    val words = rememberRepeatWords()
    return remember(line, fontSize, color, words) {
        val read = RepeatMarks.parse(line)
        if (!read.hasMarks) return@remember RepeatLine(AnnotatedString(line), emptyMap(), null)
        val used = sortedSetOf<Int>()
        val text = buildAnnotatedString {
            // A no-break space keeps the pill on the line of the words it repeats.
            fun pill(n: Int) {
                append('\u00A0')
                appendInlineContent("repeat$n", words.badge(n))
                used += n
            }
            read.pieces.forEach { piece ->
                when (piece) {
                    is RepeatMarks.Piece.Words -> append(piece.text)
                    is RepeatMarks.Piece.Repeat -> pill(piece.times)
                }
            }
            read.groupTimes?.let { pill(it) }
        }
        val placeholder = Placeholder(REPEAT_BADGE_WIDTH.em, REPEAT_BADGE_HEIGHT.em, PlaceholderVerticalAlign.TextCenter)
        val inline = used.associate { n ->
            "repeat$n" to InlineTextContent(placeholder) { RepeatBadge(words.badge(n), fontSize, color) }
        }
        RepeatLine(text, inline, words.spoken(line))
    }
}

/** TalkBack reads [line]'s marks in words; a line without marks keeps its text. */
internal fun Modifier.repeatSemantics(line: RepeatLine): Modifier =
    line.spoken?.let { spoken -> semantics { contentDescription = spoken } } ?: this

/** The ×n pill for a lyric at [fontSize]: accent text on a faint accent fill. TalkBack reads the line, not the pill. */
@Composable
internal fun RepeatBadge(label: String, fontSize: TextUnit, color: Color, modifier: Modifier = Modifier.fillMaxSize()) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = BADGE_FILL))
            .clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            fontSize = fontSize * BADGE_TEXT,
            lineHeight = fontSize * BADGE_TEXT,
            fontWeight = FontWeight.Bold,
            color = color,
            maxLines = 1,
            softWrap = false,
            style = LocalTextStyle.current.copy(
                lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both),
                fontFeatureSettings = "tnum",
            ),
        )
    }
}

/**
 * The bar beside a repeated group's lines, in the gutter before the text:
 * it starts a little below the top of the group's first line and ends a
 * little above the bottom of its last, so where the group starts and ends
 * shows. Lines outside a group draw nothing.
 */
internal fun Modifier.repeatGroupBar(part: GroupPart, color: Color): Modifier =
    if (part == GroupPart.NONE) {
        this
    } else {
        drawBehind {
            val width = GroupBarWidth.toPx()
            val gap = GroupBarGap.toPx()
            val inset = size.height * 0.15f
            val top = if (part == GroupPart.START || part == GroupPart.ALONE) inset else 0f
            val bottom = if (part == GroupPart.END || part == GroupPart.ALONE) size.height - inset else size.height
            val x = if (layoutDirection == LayoutDirection.Rtl) size.width + gap else -gap - width
            drawRect(color.copy(alpha = GROUP_BAR_ALPHA), topLeft = Offset(x, top), size = Size(width, bottom - top))
        }
    }
