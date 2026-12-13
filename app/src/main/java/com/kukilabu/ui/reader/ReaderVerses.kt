package com.kukilabu.ui.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextIndent
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.kukilabu.app.R
import com.kukilabu.ui.theme.LocalAppStyle
import com.kukilabu.ui.theme.applyGlassOrStyleSurface

/** How the lyric text is set: size, line height, colour and weight. */
internal data class LyricTextStyle(
    val fontSize: TextUnit,
    val lineHeight: TextUnit,
    val color: Color,
    val fontWeight: FontWeight,
)

/**
 * A stanza's lines. A line that wraps hangs 1 em in, so the start of
 * every sung line stays easy to find at large sizes. Centred layouts
 * skip the indent (it would push the centre off).
 */
@Composable
internal fun LyricLines(
    lines: List<String>,
    text: LyricTextStyle,
    centered: Boolean,
    modifier: Modifier = Modifier,
) {
    val indentStyle = LocalTextStyle.current.copy(
        textIndent = if (centered) TextIndent.None else TextIndent(restLine = 1.em),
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

/**
 * The verse number: a 30 dp accent disc beside the first line.
 * TalkBack reads "Verse 2". The digits keep their size at large font
 * scales so they stay inside the disc.
 */
@Composable
internal fun VerseBadge(number: Int, accentColor: Color, modifier: Modifier = Modifier) {
    val label = stringResource(R.string.reader_verse, number)
    val digitColor = if (accentColor.luminance() > 0.45f) Color(0xFF0B1230) else Color.White
    val digitSize = with(LocalDensity.current) { 14.5.dp.toSp() }
    Box(
        modifier = modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(
                Brush.verticalGradient(
                    listOf(lerp(accentColor, Color.White, 0.14f), lerp(accentColor, Color.Black, 0.10f)),
                ),
            )
            .clearAndSetSemantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = number.toString(),
            fontSize = digitSize,
            lineHeight = digitSize,
            fontWeight = FontWeight.Bold,
            color = digitColor,
            maxLines = 1,
        )
    }
}

/** "⟳ Chorus": sentence case, not italic; the icon marks it besides the colour. */
@Composable
private fun ChorusLabel(label: String, accentColor: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = Icons.Rounded.Autorenew,
            contentDescription = null,
            tint = accentColor,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = label,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = accentColor,
            maxLines = 1,
        )
    }
}

/** The chorus's look in the current lyrics page layout. */
internal data class ChorusLook(
    val shape: Shape,
    val fillColor: Color,
    val borderColor: Color,
    val borderWidth: Dp,
    val bar: Brush,
)

/**
 * The chorus in full: a card with a 5 dp accent bar on its left and
 * "⟳ Chorus" over the lines. [onFold] adds a ⌃ button for a repeat
 * the reader opened from its folded pill.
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
) {
    val style = LocalAppStyle.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .applyGlassOrStyleSurface(
                style = style,
                shape = look.shape,
                fillColor = look.fillColor,
                borderWidth = look.borderWidth,
                borderColor = look.borderColor,
            )
            .clip(look.shape),
    ) {
        Box(
            Modifier
                .width(5.dp)
                .fillMaxHeight()
                .background(look.bar),
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 18.dp, end = 12.dp, top = 10.dp, bottom = 16.dp),
            horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 40.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = if (centered && onFold == null) Arrangement.Center else Arrangement.Start,
            ) {
                ChorusLabel(label, accentColor)
                if (onFold != null) {
                    Spacer(Modifier.weight(1f))
                    val foldLabel = stringResource(R.string.reader_chorus_fold)
                    Box(
                        modifier = Modifier
                            .size(48.dp)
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
                                .size(36.dp)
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
            Spacer(Modifier.height(6.dp))
            LyricLines(lines = lines, text = text, centered = centered)
        }
    }
}

/**
 * A repeat of the chorus, folded: "⟳ Chorus · first line… ⌄" in a
 * 54 dp pill. Tapping it opens the chorus in place.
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
    val style = LocalAppStyle.current
    val pillShape = RoundedCornerShape(27.dp)
    val foldedLabel = stringResource(R.string.reader_chorus_folded)
    val showLabel = stringResource(R.string.reader_chorus_show)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .height(IntrinsicSize.Min)
            .applyGlassOrStyleSurface(
                style = style,
                shape = pillShape,
                fillColor = look.fillColor,
                borderWidth = look.borderWidth,
                borderColor = look.borderColor,
                cornerRadiusForClay = 27.dp,
            )
            .clip(pillShape)
            .clickable(role = Role.Button, onClickLabel = showLabel, onClick = onExpand)
            .clearAndSetSemantics {
                contentDescription = foldedLabel
                role = Role.Button
                onClick(label = showLabel) { onExpand(); true }
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .width(5.dp)
                .fillMaxHeight()
                .background(look.bar),
        )
        Spacer(Modifier.width(18.dp))
        ChorusLabel(label, accentColor)
        Spacer(Modifier.width(14.dp))
        Text(
            text = firstLine.trimEnd(',', '.', ';', ':', ' ') + "…",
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
