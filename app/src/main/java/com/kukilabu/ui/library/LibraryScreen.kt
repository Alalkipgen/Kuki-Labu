package com.kukilabu.ui.library

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import com.kukilabu.app.R
import com.kukilabu.di.AppContainer
import com.kukilabu.domain.BookShortName
import com.kukilabu.domain.DailyHymn
import com.kukilabu.domain.TitleCase
import com.kukilabu.domain.model.HymnSummary
import com.kukilabu.ui.components.AppEmptyState
import com.kukilabu.ui.components.CategoryPager
import com.kukilabu.ui.components.LocalDockInset
import com.kukilabu.ui.components.fadeBottom
import com.kukilabu.ui.components.HymnPanelRow
import com.kukilabu.ui.components.StyledSegmentedTrack
import com.kukilabu.ui.components.rememberHymnNumberWidth
import com.kukilabu.ui.theme.AppType
import com.kukilabu.ui.theme.LocalAppIcons
import com.kukilabu.ui.theme.LocalAppStyle
import com.kukilabu.ui.theme.LocalUiVariants
import com.kukilabu.ui.theme.PanelPosition
import com.kukilabu.ui.theme.StyleMetrics
import com.kukilabu.ui.theme.SurfaceKind
import com.kukilabu.ui.theme.applyGlassOrStyleSurface
import com.kukilabu.ui.theme.heroInk
import com.kukilabu.ui.theme.heroInkOnGlass
import com.kukilabu.ui.theme.panelSegment
import com.kukilabu.ui.theme.rememberDisplayWeight
import com.kukilabu.ui.theme.shapes
import com.kukilabu.ui.theme.styleCardShape
import com.kukilabu.ui.theme.styleType
import java.util.Calendar
import com.kukilabu.ui.theme.ProvideAppTextScale

const val NUMBER_FAB_TEST_TAG = "number_fab"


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
    // null = the books are still loading (no flash of "no books" then).
    // Each call is a new Room query: remembered, so a recomposition (a book
    // picked, the sort changed) does not start the query again.
    val rawBooks by remember { container.repository.books() }.collectAsStateWithLifecycle(initialValue = null)
    val books = rawBooks.orEmpty()
    val bookIds = remember(books) { books.map { it.id } }
    val variants = LocalUiVariants.current

    // Continue = the most recent history entry, in whichever book it is.
    val historyKeys by remember { container.repository.historyKeys() }.collectAsStateWithLifecycle(initialValue = emptyList())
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
    val bookTitles = remember(books) { books.associate { it.id to it.title } }
    val daily = dailyHymn.takeIf { variants.showHymnOfDay }
    val resume = continueHymn.takeIf { variants.showContinueCard }

    // Each book × order keeps its own scroll position (D-41), across
    // book switches, trips to the Reader and configuration changes.
    val listStates = rememberSaveable(saver = ListStatesSaver) { mutableMapOf() }

    val dock = LocalDockInset.current
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            if (rawBooks == null) {
                Spacer(Modifier.fillMaxSize())
            } else if (books.isEmpty()) {
                Box(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                    AppEmptyState(stringResource(R.string.library_no_books))
                }
            } else {
                // Book tabs: names only; the count sits beside "All hymns" (D-52).
                // A sideways swipe on the list turns to the next or previous book.
                val currentBook = books.firstOrNull { it.id == activeBookId } ?: books.first()
                StyledSegmentedTrack(
                    options = books,
                    selected = currentBook,
                    labelOf = { it.title },
                    onSelect = { selectedBook = it.id },
                    bookBar = true,
                    shortLabelOf = { BookShortName.of(it.id, it.title) },
                    modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 6.dp),
                )
                CategoryPager(
                    categories = bookIds,
                    selected = currentBook.id,
                    onSelect = { selectedBook = it },
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag(LIBRARY_PAGER_TEST_TAG),
                ) { bookId ->
                    LibraryBookPage(
                        container = container,
                        bookId = bookId,
                        sortAlpha = sortAlpha,
                        onSortAlpha = { sortAlpha = it },
                        daily = daily,
                        resume = resume,
                        resumeBookTitle = resume?.let { r -> bookTitles[r.bookId].takeIf { r.bookId != bookId } },
                        listStates = listStates,
                        onOpenHymn = onOpenHymn,
                    )
                }
            }
        }

        if (books.isNotEmpty()) {
            NumberFab(
                onClick = { showNumberPad = true },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = dock + 16.dp),
            )
        }
    }

    if (showNumberPad && books.isNotEmpty()) {
        val currentBook = books.firstOrNull { it.id == activeBookId } ?: books.first()
        NumberPadSheet(
            books = books,
            initialBookId = currentBook.id,
            hymnsInBook = { id -> container.repository.hymnsInBook(id) },
            onDismiss = { showNumberPad = false },
            onOpen = { bookId, number ->
                showNumberPad = false
                onOpenHymn(bookId, number)
            },
        )
    }
}

