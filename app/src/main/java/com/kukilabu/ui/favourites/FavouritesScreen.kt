package com.kukilabu.ui.favourites

import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.Lifecycle
import com.kukilabu.ui.theme.AppType
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import android.text.format.DateFormat
import android.text.format.DateUtils
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import com.kukilabu.domain.BookShortName
import com.kukilabu.ui.components.StyledSegmentedTrack
import com.kukilabu.ui.theme.panelSegment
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kukilabu.app.R
import com.kukilabu.di.AppContainer
import com.kukilabu.domain.HistoryDay
import com.kukilabu.domain.HistoryDays
import com.kukilabu.domain.TitleCase
import com.kukilabu.domain.model.BookInfo
import com.kukilabu.domain.model.EntryKey
import androidx.compose.foundation.layout.ColumnScope
import kotlinx.coroutines.flow.Flow
import androidx.compose.ui.res.pluralStringResource
import com.kukilabu.domain.model.DeletedCollection
import com.kukilabu.domain.model.RemovedFavourite
import com.kukilabu.domain.model.FavouriteCollection
import com.kukilabu.domain.model.EntryRow
import com.kukilabu.domain.model.HistoryItem
import com.kukilabu.domain.model.HymnSummary
import com.kukilabu.ui.components.CategoryPager
import com.kukilabu.ui.components.EmptyStateCard
import com.kukilabu.ui.components.PanelListRow
import com.kukilabu.ui.components.PanelRowNumber
import com.kukilabu.ui.components.ScreenTitle
import com.kukilabu.ui.components.SectionHeader
import com.kukilabu.ui.components.LocalDockInset
import com.kukilabu.ui.components.fadeBottom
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
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import com.kukilabu.ui.components.rememberAppHaptics
import com.kukilabu.ui.theme.Symbols

/** One History row: the hymn, when it was last opened, and its summary (null once withdrawn from the book). */
data class HistoryRow(val item: HistoryItem, val summary: HymnSummary?)

class FavouritesViewModel(private val container: AppContainer) : ViewModel() {

    /** The books in chip order: Houbungla, Ladeilhen, Lachom, then the rest. */
    val books: StateFlow<List<BookInfo>> = container.repository.books()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /**
     * Favourites in the chip order of their books, then by number. A hymn
     * withdrawn from the book keeps a row so it can be removed. Null until
     * the first load, so the empty state never flashes.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    val favourites: StateFlow<List<EntryRow>?> = combine(
        container.repository.favouriteKeys(),
        container.repository.books(),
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

    /** The collections, oldest first; null until the first load. */
    val collections: StateFlow<List<FavouriteCollection>?> = container.repository.collections()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** A collection's hymns, ordered like Favourites. */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun collectionRows(collectionId: Long): Flow<List<EntryRow>> = combine(
        container.repository.collectionEntries(collectionId),
        container.repository.books(),
    ) { keys, books ->
        val order = books.withIndex().associate { (i, book) -> book.id to i }
        keys.sortedWith(compareBy<EntryKey>({ order[it.bookId] ?: Int.MAX_VALUE }, { it.number }))
    }
        .distinctUntilChanged()
        .mapLatest { container.repository.entryRows(it) }

    /** Un-favourites [key], which also takes it out of every collection; [then] gets what Undo puts back. */
    fun removeFavourite(key: EntryKey, then: (RemovedFavourite) -> Unit) {
        container.write { container.repository.removeFavourite(key)?.let(then) }
    }

    /** Undo of a removed favourite: favourites are listed by book and number, so it returns to its old place. */
    fun restoreFavourite(removed: RemovedFavourite) {
        container.write { container.repository.restoreFavourite(removed) }
    }

    fun removeFromCollection(collectionId: Long, key: EntryKey) {
        container.write { container.repository.removeFromCollection(collectionId, key) }
    }

    fun restoreToCollection(collectionId: Long, key: EntryKey) {
        container.write { container.repository.addToCollection(collectionId, key) }
    }

    fun renameCollection(collectionId: Long, name: String) {
        container.write { container.repository.renameCollection(collectionId, name) }
    }

    fun deleteCollection(collectionId: Long, then: (DeletedCollection) -> Unit) {
        container.write { container.repository.deleteCollection(collectionId)?.let(then) }
    }

    fun restoreCollection(deleted: DeletedCollection) {
        container.write { container.repository.restoreCollection(deleted) }
    }

    /** Clears History and returns what it held, for Undo. */
    fun clearHistory(): List<HistoryItem> {
        val previous = history.value.orEmpty().map { it.item }
        container.write { container.repository.clearHistory() }
        return previous
    }

    fun restoreHistory(items: List<HistoryItem>) {
        container.write { container.repository.restoreHistory(items) }
    }

    fun removeHistoryEntry(key: EntryKey) {
        container.write { container.repository.removeFromHistory(key) }
    }

    /** The Favourites tip is shown until closed once (D-52); null until known, so it never flashes. */
    val tipDismissed: StateFlow<Boolean?> = container.settingsStore.settings
        .map { it.favouritesTipDismissed }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun dismissTip() {
        container.write { container.settingsStore.setFavouritesTipDismissed() }
    }
}

