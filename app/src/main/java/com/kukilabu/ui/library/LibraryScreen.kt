package com.kukilabu.ui.library

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kukilabu.app.R
import com.kukilabu.di.AppContainer
import com.kukilabu.domain.DailyHymn
import com.kukilabu.domain.FastScrollMarks
import com.kukilabu.domain.TitleCase
import com.kukilabu.domain.model.BookInfo
import com.kukilabu.domain.model.HymnSummary
import com.kukilabu.ui.components.AppEmptyState
import com.kukilabu.ui.components.FastScrollRail
import com.kukilabu.ui.components.HymnPanelRow
import com.kukilabu.ui.components.StyledSegmentedTrack
import com.kukilabu.ui.components.rememberHymnNumberWidth
import com.kukilabu.ui.theme.LocalAppIcons
import com.kukilabu.ui.theme.LocalAppStyle
import com.kukilabu.ui.theme.LocalUiVariants
import com.kukilabu.ui.theme.PanelPosition
import com.kukilabu.ui.theme.SurfaceKind
import com.kukilabu.ui.theme.applyGlassOrStyleSurface
import com.kukilabu.ui.theme.panelSegment
import com.kukilabu.ui.theme.panelSegmentShape
import com.kukilabu.ui.theme.styleCardShape
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import java.util.Calendar

const val NUMBER_FAB_TEST_TAG = "number_fab"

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


/** Saves each book × order's scroll position as flat (key, index, offset) triples. */
private val ListStatesSaver = listSaver<MutableMap<String, LazyListState>, Any>(
    save = { map ->
        map.flatMap { (key, state) ->
            listOf(key, state.firstVisibleItemIndex, state.firstVisibleItemScrollOffset)
        }
    },
    restore = { flat ->
        flat.chunked(3).associateTo(mutableMapOf()) { (key, index, offset) ->
            key as String to LazyListState(index as Int, offset as Int)
        }
    },
)

