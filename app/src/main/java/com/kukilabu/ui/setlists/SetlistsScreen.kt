package com.kukilabu.ui.setlists

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import com.kukilabu.app.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kukilabu.di.AppContainer
import com.kukilabu.domain.model.EntryKey
import com.kukilabu.domain.model.HymnSummary
import kotlinx.coroutines.launch

@Composable
fun SetlistsScreen(container: AppContainer, onBack: () -> Unit, onOpenSetlist: (Long) -> Unit) {
    val setlists by container.repository.setlists().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var creating by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.reader_back))
            }
            Text(stringResource(R.string.setlists_title), style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            TextButton(onClick = { creating = true }) { Text(stringResource(R.string.setlists_new)) }
        }
        if (setlists.isEmpty()) {
            Text(stringResource(R.string.setlists_empty), Modifier.padding(top = 24.dp))
        }
        LazyColumn(Modifier.fillMaxSize()) {
            items(setlists, key = { it.id }) { setlist ->
                Column(
                    Modifier.fillMaxWidth().clickable { onOpenSetlist(setlist.id) }.padding(vertical = 12.dp),
                ) {
                    Text(setlist.name, style = MaterialTheme.typography.titleMedium)
                    Text(
                        stringResource(R.string.setlists_count, setlist.entryCount),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }

    if (creating) {
        AlertDialog(
            onDismissRequest = { creating = false },
            title = { Text(stringResource(R.string.setlists_new)) },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text(stringResource(R.string.setlists_name_label)) },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    enabled = newName.isNotBlank(),
                    onClick = {
                        val name = newName.trim()
                        scope.launch { container.repository.createSetlist(name) }
                        creating = false
                        newName = ""
                    },
                ) { Text(stringResource(R.string.setlists_create)) }
            },
            dismissButton = { TextButton(onClick = { creating = false }) { Text(stringResource(R.string.jump_cancel)) } },
        )
    }
}

@Composable
fun SetlistDetailScreen(
    container: AppContainer,
    setlistId: Long,
    onBack: () -> Unit,
    onPlayEntry: (String, Int) -> Unit,
) {
    val setlists by container.repository.setlists().collectAsState(initial = emptyList())
    val setlist = setlists.firstOrNull { it.id == setlistId }
    val keys by container.repository.setlistEntries(setlistId).collectAsState(initial = emptyList())
    var summaries by remember { mutableStateOf<List<HymnSummary>>(emptyList()) }
    val scope = rememberCoroutineScope()
    var renaming by remember { mutableStateOf(false) }
    var nameText by remember { mutableStateOf("") }
    var confirmingDelete by remember { mutableStateOf(false) }

    LaunchedEffect(keys) { summaries = container.repository.summariesForKeys(keys) }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.reader_back))
            }
            Text(setlist?.name ?: "", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            TextButton(
                enabled = summaries.isNotEmpty(),
                onClick = { summaries.firstOrNull()?.let { onPlayEntry(it.bookId, it.number) } },
            ) { Text(stringResource(R.string.setlist_play)) }
        }
        Row {
            TextButton(onClick = { nameText = setlist?.name ?: ""; renaming = true }) {
                Text(stringResource(R.string.setlist_rename))
            }
            TextButton(onClick = { confirmingDelete = true }) { Text(stringResource(R.string.setlist_delete)) }
        }
        if (summaries.isEmpty()) {
            Text(stringResource(R.string.setlist_entries_empty), Modifier.padding(top = 24.dp))
        }
        LazyColumn(Modifier.fillMaxSize()) {
            items(summaries, key = { "${it.bookId}/${it.number}" }) { hymn ->
                Row(
                    Modifier.fillMaxWidth().clickable { onPlayEntry(hymn.bookId, hymn.number) }.padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(hymn.number.toString(), fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(end = 14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(hymn.title, style = MaterialTheme.typography.titleMedium)
                        Text(hymn.firstLine, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = {
                        scope.launch { container.repository.removeFromSetlist(setlistId, EntryKey(hymn.bookId, hymn.number)) }
                    }) {
                        Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.setlist_remove_entry))
                    }
                }
            }
        }
    }

    if (renaming) {
        AlertDialog(
            onDismissRequest = { renaming = false },
            title = { Text(stringResource(R.string.setlist_rename)) },
            text = {
                OutlinedTextField(
                    value = nameText,
                    onValueChange = { nameText = it },
                    label = { Text(stringResource(R.string.setlists_name_label)) },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    enabled = nameText.isNotBlank(),
                    onClick = {
                        val name = nameText.trim()
                        scope.launch { container.repository.renameSetlist(setlistId, name) }
                        renaming = false
                    },
                ) { Text(stringResource(R.string.setlist_save)) }
            },
            dismissButton = { TextButton(onClick = { renaming = false }) { Text(stringResource(R.string.jump_cancel)) } },
        )
    }

    if (confirmingDelete) {
        AlertDialog(
            onDismissRequest = { confirmingDelete = false },
            title = { Text(stringResource(R.string.setlist_delete)) },
            text = { Text(stringResource(R.string.setlist_delete_confirm, setlist?.name ?: "")) },
            confirmButton = {
                TextButton(onClick = {
                    confirmingDelete = false
                    scope.launch {
                        container.repository.deleteSetlist(setlistId)
                        onBack()
                    }
                }) { Text(stringResource(R.string.setlist_delete)) }
            },
            dismissButton = { TextButton(onClick = { confirmingDelete = false }) { Text(stringResource(R.string.jump_cancel)) } },
        )
    }
}
