package com.kukilabu.ui.search

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kukilabu.app.R
import com.kukilabu.di.AppContainer
import com.kukilabu.domain.NumberJump
import com.kukilabu.domain.TitleCase
import com.kukilabu.domain.model.BookInfo
import com.kukilabu.domain.model.SearchHit
import com.kukilabu.ui.components.HymnNumberBadge
import com.kukilabu.ui.components.StyledBookTagChip
import com.kukilabu.ui.theme.LocalAppStyle
import com.kukilabu.ui.theme.SurfaceKind
import com.kukilabu.ui.theme.applyGlassOrStyleSurface
import com.kukilabu.ui.theme.styleCardShape
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SearchViewModel(private val container: AppContainer) : ViewModel() {
    val query = MutableStateFlow("")

    val books: StateFlow<List<BookInfo>> = container.repository.books()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Recent successful queries, most recent first (shown before typing). */
    val recents: StateFlow<List<String>> = container.settingsStore.settings
        .map { it.recentSearches }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** A "did you mean" correction, offered only when a search finds nothing. */
    val suggestion = MutableStateFlow<String?>(null)

    fun recordCurrentQuery() {
        val q = query.value
        if (q.isBlank()) return
        viewModelScope.launch { container.settingsStore.recordRecentSearch(q) }
    }

    fun removeRecent(recent: String) {
        viewModelScope.launch { container.settingsStore.removeRecentSearch(recent) }
    }

    fun clearRecents() {
        viewModelScope.launch { container.settingsStore.clearRecentSearches() }
    }

    /** The selected book chip, or null for all books; applied in SQL (see docs/DECISIONS.md). */
    val bookFilter = MutableStateFlow<String?>(null)

    fun setBookFilter(bookId: String?) {
        bookFilter.value = bookId
    }

    @OptIn(FlowPreview::class, kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val results: StateFlow<List<SearchHit>> = combine(
        query.debounce(120).distinctUntilChanged(),
        bookFilter,
    ) { q, book -> q to book }
        .distinctUntilChanged()
        .mapLatest { (q, book) -> search(q, book) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private suspend fun search(q: String, bookFilter: String?): List<SearchHit> {
        if (q.isBlank()) {
            suggestion.value = null
            return emptyList()
        }
        val hits = container.repository.search(q, bookFilter).toMutableList()
        val jump = NumberJump.parse(q)
        if (jump != null) {
            val books = container.repository.books().first()
            val book = when {
                // A typed book code must name a book; an unknown code jumps
                // nowhere instead of silently opening the first book.
                jump.bookCode != null -> books.firstOrNull { b ->
                    b.id.equals(jump.bookCode, ignoreCase = true) ||
                        b.id.startsWith(jump.bookCode, ignoreCase = true) ||
                        b.title.lowercase().startsWith(jump.bookCode)
                }
                // A bare number jumps within the selected book.
                bookFilter != null -> books.firstOrNull { it.id == bookFilter }
                else -> books.firstOrNull()
            }?.takeIf { bookFilter == null || it.id == bookFilter }
            val entry = book?.let { container.repository.hymnByNumber(it.id, jump.number) }
            if (entry != null) {
                hits.removeAll { it.summary.bookId == entry.bookId && it.summary.number == entry.number }
                hits.add(
                    0,
                    SearchHit(
                        com.kukilabu.domain.model.HymnSummary(
                            entry.text.id, entry.bookId, entry.number, entry.text.title, entry.text.firstLine,
                        ),
                        tier = 0,
                        matchedLine = null,
                    ),
                )
            }
        }
        suggestion.value = if (hits.isEmpty()) container.repository.didYouMean(q) else null
        return hits
    }
}

private fun orderedSearchBooks(books: List<BookInfo>): List<BookInfo> {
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
fun SearchScreen(container: AppContainer, onOpenHymn: (String, Int) -> Unit) {
    val vm: SearchViewModel = viewModel { SearchViewModel(container) }
    val query by vm.query.collectAsStateWithLifecycle()
    val results by vm.results.collectAsStateWithLifecycle()
    val suggestion by vm.suggestion.collectAsStateWithLifecycle()
    val recents by vm.recents.collectAsStateWithLifecycle()
    val rawBooks by vm.books.collectAsStateWithLifecycle()
    val books = remember(rawBooks) { orderedSearchBooks(rawBooks) }
    val bookTitles = remember(books) { books.associate { it.id to it.title } }
    var selectedBookFilter by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(selectedBookFilter) { vm.setBookFilter(selectedBookFilter) }

    // The repository already filters by book; this guard only hides
    // results from the previous filter until the new search lands.
    val filteredResults = remember(results, selectedBookFilter) {
        if (selectedBookFilter == null) results
        else results.filter { it.summary.bookId == selectedBookFilter }
    }

    val style = LocalAppStyle.current
    val searchBarShape = when (style.surfaceKind) {
        SurfaceKind.SWISS_GRID -> RoundedCornerShape(4.dp)
        SurfaceKind.BRUTAL -> RoundedCornerShape(8.dp)
        SurfaceKind.CYBER_CUT -> CutCornerShape(10.dp)
        else -> RoundedCornerShape(50)
    }
    val chipShape = when (style.surfaceKind) {
        SurfaceKind.SWISS_GRID -> RoundedCornerShape(4.dp)
        SurfaceKind.BRUTAL -> RoundedCornerShape(6.dp)
        SurfaceKind.CYBER_CUT -> CutCornerShape(8.dp)
        else -> RoundedCornerShape(50)
    }
    val cardShape = styleCardShape(style)

    Column(
        Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        // Upgraded single-line frosted/themed Search Bar
        Box(modifier = Modifier.fillMaxWidth()) {
            if (style.brutalShadow != null) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .offset(x = 3.5.dp, y = 3.5.dp)
                        .clip(searchBarShape)
                        .background(style.brutalShadow),
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .applyGlassOrStyleSurface(
                        style = style,
                        shape = searchBarShape,
                        fillColor = style.cardBg,
                        borderWidth = style.cardBorderWidth,
                        borderColor = style.cardBorder,
                        cornerRadiusForClay = 24.dp,
                    )
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(10.dp))
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (query.isEmpty()) {
                        Text(
                            text = stringResource(R.string.search_hint),
                            fontSize = 14.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = { vm.query.value = it },
                        singleLine = true,
                        textStyle = TextStyle(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (query.isNotEmpty()) {
                    IconButton(
                        onClick = { vm.query.value = "" },
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.search_recent_clear),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }

        // Book Filter Pills: All | Houbungla | Ladeilhen | Lachom
        if (books.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SearchBookChip(
                    label = "All",
                    selected = selectedBookFilter == null,
                    shape = chipShape,
                    onClick = { selectedBookFilter = null },
                )
                books.forEach { b ->
                    SearchBookChip(
                        label = b.title,
                        selected = selectedBookFilter == b.id,
                        shape = chipShape,
                        onClick = { selectedBookFilter = b.id },
                    )
                }
            }
        }

        if (query.isBlank() && recents.isEmpty()) {
            Text(
                stringResource(R.string.search_start_hint),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 24.dp, start = 4.dp),
            )
        }

        if (query.isBlank() && recents.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            Box(modifier = Modifier.fillMaxWidth()) {
                if (style.brutalShadow != null) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .offset(x = 3.5.dp, y = 3.5.dp)
                            .clip(cardShape)
                            .background(style.brutalShadow),
                    )
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .applyGlassOrStyleSurface(
                            style = style,
                            shape = cardShape,
                            fillColor = style.cardBg,
                            borderWidth = style.cardBorderWidth,
                            borderColor = style.cardBorder,
                        )
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.search_recent_title).uppercase(),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = { vm.clearRecents() }) {
                            Text(
                                text = stringResource(R.string.search_recent_clear),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                    recents.forEachIndexed { idx, recent ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { vm.query.value = recent }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.History,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = recent,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f).padding(vertical = 6.dp),
                            )
                            IconButton(
                                onClick = { vm.removeRecent(recent) },
                                modifier = Modifier.size(34.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = stringResource(R.string.search_recent_remove, recent),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(17.dp),
                                )
                            }
                        }
                        if (idx < recents.lastIndex) {
                            HorizontalDivider(
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                            )
                        }
                    }
                }
            }
        }

        if (filteredResults.isNotEmpty()) {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                verticalArrangement = Arrangement.spacedBy(
                    if (style.surfaceKind == SurfaceKind.EDITORIAL_FLAT) 0.dp else 7.dp,
                ),
            ) {
                items(filteredResults, key = { "${it.summary.bookId}/${it.summary.number}-${it.tier}" }) { hit ->
                    val bookTitle = bookTitles[hit.summary.bookId] ?: hit.summary.bookId
                    Box(modifier = Modifier.fillMaxWidth()) {
                        if (style.brutalShadow != null) {
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .offset(x = 3.5.dp, y = 3.5.dp)
                                    .clip(cardShape)
                                    .background(style.brutalShadow),
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .semantics(mergeDescendants = true) {}
                                .then(
                                    if (style.surfaceKind == SurfaceKind.EDITORIAL_FLAT) {
                                        Modifier
                                    } else {
                                        Modifier.applyGlassOrStyleSurface(
                                            style = style,
                                            shape = cardShape,
                                            fillColor = style.cardBg,
                                            borderWidth = style.cardBorderWidth,
                                            borderColor = style.cardBorder,
                                        )
                                    },
                                )
                                .clickable {
                                    vm.recordCurrentQuery()
                                    onOpenHymn(hit.summary.bookId, hit.summary.number)
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            HymnNumberBadge(style = style, number = hit.summary.number)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = TitleCase.display(hit.summary.title),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    StyledBookTagChip(bookTitle)
                                }
                                Spacer(Modifier.height(2.dp))
                                val line = hit.matchedLine ?: hit.summary.firstLine
                                HighlightedLine(line, hit.matchedSpans)
                            }
                        }
                    }
                    if (style.surfaceKind == SurfaceKind.EDITORIAL_FLAT) {
                        HorizontalDivider(thickness = 0.75.dp, color = style.cardBorder)
                    }
                }
            }
        } else if (query.isNotBlank()) {
            val s = suggestion
            if (s != null) {
                TextButton(onClick = { vm.query.value = s }, Modifier.padding(top = 8.dp)) {
                    Text(stringResource(R.string.search_did_you_mean, s))
                }
            }
            Text(
                stringResource(R.string.search_no_matches),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 16.dp, start = 4.dp),
            )
        }
    }
}

