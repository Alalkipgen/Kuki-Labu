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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kukilabu.app.R
import com.kukilabu.domain.LyricsHeaderStyle
import com.kukilabu.ui.theme.AppType
import com.kukilabu.ui.theme.LocalAppStyle
import com.kukilabu.ui.theme.styleCardShape
import com.kukilabu.ui.components.cappedFontSize
import com.kukilabu.ui.components.rememberAppHaptics
import com.kukilabu.ui.components.sheetTileSurface

/** The name of a lyrics header style ("Compact", "Card", "Classic"). */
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
        LyricsHeaderStyle.COMPACT -> R.string.header_number_chip
        LyricsHeaderStyle.COMFORTABLE -> R.string.header_title_card
        LyricsHeaderStyle.CLASSIC -> R.string.header_big_number
    },
)

/**
 * The three lyrics header cards (Compact · Card · Classic), each with a
 * sketch of the top of the lyrics page and Compact marked "Default"
 * (D-164). Shared by the lyrics page's Aa sheet and the Customizer, which
 * edit the same setting.
 */
@Composable
fun LyricsHeaderPicker(
    selected: LyricsHeaderStyle,
    onSelect: (LyricsHeaderStyle) -> Unit,
    modifier: Modifier = Modifier,
    inSheet: Boolean = false,
) {
    LyricsSketchPicker(
        options = LyricsHeaderStyle.entries,
        selected = selected,
        default = LyricsHeaderStyle.COMPACT,
        onSelect = onSelect,
        modifier = modifier,
        inSheet = inSheet,
        name = { headerStyleName(it) },
        caption = { headerStyleCaption(it) },
        sketch = { option, sketchModifier -> HeaderSketch(option, sketchModifier) },
    )
}

/**
 * A row of sketch cards, one per option, with [default] marked "Default":
 * the lyrics header, verse and chorus pickers (the Aa sheet and the
 * Customizer). [inSheet] gives the cards the Aa sheet's tile look;
 * the Customizer keeps its own.
 */
@Composable
internal fun <T> LyricsSketchPicker(
    options: List<T>,
    selected: T,
    default: T,
    onSelect: (T) -> Unit,
    modifier: Modifier,
    inSheet: Boolean,
    name: @Composable (T) -> String,
    caption: @Composable (T) -> String,
    sketch: @Composable (T, Modifier) -> Unit,
) {
    val haptics = rememberAppHaptics()
    // The top padding leaves room for the "Default" badge on the default card's top edge.
    Row(modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        options.forEach { option ->
            SketchCard(
                name = name(option),
                caption = caption(option),
                selected = option == selected,
                inSheet = inSheet,
                isDefault = option == default,
                onClick = {
                    if (option != selected) haptics.segment()
                    onSelect(option)
                },
                sketch = { sketch(option, it) },
            )
        }
    }
}

