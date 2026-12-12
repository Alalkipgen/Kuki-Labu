package com.kukilabu.ui.share

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.launch

data class SelectableLyricLine(
    val id: Int,
    val sectionLabel: String,
    val text: String,
)

private enum class ShareStudioStep { SELECT_LINES, PREVIEW_CARD }

const val MAX_SPOTIFY_SHARE_LINES = 5

private val SpotifyNavyTop = Color(0xFF0B3558)
private val SpotifyNavyBottom = Color(0xFF051C32)
private val SpotifySelectedText = Color(0xFF0A2E4D)
private val SpotifySheetBg = Color(0xFF141414)
private val SpotifyPillDark = Color(0xFF282828)

/**
 * Full-screen authentic Spotify-style 2-step Lyrics Share Studio:
 * - Step 1 (`Select Lyrics`): Immersive ocean-navy overlay with BIG bold lyric lines;
 *   tapped lines become crisp white rounded cards with dark navy text, bottom white pill `Continue`.
 * - Step 2 (Share Sheet): Dark rounded-top sheet with `HorizontalPager` swipeable Share Card
 *   carousel (adjacent cards peek at the edges), centered `Edit lyrics` pill, 8 visual color
 *   swatches, compact aspect ratio selector, and clean Share Image / Copy / Share Text actions.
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
    var step by remember {
        mutableStateOf(
            if (startAtPreview && initialSelectedIds.isNotEmpty()) ShareStudioStep.PREVIEW_CARD
            else ShareStudioStep.SELECT_LINES,
        )
    }
    var selectedIds by remember {
        mutableStateOf(initialSelectedIds.take(MAX_SPOTIFY_SHARE_LINES))
    }
    var cardAspect by remember { mutableStateOf(LyricCardAspect.STORY) }

    val styles = LyricCardStyle.entries
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { styles.size })
    val activeStyle = styles[pagerState.currentPage.coerceIn(0, styles.lastIndex)]
    val scope = rememberCoroutineScope()

    val selectedLines = remember(allLines, selectedIds) {
        allLines.filter { it.id in selectedIds }
    }
    val selectedText = remember(selectedLines) {
        selectedLines.joinToString("\n") { it.text }
    }
    val sectionMeta = remember(selectedLines) {
        selectedLines.map { it.sectionLabel }.distinct().take(2).joinToString(" & ")
    }
    val subtitleMeta = remember(bookTitle, sectionMeta) {
        listOfNotNull(bookTitle, sectionMeta.takeIf { it.isNotBlank() })
            .joinToString(" · ")
            .ifBlank { "Kuki Labu" }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(SpotifyNavyTop, SpotifyNavyBottom))),
        ) {
            if (step == ShareStudioStep.SELECT_LINES) {
                SpotifySelectLyricsStep(
                    allLines = allLines,
                    selectedIds = selectedIds,
                    onToggleLine = { id ->
                        selectedIds = if (id in selectedIds) {
                            selectedIds - id
                        } else if (selectedIds.size < MAX_SPOTIFY_SHARE_LINES) {
                            selectedIds + id
                        } else {
                            selectedIds
                        }
                    },
                    onClear = { selectedIds = emptyList() },
                    onClose = onDismiss,
                    onContinue = { step = ShareStudioStep.PREVIEW_CARD },
                )
            } else {
                // Dimmed header peek behind the dark Spotify share sheet
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .alpha(0.45f),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "Close",
                                tint = Color.White,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = "Select Lyrics",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                            )
                            Text(
                                text = if (selectedIds.size >= MAX_SPOTIFY_SHARE_LINES) {
                                    "Max lines selected"
                                } else {
                                    "${selectedIds.size} / $MAX_SPOTIFY_SHARE_LINES lines selected"
                                },
                                fontSize = 12.sp,
                                color = Color.White.copy(alpha = 0.78f),
                            )
                        }
                        Spacer(Modifier.width(48.dp))
                    }

                    // Main Dark Spotify Bottom-Sheet Surface
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                        color = SpotifySheetBg,
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .navigationBarsPadding()
                                .padding(top = 10.dp, bottom = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            // Top drag handle bar
                            Box(
                                modifier = Modifier
                                    .width(38.dp)
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.28f)),
                            )

                            Spacer(Modifier.height(14.dp))

                            // Swipeable Spotify Card Carousel (adjacent cards peek at edges!)
                            HorizontalPager(
                                state = pagerState,
                                contentPadding = PaddingValues(horizontal = 32.dp),
                                pageSpacing = 14.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f, fill = false),
                            ) { page ->
                                SpotifyCarouselCard(
                                    hymnTitle = hymnTitle,
                                    hymnNumber = hymnNumber,
                                    subtitleMeta = subtitleMeta,
                                    lyricLines = selectedText,
                                    cardStyle = styles[page],
                                    aspect = cardAspect,
                                )
                            }

                            Spacer(Modifier.height(14.dp))

                            // Centered Spotify-style "Edit lyrics" pill with pencil icon
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = SpotifyPillDark,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { step = ShareStudioStep.SELECT_LINES },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = "Edit lyrics",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                    )
                                }
                            }

                            Spacer(Modifier.height(14.dp))

                            // 8 Visual Color-Gradient Swatch Dots (tap to jump pager)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                styles.forEachIndexed { idx, st ->
                                    val picked = idx == pagerState.currentPage
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                scope.launch { pagerState.animateScrollToPage(idx) }
                                            }
                                            .padding(horizontal = 3.dp, vertical = 2.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(if (picked) 32.dp else 28.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    Brush.linearGradient(
                                                        listOf(Color(st.startColor), Color(st.endColor)),
                                                    ),
                                                )
                                                .border(
                                                    width = if (picked) 2.5.dp else 1.dp,
                                                    color = if (picked) Color.White else Color.White.copy(alpha = 0.25f),
                                                    shape = CircleShape,
                                                ),
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = st.label,
                                            fontSize = 10.sp,
                                            fontWeight = if (picked) FontWeight.Bold else FontWeight.Medium,
                                            color = if (picked) Color.White else Color.White.copy(alpha = 0.55f),
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(12.dp))

                            // Compact Aspect Ratio Segmented Pill (9:16 | 1:1 | 4:5)
                            Row(
                                modifier = Modifier
                                    .padding(horizontal = 20.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(SpotifyPillDark)
                                    .padding(3.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                LyricCardAspect.entries.forEach { aspect ->
                                    val picked = cardAspect == aspect
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(if (picked) Color.White else Color.Transparent)
                                            .clickable { cardAspect = aspect }
                                            .padding(horizontal = 16.dp, vertical = 6.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = aspect.shortLabel,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (picked) Color(0xFF0A0A0A) else Color.White.copy(alpha = 0.78f),
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(16.dp))

                            // Bottom Action Controls: Primary Share Image Card + Copy/Share Text
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Button(
                                    onClick = {
                                        onShareImage(selectedText, sectionMeta, activeStyle, cardAspect)
                                    },
                                    shape = RoundedCornerShape(50),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color.White,
                                        contentColor = Color(0xFF0A0A0A),
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Share,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "Share Image Card",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = SpotifyPillDark,
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(42.dp)
                                            .clip(RoundedCornerShape(50))
                                            .clickable { onCopyText(selectedText) },
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ContentCopy,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = "Copy Text",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = Color.White,
                                            )
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = SpotifyPillDark,
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(42.dp)
                                            .clip(RoundedCornerShape(50))
                                            .clickable { onShareText(selectedText) },
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Share,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = "Share Text",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = Color.White,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpotifySelectLyricsStep(
    allLines: List<SelectableLyricLine>,
    selectedIds: List<Int>,
    onToggleLine: (Int) -> Unit,
    onClear: () -> Unit,
    onClose: () -> Unit,
    onContinue: () -> Unit,
) {
    val maxReached = selectedIds.size >= MAX_SPOTIFY_SHARE_LINES

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Top Spotify Bar: Down-Chevron Close | Centered Title + Subtitle | Clear
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onClose) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Close",
                    tint = Color.White,
                    modifier = Modifier.size(30.dp),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "Select Lyrics",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                )
                Text(
                    text = if (maxReached) {
                        "Max lines selected"
                    } else {
                        "${selectedIds.size} / $MAX_SPOTIFY_SHARE_LINES lines selected"
                    },
                    fontSize = 13.sp,
                    color = Color.White.copy(alpha = 0.78f),
                )
            }
            if (selectedIds.isNotEmpty()) {
                TextButton(onClick = onClear) {
                    Text(
                        text = "Clear",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White.copy(alpha = 0.85f),
                    )
                }
            } else {
                Spacer(Modifier.width(56.dp))
            }
        }

        // Scrollable BIG Bold Lyrics List
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            var lastSection = ""
            allLines.forEach { line ->
                if (line.sectionLabel != lastSection) {
                    lastSection = line.sectionLabel
                    Text(
                        text = line.sectionLabel.uppercase(),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        color = Color(0xFF7DD3FC).copy(alpha = 0.85f),
                        modifier = Modifier.padding(top = 10.dp, bottom = 2.dp, start = 8.dp),
                    )
                }
                val isSelected = line.id in selectedIds
                val pillShape = RoundedCornerShape(16.dp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(pillShape)
                        .background(if (isSelected) Color.White else Color.Transparent)
                        .alpha(if (!isSelected && maxReached) 0.55f else 1f)
                        .clickable { onToggleLine(line.id) }
                        .padding(
                            horizontal = 16.dp,
                            vertical = if (isSelected) 13.dp else 9.dp,
                        ),
                ) {
                    Text(
                        text = line.text,
                        fontSize = 20.sp,
                        lineHeight = 26.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) SpotifySelectedText else Color.White,
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
        }

        // Bottom Centered Pure-White Pill "Continue" Button (matching Spotify 1000071466.jpg)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Button(
                onClick = onContinue,
                enabled = selectedIds.isNotEmpty(),
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = Color(0xFF0A0A0A),
                    disabledContainerColor = Color.White.copy(alpha = 0.25f),
                    disabledContentColor = Color.White.copy(alpha = 0.55f),
                ),
                contentPadding = PaddingValues(horizontal = 42.dp, vertical = 14.dp),
                modifier = Modifier.height(50.dp),
            ) {
                Text(
                    text = "Continue",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun SpotifyCarouselCard(
    hymnTitle: String,
    hymnNumber: Int,
    subtitleMeta: String,
    lyricLines: String,
    cardStyle: LyricCardStyle,
    aspect: LyricCardAspect,
) {
    val cardHeight = when (aspect) {
        LyricCardAspect.STORY -> 295.dp
        LyricCardAspect.PORTRAIT -> 265.dp
        LyricCardAspect.SQUARE -> 240.dp
    }
    val cardShape = RoundedCornerShape(20.dp)
    val textColor = Color(cardStyle.textColor)
    val accentColor = Color(cardStyle.accentColor)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(cardHeight)
            .clip(cardShape)
            .background(
                Brush.linearGradient(
                    listOf(Color(cardStyle.startColor), Color(cardStyle.endColor)),
                ),
            )
            .border(1.dp, accentColor.copy(alpha = 0.28f), cardShape)
            .padding(18.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top Header: Mini Square Hymn Badge + Title + Subtitle (matches Spotify album header)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(accentColor.copy(alpha = 0.22f))
                        .border(1.dp, accentColor.copy(alpha = 0.5f), RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "#$hymnNumber",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        color = textColor,
                        maxLines = 1,
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = hymnTitle,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = subtitleMeta,
                        fontSize = 11.sp,
                        color = textColor.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Center BIG Bold Selected Lyrics
            Text(
                text = lyricLines,
                fontSize = when {
                    lyricLines.length > 180 -> 14.sp
                    lyricLines.length > 110 -> 16.sp
                    else -> 18.sp
                },
                lineHeight = when {
                    lyricLines.length > 180 -> 19.sp
                    lyricLines.length > 110 -> 22.sp
                    else -> 24.sp
                },
                fontWeight = FontWeight.Bold,
                color = textColor,
                maxLines = 8,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
            )

            // Bottom-left Spotify-style Branding: Circle Music Icon + "Kuki Labu"
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(textColor),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = Color(cardStyle.endColor),
                        modifier = Modifier.size(13.dp),
                    )
                }
                Spacer(Modifier.width(7.dp))
                Text(
                    text = "Kuki Labu",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = textColor,
                )
            }
        }
    }
}
