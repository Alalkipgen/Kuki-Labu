package com.kukilabu.ui.favourites

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.foundation.background
import com.kukilabu.ui.theme.LocalAppStyle
import com.kukilabu.app.R
import com.kukilabu.data.prefs.UserSettings
import com.kukilabu.di.AppContainer
import com.kukilabu.domain.model.BookInfo
import com.kukilabu.domain.model.EntryKey
import com.kukilabu.domain.model.EntryRow
import com.kukilabu.ui.components.AppEmptyState
import com.kukilabu.ui.components.HymnListRow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class FavouritesViewModel(private val container: AppContainer) : ViewModel() {

    val favouriteKeys: StateFlow<List<EntryKey>> = container.repository.favouriteKeys()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val historyKeys: StateFlow<List<EntryKey>> = container.repository.historyKeys()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val books: StateFlow<List<BookInfo>> = container.repository.books()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val settings: StateFlow<UserSettings> = container.settingsStore.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserSettings())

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
    var segment by remember { mutableIntStateOf(0) } // 0 favourites, 1 collections, 2 history
    var activeCollectionId by remember { mutableStateOf<String?>(null) }
    var newCollectionDialog by remember { mutableStateOf(false) }
    var newCollectionName by remember { mutableStateOf("") }

    val favKeys by vm.favouriteKeys.collectAsStateWithLifecycle()
    val histKeys by vm.historyKeys.collectAsStateWithLifecycle()
    val books by vm.books.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val rows by vm.rows.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    val activeCollection = settings.collections.firstOrNull { it.id == activeCollectionId }
    val keys = when (segment) {
        0 -> favKeys
        1 -> activeCollection?.entries ?: emptyList()
        else -> histKeys
    }
    LaunchedEffect(keys) { vm.loadRows(keys) }

    val style = LocalAppStyle.current
    Column(Modifier.fillMaxSize().background(Color.Transparent).padding(horizontal = 14.dp, vertical = 12.dp)) {
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            SegmentedButton(
                selected = segment == 0,
                onClick = { segment = 0; activeCollectionId = null },
                shape = SegmentedButtonDefaults.itemShape(0, 3),
                icon = {},
            ) {
                Text(
                    stringResource(R.string.favourites_title),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            SegmentedButton(
                selected = segment == 1,
                onClick = { segment = 1 },
                shape = SegmentedButtonDefaults.itemShape(1, 3),
                icon = {},
            ) {
                Text(
                    stringResource(R.string.collections_title),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            SegmentedButton(
                selected = segment == 2,
                onClick = { segment = 2; activeCollectionId = null },
                shape = SegmentedButtonDefaults.itemShape(2, 3),
                icon = {},
            ) {
                Text(
                    stringResource(R.string.history_title),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        if (segment == 1 && activeCollection == null) {
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = { newCollectionDialog = true }) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Text(stringResource(R.string.collections_new))
                }
            }
            if (settings.collections.isEmpty()) {
                AppEmptyState(stringResource(R.string.collections_empty))
            } else {
                LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
                    items(settings.collections, key = { it.id }) { col ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable { activeCollectionId = col.id }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(col.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    stringResource(R.string.setlists_count, col.entries.size),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(onClick = { scope.launch { container.settingsStore.deleteCollection(col.id) } }) {
                                Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.collections_delete))
                            }
                        }
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    }
                }
            }
        } else {
            if (segment == 1 && activeCollection != null) {
                Row(
                    Modifier.fillMaxWidth().padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { activeCollectionId = null }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.collections_back))
                    }
                    Text(activeCollection.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                }
            }
            if (segment == 2 && rows.isNotEmpty()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = { vm.clearHistory() }) { Text(stringResource(R.string.history_clear)) }
                }
            }
            if (rows.isEmpty()) {
                AppEmptyState(
                    when (segment) {
                        0 -> stringResource(R.string.favourites_empty)
                        1 -> stringResource(R.string.collections_items_empty)
                        else -> stringResource(R.string.history_empty)
                    }
                )
            } else {
                LazyColumn(Modifier.weight(1f).fillMaxWidth().padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    items(rows, key = { "${it.key.bookId}/${it.key.number}" }) { row ->
                        val hymn = row.summary
                        if (hymn != null) {
                            HymnListRow(
                                hymn = hymn,
                                onClick = { onOpenHymn(hymn.bookId, hymn.number) },
                            )
                        } else {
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
                                    when (segment) {
                                        0 -> vm.removeFavourite(row.key)
                                        1 -> activeCollection?.let { col ->
                                            scope.launch { container.settingsStore.toggleCollectionEntry(col.id, row.key) }
                                        }
                                        else -> vm.removeHistoryEntry(row.key)
                                    }
                                }) {
                                    Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.entry_remove))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (newCollectionDialog) {
        AlertDialog(
            onDismissRequest = { newCollectionDialog = false },
            title = { Text(stringResource(R.string.collections_new)) },
            text = {
                OutlinedTextField(
                    value = newCollectionName,
                    onValueChange = { newCollectionName = it },
                    label = { Text(stringResource(R.string.collections_name_hint)) },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    enabled = newCollectionName.isNotBlank(),
                    onClick = {
                        val name = newCollectionName.trim()
                        newCollectionName = ""
                        newCollectionDialog = false
                        scope.launch { container.settingsStore.createCollection(name) }
                    },
                ) { Text(stringResource(R.string.setlists_create)) }
            },
            dismissButton = {
                TextButton(onClick = { newCollectionDialog = false }) { Text(stringResource(R.string.jump_cancel)) }
            },
        )
    }
}
