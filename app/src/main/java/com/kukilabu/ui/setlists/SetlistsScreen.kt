package com.kukilabu.ui.setlists

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.Add
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import com.kukilabu.ui.components.AppEmptyState
import com.kukilabu.ui.components.StyledValuePill
import com.kukilabu.ui.theme.LocalAppIcons
import com.kukilabu.ui.theme.LocalAppStyle
import com.kukilabu.ui.theme.SurfaceKind
import com.kukilabu.ui.theme.applyGlassOrStyleSurface
import com.kukilabu.ui.theme.styleCardShape
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.kukilabu.app.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kukilabu.di.AppContainer
import com.kukilabu.domain.SetlistShare
import com.kukilabu.domain.TitleCase
import com.kukilabu.domain.model.EntryKey
import com.kukilabu.domain.model.HymnSummary
import com.kukilabu.domain.model.SetlistImportResult
import kotlinx.coroutines.launch

/**
 * The setlists list, shown inside the Saved tab's Setlists segment
 * (D-40): the count, Import and New setlist, then one card per setlist.
 */
@Composable
fun SetlistsScreen(
    container: AppContainer,
    onOpenSetlist: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val setlists by container.repository.setlists().collectAsStateWithLifecycle(initialValue = emptyList())
    val scope = rememberCoroutineScope()
    var creating by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    var importing by remember { mutableStateOf(false) }
    var importText by remember { mutableStateOf("") }
    var importMessage by remember { mutableStateOf<String?>(null) }
    val style = LocalAppStyle.current
    val cardShape = styleCardShape(style)
    val buttonShape = when (style.surfaceKind) {
        SurfaceKind.SWISS_GRID -> RoundedCornerShape(4.dp)
        SurfaceKind.BRUTAL -> RoundedCornerShape(6.dp)
        SurfaceKind.CYBER_CUT -> CutCornerShape(8.dp)
        else -> RoundedCornerShape(50)
    }

    Column(modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = pluralStringResource(R.plurals.setlists_count_header, setlists.size, setlists.size),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f).padding(start = 2.dp),
            )
            TextButton(onClick = { importing = true }) {
                Text(stringResource(R.string.setlists_import), fontWeight = FontWeight.SemiBold)
            }
            Row(
                modifier = Modifier
                    .clip(buttonShape)
                    .background(style.pillActiveBg)
                    .clickable(role = Role.Button) { creating = true }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = null,
                    tint = style.pillActiveText,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = stringResource(R.string.setlists_new),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = style.pillActiveText,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        if (setlists.isEmpty()) {
            AppEmptyState(stringResource(R.string.setlists_empty))
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(vertical = 2.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(setlists, key = { it.id }) { setlist ->
                Box(Modifier.fillMaxWidth()) {
                    if (style.brutalShadow != null) {
                        Box(
                            Modifier
                                .matchParentSize()
                                .offset(x = 3.5.dp, y = 3.5.dp)
                                .clip(cardShape)
                                .background(style.brutalShadow),
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .applyGlassOrStyleSurface(
                                style = style,
                                shape = cardShape,
                                fillColor = style.cardBg,
                                borderWidth = style.cardBorderWidth,
                                borderColor = style.cardBorder,
                            )
                            .clickable { onOpenSetlist(setlist.id) }
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(style.badgeBg.takeIf { it != Color.Transparent } ?: style.chorusBg),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = LocalAppIcons.current.setlists,
                                contentDescription = null,
                                tint = style.badgeText,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = setlist.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(3.dp))
                            StyledValuePill(stringResource(R.string.setlists_count, setlist.entryCount))
                        }
                    }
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

    if (importing) {
        // Hoisted as resources, not read off the context in the click
        // handler: stringResource follows the current configuration.
        val importFailedMessage = stringResource(R.string.setlist_import_failed)
        val importTooLargeMessage = stringResource(
            R.string.setlist_import_too_large,
            SetlistShare.MAX_ENTRIES,
        )
        val importResultFormat = stringResource(R.string.setlist_import_result)
        AlertDialog(
            onDismissRequest = { importing = false },
            title = { Text(stringResource(R.string.setlist_import_title)) },
            text = {
                OutlinedTextField(
                    value = importText,
                    onValueChange = { importText = it },
                    label = { Text(stringResource(R.string.setlist_import_hint)) },
                    minLines = 4,
                )
            },
            confirmButton = {
                TextButton(
                    enabled = importText.isNotBlank(),
                    onClick = {
                        val pasted = importText
                        importing = false
                        importText = ""
                        scope.launch {
                            importMessage = when (val result = container.repository.importSetlist(pasted)) {
                                SetlistImportResult.NotASetlist -> importFailedMessage
                                SetlistImportResult.TooLarge -> importTooLargeMessage
                                is SetlistImportResult.Imported -> importResultFormat.format(
                                    result.import.name,
                                    result.import.added,
                                    result.import.unknown.size,
                                )
                            }
                        }
                    },
                ) { Text(stringResource(R.string.setlists_import)) }
            },
            dismissButton = { TextButton(onClick = { importing = false }) { Text(stringResource(R.string.jump_cancel)) } },
        )
    }

    importMessage?.let { message ->
        AlertDialog(
            onDismissRequest = { importMessage = null },
            title = { Text(stringResource(R.string.setlist_import_title)) },
            text = { Text(message) },
            confirmButton = {
                TextButton(onClick = { importMessage = null }) { Text(stringResource(R.string.setlist_import_ok)) }
            },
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
    val setlists by container.repository.setlists().collectAsStateWithLifecycle(initialValue = emptyList())
    val setlist = setlists.firstOrNull { it.id == setlistId }
    val context = LocalContext.current
    val keys by container.repository.setlistEntries(setlistId).collectAsStateWithLifecycle(initialValue = emptyList())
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
            TextButton(
                enabled = summaries.isNotEmpty(),
                onClick = {
                    scope.launch {
                        val text = container.repository.exportSetlist(setlistId) ?: return@launch
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, text)
                        }
                        context.startActivity(Intent.createChooser(intent, null))
                    }
                },
            ) { Text(stringResource(R.string.setlist_share)) }
            TextButton(onClick = { confirmingDelete = true }) { Text(stringResource(R.string.setlist_delete)) }
        }
        if (summaries.isEmpty()) {
            Text(stringResource(R.string.setlist_entries_empty), Modifier.padding(top = 24.dp))
        }
        LazyColumn(Modifier.fillMaxSize()) {
            itemsIndexed(summaries, key = { _, h -> "${h.bookId}/${h.number}" }) { index, hymn ->
                Row(
                    Modifier.fillMaxWidth().clickable { onPlayEntry(hymn.bookId, hymn.number) }.padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(hymn.number.toString(), fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(end = 14.dp))
                    Text(TitleCase.display(hymn.title), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    IconButton(
                        enabled = index > 0,
                        onClick = {
                            scope.launch { container.repository.moveInSetlist(setlistId, EntryKey(hymn.bookId, hymn.number), -1) }
                        },
                    ) {
                        Icon(Icons.Filled.KeyboardArrowUp, contentDescription = stringResource(R.string.setlist_move_up))
                    }
                    IconButton(
                        enabled = index < summaries.lastIndex,
                        onClick = {
                            scope.launch { container.repository.moveInSetlist(setlistId, EntryKey(hymn.bookId, hymn.number), 1) }
                        },
                    ) {
                        Icon(Icons.Filled.KeyboardArrowDown, contentDescription = stringResource(R.string.setlist_move_down))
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
