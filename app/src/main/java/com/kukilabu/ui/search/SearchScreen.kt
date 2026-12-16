package com.kukilabu.ui.search

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kukilabu.app.R
import com.kukilabu.di.AppContainer
import com.kukilabu.domain.BookShortName
import com.kukilabu.domain.Normalize
import com.kukilabu.domain.NumberJump
import com.kukilabu.domain.SearchGroup
import com.kukilabu.domain.SearchGroups
import com.kukilabu.domain.Snippet
import com.kukilabu.domain.TitleCase
import com.kukilabu.domain.model.BookInfo
import com.kukilabu.domain.model.EntryKey
import com.kukilabu.domain.model.HymnSummary
import com.kukilabu.domain.model.SearchHit
import com.kukilabu.ui.components.CategoryPager
import com.kukilabu.ui.components.StyledSegmentedTrack
import com.kukilabu.ui.components.fadeBottom
import com.kukilabu.ui.components.LocalDockInset
import com.kukilabu.ui.components.GroupHeader
import com.kukilabu.ui.components.PanelListRow
import com.kukilabu.ui.components.PanelRowNumber
import com.kukilabu.ui.components.ScreenTitle
import com.kukilabu.ui.components.SectionHeader
import com.kukilabu.ui.components.ShowAllButton
import com.kukilabu.ui.components.UndoSnackbar
import com.kukilabu.ui.components.rememberHymnNumberWidth
import com.kukilabu.ui.theme.AppType
import com.kukilabu.ui.theme.LocalAppIcons
import com.kukilabu.ui.theme.LocalAppStyle
import com.kukilabu.ui.theme.LocalUiVariants
import com.kukilabu.ui.theme.PanelPosition
import com.kukilabu.ui.theme.applyGlassOrStyleSurface
import com.kukilabu.ui.theme.glassBorderIsChosen
import com.kukilabu.ui.theme.shapes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The hits for one query + book filter, so the screen can tell a settled
 * empty result from a pending one, and the "did you mean" correction
 * offered when a search finds nothing.
 */
data class SearchOutcome(
    val query: String,
    val bookId: String?,
    val hits: List<SearchHit>,
    val suggestion: String? = null,
)

class SearchViewModel(private val container: AppContainer) : ViewModel() {
    /**
     * The typed query. Compose state rather than a flow, so the field gets
     * each keystroke back in the same frame: a field fed through a flow
     * lags a frame behind the keyboard, which can drop letters or reset a
     * word the keyboard is still composing.
     */
    var query by mutableStateOf("")
    private val queryFlow = snapshotFlow { query }

    val books: StateFlow<List<BookInfo>> = container.repository.books()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Recent successful queries, most recent first (shown before typing). */
    val recents: StateFlow<List<String>> = container.settingsStore.settings
        .map { it.recentSearches }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun recordCurrentQuery() {
        val q = query
        if (q.isBlank()) return
        viewModelScope.launch { container.settingsStore.recordRecentSearch(q) }
    }

    fun removeRecent(recent: String) {
        viewModelScope.launch { container.settingsStore.removeRecentSearch(recent) }
    }

    /** Clears the recent searches and returns them, for Undo. */
    fun clearRecents(): List<String> {
        val previous = recents.value
        viewModelScope.launch { container.settingsStore.clearRecentSearches() }
        return previous
    }

    fun restoreRecents(previous: List<String>) {
        viewModelScope.launch { container.settingsStore.restoreRecentSearches(previous) }
    }

    private val resultsByBook = HashMap<String?, StateFlow<SearchOutcome>>()
    private val openedByBook = HashMap<String?, StateFlow<List<HymnSummary>>>()

