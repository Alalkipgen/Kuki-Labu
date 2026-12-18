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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.kukilabu.domain.LyricsHeaderStyle
import com.kukilabu.ui.components.cappedFontSize
import com.kukilabu.ui.theme.LocalAppIcons
import com.kukilabu.ui.theme.LocalAppStyle
import com.kukilabu.ui.theme.applyGlassOrStyleSurface
import com.kukilabu.ui.theme.lyricsSp
import com.kukilabu.ui.theme.styleCardShape
import kotlin.math.roundToInt

/**
 * The Card header's fill and border on a page the theme doesn't paint
 * (Night, a tint, a dark layout, Manuscript): the setlist card's colours.
 */
@Immutable
internal data class PageCardColors(val fill: Color, val border: Color)

/**
 * The top of the lyrics page in the chosen [headerStyle] (D-164):
 * - Compact (the default): the number in a small chip (a tap opens the
 *   keypad) with "Houbungla · ♪ Doh is C" beside it, then the title
 *   across the full width;
 * - Card: BOOK, the title and the sol-fa tag in a card (the number sits
 *   in the top bar);
 * - Classic: centred, a big number between two hairlines, BOOK · ♪ key,
 *   the title and a small ornament.
 * The title is always larger than the lyrics, is read as "2. Title" and
 * reports its bottom edge ([onTitleBottom], px from the header's top) so
 * the top bar knows when it has scrolled away. [solfa] is null when there
 * is none or it is switched off. [showNumber] (focus mode, where the top
 * bar is hidden) puts the number in front of the Card's book:
 * "2 · HOUBUNGLA"; Compact and Classic already show it. [pageCard] is
 * null on the theme's own page, where the chip, card and tag take the
 * theme's look (Neo Brutal's yellow, its hard shadow).
 */
@Composable
internal fun ReaderHeader(
    headerStyle: LyricsHeaderStyle,
    number: Int,
    bookTitle: String?,
    title: String,
    meta: String,
    solfa: String?,
    textSizeSp: Float,
    centered: Boolean,
    textColor: Color,
    accentColor: Color,
    metaColor: Color,
    numberLabel: String,
    onNumberClick: () -> Unit,
    onTitleBottom: (Int) -> Unit,
    modifier: Modifier = Modifier,
    showNumber: Boolean = false,
    pageCard: PageCardColors? = null,
) {
    val book = bookTitle?.takeIf { it.isNotBlank() }
    val reportTitleBottom by rememberUpdatedState(onTitleBottom)
    val titleBottom = remember { TitleBottom { reportTitleBottom(it) } }
    val looks = HeaderLooks(
        text = textColor,
        accent = accentColor,
        meta = metaColor,
        onDark = textColor.luminance() > 0.5f,
        themePage = pageCard == null,
    )
    val headerModifier = modifier
        .fillMaxWidth()
        .onGloballyPositioned { titleBottom.header = it; titleBottom.update() }
    val titleModifier = Modifier
        .fillMaxWidth()
        .semantics { text = AnnotatedString("$number. $title") }
        .onGloballyPositioned { titleBottom.title = it; titleBottom.update() }

    when (headerStyle) {
        LyricsHeaderStyle.COMPACT -> CompactHeader(
            number, book, title, meta, solfa, textSizeSp, centered, looks,
            numberLabel, onNumberClick, headerModifier, titleModifier,
        )
        LyricsHeaderStyle.COMFORTABLE -> CardHeader(
            number.takeIf { showNumber }, book, title, meta, solfa, textSizeSp, centered, looks,
            pageCard, headerModifier, titleModifier,
        )
        LyricsHeaderStyle.CLASSIC -> ClassicHeader(
            number, book, title, meta, solfa, textSizeSp, looks,
            numberLabel, onNumberClick, headerModifier, titleModifier,
        )
    }
}

/** The page's colours as the header uses them. */
private class HeaderLooks(
    val text: Color,
    val accent: Color,
    val meta: Color,
    /** Light text on a dark page: the accent tints are a little stronger. */
    val onDark: Boolean,
    /** On the theme's own page, so the theme's chip and card look apply. */
    val themePage: Boolean,
)

/** Reports the title's bottom edge in px from the header's top, wherever the title sits inside it. */
private class TitleBottom(private val report: (Int) -> Unit) {
    var header: LayoutCoordinates? = null
    var title: LayoutCoordinates? = null

