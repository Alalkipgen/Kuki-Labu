package com.kukilabu.ui.reader

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.kukilabu.domain.LyricsHeaderStyle
import com.kukilabu.ui.components.cappedFontSize
import com.kukilabu.ui.theme.LocalAppIcons
import com.kukilabu.ui.theme.lyricsLineHeight
import com.kukilabu.ui.theme.lyricsSp

/**
 * The top of the lyrics page in the chosen [headerStyle]:
 * - Compact: BOOK with the sol-fa chip at the end of its line, then
 *   the title (the number sits in the top bar);
 * - Roomy: BOOK, the title, then the sol-fa chip on its own line;
 * - Classic: a big number beside BOOK, the title, then the sol-fa chip.
 * The title is read as "2. Title" and reports its bottom edge
 * ([onTitleBottom], px from the header's top) so the top bar knows when
 * it has scrolled away. [solfa] is null when there is none or it is
 * switched off. [showNumber] (focus mode, where the top bar is hidden)
 * puts the number in front of the book: "2 · HOUBUNGLA".
 */
@OptIn(ExperimentalLayoutApi::class)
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
) {
    val align = if (centered) Alignment.CenterHorizontally else Alignment.Start
    val textAlign = if (centered) TextAlign.Center else TextAlign.Start
    val titleSize = (textSizeSp * 1.36f).coerceIn(26f, 42f)
    val book = bookTitle?.takeIf { it.isNotBlank() }?.uppercase()
    // Classic already shows the number big; the other styles add it only when the top bar is hidden.
    val labelNumber = if (showNumber && headerStyle != LyricsHeaderStyle.CLASSIC) number else null

    Column(modifier.fillMaxWidth().padding(top = 2.dp), horizontalAlignment = align) {
        when (headerStyle) {
            LyricsHeaderStyle.COMPACT -> {
                if (book != null || solfa != null || labelNumber != null) {
                    FlowRow(
                        modifier = if (centered) Modifier else Modifier.fillMaxWidth(),
                        // The chip sits at the end of the book's line; on a
                        // narrow screen it wraps below the book.
                        horizontalArrangement = if (centered) {
                            Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally)
                        } else {
                            Arrangement.SpaceBetween
                        },
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        itemVerticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (book != null || labelNumber != null) {
                            BookLabel(
                                book = book,
                                color = metaColor,
                                modifier = Modifier.padding(end = if (centered) 0.dp else 12.dp),
                                number = labelNumber,
                                numberColor = accentColor,
                            )
                        }
                        if (solfa != null) SolfaChip(solfa, large = false, accentColor = accentColor)
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
            LyricsHeaderStyle.COMFORTABLE -> {
                if (book != null || labelNumber != null) {
                    BookLabel(book, metaColor, number = labelNumber, numberColor = accentColor)
                    Spacer(Modifier.height(6.dp))
                }
            }
            LyricsHeaderStyle.CLASSIC -> {
                val bigSize = (textSizeSp * 2.27f).coerceIn(44f, 64f)
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(role = Role.Button, onClick = onNumberClick)
                        .clearAndSetSemantics {
                            contentDescription = numberLabel
                            role = Role.Button
                            onClick { onNumberClick(); true }
                        }
                        .heightIn(min = 48.dp)
                        .padding(end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = number.toString(),
                        fontSize = lyricsSp(bigSize),
                        lineHeight = lyricsLineHeight(1.05f),
                        fontWeight = FontWeight.Bold,
                        color = accentColor,
                        maxLines = 1,
                    )
                    DropMark(accentColor, (bigSize * 0.5f).dp)
                    if (book != null) {
                        Spacer(Modifier.width(6.dp))
                        BookLabel(book, metaColor)
                    }
                }
                Spacer(Modifier.height(2.dp))
            }
        }

        Text(
            text = title,
            fontSize = lyricsSp(titleSize),
            lineHeight = 1.15.em,
            fontWeight = FontWeight.Bold,
            color = textColor,
            textAlign = textAlign,
            modifier = Modifier
                .fillMaxWidth()
                .semantics { text = AnnotatedString("$number. $title") }
                .onGloballyPositioned { onTitleBottom((it.positionInParent().y + it.size.height).toInt()) },
        )

        if (meta.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = meta,
                style = MaterialTheme.typography.bodyMedium,
                color = metaColor,
                textAlign = textAlign,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (headerStyle != LyricsHeaderStyle.COMPACT && solfa != null) {
            Spacer(Modifier.height(12.dp))
            SolfaChip(solfa, large = true, accentColor = accentColor)
        }
        Spacer(Modifier.height(18.dp))
    }
}

/**
 * "HOUBUNGLA": the book name, small, lightly spaced capitals; with a
 * [number] (focus mode) it leads in [numberColor]: "2 · HOUBUNGLA".
 */
@Composable
private fun BookLabel(
    book: String?,
    color: Color,
    modifier: Modifier = Modifier,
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
            if (book != null) append(book)
        }
    }
    Text(
        text = label,
        fontSize = 13.5.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.2.sp,
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

/**
 * The sol-fa chip ("♪ Doh is C · m"), outlined: 32 dp beside the book in
 * Compact, 34 dp on its own line. Its text grows with the font size only
 * up to the chips' cap, so it never outgrows the book label.
 */
@Composable
private fun SolfaChip(text: String, large: Boolean, accentColor: Color) {
    val icons = LocalAppIcons.current
    val height = if (large) 34.dp else 32.dp
    val shape = RoundedCornerShape(height / 2)
    val fontSize = cappedFontSize(if (large) 13.5.sp else 12.5.sp)
    Row(
        modifier = Modifier
            .heightIn(min = height)
            .clip(shape)
            .border(1.25.dp, accentColor.copy(alpha = 0.25f), shape)
            .padding(horizontal = if (large) 12.dp else 10.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icons.musicNote,
            contentDescription = null,
            tint = accentColor,
            modifier = Modifier.size(if (large) 15.dp else 13.dp),
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = text,
            fontSize = fontSize,
            lineHeight = fontSize * 1.2f,
            fontWeight = FontWeight.SemiBold,
            color = accentColor,
            maxLines = 1,
        )
    }
}
