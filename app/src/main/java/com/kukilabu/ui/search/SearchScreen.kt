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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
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

    @OptIn(FlowPreview::class, kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val results: StateFlow<List<SearchHit>> = query
        .debounce(120)
        .distinctUntilChanged()
        .mapLatest { q -> search(q) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private suspend fun search(q: String): List<SearchHit> {
        if (q.isBlank()) return emptyList()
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
                hits.removeAll { it.summary.id == entry.text.id }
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
        return hits
    }
}

@Composable
fun SearchScreen(container: AppContainer, onOpenHymn: (String, Int) -> Unit) {
    val vm: SearchViewModel = viewModel { SearchViewModel(container) }
    val query by vm.query.collectAsState()
    val results by vm.results.collectAsState()

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = { vm.query.value = it },
            label = { Text(stringResource(R.string.search_hint)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        LazyColumn(Modifier.fillMaxSize()) {
            items(results, key = { it.summary.id + it.tier }) { hit ->
                Column(
                    Modifier.fillMaxWidth().clickable { onOpenHymn(hit.summary.bookId, hit.summary.number) }.padding(vertical = 10.dp),
                ) {
                    Text(
                        "${hit.summary.number}. ${hit.summary.title}",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    val line = hit.matchedLine ?: hit.summary.firstLine
                    Text(line, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        if (query.isNotBlank() && results.isEmpty()) {
            Text(stringResource(R.string.search_no_matches), Modifier.padding(top = 16.dp))
        }
    }
}