    fun update() {
        val h = header ?: return
        val t = title ?: return
        if (!h.isAttached || !t.isAttached) return
        report((h.localPositionOf(t, Offset.Zero).y + t.size.height).roundToInt())
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CompactHeader(
    number: Int,
    book: String?,
    title: String,
    meta: String,
    solfa: String?,
    textSizeSp: Float,
    centered: Boolean,
    looks: HeaderLooks,
    numberLabel: String,
    onNumberClick: () -> Unit,
    modifier: Modifier,
    titleModifier: Modifier,
) {
    val style = LocalAppStyle.current
    val brutal = looks.themePage && style.brutalShadow != null
    val titleSp = (textSizeSp * 1.15f).coerceAtMost(42f)
    val textAlign = if (centered) TextAlign.Center else TextAlign.Start
    Column(
        modifier.padding(bottom = 18.dp),
        horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
    ) {
        // The number chip, then "Houbungla · ♪ Doh is C"; on a narrow
        // screen the book and the key wrap under the chip.
        FlowRow(
            horizontalArrangement = if (centered) Arrangement.Center else Arrangement.Start,
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            val shape = if (brutal) RoundedCornerShape(8.dp) else styleCardShape(style, 12.dp)
            val ink = if (brutal) style.navActiveTint else looks.accent
            Row(
                modifier = Modifier
                    .padding(end = if (book != null || solfa != null) 12.dp else 0.dp)
                    .minimumInteractiveComponentSize()
                    .clip(shape)
                    .background(if (brutal) style.navActiveBg else looks.accent.copy(alpha = if (looks.onDark) 0.20f else 0.12f))
                    .then(if (brutal) Modifier.border(2.dp, style.cardBorder, shape) else Modifier)
                    .clickable(role = Role.Button, onClick = onNumberClick)
                    .clearAndSetSemantics {
                        contentDescription = numberLabel
                        role = Role.Button
                        onClick { onNumberClick(); true }
                    }
                    .heightIn(min = 44.dp)
                    .padding(start = 12.dp, end = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = number.toString(),
                    fontSize = lyricsSp(titleSp.coerceAtMost(26f)),
                    lineHeight = 1.em,
                    fontWeight = FontWeight.Bold,
                    color = ink,
                    maxLines = 1,
                )
                DropMark(ink.copy(alpha = 0.6f), 20.dp)
            }
            val size = cappedFontSize(13.5.sp)
            if (book != null) {
                Text(
                    text = book,
                    fontSize = size,
                    fontWeight = FontWeight.Medium,
                    color = looks.meta,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (solfa != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (book != null) {
                        Text("·", fontSize = size, color = looks.meta.copy(alpha = 0.6f), maxLines = 1, modifier = Modifier.padding(horizontal = 7.dp))
                    }
                    KeyLabel(solfa, looks.accent, size, iconSize = 14.5.dp, gap = 3.dp)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Title(title, lyricsSp(titleSp), 1.2.em, looks.text, textAlign, titleModifier)
        MetaLine(meta, looks.meta, textAlign)
    }
}

@Composable
private fun CardHeader(
    number: Int?,
    book: String?,
    title: String,
    meta: String,
    solfa: String?,
    textSizeSp: Float,
    centered: Boolean,
    looks: HeaderLooks,
    pageCard: PageCardColors?,
    modifier: Modifier,
    titleModifier: Modifier,
) {
    val style = LocalAppStyle.current
    val brutal = looks.themePage && style.brutalShadow != null
    val shape = styleCardShape(style, style.cardRadius)
    val textAlign = if (centered) TextAlign.Center else TextAlign.Start
    Box(modifier.padding(bottom = 22.dp)) {
        // Neo Brutal's hard offset shadow, as its other cards have.
        if (brutal) {
            Box(
                Modifier
                    .matchParentSize()
                    .offset(x = 3.5.dp, y = 3.5.dp)
                    .clip(shape)
                    .background(style.brutalShadow!!),
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (pageCard == null) {
                        Modifier.applyGlassOrStyleSurface(style = style, shape = shape)
                    } else {
                        Modifier
                            .clip(shape)
                            .background(pageCard.fill)
                            .border(1.dp, pageCard.border, shape)
                    },
                )
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
        ) {
            if (book != null || number != null) {
                BookCaps(book, looks.meta, textAlign, number = number, numberColor = looks.accent)
                Spacer(Modifier.height(6.dp))
            }
            Title(title, lyricsSp((textSizeSp * 1.26f).coerceAtMost(42f)), 1.2.em, looks.text, textAlign, titleModifier)
            MetaLine(meta, looks.meta, textAlign)
            if (solfa != null) {
                Spacer(Modifier.height(10.dp))
                val tagShape = RoundedCornerShape(if (brutal) 6.dp else 9.dp)
                Row(
                    modifier = Modifier
                        .heightIn(min = 30.dp)
                        .clip(tagShape)
                        .background(if (brutal) style.navActiveBg else looks.accent.copy(alpha = if (looks.onDark) 0.18f else 0.10f))
                        .then(if (brutal) Modifier.border(2.dp, style.cardBorder, tagShape) else Modifier)
                        .padding(horizontal = 11.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    KeyLabel(solfa, if (brutal) style.navActiveTint else looks.accent, cappedFontSize(13.5.sp))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ClassicHeader(
    number: Int,
    book: String?,
    title: String,
    meta: String,
    solfa: String?,
    textSizeSp: Float,
    looks: HeaderLooks,
    numberLabel: String,
    onNumberClick: () -> Unit,
    modifier: Modifier,
    titleModifier: Modifier,
) {
    val hairline = looks.accent.copy(alpha = 0.35f)
    Column(modifier.padding(bottom = 22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        // ── 2▾ ── : the hairlines give way to a long number at a large size.
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Hairline(hairline, 34.dp, Modifier.weight(1f, fill = false))
            Spacer(Modifier.width(14.dp))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(role = Role.Button, onClick = onNumberClick)
                    .clearAndSetSemantics {
                        contentDescription = numberLabel
                        role = Role.Button
                        onClick { onNumberClick(); true }
                    }
                    .heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // As wide as the ▾ after it, so the number itself is centred.
                Spacer(Modifier.width(19.dp))
                Text(
                    text = number.toString(),
                    fontSize = lyricsSp((textSizeSp * 2.6f).coerceIn(46f, 72f)),
                    lineHeight = 1.05.em,
                    fontWeight = FontWeight.Bold,
                    color = looks.accent,
                    maxLines = 1,
                )
                Box(Modifier.padding(start = 3.dp)) { DropMark(looks.accent.copy(alpha = 0.55f), 16.dp) }
            }
            Spacer(Modifier.width(14.dp))
            Hairline(hairline, 34.dp, Modifier.weight(1f, fill = false))
        }
        if (book != null || solfa != null) {
            Spacer(Modifier.height(2.dp))
            FlowRow(
                horizontalArrangement = Arrangement.Center,
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                if (book != null) BookCaps(book, looks.meta, TextAlign.Center)
                if (solfa != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (book != null) {
                            Text("·", fontSize = 14.sp, color = looks.meta.copy(alpha = 0.6f), maxLines = 1, modifier = Modifier.padding(horizontal = 8.dp))
                        }
                        KeyLabel(solfa, looks.accent, cappedFontSize(13.5.sp))
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Title(title, lyricsSp((textSizeSp * 1.2f).coerceAtMost(42f)), 1.22.em, looks.text, TextAlign.Center, titleModifier)
        MetaLine(meta, looks.meta, TextAlign.Center)
        Spacer(Modifier.height(14.dp))
        // ─ ◆ ─
        Row(verticalAlignment = Alignment.CenterVertically) {
            Hairline(looks.accent.copy(alpha = 0.3f), 26.dp)
            Spacer(Modifier.width(8.dp))
            Box(Modifier.size(6.dp).rotate(45f).background(looks.accent.copy(alpha = 0.45f)))
            Spacer(Modifier.width(8.dp))
            Hairline(looks.accent.copy(alpha = 0.3f), 26.dp)
        }
    }
}

@Composable
private fun Title(text: String, size: TextUnit, lineHeight: TextUnit, color: Color, align: TextAlign, modifier: Modifier) {
    Text(
        text = text,
        fontSize = size,
        lineHeight = lineHeight,
        fontWeight = FontWeight.Bold,
        color = color,
        textAlign = align,
        modifier = modifier,
    )
}

/** The tune, meter and scripture under the title, when the hymn has them. */
@Composable
private fun MetaLine(meta: String, color: Color, align: TextAlign) {
    if (meta.isEmpty()) return
    Spacer(Modifier.height(6.dp))
    Text(
        text = meta,
        style = MaterialTheme.typography.bodyMedium,
        color = color,
        textAlign = align,
        modifier = Modifier.fillMaxWidth(),
    )
}

/**
 * "HOUBUNGLA": the book name, small, lightly spaced capitals; with a
 * [number] (focus mode) it leads in [numberColor]: "2 · HOUBUNGLA".
 */
@Composable
private fun BookCaps(
    book: String?,
    color: Color,
    align: TextAlign,
    number: Int? = null,
    numberColor: Color = color,
) {
    val label = remember(book, number, numberColor) {
        buildAnnotatedString {
            if (number != null) {
                withStyle(SpanStyle(color = numberColor, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.sp)) {
                    append(number.toString())
                }
                if (book != null) append(" · ")
            }
            if (book != null) append(book.uppercase())
        }
    }
    Text(
        text = label,
        fontSize = cappedFontSize(12.sp),
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 1.3.sp,
        color = color,
        textAlign = align,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

/** "♪ Doh is C · m" in [color]. */
@Composable
private fun KeyLabel(solfa: String, color: Color, size: TextUnit, iconSize: Dp = 15.dp, gap: Dp = 4.dp) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = LocalAppIcons.current.musicNote,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(iconSize),
        )
        Spacer(Modifier.width(gap))
        Text(
            text = solfa,
            fontSize = size,
            lineHeight = size * 1.2f,
            fontWeight = FontWeight.SemiBold,
            color = color,
            maxLines = 1,
        )
    }
}

/** A short rounded rule in [color], [width] wide (less where [modifier] gives it less room). */
@Composable
private fun Hairline(color: Color, width: Dp, modifier: Modifier = Modifier) {
    Box(
        modifier
            .width(width)
            .height(1.5.dp)
            .clip(RoundedCornerShape(1.dp))
            .background(color),
    )
}
