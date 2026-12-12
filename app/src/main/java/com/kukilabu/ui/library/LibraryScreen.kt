package com.kukilabu.ui.library

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kukilabu.app.R
import com.kukilabu.di.AppContainer
import com.kukilabu.domain.DailyHymn
import com.kukilabu.domain.model.BookInfo
import com.kukilabu.domain.model.HymnSummary
import com.kukilabu.ui.components.AppEmptyState
import com.kukilabu.ui.components.HymnListRow
import com.kukilabu.ui.components.StyledCircleIconButton
import com.kukilabu.ui.theme.LocalAppStyle
import com.kukilabu.ui.theme.SurfaceKind
import com.kukilabu.ui.theme.applyGlassOrStyleSurface
import com.kukilabu.ui.theme.styleCardShape
import kotlinx.coroutines.flow.flowOf
import java.util.Calendar

@Composable
fun LibraryScreen(
    container: AppContainer,
    onOpenHymn: (bookId: String, number: Int) -> Unit,
    onOpenSetlists: () -> Unit = {},
) {
    val books by container.repository.books().collectAsState(initial = emptyList())
    val historyKeys by container.repository.historyKeys().collectAsState(initial = emptyList())
    var recent by remember { mutableStateOf<List<HymnSummary>>(emptyList()) }
    LaunchedEffect(historyKeys) {
        recent = if (historyKeys.isEmpty()) emptyList()
        else container.repository.summariesForKeys(historyKeys.take(6))
    }

    var dailyHymn by remember { mutableStateOf<HymnSummary?>(null) }
    LaunchedEffect(books.size) {
        if (books.isNotEmpty() && dailyHymn == null) {
            val keys = container.repository.allEntryKeys()
            val cal = Calendar.getInstance()
            val epochDay = (
                cal.timeInMillis +
                    cal.get(Calendar.ZONE_OFFSET) +
                    cal.get(Calendar.DST_OFFSET)
                ) / 86_400_000L
            val pick = DailyHymn.pick(epochDay, keys)
            dailyHymn = pick?.let {
                container.repository.summariesForKeys(listOf(it)).firstOrNull()
            }
        }
    }

    var selectedBook by rememberSaveable { mutableStateOf<String?>(null) }
    var sortAlpha by rememberSaveable { mutableStateOf(false) }
    var showJump by remember { mutableStateOf(false) }

    val activeBookId = selectedBook ?: books.firstOrNull()?.id
    val hymns by remember(activeBookId) {
        if (activeBookId == null) flowOf(emptyList())
        else container.repository.hymnsInBook(activeBookId)
    }.collectAsState(initial = emptyList())

    val sorted = remember(hymns, sortAlpha) {
        if (sortAlpha) hymns.sortedBy { it.title.lowercase() }
        else hymns.sortedBy { it.number }
    }

    val style = LocalAppStyle.current
    val pillTrackShape: Shape = when (style.surfaceKind) {
        SurfaceKind.SWISS_GRID -> RoundedCornerShape(4.dp)
        SurfaceKind.BRUTAL -> RoundedCornerShape(8.dp)
        SurfaceKind.CYBER_CUT -> CutCornerShape(10.dp)
        else -> RoundedCornerShape(50)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent),
    ) {
        // Row 1: Full-width 3-Book Switcher so Houbungla, Lachom, AND Ladeilhen are ALWAYS 100% visible
        if (books.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 6.dp),
            ) {
                if (style.brutalShadow != null) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .offset(x = 3.dp, y = 3.dp)
                            .clip(pillTrackShape)
                            .background(style.brutalShadow),
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .applyGlassOrStyleSurface(
                            style = style,
                            shape = pillTrackShape,
                            fillColor = style.pillInactiveBg,
                            borderWidth = style.cardBorderWidth,
                            borderColor = style.pillInactiveBorder,
                            cornerRadiusForClay = 24.dp,
                        )
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    books.forEach { b: BookInfo ->
                        val selected = b.id == activeBookId
                        val itemShape: Shape = when (style.surfaceKind) {
                            SurfaceKind.SWISS_GRID -> RoundedCornerShape(2.dp)
                            SurfaceKind.BRUTAL -> RoundedCornerShape(6.dp)
                            SurfaceKind.CYBER_CUT -> CutCornerShape(8.dp)
                            else -> RoundedCornerShape(50)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(itemShape)
                                .background(
                                    if (selected) style.pillActiveBg else Color.Transparent,
                                )
                                .clickable { selectedBook = b.id }
                                .padding(horizontal = 6.dp, vertical = 7.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Text(
                                    text = b.title,
                                    fontSize = 13.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) style.pillActiveText else style.pillInactiveText,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                )
                                if (selected && style.accentDot != null) {
                                    Spacer(Modifier.width(4.dp))
                                    Box(
                                        modifier = Modifier
                                            .size(5.dp)
                                            .clip(CircleShape)
                                            .background(style.accentDot),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Row 2: Compact Utility Strip (Hymn count badge on left + Sort, Jump #, Setlists icons on right)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 14.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = if (sorted.isNotEmpty()) "${sorted.size} HYMNS" else "",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                fontFamily = if (style.badgeMonospace) FontFamily.Monospace else null,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                StyledCircleIconButton(
                    icon = Icons.Filled.SwapVert,
                    contentDescription = if (sortAlpha) {
                        stringResource(R.string.library_sort_number)
                    } else {
                        stringResource(R.string.library_sort_alpha)
                    },
                    active = sortAlpha,
                    onClick = { sortAlpha = !sortAlpha },
                )
                StyledCircleIconButton(
                    icon = Icons.Filled.Tag,
                    contentDescription = stringResource(R.string.library_go_to_number),
                    onClick = { showJump = true },
                )
                val setlistsLabel = stringResource(R.string.library_setlists)
                StyledCircleIconButton(
                    icon = Icons.AutoMirrored.Filled.QueueMusic,
                    contentDescription = setlistsLabel,
                    onClick = onOpenSetlists,
                    modifier = Modifier.semantics { text = AnnotatedString(setlistsLabel) },
                )
            }
        }

        if (sorted.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                AppEmptyState(stringResource(R.string.library_empty))
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 2.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(
                    if (style.surfaceKind == SurfaceKind.EDITORIAL_FLAT) 0.dp else 7.dp,
                ),
            ) {
                val daily = dailyHymn
                if (daily != null) {
                    item(key = "daily_hymn") {
                        DailyHymnHeroCard(
                            hymn = daily,
                            onClick = { onOpenHymn(daily.bookId, daily.number) },
                        )
                    }
                }

                if (recent.isNotEmpty()) {
                    item(key = "recent_strip") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(vertical = 3.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.library_recently_viewed),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(end = 2.dp),
                            )
                            recent.forEach { h ->
                                val chipShape = RoundedCornerShape(50)
                                Box(
                                    modifier = Modifier
                                        .applyGlassOrStyleSurface(
                                            style = style,
                                            shape = chipShape,
                                            fillColor = style.pillInactiveBg,
                                            borderWidth = 1.dp,
                                            borderColor = style.pillInactiveBorder,
                                            cornerRadiusForClay = 16.dp,
                                        )
                                        .clickable { onOpenHymn(h.bookId, h.number) }
                                        .padding(horizontal = 10.dp, vertical = 5.dp),
                                ) {
                                    Text(
                                        text = "${h.number}. ${h.title}",
                                        fontSize = 11.sp,
                                        color = style.pillInactiveText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }

                items(sorted, key = { "${it.bookId}:${it.number}" }) { h: HymnSummary ->
                    HymnListRow(
                        hymn = h,
                        onClick = { onOpenHymn(h.bookId, h.number) },
                    )
                }
            }
        }
    }

    if (showJump && activeBookId != null) {
        JumpToNumberDialog(
            hymns = hymns,
            onDismiss = { showJump = false },
            onJump = { number ->
                showJump = false
                onOpenHymn(activeBookId, number)
            },
        )
    }
}

@Composable
private fun DailyHymnHeroCard(
    hymn: HymnSummary,
    onClick: () -> Unit,
) {
    val style = LocalAppStyle.current
    val shape = styleCardShape(style, style.heroRadius)
    val microLabel = if (style.badgeMonospace) {
        "${hymn.number.toString().padStart(3, '0')} · DAILY HYMN"
    } else {
        "${stringResource(R.string.library_hymn_of_day).uppercase()} · ${hymn.number}"
    }

    Box(modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
        if (style.brutalShadow != null) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = 4.dp, y = 4.dp)
                    .clip(shape)
                    .background(style.brutalShadow),
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (style.surfaceKind == SurfaceKind.GLASS) {
                        Modifier.applyGlassOrStyleSurface(
                            style = style,
                            shape = shape,
                            fillColor = style.heroStart,
                            borderWidth = 1.5.dp,
                            borderColor = style.heroBorder,
                        )
                    } else {
                        Modifier
                            .clip(shape)
                            .background(Brush.horizontalGradient(listOf(style.heroStart, style.heroEnd)))
                            .then(
                                if (style.heroBorder != Color.Transparent) {
                                    Modifier.border(style.cardBorderWidth, style.heroBorder, shape)
                                } else {
                                    Modifier
                                },
                            )
                    },
                )
                .clickable(onClick = onClick),
        ) {
            // Decorative per-style background texture inside Hero Card
            if (style.surfaceKind == SurfaceKind.BENTO || style.surfaceKind == SurfaceKind.STANDARD) {
                Canvas(Modifier.matchParentSize()) {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.10f),
                        radius = size.height * 0.85f,
                        center = Offset(size.width * 0.90f, size.height * 0.25f),
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.06f),
                        radius = size.height * 0.55f,
                        center = Offset(size.width * 0.72f, size.height * 0.95f),
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Nordic Zen editorial terracotta left accent bar
                if (style.surfaceKind == SurfaceKind.EDITORIAL_FLAT) {
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .fillMaxHeight()
                            .background(style.chorusBarStart),
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 15.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (style.accentDot != null) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(style.accentDot),
                                )
                                Spacer(Modifier.width(6.dp))
                            }
                            Text(
                                text = microLabel,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.9.sp,
                                fontFamily = if (style.badgeMonospace) FontFamily.Monospace else null,
                                color = style.heroSubtitle,
                                maxLines = 1,
                            )
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = hymn.title,
                            fontSize = 16.sp,
                            fontWeight = if (style.surfaceKind == SurfaceKind.BRUTAL) FontWeight.Black else FontWeight.Bold,
                            color = style.heroTitle,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(if (style.surfaceKind == SurfaceKind.BRUTAL) RoundedCornerShape(6.dp) else CircleShape)
                            .background(style.heroArrowBg),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = style.heroArrowTint,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun JumpToNumberDialog(
    hymns: List<HymnSummary>,
    onDismiss: () -> Unit,
    onJump: (Int) -> Unit,
) {
    var input by remember { mutableStateOf("") }
    var invalidNumber by remember { mutableStateOf<Int?>(null) }
    val numbers = remember(hymns) { hymns.map { it.number }.toSet() }

    fun submit() {
        val n = input.trim().toIntOrNull()
        if (n != null && n in numbers) {
            onJump(n)
        } else {
            invalidNumber = n ?: 0
        }
    }

    LaunchedEffect(input) { invalidNumber = null }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.jump_title)) },
        text = {
            Column {
                OutlinedTextField(
                    value = input,
                    onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) input = it },
                    label = { Text(stringResource(R.string.jump_number_label)) },
                    singleLine = true,
                    isError = invalidNumber != null,
                    supportingText = invalidNumber?.let { bad ->
                        { Text(stringResource(R.string.jump_no_hymn, bad)) }
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Go,
                    ),
                    keyboardActions = KeyboardActions(onGo = { submit() }),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { submit() }) { Text(stringResource(R.string.jump_go)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.jump_cancel)) }
        },
    )
}