/** The Saved tab's three sections, in order. */
enum class SavedSegment(@StringRes val label: Int) {
    FAVOURITES(R.string.favourites_title),
    SETLISTS(R.string.setlists_title),
    HISTORY(R.string.history_title),
}

/** The pages under the Saved tabs, one per tab; UI tests swipe on it. */
const val SAVED_PAGER_TEST_TAG = "saved_pager"

/** A change the snackbar can still undo; [id] restarts its timer. */
private sealed interface SavedUndo {
    val id: Long

    data class Favourite(val removed: RemovedFavourite, override val id: Long = System.nanoTime()) : SavedUndo

    data class FromCollection(
        val collectionId: Long,
        val name: String,
        val key: EntryKey,
        override val id: Long = System.nanoTime(),
    ) : SavedUndo

    data class Collection(val deleted: DeletedCollection, override val id: Long = System.nanoTime()) : SavedUndo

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
    val tipDismissed by vm.tipDismissed.collectAsStateWithLifecycle()
    var segment by rememberSaveable { mutableStateOf(SavedSegment.FAVOURITES) }
    var favouritesBook by rememberSaveable { mutableStateOf<String?>(null) }
    val collections by vm.collections.collectAsStateWithLifecycle()
    var collectionId by rememberSaveable { mutableStateOf<Long?>(null) }
    var renaming by remember { mutableStateOf<FavouriteCollection?>(null) }
    // A collection deleted here or on another phone: back to All.
    val openCollection = collections?.firstOrNull { it.id == collectionId }
    LaunchedEffect(collections, collectionId) {
        if (collections != null && collectionId != null && openCollection == null) collectionId = null
    }
    val collectionRows by remember(collectionId) {
        collectionId?.let(vm::collectionRows) ?: flowOf(null)
    }.collectAsStateWithLifecycle(null)
    var historyBook by rememberSaveable { mutableStateOf<String?>(null) }
    var openSetlistId by rememberSaveable { mutableStateOf<Long?>(null) }
    var undo by remember { mutableStateOf<SavedUndo?>(null) }
    val haptics = rememberAppHaptics()

    BackHandler(enabled = segment == SavedSegment.SETLISTS && openSetlistId != null) {
        openSetlistId = null
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            ScreenTitle(stringResource(R.string.saved_title))
            SavedTabs(
                selected = segment,
                onSelect = { picked ->
                    // Tapping Setlists again inside a setlist goes back to all setlists.
                    if (picked == SavedSegment.SETLISTS && segment == SavedSegment.SETLISTS) openSetlistId = null
                    segment = picked
                },
                modifier = Modifier.padding(horizontal = 14.dp),
            )
            // A sideways swipe on the list moves to the next tab and the
            // tabs follow; each page keeps its own scroll.
            CategoryPager(
                categories = SavedSegment.entries,
                selected = segment,
                onSelect = { segment = it },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag(SAVED_PAGER_TEST_TAG),
                key = { it.name },
            ) { page ->
                val content = Modifier.fillMaxSize()
                when (page) {
                    SavedSegment.FAVOURITES -> FavouritesList(
                        rows = favourites,
                        books = books,
                        selectedBook = favouritesBook,
                        onSelectBook = { favouritesBook = it },
                        onOpen = { onOpenHymn(it.bookId, it.number) },
                        onRemove = { key ->
                            haptics.toggle(false)
                            vm.removeFavourite(key) { undo = SavedUndo.Favourite(it) }
                        },
                        onBrowseLibrary = onBrowseLibrary,
                        showTip = tipDismissed == false,
                        onDismissTip = vm::dismissTip,
                        modifier = content,
                        collections = collections.orEmpty(),
                        openCollection = openCollection,
                        collectionRows = collectionRows,
                        onSelectCollection = { collectionId = it },
                        onRenameCollection = { renaming = it },
                        onDeleteCollection = { collection ->
                            vm.deleteCollection(collection.id) { undo = SavedUndo.Collection(it) }
                        },
                        onRemoveFromCollection = { key ->
                            openCollection?.let { c ->
                                vm.removeFromCollection(c.id, key)
                                undo = SavedUndo.FromCollection(c.id, c.name, key)
                            }
                        },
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
        }

        undo?.let { pending ->
            UndoSnackbar(
                message = when (pending) {
                    is SavedUndo.Favourite -> pending.removed.collectionIds.size.let { left ->
                        if (left == 0) stringResource(R.string.favourites_removed)
                        else pluralStringResource(R.plurals.favourites_removed_with_collections, left, left)
                    }
                    is SavedUndo.FromCollection -> stringResource(R.string.collection_removed_entry, pending.name)
                    is SavedUndo.Collection -> stringResource(R.string.collection_deleted, pending.deleted.name)
                    is SavedUndo.History -> stringResource(R.string.history_cleared)
                },
                actionLabel = stringResource(R.string.undo),
                onAction = {
                    when (pending) {
                        is SavedUndo.Favourite -> vm.restoreFavourite(pending.removed)
                        is SavedUndo.FromCollection -> vm.restoreToCollection(pending.collectionId, pending.key)
                        is SavedUndo.Collection -> vm.restoreCollection(pending.deleted)
                        is SavedUndo.History -> vm.restoreHistory(pending.items)
                    }
                    undo = null
                },
                onTimeout = { undo = null },
                key = pending.id,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = LocalDockInset.current),
            )
        }
    }

    renaming?.let { collection ->
        RenameCollectionDialog(
            collection = collection,
            others = collections.orEmpty(),
            onRename = { name ->
                vm.renameCollection(collection.id, name)
                renaming = null
            },
            onDismiss = { renaming = null },
        )
    }
}

/** The lists' padding: the bottom clears the floating dock the lists run under (D-52). */
@Composable
private fun listPadding() = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = LocalDockInset.current + 26.dp)

