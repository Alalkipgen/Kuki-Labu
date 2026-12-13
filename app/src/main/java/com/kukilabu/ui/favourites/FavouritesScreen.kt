package com.kukilabu.ui.favourites

import android.text.format.DateFormat
import android.text.format.DateUtils
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kukilabu.app.R
import com.kukilabu.di.AppContainer
import com.kukilabu.domain.BookOrder
import com.kukilabu.domain.HistoryDay
import com.kukilabu.domain.HistoryDays
import com.kukilabu.domain.TitleCase
import com.kukilabu.domain.model.BookInfo
import com.kukilabu.domain.model.EntryKey
import com.kukilabu.domain.model.EntryRow
import com.kukilabu.domain.model.HistoryItem
import com.kukilabu.domain.model.HymnSummary
import com.kukilabu.ui.components.EmptyStateCard
import com.kukilabu.ui.components.FitChipRow
import com.kukilabu.ui.components.PanelListRow
import com.kukilabu.ui.components.PanelRowNumber
import com.kukilabu.ui.components.ScreenTitle
import com.kukilabu.ui.components.SectionHeader
import com.kukilabu.ui.components.StyledSegmentedTrack
import com.kukilabu.ui.components.UndoSnackbar
import com.kukilabu.ui.components.rememberHymnNumberWidth
import com.kukilabu.ui.setlists.SetlistDetailContent
import com.kukilabu.ui.setlists.SetlistsContent
import com.kukilabu.ui.theme.LocalAppIcons
import com.kukilabu.ui.theme.LocalAppStyle
import com.kukilabu.ui.theme.PanelPosition
import java.util.Calendar
import java.util.Date
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** One History row: the hymn, when it was last opened, and its summary (null once withdrawn from the book). */
data class HistoryRow(val item: HistoryItem, val summary: HymnSummary?)

class FavouritesViewModel(private val container: AppContainer) : ViewModel() {