    /**
     * The hymns opened last (from History) within one book, null = every
     * book: that filter's "Recently opened".
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun recentlyOpened(bookId: String?): StateFlow<List<HymnSummary>> = openedByBook.getOrPut(bookId) {
        container.repository.historyKeys()
            .map { keys -> keys.filter { bookId == null || it.bookId == bookId }.take(RECENTLY_OPENED) }
            .distinctUntilChanged()
            .mapLatest { container.repository.summariesForKeys(it) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    }

    /**
     * The hits for the query within one book, null = every book; the book
     * filter is applied in SQL (see docs/DECISIONS.md). Each filter's page
     * has its own, searched only while that page is on screen (and its
     * neighbour during a swipe).
     */
    @OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
    fun results(bookId: String?): StateFlow<SearchOutcome> = resultsByBook.getOrPut(bookId) {
        queryFlow.debounce(120).distinctUntilChanged()
            // Ranking and snippet decoding are CPU work: keep them off the main thread.
            .mapLatest { q -> withContext(Dispatchers.Default) { search(q, bookId) } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SearchOutcome("", bookId, emptyList()))
    }

    private suspend fun search(q: String, bookFilter: String?): SearchOutcome {
        if (q.isBlank()) return SearchOutcome(q, bookFilter, emptyList())
        val repository = container.repository
        val hits = repository.search(q, bookFilter).toMutableList()
        val jump = NumberJump.parse(q)
        if (jump != null) {
            val books = repository.books().first()
            val targets = when {
                // A typed book code must name a book; an unknown code jumps
                // nowhere instead of silently opening the first book.
                jump.bookCode != null -> listOfNotNull(
                    books.firstOrNull { b ->
                        b.id.equals(jump.bookCode, ignoreCase = true) ||
                            b.id.startsWith(jump.bookCode, ignoreCase = true) ||
                            b.title.lowercase().startsWith(jump.bookCode)
                    },
                )
                // A bare number: that number in every book that has it (D-42),
                // or only in the selected book.
                else -> books
            }.filter { bookFilter == null || it.id == bookFilter }
            val entries = targets.mapNotNull { repository.hymnByNumber(it.id, jump.number) }
            hits.removeAll { h -> entries.any { it.bookId == h.summary.bookId && it.number == h.summary.number } }
            hits.addAll(
                0,
                entries.map { e ->
                    SearchHit(
                        HymnSummary(e.text.id, e.bookId, e.number, e.text.title, e.text.firstLine),
                        tier = 0,
                        matchedLine = null,
                    )
                },
            )
        }
        // "Ignoring spaces" (D-42): hymns the normal search missed only
        // because the words are split or joined differently.
        val found = hits.mapTo(HashSet()) { EntryKey(it.summary.bookId, it.summary.number) }
        hits += repository.searchIgnoringSpaces(q, bookFilter, found)
        val suggestion = if (hits.isEmpty() && jump == null) repository.didYouMean(q) else null
        return SearchOutcome(q, bookFilter, hits, suggestion)
    }

    companion object {
        const val RECENTLY_OPENED = 4
    }
}

/** The pages under the book chips, one per filter; UI tests swipe on it. */
const val SEARCH_PAGER_TEST_TAG = "search_pager"

/** The cleared recent searches, kept until Undo or the snackbar times out. */
private data class UndoClear(val previous: List<String>, val id: Long = System.nanoTime())

@Composable
fun SearchScreen(container: AppContainer, onOpenHymn: (String, Int) -> Unit) {
    val vm: SearchViewModel = viewModel { SearchViewModel(container) }
    val query = vm.query
    val recents by vm.recents.collectAsStateWithLifecycle()
    val books by vm.books.collectAsStateWithLifecycle()
    var selectedBookFilter by rememberSaveable { mutableStateOf<String?>(null) }
    var undo by remember { mutableStateOf<UndoClear?>(null) }

    SearchContent(
        query = query,
        onQueryChange = { vm.query = it },
        books = books,
        selectedBook = selectedBookFilter,
        onSelectBook = { selectedBookFilter = it },
        outcomeOf = { book ->
            val outcome by vm.results(book).collectAsStateWithLifecycle()
            outcome
        },
        recents = recents,
        recentlyOpenedOf = { book ->
            val opened by vm.recentlyOpened(book).collectAsStateWithLifecycle()
            opened
        },
        onOpen = { hymn, fromResults ->
            if (fromResults) vm.recordCurrentQuery()
            onOpenHymn(hymn.bookId, hymn.number)
        },
        onRecordQuery = { vm.recordCurrentQuery() },
        onRemoveRecent = { vm.removeRecent(it) },
        onClearRecents = { undo = UndoClear(vm.clearRecents()) },
        undoVisible = undo != null,
        undoKey = undo?.id,
        onUndo = {
            undo?.let { vm.restoreRecents(it.previous) }
            undo = null
        },
        onUndoTimeout = { undo = null },
    )
}