/**
 * Favourites · Setlists · History as underline tabs (D-52): the selected
 * one in the accent colour with a 3 dp bar under its label, on a faint
 * full-width divider. Labels are Medium whether selected or not, so
 * nothing shifts when the tab changes. The tabs share the width equally
 * when the labels fit; at large font sizes each tab takes its label's
 * width, and when even that is too wide the row scrolls sideways
 * (Material's scrollable tabs) instead of cutting a label short.
 */
@Composable
private fun SavedTabs(selected: SavedSegment, onSelect: (SavedSegment) -> Unit, modifier: Modifier = Modifier) {
    val accent = MaterialTheme.colorScheme.primary
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val divider = muted.copy(alpha = 0.18f)
    val haptics = rememberAppHaptics()
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val labels = SavedSegment.entries.map { stringResource(it.label) }
    val tabStyle = AppType.button
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val full = maxWidth
        val n = labels.size
        val textWidths = remember(labels, tabStyle, density) {
            labels.map { with(density) { measurer.measure(it, tabStyle, maxLines = 1).size.width.toDp() } }
        }
        val natural = textWidths.map { it + SavedTabPad * 2 }
        val naturalSum = natural.fold(0.dp) { acc, w -> acc + w }
        val equal = full / n
        val widths = when {
            natural.all { it <= equal } -> List(n) { equal }
            naturalSum <= full -> natural.map { it + (full - naturalSum) / n }
            else -> natural
        }
        val total = widths.fold(0.dp) { acc, w -> acc + w }
        val scrolls = total > full
        val starts = widths.runningFold(0.dp) { acc, w -> acc + w }
        val index = selected.ordinal
        val barWidth = (textWidths[index] + 12.dp).coerceAtMost(widths[index])
        val barX by animateDpAsState(starts[index] + (widths[index] - barWidth) / 2, label = "tabBarX")
        val barW by animateDpAsState(barWidth, label = "tabBarWidth")
        val scroll = rememberScrollState()
        LaunchedEffect(index, scrolls) {
            if (scrolls) {
                val target = starts[index] - (full - widths[index]) / 2
                scroll.animateScrollTo(with(density) { target.coerceAtLeast(0.dp).roundToPx() })
            }
        }
        Box(Modifier.fillMaxWidth().then(if (scrolls) Modifier.horizontalScroll(scroll) else Modifier)) {
            Row(
                modifier = Modifier
                    .width(total)
                    .selectableGroup()
                    .drawBehind {
                        val y = size.height - 0.5.dp.toPx()
                        drawLine(divider, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
                    },
            ) {
                SavedSegment.entries.forEachIndexed { i, segment ->
                    val isSelected = segment == selected
                    Box(
                        modifier = Modifier
                            .width(widths[i])
                            .heightIn(min = 50.dp)
                            .selectable(
                                selected = isSelected,
                                role = Role.Tab,
                                onClick = {
                                    if (!isSelected) haptics.segment()
                                    onSelect(segment)
                                },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = labels[i],
                            style = tabStyle,
                            color = if (isSelected) accent else muted,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                        )
                    }
                }
            }
            Box(
                Modifier
                    .align(Alignment.BottomStart)
                    .offset(x = barX)
                    .width(barW)
                    .height(3.dp)
                    .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                    .background(accent),
            )
        }
    }
}