@Composable
fun LibraryScreen(
    container: AppContainer,
    onOpenHymn: (bookId: String, number: Int) -> Unit,
    /** A book to show (About › See book); [onBookRequestHandled] runs once it is shown. */
    requestedBookId: String? = null,
    onBookRequestHandled: () -> Unit = {},
) {
    val rawBooks by container.repository.books().collectAsState(initial = emptyList())
    val books = remember(rawBooks) { orderedBooks(rawBooks) }
    val variants = LocalUiVariants.current

    // Continue = the most recent history entry, in whichever book it is.
    val historyKeys by container.repository.historyKeys().collectAsState(initial = emptyList())
    val lastKey = historyKeys.firstOrNull()
    var continueHymn by remember { mutableStateOf<HymnSummary?>(null) }
    LaunchedEffect(lastKey) {
        continueHymn = lastKey?.let { container.repository.summariesForKeys(listOf(it)).firstOrNull() }
    }

    // Hymn of the day is opt-in (Settings → Style → Home sections, D-40).
    var dailyHymn by remember { mutableStateOf<HymnSummary?>(null) }
    LaunchedEffect(books.size, variants.showHymnOfDay) {
        if (variants.showHymnOfDay && books.isNotEmpty() && dailyHymn == null) {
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
    var showNumberPad by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(requestedBookId, books) {
        val wanted = requestedBookId ?: return@LaunchedEffect
        if (books.isEmpty()) return@LaunchedEffect
        if (books.any { it.id == wanted }) selectedBook = wanted
        onBookRequestHandled()
    }

    val activeBookId = selectedBook ?: books.firstOrNull()?.id
    // Each emission is tagged with its book. Right after a switch the
    // collected state still holds the previous book's list; it must not
    // reach the list, or the new book's saved scroll position would be
    // clamped to the old list's length. null = not loaded yet (no flash
    // of the empty state either).
    val loaded by remember(activeBookId) {
        if (activeBookId == null) flowOf(null to emptyList())
        else container.repository.hymnsInBook(activeBookId).map { activeBookId to it }
    }.collectAsState(initial = null)
    val hymns = loaded?.takeIf { it.first == activeBookId }?.second

    val sorted = remember(hymns, sortAlpha) {
        val list = hymns ?: return@remember null
        if (sortAlpha) list.sortedBy { it.title.lowercase() }
        else list.sortedBy { it.number }
    }
    val railMarks = remember(sorted, sortAlpha) {
        when {
            sorted == null -> emptyList()
            sortAlpha -> FastScrollMarks.forTitles(sorted.map { it.title })
            else -> FastScrollMarks.forNumbers(sorted.map { it.number })
        }
    }
    val bookTitles = remember(books) { books.associate { it.id to it.title } }

    // Each book × order keeps its own scroll position (D-41), across
    // book switches, trips to the Reader and configuration changes.
    val listStates = rememberSaveable(saver = ListStatesSaver) { mutableMapOf() }
    val listState = listStates.getOrPut("$activeBookId:${if (sortAlpha) "az" else "num"}") { LazyListState() }
    // Once the list has moved past its first item the tabs drop their counts.
    val compactTabs by remember(listState) { derivedStateOf { listState.firstVisibleItemIndex > 0 } }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            // Book tabs with their hymn counts.
            if (books.isNotEmpty()) {
                val currentBook = books.firstOrNull { it.id == activeBookId } ?: books.first()
                StyledSegmentedTrack(
                    options = books,
                    selected = currentBook,
                    labelOf = { it.title },
                    subLabelOf = { it.hymnCount.takeIf { n -> n > 0 }?.toString() },
                    showSubLabels = !compactTabs,
                    onSelect = { selectedBook = it.id },
                    large = true,
                    modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 6.dp),
                )
            }

            if (sorted == null) {
                // Loading: keep the space quiet for the frame or two it takes.
                Spacer(Modifier.fillMaxSize())
            } else if (sorted.isEmpty()) {
                Box(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                    AppEmptyState(
                        stringResource(if (books.isEmpty()) R.string.library_no_books else R.string.library_empty),
                    )
                }
            } else {
                val numberWidth = rememberHymnNumberWidth(sorted.maxOf { it.number })
                val daily = dailyHymn.takeIf { variants.showHymnOfDay }
                val resume = continueHymn.takeIf { variants.showContinueCard }
                // Items above the first row: the rail and the bubble count rows.
                val firstRowIndex = (if (daily != null) 1 else 0) + (if (resume != null) 1 else 0) + 1
                Box(Modifier.fillMaxSize()) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        // Bottom room so the last row clears the # Number button.
                        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 84.dp),
                    ) {
                        if (daily != null) {
                            item(key = "daily_hymn", contentType = "daily_hymn") {
                                Box(Modifier.padding(bottom = 10.dp)) {
                                    DailyHymnHeroCard(
                                        hymn = daily,
                                        onClick = { onOpenHymn(daily.bookId, daily.number) },
                                    )
                                }
                            }
                        }

                        if (resume != null) {
                            item(key = "continue", contentType = "continue") {
                                ContinueCard(
                                    hymn = resume,
                                    bookTitle = bookTitles[resume.bookId].takeIf { resume.bookId != activeBookId },
                                    onClick = { onOpenHymn(resume.bookId, resume.number) },
                                    modifier = Modifier.padding(bottom = 6.dp),
                                )
                            }
                        }

                        item(key = "all_hymns_header", contentType = "header") {
                            AllHymnsHeader(sortAlpha = sortAlpha, onSortAlpha = { sortAlpha = it })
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

                    FastScrollRail(
                        listState = listState,
                        firstRowIndex = firstRowIndex,
                        rowCount = sorted.size,
                        marks = railMarks,
                        bubbleTextOf = { row ->
                            val h = sorted[row]
                            if (sortAlpha) FastScrollMarks.letterOf(h.title) else h.number.toString()
                        },
                        // Clear of the tabs above and the # Number button below.
                        modifier = Modifier.fillMaxSize().padding(top = 10.dp, bottom = 80.dp),
                    )
                }
            }
        }

        if (books.isNotEmpty()) {
            NumberFab(
                onClick = { showNumberPad = true },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = 16.dp),
            )
        }
    }

    if (showNumberPad && books.isNotEmpty()) {
        NumberPadSheet(
            books = books,
            initialBookId = activeBookId ?: books.first().id,
            hymnsInBook = { id -> container.repository.hymnsInBook(id) },
            onDismiss = { showNumberPad = false },
            onOpen = { bookId, number ->
                showNumberPad = false
                onOpenHymn(bookId, number)
            },
        )
    }
}

