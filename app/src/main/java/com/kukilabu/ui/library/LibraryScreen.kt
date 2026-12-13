package com.kukilabu.ui.library

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.SortByAlpha
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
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
import com.kukilabu.domain.TitleCase
import com.kukilabu.domain.model.BookInfo
import com.kukilabu.domain.model.HymnSummary
import com.kukilabu.ui.components.AppEmptyState
import com.kukilabu.ui.components.HymnPanelRow
import com.kukilabu.ui.components.StyledCircleIconButton
import com.kukilabu.ui.components.StyledDialogSurface
import com.kukilabu.ui.components.StyledSegmentedTrack
import com.kukilabu.ui.components.rememberHymnNumberWidth
import com.kukilabu.ui.theme.LocalAppIcons
import com.kukilabu.ui.theme.LocalAppStyle
import com.kukilabu.ui.theme.LocalUiVariants
import com.kukilabu.ui.theme.PanelPosition
import com.kukilabu.ui.theme.SurfaceKind
import com.kukilabu.ui.theme.applyGlassOrStyleSurface
import com.kukilabu.ui.theme.styleCardShape
import kotlinx.coroutines.flow.flowOf
import java.util.Calendar

private fun orderedBooks(books: List<BookInfo>): List<BookInfo> {
    fun rank(b: BookInfo): Int {
        val key = b.id.lowercase()
        val title = b.title.lowercase()
        return when {
            key.startsWith("houbung") || title.startsWith("houbung") -> 0
            key.startsWith("ladeilhen") || title.startsWith("ladeilhen") -> 1
            key.startsWith("lachom") || title.startsWith("lachom") -> 2
            else -> 3
        }
    }
    return books.sortedWith(compareBy<BookInfo> { rank(it) }.thenBy { it.title.lowercase() })
}