/** The tag on a book's hymn list in the Library (tests scroll it). */
const val LIBRARY_LIST_TEST_TAG = "library_list"

/**
 * The tag on the pages around the books' lists (tests swipe on it). The
 * pager may also hold the next book's list, laid out off screen, so a
 * swipe goes to the pager rather than to [LIBRARY_LIST_TEST_TAG].
 */
const val LIBRARY_PAGER_TEST_TAG = "library_pager"

/**
 * One book's page in the Library: Hymn of the day and Continue on top,
 * then "All hymns" and the book's list, at the scroll position this
 * book and order last had.
 */
@Composable
private fun LibraryBookPage(
    container: AppContainer,
    bookId: String,
    sortAlpha: Boolean,
    onSortAlpha: (Boolean) -> Unit,
    daily: HymnSummary?,
    resume: HymnSummary?,
    resumeBookTitle: String?,
    listStates: MutableMap<String, LazyListState>,
    onOpenHymn: (bookId: String, number: Int) -> Unit,
) {
    // null = not loaded yet (no flash of the empty state either). The
    // page belongs to one book for good, so no other book's list can
    // reach it and clamp its saved scroll position.
    val hymns by remember(bookId) { container.repository.hymnsInBook(bookId) }.collectAsStateWithLifecycle(initialValue = null)
    val sorted = remember(hymns, sortAlpha) {
        val list = hymns ?: return@remember null
        if (sortAlpha) list.sortedBy { it.title.lowercase() }
        else list.sortedBy { it.number }
    }
    val listState = listStates.getOrPut("$bookId:${if (sortAlpha) "az" else "num"}") { LazyListState() }
    val dock = LocalDockInset.current

    if (sorted == null) {
        // Loading: keep the space quiet for the frame or two it takes.
        Spacer(Modifier.fillMaxSize())
    } else if (sorted.isEmpty()) {
        Box(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            AppEmptyState(stringResource(R.string.library_empty))
        }
    } else {
        val numberWidth = rememberHymnNumberWidth(sorted.maxOf { it.number })
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .testTag(LIBRARY_LIST_TEST_TAG)
                .fadeBottom(dock + 46.dp),
            // Bottom room so the last row clears the dock and the # button.
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 6.dp, bottom = dock + 84.dp),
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
                        bookTitle = resumeBookTitle,
                        onClick = { onOpenHymn(resume.bookId, resume.number) },
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                }
            }

            item(key = "all_hymns_header", contentType = "header") {
                AllHymnsHeader(
                    count = sorted.size,
                    sortAlpha = sortAlpha,
                    onSortAlpha = onSortAlpha,
                )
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
    val shape = style.shapes.panelSegment(PanelPosition.ONLY, radius)
    val accent = MaterialTheme.colorScheme.primary
    val label = if (bookTitle != null) {
        stringResource(R.string.library_continue_book, bookTitle, hymn.number)
    } else {
        stringResource(R.string.library_continue, hymn.number)
    }
    // When the book's name does not fit (large text), the book bar's short
    // name stands in (HBL, LDL, LCM); TalkBack still reads the full label.
    val shortLabel = bookTitle?.let {
        stringResource(R.string.library_continue_book, BookShortName.of(hymn.bookId, it), hymn.number)
    }
    var useShort by remember(label) { mutableStateOf(false) }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .panelSegment(style, PanelPosition.ONLY, radius)
            .clip(shape)
            .clickable(onClick = onClick)
            .heightIn(min = StyleMetrics.continueMinHeight)
            .padding(horizontal = StyleMetrics.continueHorizontal, vertical = StyleMetrics.continueVertical),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(StyleMetrics.continueButton)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.10f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icons.history,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(StyleMetrics.continueIcon),
            )
        }
        Spacer(Modifier.width(StyleMetrics.continueGap))
        Column(Modifier.weight(1f)) {
            Text(
                text = if (useShort && shortLabel != null) shortLabel else label,
                style = AppType.label,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                onTextLayout = { if (it.hasVisualOverflow && shortLabel != null) useShort = true },
                modifier = Modifier.semantics { contentDescription = label },
            )
            val title = remember(hymn.title) { TitleCase.display(hymn.title) }
            val titleWeight = rememberDisplayWeight(style.styleType.continueTitleWeight, title)
            Text(
                text = title,
                style = AppType.section,
                fontWeight = titleWeight.current,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                onTextLayout = titleWeight::onLayout,
            )
        }
        Spacer(Modifier.width(StyleMetrics.continueEndGap))
        Box(
            modifier = Modifier
                .size(StyleMetrics.continueButton)
                .clip(if (style.surfaceKind == SurfaceKind.BRUTAL) RoundedCornerShape(8.dp) else CircleShape)
                .background(style.pillActiveBg),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icons.arrowForward,
                contentDescription = null,
                tint = style.pillActiveText,
                modifier = Modifier.size(StyleMetrics.continuePlayIcon),
            )
        }
    }
}