@Composable
private fun RowScope.SketchCard(
    name: String,
    caption: String,
    selected: Boolean,
    inSheet: Boolean,
    isDefault: Boolean,
    onClick: () -> Unit,
    sketch: @Composable (Modifier) -> Unit,
) {
    val style = LocalAppStyle.current
    val primary = MaterialTheme.colorScheme.primary
    val shape = styleCardShape(style, 18.dp)
    // The badge sits outside the card, so the card says it: "Compact, Number chip, Default".
    val defaultLabel = stringResource(R.string.header_default)
    Box(Modifier.weight(1f)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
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
                .then(if (isDefault) Modifier.semantics { contentDescription = "$name, $caption, $defaultLabel" } else Modifier)
                .padding(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            sketch(Modifier.fillMaxWidth().height(92.dp))
            Spacer(Modifier.height(6.dp))
            BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                // The names fit a 100 dp card on a 360 dp phone; the captions
                // may take two lines at large font sizes rather than be cut.
                val narrow = maxWidth < 96.dp
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    // At large font sizes the name shrinks to fit the card
                    // rather than being cut ("Com…").
                    Text(
                        text = name,
                        style = AppType.label,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false,
                        autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = if (narrow) 12.5.sp else 14.sp),
                    )
                    Text(
                        text = caption,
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
        if (isDefault) DefaultBadge(Modifier.align(Alignment.TopCenter).offset(y = (-8).dp))
    }
}

/** "Default", a small pill on the default card's top edge (Neo Brutal: its yellow, outlined). */
@Composable
private fun DefaultBadge(modifier: Modifier) {
    val style = LocalAppStyle.current
    val brutal = style.brutalShadow != null
    val shape = RoundedCornerShape(50)
    Text(
        text = stringResource(R.string.header_default),
        fontSize = cappedFontSize(10.5.sp),
        lineHeight = 12.sp,
        fontWeight = FontWeight.SemiBold,
        color = if (brutal) style.navActiveTint else MaterialTheme.colorScheme.onPrimary,
        maxLines = 1,
        modifier = modifier
            .clip(shape)
            .background(if (brutal) style.navActiveBg else MaterialTheme.colorScheme.primary)
            .then(if (brutal) Modifier.border(1.5.dp, style.cardBorder, shape) else Modifier)
            .padding(horizontal = 8.dp, vertical = 2.dp)
            .clearAndSetSemantics { },
    )
}

/** A sketch of the top of the lyrics page in [option]'s layout; decorative, so TalkBack skips it. */
@Composable
private fun HeaderSketch(option: LyricsHeaderStyle, modifier: Modifier) {
    val style = LocalAppStyle.current
    val primary = MaterialTheme.colorScheme.primary
    val ink = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.82f)
    val faint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.32f)
    val tint = primary.copy(alpha = if (style.isDark) 0.30f else 0.20f)
    val brutal = style.brutalShadow != null
    Column(
        modifier = modifier.sketchPaper(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        horizontalAlignment = if (option == LyricsHeaderStyle.CLASSIC) Alignment.CenterHorizontally else Alignment.Start,
    ) {
        // The top bar: back, the number in the middle (Card only), Aa and more.
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Dot(faint)
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                if (option == LyricsHeaderStyle.COMFORTABLE) {
                    SketchNumber(10.sp, FontWeight.SemiBold, primary)
                }
            }
            Dot(faint)
            Spacer(Modifier.width(3.dp))
            Dot(faint)
        }
        when (option) {
            LyricsHeaderStyle.COMPACT -> {
                Spacer(Modifier.height(1.dp))
                // The number chip, then the book and the key.
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val shape = RoundedCornerShape(4.dp)
                    Box(
                        Modifier
                            .clip(shape)
                            .background(if (brutal) style.navActiveBg else tint)
                            .then(if (brutal) Modifier.border(1.25.dp, style.cardBorder, shape) else Modifier)
                            .padding(horizontal = 5.dp),
                    ) {
                        SketchNumber(11.sp, FontWeight.Bold, if (brutal) style.navActiveTint else primary, lineHeight = 14.sp)
                    }
                    Spacer(Modifier.width(4.dp))
                    Bar(faint, 16.dp, 3.dp)
                    Spacer(Modifier.width(3.dp))
                    Bar(primary.copy(alpha = 0.5f), 12.dp, 3.dp)
                }
                Bar(ink, null, 4.5.dp, 0.9f)
                Bar(ink, null, 4.5.dp, 0.55f)
                Spacer(Modifier.height(2.dp))
                Bar(faint, null, 2.5.dp, 0.85f)
                Bar(faint, null, 2.5.dp, 0.7f)
            }
            LyricsHeaderStyle.COMFORTABLE -> {
                // The card: book, title and the sol-fa tag.
                val shape = RoundedCornerShape(7.dp)
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(if (style.isDark) Color.White.copy(alpha = 0.07f) else primary.copy(alpha = 0.06f))
                        .border(1.dp, if (brutal) style.cardBorder else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f), shape)
                        .padding(5.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Bar(faint, 13.dp, 2.5.dp)
                    Bar(ink, null, 4.dp, 0.9f)
                    Bar(ink, null, 4.dp, 0.55f)
                    Bar(tint, 18.dp, 5.dp)
                }
                Spacer(Modifier.height(1.dp))
                Bar(faint, null, 2.5.dp, 0.85f)
            }
            LyricsHeaderStyle.CLASSIC -> {
                // ── 2 ── , book · key, the title and the ornament.
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Bar(primary.copy(alpha = 0.4f), 9.dp, 1.25.dp)
                    Spacer(Modifier.width(4.dp))
                    SketchNumber(17.sp, FontWeight.Bold, primary)
                    Spacer(Modifier.width(4.dp))
                    Bar(primary.copy(alpha = 0.4f), 9.dp, 1.25.dp)
                }
                Bar(faint, 26.dp, 2.5.dp)
                Bar(ink, null, 4.dp, 0.8f)
                Bar(ink, null, 4.dp, 0.5f)
                Box(Modifier.size(4.dp).clip(CircleShape).background(primary.copy(alpha = 0.45f)))
                Bar(faint, null, 2.5.dp, 0.85f)
            }
        }
    }
}

/** A sketch's frame: a pale page in the card; decorative, so TalkBack skips it. */
@Composable
internal fun Modifier.sketchPaper(): Modifier {
    val paper = if (LocalAppStyle.current.isDark) Color.White.copy(alpha = 0.06f) else Color.White.copy(alpha = 0.78f)
    return clip(RoundedCornerShape(12.dp))
        .background(paper)
        .padding(horizontal = 8.dp, vertical = 7.dp)
        .clearAndSetSemantics { }
}

/**
 * The sketch's number ("2"): a fixed size like the rest of the drawing,
 * so a large phone font size does not push the sketch's lines out of its frame.
 */
@Composable
internal fun SketchNumber(
    size: TextUnit,
    weight: FontWeight,
    color: Color,
    lineHeight: TextUnit = size,
    text: String = "2",
    fontFamily: FontFamily? = null,
) {
    with(LocalDensity.current) {
        Text(
            text,
            fontSize = size.value.dp.toSp(),
            lineHeight = lineHeight.value.dp.toSp(),
            fontWeight = weight,
            fontFamily = fontFamily,
            color = color,
            maxLines = 1,
        )
    }
}

@Composable
private fun Dot(color: Color) {
    Box(Modifier.size(6.dp).clip(CircleShape).background(color))
}

/** A rounded bar: [width] wide, or [fraction] of the row when [width] is null. */
@Composable
internal fun Bar(color: Color, width: Dp?, height: Dp, fraction: Float = 1f) {
    Box(
        modifier = Modifier
            .then(if (width != null) Modifier.width(width) else Modifier.fillMaxWidth(fraction))
            .height(height)
            .clip(RoundedCornerShape(50))
            .background(color),
    )
}