@Composable
fun LibraryScreen(
    container: AppContainer,
    onOpenHymn: (bookId: String, number: Int) -> Unit,
    onOpenSetlists: () -> Unit = {},
) {
    val rawBooks by container.repository.books().collectAsState(initial = emptyList())
    val books = remember(rawBooks) { orderedBooks(rawBooks) }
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
    var sortMenuOpen by remember { mutableStateOf(false) }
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
    val icons = LocalAppIcons.current
    val variants = LocalUiVariants.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent),
    ) {
        // Row 2: Unified Compact Utility Bar (Hymn count on left + Jump #, Sort, Setlists pills on right)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 14.dp, top = 6.dp, bottom = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (sorted.isNotEmpty()) "${sorted.size} HYMNS" else "",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    fontFamily = if (style.badgeMonospace) FontFamily.Monospace else null,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (sortAlpha && sorted.isNotEmpty()) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "· A–Z",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Box {
                    StyledCircleIconButton(
                        icon = icons.sort,
                        contentDescription = if (sortAlpha) {
                            stringResource(R.string.library_sort_number)
                        } else {
                            stringResource(R.string.library_sort_alpha)
                        },
                        active = sortAlpha || sortMenuOpen,
                        onClick = { sortMenuOpen = true },
                    )
                    DropdownMenu(
                        expanded = sortMenuOpen,
                        onDismissRequest = { sortMenuOpen = false },
                        shape = styleCardShape(style, 16.dp),
                        containerColor = if (style.surfaceKind == SurfaceKind.GLASS && !style.isDark) {
                            Color(0xF2F5F9FF)
                        } else if (style.surfaceKind == SurfaceKind.GLASS && style.isDark) {
                            Color(0xF00D1B35)
                        } else {
                            style.colors.surfaceContainerHigh
                        },
                    ) {
                        Text(
                            text = "SORT BY",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.9.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        )
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Number (1–999)",
                                    fontWeight = if (!sortAlpha) FontWeight.Bold else FontWeight.Normal,
                                    color = if (!sortAlpha) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.FormatListNumbered,
                                    contentDescription = null,
                                    tint = if (!sortAlpha) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                            trailingIcon = if (!sortAlpha) {
                                {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(17.dp),
                                    )
                                }
                            } else {
                                null
                            },
                            onClick = {
                                sortAlpha = false
                                sortMenuOpen = false
                            },
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Title (A–Z)",
                                    fontWeight = if (sortAlpha) FontWeight.Bold else FontWeight.Normal,
                                    color = if (sortAlpha) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.SortByAlpha,
                                    contentDescription = null,
                                    tint = if (sortAlpha) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                            trailingIcon = if (sortAlpha) {
                                {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(17.dp),
                                    )
                                }
                            } else {
                                null
                            },
                            onClick = {
                                sortAlpha = true
                                sortMenuOpen = false
                            },
                        )
                    }
                }
                StyledCircleIconButton(
                    icon = icons.jumpTag,
                    contentDescription = stringResource(R.string.library_go_to_number),
                    onClick = { showJump = true },
                )
                val setlistsLabel = stringResource(R.string.library_setlists)
                StyledCircleIconButton(
                    icon = icons.setlists,
                    contentDescription = setlistsLabel,
                    onClick = onOpenSetlists,
                    modifier = Modifier.semantics { text = AnnotatedString(setlistsLabel) },
                )
            }
        }

        // Row 2: Slimmer, narrower 3-Book Switcher below top utility bar
        if (books.isNotEmpty()) {
            val currentBook = books.firstOrNull { it.id == activeBookId } ?: books.first()
            StyledSegmentedTrack(
                options = books,
                selected = currentBook,
                labelOf = { it.title },
                onSelect = { selectedBook = it.id },
                compact = true,
                modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 1.dp, bottom = 6.dp),
            )
        }

        if (sorted.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                AppEmptyState(
                    stringResource(if (books.isEmpty()) R.string.library_no_books else R.string.library_empty),
                )
            }
        } else {
            val numberWidth = rememberHymnNumberWidth(sorted.maxOf { it.number })
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 2.dp, bottom = 14.dp),
            ) {
                val daily = dailyHymn
                if (variants.showHymnOfDay && daily != null) {
                    item(key = "daily_hymn", contentType = "daily_hymn") {
                        Box(Modifier.padding(bottom = 8.dp)) {
                            DailyHymnHeroCard(
                                hymn = daily,
                                onClick = { onOpenHymn(daily.bookId, daily.number) },
                            )
                        }
                    }
                }

                if (variants.showRecentlyViewed && recent.isNotEmpty()) {
                    item(key = "recent_strip", contentType = "recent_strip") {
                        Box(Modifier.padding(bottom = 6.dp)) {
                            RecentlyViewedStrip(
                                recent = recent,
                                onOpenHymn = onOpenHymn,
                            )
                        }
                    }
                }

                // One grouped panel: each row draws its slice (first/middle/last).
                itemsIndexed(
                    sorted,
                    key = { _, h -> "${h.bookId}:${h.number}" },
                    contentType = { _, _ -> "hymn" },
                ) { index, h ->
                    HymnPanelRow(
                        hymn = h,
                        position = PanelPosition.of(index, sorted.size),
                        numberWidth = numberWidth,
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
private fun RecentlyViewedStrip(
    recent: List<HymnSummary>,
    onOpenHymn: (bookId: String, number: Int) -> Unit,
) {
    val style = LocalAppStyle.current
    val chipShape = when (style.surfaceKind) {
        SurfaceKind.SWISS_GRID -> RoundedCornerShape(4.dp)
        SurfaceKind.BRUTAL -> RoundedCornerShape(6.dp)
        SurfaceKind.CYBER_CUT -> CutCornerShape(8.dp)
        else -> RoundedCornerShape(14.dp)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp, bottom = 4.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 2.dp, bottom = 4.dp),
        ) {
            Icon(
                imageVector = LocalAppIcons.current.history,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                modifier = Modifier.size(12.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = stringResource(R.string.library_recently_viewed).uppercase(),
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            recent.forEach { h ->
                val pillShape = if (style.surfaceKind == SurfaceKind.SWISS_GRID || style.surfaceKind == SurfaceKind.BRUTAL) chipShape else RoundedCornerShape(50)
                Row(
                    modifier = Modifier
                        .applyGlassOrStyleSurface(
                            style = style,
                            shape = pillShape,
                            fillColor = style.chorusBg,
                            borderWidth = if (style.surfaceKind == SurfaceKind.BRUTAL) 1.5.dp else 0.9.dp,
                            borderColor = style.chorusBorder,
                            cornerRadiusForClay = 18.dp,
                        )
                        .clickable { onOpenHymn(h.bookId, h.number) }
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "#${h.number}",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = TitleCase.display(h.title),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = "ALL HYMNS",
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.9.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
            modifier = Modifier.padding(start = 2.dp),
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
                        .padding(horizontal = 13.dp, vertical = 8.dp),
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
                            text = TitleCase.display(hymn.title),
                            fontSize = 14.5.sp,
                            fontWeight = if (style.surfaceKind == SurfaceKind.BRUTAL) FontWeight.Black else FontWeight.Bold,
                            color = style.heroTitle,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(if (style.surfaceKind == SurfaceKind.BRUTAL) RoundedCornerShape(6.dp) else CircleShape)
                            .background(style.heroArrowBg),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = LocalAppIcons.current.arrowForward,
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
    val style = LocalAppStyle.current
    var input by remember { mutableStateOf("") }
    var invalidNumber by remember { mutableStateOf<Int?>(null) }
    val hymnByNum = remember(hymns) { hymns.associateBy { it.number } }
    val matchedPreview = remember(input, hymnByNum) {
        input.trim().toIntOrNull()?.let { hymnByNum[it] }
    }

    fun submit() {
        val n = input.trim().toIntOrNull()
        if (n != null && n in hymnByNum) {
            onJump(n)
        } else {
            invalidNumber = n ?: 0
        }
    }

    LaunchedEffect(input) { invalidNumber = null }

    val badgeShape = when (style.surfaceKind) {
        SurfaceKind.SWISS_GRID -> RoundedCornerShape(6.dp)
        SurfaceKind.BRUTAL -> RoundedCornerShape(8.dp)
        SurfaceKind.CYBER_CUT -> CutCornerShape(8.dp)
        else -> CircleShape
    }
    val inputShape = styleCardShape(style, 14.dp)
    val buttonShape = when (style.surfaceKind) {
        SurfaceKind.SWISS_GRID -> RoundedCornerShape(4.dp)
        SurfaceKind.BRUTAL -> RoundedCornerShape(6.dp)
        SurfaceKind.CYBER_CUT -> CutCornerShape(8.dp)
        else -> RoundedCornerShape(50)
    }

    StyledDialogSurface(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(badgeShape)
                    .background(style.pillActiveBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.Tag,
                    contentDescription = null,
                    tint = style.pillActiveText,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.jump_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(14.dp))
            OutlinedTextField(
                value = input,
                onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) input = it },
                placeholder = {
                    Text(
                        text = stringResource(R.string.jump_number_label),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                },
                textStyle = TextStyle(
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontFamily = if (style.badgeMonospace) FontFamily.Monospace else null,
                ),
                singleLine = true,
                isError = invalidNumber != null,
                supportingText = invalidNumber?.let { bad ->
                    {
                        Text(
                            text = stringResource(R.string.jump_no_hymn, bad),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                },
                shape = inputShape,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = style.pillActiveBg,
                    unfocusedBorderColor = style.cardBorder,
                    focusedContainerColor = style.cardBg.copy(alpha = 0.65f),
                    unfocusedContainerColor = style.cardBg.copy(alpha = 0.45f),
                ),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Go,
                ),
                keyboardActions = KeyboardActions(onGo = { submit() }),
                modifier = Modifier.fillMaxWidth(),
            )
            if (matchedPreview != null) {
                Spacer(Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(style.chorusBg)
                        .border(1.dp, style.chorusBorder, RoundedCornerShape(10.dp))
                        .clickable { onJump(matchedPreview.number) }
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "${matchedPreview.number} · ${TitleCase.display(matchedPreview.title)}",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TextButton(
                    onClick = onDismiss,
                    shape = buttonShape,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .border(1.dp, style.cardBorder, buttonShape),
                ) {
                    Text(
                        text = stringResource(R.string.jump_cancel),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Button(
                    onClick = { submit() },
                    shape = buttonShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = style.pillActiveBg,
                        contentColor = style.pillActiveText,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp),
                ) {
                    Text(
                        text = stringResource(R.string.jump_go),
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}