private val SavedTabPad = 12.dp

@Composable
internal fun FavouritesList(
    rows: List<EntryRow>?,
    books: List<BookInfo>,
    selectedBook: String?,
    onSelectBook: (String?) -> Unit,
    onOpen: (HymnSummary) -> Unit,
    onRemove: (EntryKey) -> Unit,
    onBrowseLibrary: () -> Unit,
    showTip: Boolean,
    onDismissTip: () -> Unit,
    modifier: Modifier,
    collections: List<FavouriteCollection> = emptyList(),
    openCollection: FavouriteCollection? = null,
    collectionRows: List<EntryRow>? = null,
    onSelectCollection: (Long?) -> Unit = {},
    onRenameCollection: (FavouriteCollection) -> Unit = {},
    onDeleteCollection: (FavouriteCollection) -> Unit = {},
    onRemoveFromCollection: (EntryKey) -> Unit = {},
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
        if (collections.isNotEmpty()) {
            CollectionChips(
                collections = collections,
                selected = openCollection?.id,
                onSelect = onSelectCollection,
                onRename = onRenameCollection,
                onDelete = onDeleteCollection,
            )
        }
        if (openCollection != null) {
            CollectionList(
                collection = openCollection,
                rows = collectionRows,
                bookTitles = bookTitles,
                onOpen = onOpen,
                onRemove = onRemove,
                onRemoveFromCollection = onRemoveFromCollection,
            )
            return@Column
        }
        if (rows.isNotEmpty() && books.size > 1) {
            BookBar(books, selectedBook, onSelectBook)
        }
        // One list per book, so each starts at its first row (see BookBar).
        key(selectedBook) {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .fadeBottom(LocalDockInset.current + 46.dp),
                contentPadding = listPadding(),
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
                        if (showTip) item(key = "tip") { FavouritesTip(onDismiss = onDismissTip) }
                    }
                }
            }
        }
    }
}

/**
 * One collection's hymns, ordered like Favourites (no book bar: the
 * chips already chose). Each row has Remove from <collection> beside its
 * heart; the heart still un-favourites, which leaves every collection.
 */