/** "All hymns 517" + the compact 1–9 | A–Z sort toggle (D-52). */
@Composable
internal fun AllHymnsHeader(count: Int, sortAlpha: Boolean, onSortAlpha: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 4.dp, top = 8.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .semantics(mergeDescendants = true) { heading() },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.library_all_hymns),
                style = AppType.section,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            Spacer(Modifier.width(7.dp))
            Text(
                text = count.toString(),
                style = AppType.body,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
            )
        }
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
            compact = true,
        )
    }
}

/**
 * The round "#" button: opens the Go to hymn number sheet, in either
 * order (docs/DECISIONS.md). The glyph is sized in dp
 * like an icon, so a large font scale cannot push it out of the circle;
 * a long press shows what it does.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NumberFab(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val style = LocalAppStyle.current
    val shape = style.shapes.fab()
    val label = stringResource(R.string.jump_number_cd)
    val glyph = with(LocalDensity.current) { 24.dp.toSp() }
    // The caller's modifier (its .align in the screen's Box) goes on this
    // outer Box: TooltipBox wraps its modifier in a Box of its own, where
    // an alignment is lost and the button ended up top left.
    Box(modifier) {
        TooltipBox(
            positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
            // The tooltip is a window of its own: App text size applies again inside it.
            tooltip = { ProvideAppTextScale { PlainTooltip { Text(label, style = AppType.caption) } } },
            state = rememberTooltipState(),
        ) {
            Box {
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
                        .size(56.dp)
                        .then(if (style.brutalShadow == null) Modifier.shadow(10.dp, shape) else Modifier)
                        .clip(shape)
                        .background(style.pillActiveBg)
                        .then(
                            if (style.surfaceKind == SurfaceKind.BRUTAL) Modifier.border(2.dp, style.cardBorder, shape)
                            else Modifier,
                        )
                        .clickable(role = Role.Button, onClickLabel = label, onClick = onClick)
                        .semantics { contentDescription = label }
                        .testTag(NUMBER_FAB_TEST_TAG),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "#",
                        fontSize = glyph,
                        lineHeight = glyph,
                        fontWeight = FontWeight.SemiBold,
                        color = style.pillActiveText,
                        maxLines = 1,
                        modifier = Modifier.clearAndSetSemantics { },
                    )
                }
            }
        }
    }
}

@Composable
internal fun DailyHymnHeroCard(
    hymn: HymnSummary,
    onClick: () -> Unit,
) {
    val style = LocalAppStyle.current
    val shape = styleCardShape(style, style.heroRadius)
    // On glass the blur hides the hero gradient; its text keeps a colour that reads on the frosted tint.
    val ink = remember(style) { if (style.surfaceKind == SurfaceKind.GLASS) style.heroInkOnGlass() else style.heroInk() }
    // The same words and order on every theme; a monospace theme keeps its number font.
    val microLabel = "${stringResource(R.string.library_hymn_of_day).uppercase()} · ${hymn.number}"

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

            // The editorial accent bar and the accent dot are drawn in the
            // card's start padding: the text starts where every theme starts it.
            val bar = if (style.surfaceKind == SurfaceKind.EDITORIAL_FLAT) style.chorusBarStart else null
            val dot = style.accentDot
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (bar != null) Modifier.drawBehind { drawStartBar(bar) } else Modifier)
                    .padding(horizontal = StyleMetrics.heroHorizontal, vertical = StyleMetrics.heroVertical),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = microLabel,
                        style = AppType.heroLabel.copy(fontFeatureSettings = "tnum"),
                        fontFamily = style.styleType.numberFamily,
                        color = ink.subtitle,
                        maxLines = 1,
                        modifier = if (dot != null) Modifier.drawBehind { drawHeroDot(dot) } else Modifier,
                    )
                    Spacer(Modifier.height(StyleMetrics.heroLabelGap))
                    val title = TitleCase.display(hymn.title)
                    val titleWeight = rememberDisplayWeight(style.styleType.heroTitleWeight, title)
                    Text(
                        text = title,
                        style = AppType.heroTitle,
                        fontWeight = titleWeight.current,
                        color = ink.title,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        onTextLayout = titleWeight::onLayout,
                    )
                }
                Spacer(Modifier.width(StyleMetrics.heroButtonGap))
                Box(
                    modifier = Modifier
                        .size(StyleMetrics.heroButton)
                        .clip(if (style.surfaceKind == SurfaceKind.BRUTAL) RoundedCornerShape(6.dp) else CircleShape)
                        .background(ink.arrowBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = LocalAppIcons.current.arrowForward,
                        contentDescription = null,
                        tint = ink.arrowTint,
                        modifier = Modifier.size(StyleMetrics.heroButtonIcon),
                    )
                }
            }
        }
    }
}

/** The editorial accent bar along the start edge, inside the start padding. */
private fun DrawScope.drawStartBar(color: Color) {
    val w = StyleMetrics.heroBar.toPx()
    val x = if (layoutDirection == LayoutDirection.Rtl) size.width - w else 0f
    drawRect(color, topLeft = Offset(x, 0f), size = Size(w, size.height))
}

/** The accent dot before the hero label, in the card's start padding, centred on the label's line. */
private fun DrawScope.drawHeroDot(color: Color) {
    val back = (StyleMetrics.heroHorizontal - StyleMetrics.heroDotCentreX).toPx()
    val x = if (layoutDirection == LayoutDirection.Rtl) size.width + back else -back
    drawCircle(color, radius = StyleMetrics.heroDot.toPx() / 2f, center = Offset(x, size.height / 2f))
}
