package com.kukilabu.ui.share

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kukilabu.app.R
import com.kukilabu.ui.components.StyledDialogSurface
import com.kukilabu.ui.components.StyledSegmentedTrack
import com.kukilabu.ui.components.StyledValuePill
import com.kukilabu.ui.theme.LocalAppIcons
import com.kukilabu.ui.theme.LocalAppStyle
import com.kukilabu.ui.theme.SurfaceKind
import com.kukilabu.ui.theme.styleCardShape

data class SelectableLyricLine(
    val id: Int,
    val sectionLabel: String,
    val text: String,
)

private enum class ShareStudioStep { SELECT_LINES, PREVIEW_CARD }

const val MAX_SPOTIFY_SHARE_LINES = 5

/**
 * Spotify-style 2-step Lyrics Share Studio:
 * - Step 1: Tap 1 to 5 individual lyric lines (live counter `X / 5 lines`).
 * - Step 2: Live Card Preview + Visual Design Thumbnail Swatches (6 styles) + Aspect Ratio + Share/Copy.
 */
@Composable
fun SpotifyLyricShareDialog(
    hymnTitle: String,
    hymnNumber: Int,
    bookTitle: String?,
    allLines: List<SelectableLyricLine>,
    initialSelectedIds: List<Int>,
    startAtPreview: Boolean,
    onDismiss: () -> Unit,
    onShareImage: (selectedText: String, sectionMeta: String, style: LyricCardStyle, aspect: LyricCardAspect) -> Unit,
    onCopyText: (selectedText: String) -> Unit,
    onShareText: (selectedText: String) -> Unit,
) {
    val style = LocalAppStyle.current
    val icons = LocalAppIcons.current
    var step by remember {
        mutableStateOf(
            if (startAtPreview && initialSelectedIds.isNotEmpty()) ShareStudioStep.PREVIEW_CARD
            else ShareStudioStep.SELECT_LINES,
        )
    }
    var selectedIds by remember {
        mutableStateOf(initialSelectedIds.take(MAX_SPOTIFY_SHARE_LINES))
    }
    var cardStyle by remember { mutableStateOf(LyricCardStyle.MIDNIGHT) }
    var cardAspect by remember { mutableStateOf(LyricCardAspect.STORY) }

    val selectedLines = remember(allLines, selectedIds) {
        allLines.filter { it.id in selectedIds }
    }
    val selectedText = remember(selectedLines) {
        selectedLines.joinToString("\n") { it.text }
    }
    val sectionMeta = remember(selectedLines) {
        selectedLines.map { it.sectionLabel }.distinct().take(2).joinToString(" & ")
    }
    val footerMeta = remember(bookTitle, hymnNumber, sectionMeta) {
        listOfNotNull(bookTitle, "#$hymnNumber", sectionMeta.takeIf { it.isNotBlank() }, "Kuki Labu")
            .joinToString(" · ")
    }
    val btnShape = when (style.surfaceKind) {
        SurfaceKind.SWISS_GRID -> RoundedCornerShape(4.dp)
        SurfaceKind.BRUTAL -> RoundedCornerShape(6.dp)
        SurfaceKind.CYBER_CUT -> CutCornerShape(8.dp)
        else -> RoundedCornerShape(50)
    }

    StyledDialogSurface(onDismissRequest = onDismiss) {
        if (step == ShareStudioStep.SELECT_LINES) {
            // ── STEP 1: TAP TO SELECT 1–5 INDIVIDUAL LYRIC LINES ──
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.reader_share_section),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "Tap 1–$MAX_SPOTIFY_SHARE_LINES lines to include on your card",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(8.dp))
                StyledValuePill("${selectedIds.size}/$MAX_SPOTIFY_SHARE_LINES")
            }

            Spacer(Modifier.height(10.dp))

            val maxReached = selectedIds.size >= MAX_SPOTIFY_SHARE_LINES
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 310.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                var lastSection = ""
                allLines.forEach { line ->
                    if (line.sectionLabel != lastSection) {
                        lastSection = line.sectionLabel
                        Text(
                            text = line.sectionLabel.uppercase(),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 6.dp, bottom = 2.dp, start = 2.dp),
                        )
                    }
                    val isSelected = line.id in selectedIds
                    val rowShape = styleCardShape(style, 12.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(rowShape)
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                else style.cardBg,
                            )
                            .border(
                                width = if (isSelected) 1.5.dp else 0.75.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else style.cardBorder,
                                shape = rowShape,
                            )
                            .alpha(if (!isSelected && maxReached) 0.45f else 1f)
                            .clickable {
                                selectedIds = if (isSelected) {
                                    selectedIds - line.id
                                } else if (selectedIds.size < MAX_SPOTIFY_SHARE_LINES) {
                                    selectedIds + line.id
                                } else {
                                    selectedIds
                                }
                            }
                            .padding(horizontal = 11.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = line.text,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        if (isSelected) {
                            Spacer(Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = icons.check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(13.dp),
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (selectedIds.isNotEmpty()) {
                    TextButton(
                        onClick = { selectedIds = emptyList() },
                        modifier = Modifier.height(44.dp),
                    ) {
                        Text("Clear", fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                }
                Button(
                    onClick = { step = ShareStudioStep.PREVIEW_CARD },
                    enabled = selectedIds.isNotEmpty(),
                    shape = btnShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = style.pillActiveBg,
                        contentColor = style.pillActiveText,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp),
                ) {
                    Text(
                        text = "Continue to Card (${selectedIds.size})",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        } else {
            // ── STEP 2: LIVE CARD PREVIEW + VISUAL DESIGN SWATCHES ──
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val pillShape = RoundedCornerShape(50)
                Row(
                    modifier = Modifier
                        .clip(pillShape)
                        .background(style.pillInactiveBg)
                        .border(1.dp, style.cardBorder, pillShape)
                        .clickable { step = ShareStudioStep.SELECT_LINES }
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = icons.arrowBack,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Edit Lines (${selectedIds.size})",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                    )
                }
                Text(
                    text = "Preview Card",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            Spacer(Modifier.height(10.dp))

            // Live Rendered Share Card Preview
            LiveShareCardPreview(
                lyricLines = selectedText,
                hymnTitle = hymnTitle,
                footerMeta = footerMeta,
                cardStyle = cardStyle,
                aspect = cardAspect,
            )

            Spacer(Modifier.height(10.dp))

            // Visual Design Thumbnail Swatches (Horizontal Strip — NO plain text chips!)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LyricCardStyle.entries.forEach { st ->
                    val isPicked = cardStyle == st
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(64.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { cardStyle = st }
                            .padding(vertical = 2.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 58.dp, height = 44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(st.startColor), Color(st.endColor)),
                                    ),
                                )
                                .border(
                                    width = if (isPicked) 2.2.dp else 1.dp,
                                    color = if (isPicked) MaterialTheme.colorScheme.primary else style.cardBorder,
                                    shape = RoundedCornerShape(10.dp),
                                )
                                .padding(6.dp),
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                                modifier = Modifier.align(Alignment.CenterStart),
                            ) {
                                Box(
                                    Modifier
                                        .width(16.dp)
                                        .height(2.5.dp)
                                        .clip(CircleShape)
                                        .background(Color(st.accentColor)),
                                )
                                Box(
                                    Modifier
                                        .width(34.dp)
                                        .height(3.dp)
                                        .clip(CircleShape)
                                        .background(Color(st.textColor).copy(alpha = 0.85f)),
                                )
                                Box(
                                    Modifier
                                        .width(24.dp)
                                        .height(3.dp)
                                        .clip(CircleShape)
                                        .background(Color(st.textColor).copy(alpha = 0.6f)),
                                )
                            }
                            if (isPicked) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = icons.check,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(11.dp),
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = st.label,
                            fontSize = 10.sp,
                            fontWeight = if (isPicked) FontWeight.Bold else FontWeight.Medium,
                            color = if (isPicked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Aspect Ratio Segmented Track
            StyledSegmentedTrack(
                options = LyricCardAspect.entries,
                selected = cardAspect,
                labelOf = { it.shortLabel },
                onSelect = { cardAspect = it },
            )

            Spacer(Modifier.height(12.dp))

            // Primary Share Image Card Button
            Button(
                onClick = { onShareImage(selectedText, sectionMeta, cardStyle, cardAspect) },
                shape = btnShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = style.pillActiveBg,
                    contentColor = style.pillActiveText,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
            ) {
                Text(
                    text = stringResource(R.string.reader_share_image_card),
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
            }

            Spacer(Modifier.height(8.dp))

            // Clean Non-Truncated Copy Text & Share Text Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = btnShape,
                    color = style.pillInactiveBg,
                    border = BorderStroke(1.dp, style.cardBorder),
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(btnShape)
                        .clickable { onCopyText(selectedText) },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "Copy Text",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                        )
                    }
                }
                Surface(
                    shape = btnShape,
                    color = style.pillInactiveBg,
                    border = BorderStroke(1.dp, style.cardBorder),
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(btnShape)
                        .clickable { onShareText(selectedText) },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "Share Text",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveShareCardPreview(
    lyricLines: String,
    hymnTitle: String,
    footerMeta: String,
    cardStyle: LyricCardStyle,
    aspect: LyricCardAspect,
) {
    val previewHeight = when (aspect) {
        LyricCardAspect.STORY -> 210.dp
        LyricCardAspect.PORTRAIT -> 185.dp
        LyricCardAspect.SQUARE -> 165.dp
    }
    val cardShape = RoundedCornerShape(16.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(previewHeight)
            .clip(cardShape)
            .background(
                Brush.linearGradient(
                    listOf(Color(cardStyle.startColor), Color(cardStyle.endColor)),
                ),
            )
            .border(1.dp, Color(cardStyle.accentColor).copy(alpha = 0.35f), cardShape)
            .padding(16.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                modifier = Modifier
                    .width(28.dp)
                    .height(3.dp)
                    .clip(CircleShape)
                    .background(Color(cardStyle.accentColor)),
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = lyricLines,
                fontSize = if (lyricLines.length > 150) 12.5.sp else 14.5.sp,
                lineHeight = if (lyricLines.length > 150) 17.sp else 20.sp,
                fontWeight = FontWeight.Bold,
                color = Color(cardStyle.textColor),
                maxLines = 6,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            Spacer(Modifier.height(10.dp))
            Column {
                Text(
                    text = hymnTitle,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(cardStyle.accentColor),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = footerMeta,
                    fontSize = 10.sp,
                    color = Color(cardStyle.textColor).copy(alpha = 0.78f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