/** "Continue · #93" + title: one tap back into the last hymn read. */
@Composable
internal fun ContinueCard(
    hymn: HymnSummary,
    bookTitle: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = LocalAppStyle.current
    val icons = LocalAppIcons.current
    val radius = minOf(style.heroRadius, 26.dp)
    val shape = panelSegmentShape(style, PanelPosition.ONLY, radius)
    val accent = MaterialTheme.colorScheme.primary
    val label = if (bookTitle != null) {
        stringResource(R.string.library_continue_book, bookTitle, hymn.number)
    } else {
        stringResource(R.string.library_continue, hymn.number)
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .panelSegment(style, PanelPosition.ONLY, radius)
            .clip(shape)
            .clickable(onClick = onClick)
            .heightIn(min = 64.dp)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.10f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icons.history,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(24.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = label,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = remember(hymn.title) { TitleCase.display(hymn.title) },
                fontSize = 18.5.sp,
                lineHeight = 23.sp,
                fontWeight = if (style.surfaceKind == SurfaceKind.BRUTAL) FontWeight.Black else FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(10.dp))
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(if (style.surfaceKind == SurfaceKind.BRUTAL) RoundedCornerShape(8.dp) else CircleShape)
                .background(style.pillActiveBg),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icons.arrowForward,
                contentDescription = null,
                tint = style.pillActiveText,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

/** "All hymns" + the 1–9 | A–Z sort toggle. */
@Composable
internal fun AllHymnsHeader(sortAlpha: Boolean, onSortAlpha: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 4.dp, top = 8.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.library_all_hymns),
            fontSize = 23.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
        )
        Spacer(Modifier.width(8.dp))
        StyledSegmentedTrack(
            options = listOf(false, true),
            selected = sortAlpha,
            labelOf = { alpha ->
                stringResource(if (alpha) R.string.library_sort_alpha else R.string.library_sort_number)
            },
            contentDescriptionOf = { alpha ->
                stringResource(if (alpha) R.string.library_sort_by_title else R.string.library_sort_by_number)
            },
            onSelect = onSortAlpha,
            fillWidth = false,
        )
    }
}

/** The "# Number" button: opens the number keypad. */
@Composable
internal fun NumberFab(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val style = LocalAppStyle.current
    val shape = when (style.surfaceKind) {
        SurfaceKind.SWISS_GRID -> RoundedCornerShape(6.dp)
        SurfaceKind.BRUTAL -> RoundedCornerShape(10.dp)
        SurfaceKind.CYBER_CUT -> CutCornerShape(12.dp)
        else -> RoundedCornerShape(50)
    }
    val label = stringResource(R.string.library_number_fab)
    Box(modifier) {
        if (style.brutalShadow != null) {
            Box(
                Modifier
                    .matchParentSize()
                    .offset(x = 4.dp, y = 4.dp)
                    .clip(shape)
                    .background(style.brutalShadow),
            )
        }
        Box(
            modifier = Modifier
                .then(if (style.brutalShadow == null) Modifier.shadow(10.dp, shape) else Modifier)
                .clip(shape)
                .background(style.pillActiveBg)
                .then(
                    if (style.surfaceKind == SurfaceKind.BRUTAL) Modifier.border(2.dp, style.cardBorder, shape)
                    else Modifier,
                )
                .clickable(role = Role.Button, onClickLabel = stringResource(R.string.jump_title), onClick = onClick)
                .testTag(NUMBER_FAB_TEST_TAG)
                .height(50.dp)
                .padding(horizontal = 22.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                fontSize = 16.5.sp,
                fontWeight = FontWeight.Bold,
                color = style.pillActiveText,
                maxLines = 1,
            )
        }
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