/**
 * The Search screen's layout (D-42), stateless so it can be previewed
 * and screenshot-tested with plain data: big title, field, book chips,
 * then one page per book filter — Recent + Recently opened before
 * typing, or that filter's grouped results. A sideways swipe on the
 * page changes the filter and the chips follow (see docs/DECISIONS.md).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SearchContent(
    query: String,
    onQueryChange: (String) -> Unit,
    books: List<BookInfo>,
    selectedBook: String?,
    onSelectBook: (String?) -> Unit,
    outcomeOf: @Composable (bookId: String?) -> SearchOutcome,
    recents: List<String>,
    recentlyOpenedOf: @Composable (bookId: String?) -> List<HymnSummary>,
    onOpen: (HymnSummary, Boolean) -> Unit,
    onRecordQuery: () -> Unit,
    onRemoveRecent: (String) -> Unit,
    onClearRecents: () -> Unit,
    undoVisible: Boolean,
    undoKey: Any?,
    onUndo: () -> Unit,
    onUndoTimeout: () -> Unit,
) {
    val selectedBookFilter = selectedBook
    val bookTitles = remember(books) { books.associate { it.id to it.title } }
    val filters = remember(books) { listOf<String?>(null) + books.map { it.id } }
    // The selected filter's hits, for Search on the keyboard.
    val results = outcomeOf(selectedBookFilter).hits
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            ScreenTitle(stringResource(R.string.search_title))
            SearchField(
                query = query,
                onQueryChange = onQueryChange,
                onSearch = {
                    if (results.isNotEmpty()) onRecordQuery()
                    keyboard?.hide()
                    focusManager.clearFocus()
                },
                modifier = Modifier.padding(horizontal = 14.dp),
            )
            if (books.isNotEmpty()) {
                val allLabel = stringResource(R.string.search_book_all)
                val filterLabel = stringResource(R.string.search_book_filter)
                // The same book bar as the Library's tabs (see docs/DESIGN.md).
                StyledSegmentedTrack(
                    options = listOf<String?>(null) + books.map { it.id },
                    selected = selectedBookFilter,
                    labelOf = { id -> if (id == null) allLabel else bookTitles[id] ?: id },
                    onSelect = onSelectBook,
                    bookBar = true,
                    shortLabelOf = { id -> if (id == null) allLabel else BookShortName.of(id, bookTitles[id] ?: id) },
                    modifier = Modifier
                        .padding(start = 14.dp, end = 14.dp, top = 12.dp)
                        .semantics { contentDescription = filterLabel },
                )
            }

            CategoryPager(
                categories = filters,
                selected = selectedBook,
                onSelect = onSelectBook,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag(SEARCH_PAGER_TEST_TAG),
            ) { filter ->
                SearchPage(
                    query = query,
                    filter = filter,
                    outcome = outcomeOf(filter),
                    recents = recents,
                    recentlyOpened = recentlyOpenedOf(filter),
                    bookTitles = bookTitles,
                    onQueryChange = onQueryChange,
                    onOpen = onOpen,
                    onRemoveRecent = onRemoveRecent,
                    onClearRecents = onClearRecents,
                )
            }
        }

        if (undoVisible) {
            UndoSnackbar(
                message = stringResource(R.string.search_recent_cleared),
                actionLabel = stringResource(R.string.undo),
                onAction = onUndo,
                onTimeout = onUndoTimeout,
                key = undoKey,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = LocalDockInset.current),
            )
        }
    }
}

/** One book filter's page: Recent + Recently opened before typing, or that filter's grouped results. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SearchPage(
    query: String,
    filter: String?,
    outcome: SearchOutcome,
    recents: List<String>,
    recentlyOpened: List<HymnSummary>,
    bookTitles: Map<String, String>,
    onQueryChange: (String) -> Unit,
    onOpen: (HymnSummary, Boolean) -> Unit,
    onRemoveRecent: (String) -> Unit,
    onClearRecents: () -> Unit,
) {
    val results = outcome.hits
    val settled = outcome.query == query
    val groups = remember(results) { SearchGroups.of(results) }
    var expanded by remember(query, filter) { mutableStateOf(emptySet<SearchGroup>()) }
    val jump = remember(query) { NumberJump.parse(query) }
    val tooShort = remember(query) { jump == null && Normalize.text(query, emptyMap()).length < 3 }
    val maxNumber = maxOf(
        results.maxOfOrNull { it.summary.number } ?: 0,
        recentlyOpened.maxOfOrNull { it.number } ?: 0,
    )
    val numberWidth = max(40.dp, rememberHymnNumberWidth(maxNumber))
    val dock = LocalDockInset.current
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .fadeBottom(dock + 46.dp),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 2.dp, bottom = dock + 26.dp),
    ) {
        when {
            query.isBlank() -> {
                if (recents.isNotEmpty()) {
                    item(key = "recent_header") {
                        SectionHeader(
                            title = stringResource(R.string.search_recent_title),
                            action = stringResource(R.string.search_recent_clear),
                            onAction = onClearRecents,
                        )
                    }
                    item(key = "recent_chips") {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            recents.forEach { recent ->
                                RecentChip(
                                    text = recent,
                                    onClick = { onQueryChange(recent) },
                                    onRemove = { onRemoveRecent(recent) },
                                )
                            }
                        }
                    }
                }
                if (recentlyOpened.isNotEmpty()) {
                    item(key = "opened_header") {
                        SectionHeader(title = stringResource(R.string.search_recent_opened))
                    }
                    itemsIndexed(recentlyOpened, key = { _, h -> "opened/${h.bookId}/${h.number}" }) { i, h ->
                        RecentlyOpenedRow(
                            hymn = h,
                            bookTitle = bookTitles[h.bookId] ?: h.bookId,
                            position = PanelPosition.of(i, recentlyOpened.size),
                            numberWidth = numberWidth,
                            onClick = { onOpen(h, false) },
                        )
                    }
                }
                if (recents.isEmpty() && recentlyOpened.isEmpty()) {
                    item(key = "start_hint") { SearchMessage(stringResource(R.string.search_start_hint)) }
                }
            }

            tooShort -> item(key = "too_short") { SearchMessage(stringResource(R.string.search_keep_typing)) }

            results.isNotEmpty() -> {
                if (groups.all { it.first == SearchGroup.NO_SPACE }) {
                    item(key = "no_space_note") { NoSpaceNote() }
                }
                groups.forEach { (group, rows) ->
                    item(key = "group/$group") {
                        val label = groupLabel(group)
                        GroupHeader(
                            label = label,
                            count = rows.size,
                            spokenLabel = stringResource(R.string.search_group_count, label, rows.size),
                        )
                    }
                    val visible = SearchGroups.visible(rows, group in expanded)
                    itemsIndexed(
                        visible,
                        key = { _, h -> "$group/${h.summary.bookId}/${h.summary.number}" },
                        contentType = { _, _ -> "result" },
                    ) { i, hit ->
                        SearchResultRow(
                            hit = hit,
                            group = group,
                            bookTitle = bookTitles[hit.summary.bookId] ?: hit.summary.bookId,
                            position = PanelPosition.of(i, visible.size),
                            numberWidth = numberWidth,
                            onClick = { onOpen(hit.summary, true) },
                        )
                    }
                    if (visible.size < rows.size) {
                        item(key = "more/$group") {
                            ShowAllButton(
                                text = stringResource(R.string.search_show_all, rows.size),
                                onClick = { expanded = expanded + group },
                            )
                        }
                    }
                }
            }

            settled -> {
                val s = outcome.suggestion
                if (s != null) {
                    item(key = "did_you_mean") {
                        Box(
                            Modifier
                                .padding(top = 12.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(role = Role.Button) { onQueryChange(s) }
                                .padding(horizontal = 10.dp, vertical = 12.dp),
                        ) {
                            Text(
                                stringResource(R.string.search_did_you_mean, s),
                                style = AppType.button,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
                item(key = "no_matches") {
                    val book = filter?.let { bookTitles[it] }
                    SearchMessage(
                        when {
                            jump != null && jump.bookCode == null && book != null ->
                                stringResource(R.string.search_no_number_in_book, jump.number, book)
                            jump != null && jump.bookCode == null -> stringResource(R.string.search_no_number, jump.number)
                            else -> stringResource(R.string.search_no_matches)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun groupLabel(group: SearchGroup): String = stringResource(
    when (group) {
        SearchGroup.NUMBER -> R.string.search_group_number
        SearchGroup.TITLES -> R.string.search_group_titles
        SearchGroup.LYRICS -> R.string.search_group_lyrics
        SearchGroup.WRITER -> R.string.search_group_writer
        SearchGroup.NO_SPACE -> R.string.search_group_no_space
    },
)

/** The 56 dp search field: magnifier, hint, text and a round clear button. */
@Composable
private fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = LocalAppStyle.current
    val accent = MaterialTheme.colorScheme.primary
    val shape = style.shapes.searchField()
    var focused by remember { mutableStateOf(false) }
    Box(modifier = modifier.fillMaxWidth()) {
        if (style.brutalShadow != null) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = 3.5.dp, y = 3.5.dp)
                    .clip(shape)
                    .background(style.brutalShadow),
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .applyGlassOrStyleSurface(
                    style = style,
                    shape = shape,
                    fillColor = style.cardBg,
                    borderWidth = if (focused) max(1.5.dp, style.cardBorderWidth) else style.cardBorderWidth,
                    borderColor = if (focused) accent.copy(alpha = 0.55f) else style.cardBorder,
                    cornerRadiusForClay = 28.dp,
                    // The focus ring shows on glass too, instead of the decorative rim.
                    solidBorder = focused || glassBorderIsChosen(LocalUiVariants.current, style, style.cardBorder),
                )
                .padding(start = 18.dp, end = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = LocalAppIcons.current.search,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(24.dp),
            )
            Spacer(Modifier.width(10.dp))
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                val hint = stringResource(R.string.search_hint)
                val hintColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = AppType.rowTitle.copy(color = MaterialTheme.colorScheme.onSurface),
                    cursorBrush = SolidColor(accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { focused = it.isFocused },
                    // The hint is part of the field, so TalkBack reads it as the
                    // empty field's label rather than as a separate line.
                    decorationBox = { field ->
                        Box(contentAlignment = Alignment.CenterStart) {
                            if (query.isEmpty()) {
                                Text(
                                    text = hint,
                                    style = AppType.rowTitle,
                                    color = hintColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            field()
                        }
                    },
                )
            }
            if (query.isNotEmpty()) {
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.14f))
                        .clickable(role = Role.Button) { onQueryChange("") },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.search_clear_query),
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

