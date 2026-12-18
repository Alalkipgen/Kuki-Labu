package com.kukilabu.ui.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kukilabu.app.R
import com.kukilabu.domain.LyricsChorusStyle
import com.kukilabu.domain.LyricsVerseStyle
import com.kukilabu.ui.theme.FluentSymbols
import com.kukilabu.ui.theme.LocalAppStyle
import com.kukilabu.ui.theme.Symbols

/**
 * The verse picker (Inline · Drop · Label): sketch cards like the lyrics
 * header's, in the Aa sheet's Look card and in Customize › Lyrics, which
 * edit the same setting.
 */
@Composable
fun LyricsVersePicker(
    selected: LyricsVerseStyle,
    onSelect: (LyricsVerseStyle) -> Unit,
    modifier: Modifier = Modifier,
    inSheet: Boolean = false,
) {
    LyricsSketchPicker(
        options = LyricsVerseStyle.entries,
        selected = selected,
        onSelect = onSelect,
        modifier = modifier,
        inSheet = inSheet,
        name = { verseStyleName(it) },
        caption = {
            stringResource(
                when (it) {
                    LyricsVerseStyle.INLINE -> R.string.verse_number_in_line
                    LyricsVerseStyle.DROP -> R.string.verse_big_numeral
                    LyricsVerseStyle.LABEL -> R.string.verse_heading
                },
            )
        },
        sketch = { option, sketchModifier -> VerseSketch(option, sketchModifier) },
    )
}

/** The chorus picker (Band · Bracket · Card), like [LyricsVersePicker]. */
@Composable
fun LyricsChorusPicker(
    selected: LyricsChorusStyle,
    onSelect: (LyricsChorusStyle) -> Unit,
    modifier: Modifier = Modifier,
    inSheet: Boolean = false,
) {
    LyricsSketchPicker(
        options = LyricsChorusStyle.entries,
        selected = selected,
        onSelect = onSelect,
        modifier = modifier,
        inSheet = inSheet,
        name = { chorusStyleName(it) },
        caption = {
            stringResource(
                when (it) {
                    LyricsChorusStyle.BAND -> R.string.chorus_tinted_band
                    LyricsChorusStyle.BRACKET -> R.string.chorus_side_bracket
                    LyricsChorusStyle.CARD -> R.string.chorus_in_a_card
                },
            )
        },
        sketch = { option, sketchModifier -> ChorusSketch(option, sketchModifier) },
    )
}

/** The name of a verse style ("Inline", "Drop", "Label"). */
@Composable
internal fun verseStyleName(style: LyricsVerseStyle): String = stringResource(
    when (style) {
        LyricsVerseStyle.INLINE -> R.string.verse_inline
        LyricsVerseStyle.DROP -> R.string.verse_drop
        LyricsVerseStyle.LABEL -> R.string.verse_label
    },
)

/** The name of a chorus style ("Band", "Bracket", "Card"). */
@Composable
internal fun chorusStyleName(style: LyricsChorusStyle): String = stringResource(
    when (style) {
        LyricsChorusStyle.BAND -> R.string.chorus_band
        LyricsChorusStyle.BRACKET -> R.string.chorus_bracket
        LyricsChorusStyle.CARD -> R.string.chorus_card
    },
)

private val SketchSerif = FontFamily(Font(R.font.playfair_display_regular, FontWeight.Normal))