@Composable
private fun SearchBookChip(
    label: String,
    selected: Boolean,
    shape: androidx.compose.ui.graphics.Shape,
    onClick: () -> Unit,
) {
    val style = LocalAppStyle.current
    Box(
        modifier = Modifier
            .clip(shape)
            .then(
                if (selected) {
                    Modifier.background(style.pillActiveBg)
                } else {
                    Modifier
                        .applyGlassOrStyleSurface(
                            style = style,
                            shape = shape,
                            fillColor = style.pillInactiveBg,
                            borderWidth = 1.dp,
                            borderColor = style.pillInactiveBorder,
                            cornerRadiusForClay = 16.dp,
                        )
                },
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) style.pillActiveText else style.pillInactiveText,
            maxLines = 1,
        )
    }
}

/** A snippet line with the matched ranges bolded in the primary colour. */
@Composable
private fun HighlightedLine(line: String, spans: List<IntRange>) {
    val style = MaterialTheme.typography.bodySmall
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    if (spans.isEmpty()) {
        Text(line, style = style, color = color, maxLines = 2, overflow = TextOverflow.Ellipsis)
        return
    }
    val highlight = SpanStyle(
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
    )
    val annotated = buildAnnotatedString {
        var pos = 0
        for (span in spans) {
            if (span.first < pos || span.first >= line.length) continue
            if (span.first > pos) append(line.substring(pos, span.first))
            val end = minOf(span.last + 1, line.length)
            withStyle(highlight) { append(line.substring(span.first, end)) }
            pos = end
        }
        if (pos < line.length) append(line.substring(pos))
    }
    Text(annotated, style = style, color = color, maxLines = 2, overflow = TextOverflow.Ellipsis)
}