    /** The books in chip order: Houbungla, Ladeilhen, Lachom, then the rest. */
    val books: StateFlow<List<BookInfo>> = container.repository.books()
        .map { BookOrder.sorted(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /**
     * Favourites in the chip order of their books, then by number. A hymn
     * withdrawn from the book keeps a row so it can be removed. Null until
     * the first load, so the empty state never flashes.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    val favourites: StateFlow<List<EntryRow>?> = combine(
        container.repository.favouriteKeys(),
        container.repository.books().map { BookOrder.sorted(it) },
    ) { keys, books ->
        val order = books.withIndex().associate { (i, book) -> book.id to i }
        keys.sortedWith(compareBy<EntryKey>({ order[it.bookId] ?: Int.MAX_VALUE }, { it.number }))
    }
        .distinctUntilChanged()
        .mapLatest { container.repository.entryRows(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** History, newest first, each with its summary. Null until the first load. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val history: StateFlow<List<HistoryRow>?> = container.repository.history()
        .mapLatest { items ->
            val summaries = container.repository.entryRows(items.map { it.key }).associate { it.key to it.summary }
            items.map { HistoryRow(it, summaries[it.key]) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun removeFavourite(key: EntryKey) {
        viewModelScope.launch { container.repository.setFavourite(key, false) }
    }

    /** Undo of a removed favourite: favourites are listed by book and number, so it returns to its old place. */
    fun restoreFavourite(key: EntryKey) {
        viewModelScope.launch { container.repository.setFavourite(key, true) }
    }

    /** Clears History and returns what it held, for Undo. */
    fun clearHistory(): List<HistoryItem> {
        val previous = history.value.orEmpty().map { it.item }
        viewModelScope.launch { container.repository.clearHistory() }
        return previous
    }

    fun restoreHistory(items: List<HistoryItem>) {
        viewModelScope.launch { container.repository.restoreHistory(items) }
    }

    fun removeHistoryEntry(key: EntryKey) {
        viewModelScope.launch { container.repository.removeFromHistory(key) }
    }
}

/** The Saved tab's three sections, in order. */
enum class SavedSegment(@StringRes val label: Int) {
    FAVOURITES(R.string.favourites_title),
    SETLISTS(R.string.setlists_title),
    HISTORY(R.string.history_title),
}

/** A change the snackbar can still undo; [id] restarts its timer. */
private sealed interface SavedUndo {
    val id: Long

    data class Favourite(val key: EntryKey, override val id: Long = System.nanoTime()) : SavedUndo

    data class History(val items: List<HistoryItem>, override val id: Long = System.nanoTime()) : SavedUndo
}

/**
 * The Saved tab: a big title, then Favourites · Setlists · History.
 * The route and the kukilabu://favourites deep link keep the old
 * "favourites" name, so launcher shortcuts still land on Favourites
 * (see docs/DECISIONS.md).
 */
@Composable
fun FavouritesScreen(
    container: AppContainer,
    onOpenHymn: (String, Int) -> Unit,
    onPlaySetlist: (bookId: String, number: Int, setlistId: Long) -> Unit,
    onBrowseLibrary: () -> Unit,
) {
    val vm: FavouritesViewModel = viewModel { FavouritesViewModel(container) }
    val books by vm.books.collectAsStateWithLifecycle()
    val favourites by vm.favourites.collectAsStateWithLifecycle()
    val history by vm.history.collectAsStateWithLifecycle()
    var segment by rememberSaveable { mutableStateOf(SavedSegment.FAVOURITES) }
    var favouritesBook by rememberSaveable { mutableStateOf<String?>(null) }
    var historyBook by rememberSaveable { mutableStateOf<String?>(null) }
    var openSetlistId by rememberSaveable { mutableStateOf<Long?>(null) }
    var undo by remember { mutableStateOf<SavedUndo?>(null) }

    BackHandler(enabled = segment == SavedSegment.SETLISTS && openSetlistId != null) {
        openSetlistId = null
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            ScreenTitle(stringResource(R.string.saved_title))
            StyledSegmentedTrack(
                options = SavedSegment.entries,
                selected = segment,
                labelOf = { stringResource(it.label) },
                onSelect = { picked ->
                    // Tapping Setlists again inside a setlist goes back to all setlists.
                    if (picked == SavedSegment.SETLISTS && segment == SavedSegment.SETLISTS) openSetlistId = null
                    segment = picked
                },
                large = true,
                modifier = Modifier.padding(horizontal = 14.dp),
            )
            val content = Modifier
                .weight(1f)
                .fillMaxWidth()
            when (segment) {
                SavedSegment.FAVOURITES -> FavouritesList(
                    rows = favourites,
                    books = books,
                    selectedBook = favouritesBook,
                    onSelectBook = { favouritesBook = it },
                    onOpen = { onOpenHymn(it.bookId, it.number) },
                    onRemove = { key ->
                        vm.removeFavourite(key)
                        undo = SavedUndo.Favourite(key)
                    },
                    onBrowseLibrary = onBrowseLibrary,
                    modifier = content,
                )

                SavedSegment.SETLISTS -> {
                    val id = openSetlistId
                    if (id == null) {
                        SetlistsContent(
                            container = container,
                            onOpenSetlist = { openSetlistId = it },
                            onPlay = onPlaySetlist,
                            modifier = content,
                        )
                    } else {
                        SetlistDetailContent(
                            container = container,
                            setlistId = id,
                            onBack = { openSetlistId = null },
                            onPlayEntry = { b, n -> onPlaySetlist(b, n, id) },
                            modifier = content,
                        )
                    }
                }

                SavedSegment.HISTORY -> HistoryList(
                    rows = history,
                    books = books,
                    selectedBook = historyBook,
                    onSelectBook = { historyBook = it },
                    onOpen = { onOpenHymn(it.bookId, it.number) },
                    onRemoveWithdrawn = { vm.removeHistoryEntry(it) },
                    onClear = { undo = SavedUndo.History(vm.clearHistory()) },
                    modifier = content,
                )
            }
        }

        undo?.let { pending ->
            UndoSnackbar(
                message = stringResource(
                    when (pending) {
                        is SavedUndo.Favourite -> R.string.favourites_removed
                        is SavedUndo.History -> R.string.history_cleared
                    },
                ),
                actionLabel = stringResource(R.string.undo),
                onAction = {
                    when (pending) {
                        is SavedUndo.Favourite -> vm.restoreFavourite(pending.key)
                        is SavedUndo.History -> vm.restoreHistory(pending.items)
                    }
                    undo = null
                },
                onTimeout = { undo = null },
                key = pending.id,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}

private val ListPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 96.dp)
private val RowTitleStyle = TextStyle(fontSize = 16.sp, lineHeight = 21.sp)

@Composable
private fun FavouritesList(
    rows: List<EntryRow>?,
    books: List<BookInfo>,
    selectedBook: String?,
    onSelectBook: (String?) -> Unit,
    onOpen: (HymnSummary) -> Unit,
    onRemove: (EntryKey) -> Unit,
    onBrowseLibrary: () -> Unit,
    modifier: Modifier,
) {
    if (rows == null) {
        Box(modifier)
        return
    }
    val bookTitles = remember(books) { books.associate { it.id to it.title } }
    val visible = remember(rows, selectedBook) {
        if (selectedBook == null) rows else rows.filter { it.key.bookId == selectedBook }
    }
    val numberWidth = max(40.dp, rememberHymnNumberWidth(visible.maxOfOrNull { it.key.number } ?: 0))
    Column(modifier) {
        if (rows.isNotEmpty() && books.size > 1) {
            BookChips(books, selectedBook, onSelectBook)
        }
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = ListPadding,
        ) {
            when {
                rows.isEmpty() -> item(key = "empty") {
                    EmptyStateCard(
                        icon = LocalAppIcons.current.favouriteBorder,
                        title = stringResource(R.string.favourites_empty_title),
                        body = stringResource(R.string.favourites_hint),
                        action = stringResource(R.string.browse_library),
                        onAction = onBrowseLibrary,
                    )
                }

                visible.isEmpty() -> item(key = "none_in_book") {
                    SavedMessage(
                        stringResource(R.string.favourites_none_in_book, bookTitles[selectedBook] ?: selectedBook.orEmpty()),
                    )
                }

                else -> {
                    itemsIndexed(visible, key = { _, row -> "fav/${row.key.bookId}/${row.key.number}" }) { i, row ->
                        FavouriteRow(
                            row = row,
                            bookTitle = bookTitles[row.key.bookId] ?: row.key.bookId,
                            position = PanelPosition.of(i, visible.size),
                            numberWidth = numberWidth,
                            onOpen = onOpen,
                            onRemove = onRemove,
                        )
                    }
                    item(key = "hint") { FavouritesHint() }
                }
            }
        }
    }
}

@Composable
private fun FavouriteRow(
    row: EntryRow,
    bookTitle: String,
    position: PanelPosition,
    numberWidth: Dp,
    onOpen: (HymnSummary) -> Unit,
    onRemove: (EntryKey) -> Unit,
) {
    val hymn = row.summary
    PanelListRow(position = position, onClick = hymn?.let { { onOpen(it) } }) {
        EntryText(row.key.number, hymn?.title, bookTitle, numberWidth)
        IconButton(onClick = { onRemove(row.key) }) {
            if (hymn != null) {
                Icon(
                    imageVector = LocalAppIcons.current.favourites,
                    contentDescription = stringResource(R.string.reader_fav_remove),
                    tint = LocalAppStyle.current.heartColor,
                    modifier = Modifier.size(24.dp),
                )
            } else {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = stringResource(R.string.entry_remove),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** Number, Title Case title (two lines at most) and book; a withdrawn hymn says so in place of its title. */
@Composable
private fun RowScope.EntryText(number: Int, title: String?, bookTitle: String, numberWidth: Dp) {
    val display = remember(title) { title?.let { TitleCase.display(it) } }
    PanelRowNumber(number, numberWidth)
    Spacer(Modifier.width(6.dp))
    Column(Modifier.weight(1f)) {
        Text(
            text = display ?: stringResource(R.string.entry_withdrawn),
            style = RowTitleStyle,
            color = if (display != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = bookTitle,
            fontSize = 13.5.sp,
            lineHeight = 18.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** "♡ Tap the heart on any hymn to save it here", under the favourites. */
@Composable
private fun FavouritesHint() {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, top = 16.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = LocalAppIcons.current.favouriteBorder,
            contentDescription = null,
            tint = muted,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(text = stringResource(R.string.favourites_hint), fontSize = 14.sp, lineHeight = 19.sp, color = muted)
    }
}

@Composable
private fun HistoryList(
    rows: List<HistoryRow>?,
    books: List<BookInfo>,
    selectedBook: String?,
    onSelectBook: (String?) -> Unit,
    onOpen: (HymnSummary) -> Unit,
    onRemoveWithdrawn: (EntryKey) -> Unit,
    onClear: () -> Unit,
    modifier: Modifier,
) {
    if (rows == null) {
        Box(modifier)
        return
    }
    val context = LocalContext.current
    val bookTitles = remember(books) { books.associate { it.id to it.title } }
    val visible = remember(rows, selectedBook) {
        if (selectedBook == null) rows else rows.filter { it.item.key.bookId == selectedBook }
    }
    val groups = remember(visible) {
        val (today, yesterday) = localMidnights()
        val byKey = visible.associateBy { it.item.key }
        HistoryDays.group(visible.map { it.item }, today, yesterday)
            .map { (day, items) -> day to items.mapNotNull { byKey[it.key] } }
    }
    val timeFormat = remember(context) { DateFormat.getTimeFormat(context) }
    val numberWidth = max(40.dp, rememberHymnNumberWidth(visible.maxOfOrNull { it.item.key.number } ?: 0))
    Column(modifier) {
        if (rows.isNotEmpty() && books.size > 1) {
            BookChips(books, selectedBook, onSelectBook)
        }
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = ListPadding,
        ) {
            when {
                rows.isEmpty() -> item(key = "empty") {
                    EmptyStateCard(
                        icon = LocalAppIcons.current.history,
                        title = stringResource(R.string.history_empty_title),
                        body = stringResource(R.string.history_empty_body),
                    )
                }

                visible.isEmpty() -> item(key = "none_in_book") {
                    SavedMessage(
                        stringResource(R.string.history_none_in_book, bookTitles[selectedBook] ?: selectedBook.orEmpty()),
                    )
                }

                else -> groups.forEachIndexed { g, (day, dayRows) ->
                    item(key = "day/$day") {
                        // Clear history sits on the first group, and only when every book is shown.
                        val clearable = g == 0 && selectedBook == null
                        SectionHeader(
                            title = stringResource(day.label()),
                            action = if (clearable) stringResource(R.string.history_clear) else null,
                            onAction = if (clearable) onClear else null,
                        )
                    }
                    itemsIndexed(dayRows, key = { _, row -> "hist/${row.item.key.bookId}/${row.item.key.number}" }) { i, row ->
                        val time = if (day == HistoryDay.EARLIER) {
                            DateUtils.formatDateTime(
                                context,
                                row.item.viewedAt,
                                DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH,
                            )
                        } else {
                            timeFormat.format(Date(row.item.viewedAt))
                        }
                        HistoryEntryRow(
                            row = row,
                            time = time,
                            bookTitle = bookTitles[row.item.key.bookId] ?: row.item.key.bookId,
                            position = PanelPosition.of(i, dayRows.size),
                            numberWidth = numberWidth,
                            onOpen = onOpen,
                            onRemoveWithdrawn = onRemoveWithdrawn,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryEntryRow(
    row: HistoryRow,
    time: String,
    bookTitle: String,
    position: PanelPosition,
    numberWidth: Dp,
    onOpen: (HymnSummary) -> Unit,
    onRemoveWithdrawn: (EntryKey) -> Unit,
) {
    val hymn = row.summary
    PanelListRow(position = position, onClick = hymn?.let { { onOpen(it) } }) {
        EntryText(row.item.key.number, hymn?.title, bookTitle, numberWidth)
        Spacer(Modifier.width(8.dp))
        if (hymn != null) {
            Text(
                text = time,
                fontSize = 13.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        } else {
            IconButton(onClick = { onRemoveWithdrawn(row.item.key) }) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = stringResource(R.string.entry_remove),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@StringRes
private fun HistoryDay.label(): Int = when (this) {
    HistoryDay.TODAY -> R.string.history_today
    HistoryDay.YESTERDAY -> R.string.history_yesterday
    HistoryDay.EARLIER -> R.string.history_earlier
}

/** Local midnight today and yesterday, from the device calendar (a daylight-saving day is still one day). */
private fun localMidnights(): Pair<Long, Long> {
    val calendar = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val today = calendar.timeInMillis
    calendar.add(Calendar.DAY_OF_YEAR, -1)
    return today to calendar.timeInMillis
}

/** The All · Houbungla · Ladeilhen · Lachom chips, in the quieter Saved style. */
@Composable
private fun BookChips(books: List<BookInfo>, selected: String?, onSelect: (String?) -> Unit) {
    val allLabel = stringResource(R.string.search_book_all)
    val titles = remember(books) { books.associate { it.id to it.title } }
    FitChipRow(
        options = listOf<String?>(null) + books.map { it.id },
        selected = selected,
        labelOf = { id -> if (id == null) allLabel else titles[id] ?: id },
        onSelect = onSelect,
        soft = true,
        groupLabel = stringResource(R.string.saved_book_filter),
        modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 12.dp),
    )
}

@Composable
private fun SavedMessage(text: String) {
    Text(
        text = text,
        fontSize = 15.5.sp,
        lineHeight = 22.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 28.dp),
    )
}