/** Two verses in [option]'s style. */
@Composable
private fun VerseSketch(option: LyricsVerseStyle, modifier: Modifier) {
    val primary = MaterialTheme.colorScheme.primary
    val ink = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.82f)
    Column(modifier.sketchPaper(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        listOf("1", "2").forEachIndexed { i, n ->
            if (i > 0) Spacer(Modifier.height(3.dp))
            when (option) {
                LyricsVerseStyle.INLINE -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SketchNumber(9.sp, FontWeight.Bold, primary, lineHeight = 10.sp, text = n)
                        Spacer(Modifier.width(3.dp))
                        Bar(ink, null, 3.5.dp, 0.85f)
                    }
                    Bar(ink, null, 3.5.dp, 0.95f)
                    Bar(ink, null, 3.5.dp, if (i == 0) 0.7f else 0.55f)
                }
                LyricsVerseStyle.DROP -> Row {
                    Box(Modifier.width(13.dp), contentAlignment = Alignment.TopEnd) {
                        SketchNumber(19.sp, FontWeight.Normal, primary, lineHeight = 19.sp, text = n, fontFamily = SketchSerif)
                    }
                    Spacer(Modifier.width(4.dp))
                    Column(Modifier.padding(top = 3.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Bar(ink, null, 3.5.dp, 0.9f)
                        Bar(ink, null, 3.5.dp, 0.95f)
                        Bar(ink, null, 3.5.dp, if (i == 0) 0.65f else 0.5f)
                    }
                }
                LyricsVerseStyle.LABEL -> {
                    SketchNumber(8.sp, FontWeight.SemiBold, primary, lineHeight = 9.sp, text = "Verse $n", fontStyle = FontStyle.Italic)
                    Bar(ink, null, 3.5.dp, 0.9f)
                    Bar(ink, null, 3.5.dp, if (i == 0) 0.7f else 0.55f)
                }
            }
        }
    }
}

/** The end of a verse, the chorus in [option]'s style, then the next verse. */
@Composable
private fun ChorusSketch(option: LyricsChorusStyle, modifier: Modifier) {
    val style = LocalAppStyle.current
    val primary = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val ink = onSurface.copy(alpha = 0.82f)
    val tag = @Composable { Bar(primary, 13.dp, 2.5.dp) }
    Column(modifier.sketchPaper(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Bar(ink, null, 3.5.dp, 0.6f)
        Spacer(Modifier.height(1.dp))
        when (option) {
            LyricsChorusStyle.BAND -> {
                val shape = RoundedCornerShape(7.dp)
                SketchChorusLines(
                    Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(primary.copy(alpha = if (style.isDark) 0.16f else 0.08f))
                        .drawBehind { drawRect(primary, size = size.copy(width = 2.dp.toPx())) }
                        .padding(start = 5.dp, end = 5.dp, top = 5.dp, bottom = 5.dp),
                    ink,
                    lineStart = 9.dp,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Symbols.Repeat, contentDescription = null, tint = primary, modifier = Modifier.size(7.dp))
                        Spacer(Modifier.width(2.dp))
                        tag()
                    }
                }
            }
            LyricsChorusStyle.BRACKET -> SketchChorusLines(
                Modifier
                    .padding(start = 7.dp)
                    .drawBehind {
                        val stroke = 1.25.dp.toPx()
                        val x = -4.dp.toPx()
                        val hook = 3.dp.toPx()
                        val path = Path().apply {
                            moveTo(x + hook, stroke / 2)
                            lineTo(x, stroke / 2)
                            lineTo(x, size.height - stroke / 2)
                            lineTo(x + hook, size.height - stroke / 2)
                        }
                        drawPath(path, primary, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    },
                ink,
            ) { tag() }
            LyricsChorusStyle.CARD -> {
                val shape = RoundedCornerShape(7.dp)
                val brutal = style.brutalShadow != null
                SketchChorusLines(
                    Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(if (style.isDark) Color.White.copy(alpha = 0.07f) else primary.copy(alpha = 0.06f))
                        .border(1.dp, if (brutal) style.cardBorder else onSurface.copy(alpha = 0.14f), shape)
                        .padding(5.dp),
                    ink,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(FluentSymbols.MusicNote2, contentDescription = null, tint = primary, modifier = Modifier.size(7.dp))
                        Spacer(Modifier.width(2.dp))
                        tag()
                    }
                }
            }
        }
        Spacer(Modifier.height(1.dp))
        Bar(ink, null, 3.5.dp, 0.8f)
    }
}

/** The sketch's chorus: its label row, then two lines in [lineColor], [lineStart] in from the label. */
@Composable
private fun SketchChorusLines(modifier: Modifier, lineColor: Color, lineStart: Dp = 0.dp, label: @Composable () -> Unit) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        label()
        Column(Modifier.padding(start = lineStart), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Bar(lineColor, null, 3.5.dp, 0.85f)
            Bar(lineColor, null, 3.5.dp, 0.6f)
        }
    }
}
