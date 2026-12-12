package com.kukilabu.ui.search

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kukilabu.ui.theme.LocalAppStyle
import com.kukilabu.app.R
import com.kukilabu.di.AppContainer
import com.kukilabu.domain.NumberJump
import com.kukilabu.domain.model.SearchHit
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SearchViewModel(private val container: AppContainer) : ViewModel() {
    val query = MutableStateFlow("")

    /** Recent successful queries, most recent first (shown before typing). */
    val recents: StateFlow<List<String>> = container.settingsStore.settings
        .map { it.recentSearches }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** A "did you mean" correction, offered only when a search finds nothing. */
    val suggestion = MutableStateFlow<String?>(null)

    /**
     * Record the current query as a recent search. Called when the
     * user opens a result — the moment a search counts as successful —
     * so half-typed prefixes never land in the list.
     */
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

    @OptIn(FlowPreview::class, kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val results: StateFlow<List<SearchHit>> = query
        .debounce(120)
        .distinctUntilChanged()
        .mapLatest { q -> search(q) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private suspend fun search(q: String): List<SearchHit> {
        if (q.isBlank()) {
            suggestion.value = null
            return emptyList()
        }
        val hits = container.repository.search(q).toMutableList()
        // Number-jump: "145" or "HB 145" puts that hymn first (tier 0).
        val jump = NumberJump.parse(q)
        if (jump != null) {
            val books = container.repository.books().first()
            val book = books.firstOrNull { b ->
                jump.bookCode == null ||
                    b.id.equals(jump.bookCode, ignoreCase = true) ||
                    b.id.startsWith(jump.bookCode, ignoreCase = true) ||
                    b.title.lowercase().startsWith(jump.bookCode)
            } ?: books.firstOrNull()
            val entry = book?.let { container.repository.hymnByNumber(it.id, jump.number) }
            if (entry != null) {
                // Dedupe on the entry (bookId + number), never the bare
                // text id: the same text can be an entry in several
                // books, and those other hits are legitimate results.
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

@Composable
fun SearchScreen(container: AppContainer, onOpenHymn: (String, Int) -> Unit) {
    val vm: SearchViewModel = viewModel { SearchViewModel(container) }
    val query by vm.query.collectAsStateWithLifecycle()
    val results by vm.results.collectAsStateWithLifecycle()
    val suggestion by vm.suggestion.collectAsStateWithLifecycle()
    val recents by vm.recents.collectAsStateWithLifecycle()

    val style = LocalAppStyle.current
    Column(Modifier.fillMaxSize().background(Color.Transparent).padding(horizontal = 14.dp, vertical = 12.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = { vm.query.value = it },
            label = { Text(stringResource(R.string.search_hint)) },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { vm.query.value = "" }) {
                        Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.search_recent_clear))
                    }
                }
            },
            shape = RoundedCornerShape(16.dp),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        if (query.isBlank() && recents.isEmpty()) {
            Text(
                stringResource(R.string.search_start_hint),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 24.dp),
            )
        }
        if (query.isBlank() && recents.isNotEmpty()) {
            Row(
                Modifier.fillMaxWidth().padding(top = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(R.string.search_recent_title),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = { vm.clearRecents() }) {
                    Text(stringResource(R.string.search_recent_clear))
                }
            }
            LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
                items(recents, key = { it }) { recent ->
                    Row(
                        Modifier.fillMaxWidth()
                            .clickable { vm.query.value = recent }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(recent, modifier = Modifier.weight(1f).padding(vertical = 8.dp))
                        IconButton(onClick = { vm.removeRecent(recent) }) {
                            Icon(
                                Icons.Filled.Close,
                                contentDescription = stringResource(R.string.search_recent_remove, recent),
                            )
                        }
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                }
            }
        }
        if (results.isNotEmpty()) {
            LazyColumn(Modifier.weight(1f).fillMaxWidth().padding(top = 8.dp)) {
                items(results, key = { "${it.summary.bookId}/${it.summary.number}-${it.tier}" }) { hit ->
                    // Merged semantics: one announcement per hit (title +
                    // snippet + the click), as on the Library rows.
                    Row(
                        Modifier.fillMaxWidth()
                            .semantics(mergeDescendants = true) {}
                            .clickable {
                                vm.recordCurrentQuery()
                                onOpenHymn(hit.summary.bookId, hit.summary.number)
                            }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            Modifier
                                .widthIn(min = 44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(style.badgeBg)
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                hit.summary.number.toString(),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = style.badgeText,
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                hit.summary.title,
                                style = MaterialTheme.typography.titleMedium,
                            )
                            val line = hit.matchedLine ?: hit.summary.firstLine
                            HighlightedLine(line, hit.matchedSpans)
                        }
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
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
                modifier = Modifier.padding(top = 16.dp),
            )
        }
    }
}

/** A snippet line with the matched ranges bolded in the primary colour. */
@Composable
private fun HighlightedLine(line: String, spans: List<IntRange>) {
    val style = MaterialTheme.typography.bodyMedium
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    if (spans.isEmpty()) {
        Text(line, style = style, color = color)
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
    Text(annotated, style = style, color = color)
}
