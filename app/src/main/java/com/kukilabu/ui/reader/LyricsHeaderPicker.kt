package com.kukilabu.ui.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kukilabu.app.R
import com.kukilabu.domain.LyricsHeaderStyle
import com.kukilabu.ui.theme.AppType
import com.kukilabu.ui.theme.LocalAppStyle
import com.kukilabu.ui.theme.styleCardShape
import com.kukilabu.ui.components.rememberAppHaptics
import com.kukilabu.ui.components.sheetTileSurface

/** The name and caption of a lyrics header style ("Compact", "Default"). */
@Composable
internal fun headerStyleName(style: LyricsHeaderStyle): String = stringResource(
    when (style) {
        LyricsHeaderStyle.COMPACT -> R.string.header_compact
        LyricsHeaderStyle.COMFORTABLE -> R.string.header_comfortable
        LyricsHeaderStyle.CLASSIC -> R.string.header_classic
    },
)

@Composable
private fun headerStyleCaption(style: LyricsHeaderStyle): String = stringResource(
    when (style) {
        LyricsHeaderStyle.COMPACT -> R.string.header_default
        LyricsHeaderStyle.COMFORTABLE -> R.string.header_roomier
        LyricsHeaderStyle.CLASSIC -> R.string.header_big_number
    },
)

/**
 * The three lyrics header cards (Compact · Roomy · Classic), each
 * with a sketch of the top of the lyrics page. Shared by the lyrics
 * page's Aa sheet and the Customizer, which edit the same setting.
 * [inSheet] gives the cards the Aa sheet's tile look (D-162); the
 * Customizer keeps its own.
 */
@Composable
fun LyricsHeaderPicker(
    selected: LyricsHeaderStyle,
    onSelect: (LyricsHeaderStyle) -> Unit,
    modifier: Modifier = Modifier,
    inSheet: Boolean = false,
) {
    val haptics = rememberAppHaptics()
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        LyricsHeaderStyle.entries.forEach { option ->
            HeaderStyleCard(
                option = option,
                selected = option == selected,
                inSheet = inSheet,
                onClick = {
                    if (option != selected) haptics.segment()
                    onSelect(option)
                },
            )
        }
    }
}

@Composable
private fun RowScope.HeaderStyleCard(
    option: LyricsHeaderStyle,
    selected: Boolean,
    inSheet: Boolean,
    onClick: () -> Unit,
) {
    val style = LocalAppStyle.current
    val primary = MaterialTheme.colorScheme.primary
    val shape = styleCardShape(style, 18.dp)
    Column(
        modifier = Modifier
            .weight(1f)
            .then(
                if (inSheet) {
                    Modifier.sheetTileSurface(style, shape, selected)
                } else {
                    Modifier
                        .clip(shape)
                        .background(if (selected) primary.copy(alpha = 0.07f) else style.cardBg)
                        .border(if (selected) 2.dp else 1.dp, if (selected) primary else style.cardBorder, shape)
                },
            )
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        HeaderSketch(option, Modifier.fillMaxWidth().height(84.dp))
        Spacer(Modifier.height(6.dp))
        BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            // The names fit a 100 dp card on a 360 dp phone; the captions
            // may take two lines at large font sizes rather than be cut.
            val narrow = maxWidth < 96.dp
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                // At large font sizes the name shrinks to fit the card
                // rather than being cut ("Com…").
                Text(
                    text = headerStyleName(option),
                    style = AppType.label,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    softWrap = false,
                    autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = if (narrow) 12.5.sp else 14.sp),
                )
                Text(
                    text = headerStyleCaption(option),
                    style = AppType.caption,
                    fontSize = if (narrow) 11.sp else 12.sp,
                    lineHeight = if (narrow) 13.sp else 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                )
            }
        }
    }
}

/** A sketch of the top of the lyrics page in [option]'s layout; decorative, so TalkBack skips it. */
@Composable
private fun HeaderSketch(option: LyricsHeaderStyle, modifier: Modifier) {
    val style = LocalAppStyle.current
    val primary = MaterialTheme.colorScheme.primary
    val ink = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.82f)
    val faint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.32f)
    val chip = primary.copy(alpha = 0.22f)
    val paper = if (style.isDark) Color.White.copy(alpha = 0.06f) else Color.White.copy(alpha = 0.78f)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(paper)
            .padding(horizontal = 8.dp, vertical = 7.dp)
            .clearAndSetSemantics { },
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        // The top bar: back, the number in the middle (not in Classic), Aa and more.
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Dot(faint)
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                if (option != LyricsHeaderStyle.CLASSIC) {
                    Text("2", fontSize = 10.sp, lineHeight = 10.sp, fontWeight = FontWeight.SemiBold, color = primary)
                }
            }
            Dot(faint)
            Spacer(Modifier.width(3.dp))
            Dot(faint)
        }
        when (option) {
            LyricsHeaderStyle.COMPACT -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Bar(faint, 14.dp, 3.dp)
                    Spacer(Modifier.width(4.dp))
                    Bar(chip, 16.dp, 6.dp)
                }
                Bar(ink, null, 4.dp, 0.8f)
                Bar(ink, null, 4.dp, 0.55f)
                Bar(faint, null, 2.5.dp, 0.9f)
                Bar(faint, null, 2.5.dp, 0.75f)
                Bar(faint, null, 2.5.dp, 0.85f)
            }
            LyricsHeaderStyle.COMFORTABLE -> {
                Bar(faint, 14.dp, 3.dp)
                Bar(ink, null, 4.dp, 0.8f)
                Bar(ink, null, 4.dp, 0.55f)
                Bar(chip, 20.dp, 6.dp)
                Bar(faint, null, 2.5.dp, 0.9f)
                Bar(faint, null, 2.5.dp, 0.75f)
            }
            LyricsHeaderStyle.CLASSIC -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("2", fontSize = 15.sp, lineHeight = 15.sp, fontWeight = FontWeight.SemiBold, color = primary)
                    Spacer(Modifier.width(4.dp))
                    Bar(faint, 12.dp, 3.dp)
                }
                Bar(ink, null, 4.dp, 0.8f)
                Bar(ink, null, 4.dp, 0.55f)
                Bar(chip, 20.dp, 6.dp)
                Bar(faint, null, 2.5.dp, 0.9f)
            }
        }
    }
}

@Composable
private fun Dot(color: Color) {
    Box(Modifier.size(6.dp).clip(CircleShape).background(color))
}

/** A rounded bar: [width] wide, or [fraction] of the row when [width] is null. */
@Composable
private fun Bar(color: Color, width: Dp?, height: Dp, fraction: Float = 1f) {
    Box(
        modifier = Modifier
            .then(if (width != null) Modifier.width(width) else Modifier.fillMaxWidth(fraction))
            .height(height)
            .clip(RoundedCornerShape(50))
            .background(color),
    )
}
