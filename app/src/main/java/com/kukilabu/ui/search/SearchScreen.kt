package com.kukilabu.ui.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import com.kukilabu.app.R
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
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
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn

class SearchViewModel(private val container: AppContainer) : ViewModel() {
    val query = MutableStateFlow("")

    /** A "did you mean" correction, offered only when a search finds nothing. */
    val suggestion = MutableStateFlow<String?>(null)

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
    val query by vm.query.collectAsState()
    val results by vm.results.collectAsState()
    val suggestion by vm.suggestion.collectAsState()

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = { vm.query.value = it },
            label = { Text(stringResource(R.string.search_hint)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        if (query.isBlank()) {
            Text(stringResource(R.string.search_start_hint), Modifier.padding(top = 24.dp))
        }
        LazyColumn(Modifier.fillMaxSize()) {
            items(results, key = { "${it.summary.bookId}/${it.summary.number}-${it.tier}" }) { hit ->
                // Merged semantics: one announcement per hit (title +
                // snippet + the click), as on the Library rows.
                Column(
                    Modifier.fillMaxWidth()
                        .semantics(mergeDescendants = true) {}
                        .clickable { onOpenHymn(hit.summary.bookId, hit.summary.number) }
                        .padding(vertical = 12.dp),
                ) {
                    Text(
                        "${hit.summary.number}. ${hit.summary.title}",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    val line = hit.matchedLine ?: hit.summary.firstLine
                    HighlightedLine(line, hit.matchedSpans)
                }
            }
        }
        if (query.isNotBlank() && results.isEmpty()) {
            val s = suggestion
            if (s != null) {
                TextButton(onClick = { vm.query.value = s }, Modifier.padding(top = 8.dp)) {
                    Text(stringResource(R.string.search_did_you_mean, s))
                }
            }
            Text(stringResource(R.string.search_no_matches), Modifier.padding(top = 16.dp))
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