/** A recent query as a chip: tap to search again, ✕ to forget it. */
@Composable
private fun RecentChip(text: String, onClick: () -> Unit, onRemove: () -> Unit) {
    val style = LocalAppStyle.current
    val shape = style.shapes.chip()
    Row(
        modifier = Modifier
            .height(40.dp)
            .clip(shape)
            .applyGlassOrStyleSurface(
                style = style,
                shape = shape,
                fillColor = style.pillInactiveBg,
                borderWidth = 1.dp,
                borderColor = style.pillInactiveBorder,
                cornerRadiusForClay = 20.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .height(40.dp)
                .clickable(onClick = onClick)
                .padding(start = 16.dp, end = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = text,
                style = AppType.label,
                color = style.pillInactiveText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Box(
            modifier = Modifier
                .padding(end = 3.dp)
                .size(36.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onRemove),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = stringResource(R.string.search_recent_remove, text),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(17.dp),
            )
        }
    }
}

/** "93  Jesu Seinan Ka Jai      Houbungla" — one hymn opened lately. */
@Composable
private fun RecentlyOpenedRow(
    hymn: HymnSummary,
    bookTitle: String,
    position: PanelPosition,
    numberWidth: Dp,
    onClick: () -> Unit,
) {
    PanelListRow(position = position, onClick = onClick) {
        PanelRowNumber(hymn.number, numberWidth)
        Spacer(Modifier.width(6.dp))
        // The book goes under the title, so the title keeps the row's width (D-52).
        Column(Modifier.weight(1f)) {
            Text(
                text = remember(hymn.title) { TitleCase.display(hymn.title) },
                style = AppType.rowTitle,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = bookTitle,
                style = AppType.supporting,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Matched letters in a title: accent and bold. */
@Composable
private fun titleHighlight() = SpanStyle(color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)

/** Matched words in a lyric line: a soft yellow marker with dark text in every style. */
private val LyricHighlight = SpanStyle(
    background = Color(0x9EFFD54F),
    color = Color(0xFF0E1B4D),
    fontWeight = FontWeight.SemiBold,
)

/**
 * One result: number, Title Case title (the matched part highlighted
 * when the title matched) and a line below with the book, plus the
 * matching lyric line for lyric and space-free hits.
 */
@Composable
private fun SearchResultRow(
    hit: SearchHit,
    group: SearchGroup,
    bookTitle: String,
    position: PanelPosition,
    numberWidth: Dp,
    onClick: () -> Unit,
) {
    val titleSpanStyle = titleHighlight()
    val rawTitle = hit.summary.title
    val line = hit.matchedLine
    val titleMatched = line != null && line == rawTitle && hit.matchedSpans.isNotEmpty()
    val title = remember(hit, titleSpanStyle) {
        val display = TitleCase.display(rawTitle)
        if (titleMatched) highlighted(display, displaySpans(rawTitle, display, hit.matchedSpans), titleSpanStyle)
        else AnnotatedString(display)
    }
    val showLine = line != null && !titleMatched &&
        (group == SearchGroup.LYRICS || group == SearchGroup.NO_SPACE)
    val sub = remember(hit, bookTitle, showLine) {
        if (!showLine || line == null) {
            AnnotatedString(bookTitle)
        } else {
            val w = Snippet.window(line, hit.matchedSpans)
            buildAnnotatedString {
                append(bookTitle)
                append(" · “")
                append(highlighted(w.line, w.spans, LyricHighlight))
                append("”")
            }
        }
    }
    PanelListRow(position = position, onClick = onClick) {
        PanelRowNumber(hit.summary.number, numberWidth)
        Spacer(Modifier.width(6.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = AppType.rowTitle,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = sub,
                style = AppType.supporting,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 1.dp),
            )
        }
    }
}

/** Spans found in the stored title, moved onto the displayed (Title Case, trimmed) title. */
private fun displaySpans(raw: String, display: String, spans: List<IntRange>): List<IntRange> {
    if (display.length == raw.length) return spans
    val lead = raw.indexOfFirst { !it.isWhitespace() }.coerceAtLeast(0)
    return if (raw.trim().length == display.length) spans.map { (it.first - lead)..(it.last - lead) } else emptyList()
}

private fun highlighted(text: String, spans: List<IntRange>, style: SpanStyle): AnnotatedString = buildAnnotatedString {
    var pos = 0
    for (span in spans.sortedBy { it.first }) {
        if (span.first < pos || span.first >= text.length) continue
        if (span.first > pos) append(text.substring(pos, span.first))
        val end = minOf(span.last + 1, text.length)
        withStyle(style) { append(text.substring(span.first, end)) }
        pos = end
    }
    if (pos < text.length) append(text.substring(pos))
}

@Composable
private fun SearchMessage(text: String) {
    Text(
        text = text,
        style = AppType.body,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 20.dp),
    )
}

/** Shown when only the space-free group found anything. */
@Composable
private fun NoSpaceNote() {
    val style = LocalAppStyle.current
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp)
            .clip(shape)
            .applyGlassOrStyleSurface(style = style, shape = shape, cornerRadiusForClay = 16.dp)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Outlined.Info,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = stringResource(R.string.search_no_space_note),
            style = AppType.supporting,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
