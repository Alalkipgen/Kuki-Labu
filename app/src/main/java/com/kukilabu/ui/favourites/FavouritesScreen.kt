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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import com.kukilabu.app.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kukilabu.di.AppContainer
import com.kukilabu.domain.model.EntryRow
import kotlinx.coroutines.launch

@Composable
fun FavouritesScreen(container: AppContainer, onOpenHymn: (String, Int) -> Unit) {
    var segment by remember { mutableStateOf(0) } // 0 favourites, 1 history
    val favKeys by container.repository.favouriteKeys().collectAsState(initial = emptyList())
    val histKeys by container.repository.historyKeys().collectAsState(initial = emptyList())
    val books by container.repository.books().collectAsState(initial = emptyList())
    var rows by remember { mutableStateOf<List<EntryRow>>(emptyList()) }
    val scope = rememberCoroutineScope()

    val keys = if (segment == 0) favKeys else histKeys
    LaunchedEffect(keys) { rows = container.repository.entryRows(keys) }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            SegmentedButton(selected = segment == 0, onClick = { segment = 0 }, shape = SegmentedButtonDefaults.itemShape(0, 2)) { Text(stringResource(R.string.favourites_title)) }
            SegmentedButton(selected = segment == 1, onClick = { segment = 1 }, shape = SegmentedButtonDefaults.itemShape(1, 2)) { Text(stringResource(R.string.history_title)) }
        }
        if (segment == 1) {
            TextButton(onClick = { scope.launch { container.repository.clearHistory() } }) { Text(stringResource(R.string.history_clear)) }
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
                            scope.launch {
                                if (segment == 0) container.repository.setFavourite(row.key, false)
                                else container.repository.removeFromHistory(row.key)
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
