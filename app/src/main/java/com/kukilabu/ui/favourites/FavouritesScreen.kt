package com.kukilabu.ui.favourites

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.kukilabu.domain.model.EntryKey
import com.kukilabu.domain.model.HymnSummary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Favourites + History state (docs/PLAN.md, favourites/history):
 * like every other screen, the state lives in a ViewModel, not in
 * the composable — the key lists and the resolved summaries
 * survive rotation and process recreation.
 */
class FavouritesViewModel(private val container: AppContainer) : ViewModel() {

    val favouriteKeys: StateFlow<List<EntryKey>> = container.repository.favouriteKeys()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val historyKeys: StateFlow<List<EntryKey>> = container.repository.historyKeys()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _summaries = MutableStateFlow<List<HymnSummary>>(emptyList())
    val summaries: StateFlow<List<HymnSummary>> = _summaries

    suspend fun loadSummaries(keys: List<EntryKey>) {
        _summaries.value = container.repository.summariesForKeys(keys)
    }

    fun clearHistory() {
        viewModelScope.launch { container.repository.clearHistory() }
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
    val favKeys by vm.favouriteKeys.collectAsState()
    val histKeys by vm.historyKeys.collectAsState()
    val summaries by vm.summaries.collectAsState()

    val keys = if (segment == 0) favKeys else histKeys
    LaunchedEffect(keys) { vm.loadSummaries(keys) }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            SegmentedButton(selected = segment == 0, onClick = { segment = 0 }, shape = SegmentedButtonDefaults.itemShape(0, 2)) { Text(stringResource(R.string.favourites_title)) }
            SegmentedButton(selected = segment == 1, onClick = { segment = 1 }, shape = SegmentedButtonDefaults.itemShape(1, 2)) { Text(stringResource(R.string.history_title)) }
        }
        if (segment == 1) {
            TextButton(onClick = { vm.clearHistory() }) { Text(stringResource(R.string.history_clear)) }
        }
        if (summaries.isEmpty()) {
            Text(
                if (segment == 0) stringResource(R.string.favourites_empty) else stringResource(R.string.history_empty),
                Modifier.padding(top = 24.dp),
            )
        }
        LazyColumn(Modifier.fillMaxSize()) {
            items(summaries, key = { "${it.bookId}/${it.number}" }) { hymn ->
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
            }
        }
    }
}
