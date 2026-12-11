package com.kukilabu.ui.library

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.kukilabu.app.R
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kukilabu.di.AppContainer
import com.kukilabu.domain.model.BookInfo
import com.kukilabu.domain.model.HymnEntry
import com.kukilabu.domain.model.HymnSummary
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class HymnSort { NUMBER, ALPHA }

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryViewModel(private val container: AppContainer) : ViewModel() {
    val books: StateFlow<List<BookInfo>> = container.repository.books()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val selectedBook = MutableStateFlow<String?>(null)
    val sort = MutableStateFlow(HymnSort.NUMBER)

    val hymns: StateFlow<List<HymnSummary>> = selectedBook
        .flatMapLatest { bookId ->
            if (bookId == null) flowOf(emptyList()) else container.repository.hymnsInBook(bookId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun selectBook(id: String) { selectedBook.value = id }

    suspend fun jump(bookId: String, number: Int): HymnEntry? =
        container.repository.hymnByNumber(bookId, number)

    /** The hymn of the day (domain/DailyHymn), resolved to its summary. */
    val hymnOfDay = MutableStateFlow<HymnSummary?>(null)

    /** The most recent history entries, for the resume row. */
    val recent = MutableStateFlow<List<HymnSummary>>(emptyList())

    init {
        viewModelScope.launch {
            val keys = container.repository.allEntryKeys()
            val cal = java.util.Calendar.getInstance()
            val epochDay = (cal.timeInMillis +
                cal.get(java.util.Calendar.ZONE_OFFSET) +
                cal.get(java.util.Calendar.DST_OFFSET)) / 86_400_000L
            val pick = com.kukilabu.domain.DailyHymn.pick(epochDay, keys)
            hymnOfDay.value = pick?.let {
                container.repository.summariesForKeys(listOf(it)).firstOrNull()
            }
        }
        viewModelScope.launch {
            container.repository.historyKeys().collect { keys ->
                recent.value = container.repository.summariesForKeys(keys.take(10))
            }
        }
    }
}

@Composable
fun LibraryScreen(container: AppContainer, onOpenHymn: (String, Int) -> Unit, onOpenSetlists: () -> Unit) {
    val vm: LibraryViewModel = viewModel { LibraryViewModel(container) }
    val books by vm.books.collectAsStateWithLifecycle()
    val hymns by vm.hymns.collectAsStateWithLifecycle()
    val sort by vm.sort.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var jumpOpen by remember { mutableStateOf(false) }
    var jumpText by remember { mutableStateOf("") }
    var jumpError by remember { mutableStateOf<String?>(null) }

    val selectedBook by vm.selectedBook.collectAsStateWithLifecycle()
    val selected = selectedBook ?: books.firstOrNull()?.id
    LaunchedEffect(selected) {
        if (selected != null && selectedBook == null) vm.selectBook(selected)
    }
    val daily by vm.hymnOfDay.collectAsStateWithLifecycle()
    val recent by vm.recent.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize()) {
        daily?.let { hymn ->
            Column(
                Modifier.fillMaxWidth()
                    .clickable { onOpenHymn(hymn.bookId, hymn.number) }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Text(
                    stringResource(R.string.library_hymn_of_day),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text("${hymn.number}. ${hymn.title}", style = MaterialTheme.typography.titleMedium)
                Text(hymn.firstLine, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (recent.isNotEmpty()) {
            Text(
                stringResource(R.string.library_recently_viewed),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
            LazyRow(
                Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(recent, key = { "${it.bookId}/${it.number}" }) { hymn ->
                    FilterChip(
                        selected = false,
                        onClick = { onOpenHymn(hymn.bookId, hymn.number) },
                        label = { Text("${hymn.number}. ${hymn.title}") },
                    )
                }
            }
        }
        LazyRow(
            Modifier.fillMaxWidth().padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(books) { book ->
                FilterChip(
                    selected = book.id == selected,
                    onClick = { vm.selectBook(book.id) },
                    label = { Text(book.title) },
                )
            }
        }
        Row(Modifier.padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = sort == HymnSort.NUMBER, onClick = { vm.sort.value = HymnSort.NUMBER }, label = { Text(stringResource(R.string.library_sort_number)) })
            FilterChip(selected = sort == HymnSort.ALPHA, onClick = { vm.sort.value = HymnSort.ALPHA }, label = { Text(stringResource(R.string.library_sort_alpha)) })
            Button(onClick = { jumpOpen = true }) { Text(stringResource(R.string.library_go_to_number)) }
        }
        Row(Modifier.padding(horizontal = 12.dp)) {
            TextButton(onClick = onOpenSetlists) { Text(stringResource(R.string.library_setlists)) }
        }
        val shown = if (sort == HymnSort.ALPHA) hymns.sortedBy { it.title.lowercase() } else hymns
        LazyColumn(Modifier.fillMaxSize()) {
            if (shown.isEmpty()) {
                item {
                    Text(
                        stringResource(R.string.library_empty),
                        Modifier.padding(horizontal = 16.dp, vertical = 24.dp),
                    )
                }
            }
            items(shown, key = { "${it.bookId}/${it.number}" }) { hymn ->
                // One merged semantics node per row (number + title +
                // first line + the click), so a screen reader announces
                // the hymn once instead of three separate stops.
                Row(
                    Modifier.fillMaxWidth()
                        .semantics(mergeDescendants = true) {}
                        .clickable { onOpenHymn(hymn.bookId, hymn.number) }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    Text(
                        hymn.number.toString(),
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(end = 16.dp),
                    )
                    Column {
                        Text(hymn.title, style = MaterialTheme.typography.titleMedium)
                        Text(hymn.firstLine, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }

    val noHymnMessage = stringResource(R.string.jump_no_hymn, jumpText.toIntOrNull() ?: 0)

    if (jumpOpen) {
        AlertDialog(
            onDismissRequest = { jumpOpen = false },
            title = { Text(stringResource(R.string.jump_title)) },
            text = {
                Column {
                    OutlinedTextField(
                        value = jumpText,
                        onValueChange = { jumpText = it.filter { c -> c.isDigit() }; jumpError = null },
                        label = { Text(stringResource(R.string.jump_number_label)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    )
                    jumpError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val n = jumpText.toIntOrNull()
                    val bookId = selected
                    if (n != null && bookId != null) {
                        scope.launch {
                            val target = vm.jump(bookId, n)
                            if (target != null) { jumpOpen = false; onOpenHymn(target.bookId, target.number) }
                            else jumpError = noHymnMessage
                        }
                    }
                }) { Text(stringResource(R.string.jump_go)) }
            },
            dismissButton = { TextButton(onClick = { jumpOpen = false }) { Text(stringResource(R.string.jump_cancel)) } },
        )
    }
}