@Composable
private fun ColumnScope.CollectionList(
    collection: FavouriteCollection,
    rows: List<EntryRow>?,
    bookTitles: Map<String, String>,
    onOpen: (HymnSummary) -> Unit,
    onRemove: (EntryKey) -> Unit,
    onRemoveFromCollection: (EntryKey) -> Unit,
) {
    if (rows == null) return
    val numberWidth = max(40.dp, rememberHymnNumberWidth(rows.maxOfOrNull { it.key.number } ?: 0))
    // One list per collection, so each starts at its first row.
    key(collection.id) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .fadeBottom(LocalDockInset.current + 46.dp),
            contentPadding = listPadding(),
        ) {
            if (rows.isEmpty()) {
                item(key = "empty") { SavedMessage(stringResource(R.string.collection_empty, collection.name)) }
            } else {
                itemsIndexed(rows, key = { _, row -> "col/${row.key.bookId}/${row.key.number}" }) { i, row ->
                    FavouriteRow(
                        row = row,
                        bookTitle = bookTitles[row.key.bookId] ?: row.key.bookId,
                        position = PanelPosition.of(i, rows.size),
                        numberWidth = numberWidth,
                        onOpen = onOpen,
                        onRemove = onRemove,
                        removeFrom = collection.name,
                        onRemoveFromCollection = onRemoveFromCollection,
                    )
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
    /** The open collection's name: the row then also offers Remove from it. */
    removeFrom: String? = null,
    onRemoveFromCollection: (EntryKey) -> Unit = {},
) {
    val hymn = row.summary
    PanelListRow(position = position, onClick = hymn?.let { { onOpen(it) } }) {
        EntryText(row.key.number, hymn?.title, subtitle = bookTitle, numberWidth = numberWidth)
        if (removeFrom != null) {
            IconButton(onClick = { onRemoveFromCollection(row.key) }) {
                Icon(
                    imageVector = Symbols.Remove,
                    contentDescription = stringResource(R.string.collection_remove_entry, removeFrom),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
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
                    imageVector = Symbols.Close,
                    contentDescription = stringResource(R.string.entry_remove),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/**
 * Number, Title Case title (two lines at most) and a one-line subtitle
 * under it: the book, or "Houbungla · 10:31 PM" in History (D-52); a
 * withdrawn hymn says so in place of its title.
 */
@Composable
private fun RowScope.EntryText(number: Int, title: String?, subtitle: String, numberWidth: Dp) {
    val display = remember(title) { title?.let { TitleCase.display(it) } }
    PanelRowNumber(number, numberWidth)
    Spacer(Modifier.width(6.dp))
    Column(Modifier.weight(1f)) {
        Text(
            text = display ?: stringResource(R.string.entry_withdrawn),
            style = AppType.rowTitle,
            color = if (display != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = subtitle,
            style = AppType.supporting,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** "♡ Tip: tap the heart on any hymn…" under the favourites, with × to close it for good (D-52). */
@Composable
private fun FavouritesTip(onDismiss: () -> Unit) {
    val style = LocalAppStyle.current
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp)
            .panelSegment(style, PanelPosition.ONLY, 18.dp)
            .padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = LocalAppIcons.current.favouriteBorder,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = stringResource(R.string.favourites_tip),
            style = AppType.supporting,
            color = muted,
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 6.dp),
        )
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onDismiss),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Symbols.Close,
                contentDescription = stringResource(R.string.favourites_tip_dismiss),
                tint = muted,
                modifier = Modifier.size(19.dp),
            )
        }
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
    // Today and Yesterday move on at midnight: checked again whenever the app comes back.
    var midnights by remember { mutableStateOf(localMidnights()) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { midnights = localMidnights() }
    val groups = remember(visible, midnights) {
        val (today, yesterday) = midnights
        val byKey = visible.associateBy { it.item.key }
        HistoryDays.group(visible.map { it.item }, today, yesterday)
            .map { (day, items) -> day to items.mapNotNull { byKey[it.key] } }
    }
    val timeFormat = remember(context) { DateFormat.getTimeFormat(context) }
    val numberWidth = max(40.dp, rememberHymnNumberWidth(visible.maxOfOrNull { it.item.key.number } ?: 0))
    Column(modifier) {
        if (rows.isNotEmpty() && books.size > 1) {
            BookBar(books, selectedBook, onSelectBook)
        }
        // One list per book, so each starts at its first row (see BookBar).
        key(selectedBook) {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .fadeBottom(LocalDockInset.current + 46.dp),
                contentPadding = listPadding(),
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
                                subtitle = stringResource(
                                    R.string.history_row_subtitle,
                                    bookTitles[row.item.key.bookId] ?: row.item.key.bookId,
                                    time,
                                ),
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
}

@Composable
private fun HistoryEntryRow(
    row: HistoryRow,
    subtitle: String,
    position: PanelPosition,
    numberWidth: Dp,
    onOpen: (HymnSummary) -> Unit,
    onRemoveWithdrawn: (EntryKey) -> Unit,
) {
    val hymn = row.summary
    PanelListRow(position = position, onClick = hymn?.let { { onOpen(it) } }) {
        EntryText(row.item.key.number, hymn?.title, subtitle = subtitle, numberWidth = numberWidth)
        if (hymn == null) {
            IconButton(onClick = { onRemoveWithdrawn(row.item.key) }) {
                Icon(
                    imageVector = Symbols.Close,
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

/**
 * All · Houbungla · Ladeilhen · Lachom: the same book bar as the Library's
 * tabs and Search. Each choice gets a list of its own that starts at its
 * first row: one shared list kept the row that was first in view, so
 * going back to All left the rows above it scrolled out of sight.
 */
@Composable
private fun BookBar(books: List<BookInfo>, selected: String?, onSelect: (String?) -> Unit) {
    val allLabel = stringResource(R.string.search_book_all)
    val filterLabel = stringResource(R.string.saved_book_filter)
    val titles = remember(books) { books.associate { it.id to it.title } }
    StyledSegmentedTrack(
        options = listOf<String?>(null) + books.map { it.id },
        selected = selected,
        labelOf = { id -> if (id == null) allLabel else titles[id] ?: id },
        onSelect = onSelect,
        bookBar = true,
        shortLabelOf = { id -> if (id == null) allLabel else BookShortName.of(id, titles[id] ?: id) },
        modifier = Modifier
            .padding(start = 14.dp, end = 14.dp, top = 12.dp)
            .semantics { contentDescription = filterLabel },
    )
}

@Composable
private fun SavedMessage(text: String) {
    Text(
        text = text,
        style = AppType.body,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 28.dp),
    )
}
