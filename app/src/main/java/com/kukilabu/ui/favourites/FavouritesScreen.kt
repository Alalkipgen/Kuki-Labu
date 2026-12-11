package com.kukilabu.ui.favourites

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import com.kukilabu.app.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kukilabu.di.AppContainer
import com.kukilabu.domain.model.BookInfo
import com.kukilabu.domain.model.EntryKey
import com.kukilabu.domain.model.EntryRow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Favourites + History state (docs/PLAN.md, favourites/history):
 * like every other screen, the state lives in a ViewModel, not in
 * the composable — the key lists and the resolved rows survive
 * rotation and process recreation. Rows resolve against the
 * corpus, so a withdrawn hymn stays visible (greyed, with a
 * remove action) instead of silently vanishing.
 */
class FavouritesViewModel(private val container: AppContainer) : ViewModel() {

    val favouriteKeys: StateFlow<List<EntryKey>> = container.repository.favouriteKeys()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val historyKeys: StateFlow<List<EntryKey>> = container.repository.historyKeys()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val books: StateFlow<List<BookInfo>> = container.repository.books()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _rows = MutableStateFlow<List<EntryRow>>(emptyList())
    val rows: StateFlow<List<EntryRow>> = _rows

    suspend fun loadRows(keys: List<EntryKey>) {
        _rows.value = container.repository.entryRows(keys)
    }

    fun clearHistory() {
        viewModelScope.launch { container.repository.clearHistory() }
    }

    fun removeFavourite(key: EntryKey) {
        viewModelScope.launch { container.repository.setFavourite(key, false) }
    }

    fun removeHistoryEntry(key: EntryKey) {
        viewModelScope.launch { container.repository.removeFromHistory(key) }
    }
}

@Composable
fun FavouritesScreen(container: AppContainer, onOpenHymn: (String, Int) -> Unit) {
    val vm: FavouritesViewModel = viewModel(factory = object : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            @Suppress("UNCHECKED_CAST")
            return FavouritesViewModel(container) as T
        }
    })
    var segment by remember { mutableStateOf(0) } // 0 favourites, 1 history
    val favKeys by vm.favouriteKeys.collectAsStateWithLifecycle()
    val histKeys by vm.historyKeys.collectAsStateWithLifecycle()
    val books by vm.books.collectAsStateWithLifecycle()
    val rows by vm.rows.collectAsStateWithLifecycle()

    val keys = if (segment == 0) favKeys else histKeys
    LaunchedEffect(keys) { vm.loadRows(keys) }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            SegmentedButton(selected = segment == 0, onClick = { segment = 0 }, shape = SegmentedButtonDefaults.itemShape(0, 2)) { Text(stringResource(R.string.favourites_title)) }
            SegmentedButton(selected = segment == 1, onClick = { segment = 1 }, shape = SegmentedButtonDefaults.itemShape(1, 2)) { Text(stringResource(R.string.history_title)) }
        }
        if (segment == 1) {
            TextButton(onClick = { vm.clearHistory() }) { Text(stringResource(R.string.history_clear)) }
        }
        if (rows.isEmpty()) {
            Text(
                if (segment == 0) stringResource(R.string.favourites_empty) else stringResource(R.string.history_empty),
                Modifier.padding(top = 24.dp),
            )
        }
        LazyColumn(Modifier.fillMaxSize()) {
            items(rows, key = { "${it.key.bookId}/${it.key.number}" }) { row ->
                val hymn = row.summary
                if (hymn != null) {
                    // Merged semantics: one announcement per row, as on
                    // the Library rows.
                    Row(
                        Modifier.fillMaxWidth()
                            .semantics(mergeDescendants = true) {}
                            .clickable { onOpenHymn(hymn.bookId, hymn.number) }
                            .padding(vertical = 12.dp),
                    ) {
                        Text(hymn.number.toString(), fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(end = 14.dp))
                        Column {
                            Text(hymn.title, style = MaterialTheme.typography.titleMedium)
                            Text(hymn.firstLine, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                } else {
                    // Withdrawn hymn: the entry is still the user's,
                    // but its text left the book data. Show it greyed
                    // with a way to remove it — never silently drop it.
                    val bookTitle = books.firstOrNull { it.id == row.key.bookId }?.title ?: row.key.bookId
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            row.key.number.toString(),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(end = 14.dp),
                        )
                        Column(Modifier.weight(1f)) {
                            Text(bookTitle, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(stringResource(R.string.entry_withdrawn), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = {
                            if (segment == 0) vm.removeFavourite(row.key)
                            else vm.removeHistoryEntry(row.key)
                        }) {
                            Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.entry_remove))
                        }
                    }
                }
            }
        }
    }
}
