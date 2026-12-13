package com.kukilabu.ui.setlists

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kukilabu.ui.components.fadeBottom
import com.kukilabu.ui.components.LocalDockInset
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kukilabu.app.R
import com.kukilabu.di.AppContainer
import com.kukilabu.domain.SetlistShare
import com.kukilabu.domain.TitleCase
import com.kukilabu.domain.model.EntryKey
import com.kukilabu.domain.model.EntryRow
import com.kukilabu.domain.model.HymnSummary
import com.kukilabu.domain.model.Setlist
import com.kukilabu.domain.model.SetlistImportResult
import com.kukilabu.ui.components.ActionPill
import com.kukilabu.ui.components.EmptyStateCard
import com.kukilabu.ui.components.PanelListRow
import com.kukilabu.ui.components.PanelRowNumber
import com.kukilabu.ui.components.PillKind
import com.kukilabu.ui.components.StyledCard
import com.kukilabu.ui.components.dangerColor
import com.kukilabu.ui.components.rememberHymnNumberWidth
import com.kukilabu.ui.theme.LocalAppIcons
import com.kukilabu.ui.theme.LocalAppStyle
import com.kukilabu.ui.theme.PanelPosition
import kotlinx.coroutines.launch

/** The list's padding: the bottom clears the floating dock the list runs under (D-52). */
@Composable
private fun listPadding(top: Dp) =
    PaddingValues(start = 14.dp, end = 14.dp, top = top, bottom = LocalDockInset.current + 26.dp)

/**
 * The Saved tab's Setlists section: New setlist and Import, then one
 * card per setlist (its count, its first hymns and a round Play button).
 * Tapping a card opens [SetlistDetailContent] in place.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SetlistsContent(
    container: AppContainer,
    onOpenSetlist: (Long) -> Unit,
    onPlay: (bookId: String, number: Int, setlistId: Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val setlists by remember(container) { container.repository.setlists() }
        .collectAsStateWithLifecycle<List<Setlist>?>(initialValue = null)
    val scope = rememberCoroutineScope()
    var creating by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    var importing by remember { mutableStateOf(false) }
    var importText by remember { mutableStateOf("") }
    var importMessage by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = modifier.fadeBottom(LocalDockInset.current + 46.dp),
        contentPadding = listPadding(top = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "actions") {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ActionPill(
                    text = stringResource(R.string.setlists_new),
                    onClick = { creating = true },
                    icon = Icons.Filled.Add,
                    kind = PillKind.PRIMARY,
                )
                ActionPill(
                    text = stringResource(R.string.setlists_import),
                    onClick = { importing = true },
                    icon = Icons.Filled.Download,
                )
            }
        }
        val list = setlists
        if (list != null && list.isEmpty()) {
            item(key = "empty") {
                EmptyStateCard(
                    icon = LocalAppIcons.current.setlists,
                    title = stringResource(R.string.setlists_empty_title),
                    body = stringResource(R.string.setlists_empty_body),
                )
            }
        }
        items(list.orEmpty(), key = { it.id }) { setlist ->
            SetlistCard(
                container = container,
                setlist = setlist,
                onOpen = { onOpenSetlist(setlist.id) },
                onPlay = { b, n -> onPlay(b, n, setlist.id) },
            )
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
                        creating = false
                        newName = ""
                        scope.launch {
                            val id = container.repository.createSetlist(name)
                            onOpenSetlist(id)
                        }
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

/** One setlist card: icon tile, name, "5 hymns · first titles", and a round Play button. */
@Composable
private fun SetlistCard(
    container: AppContainer,
    setlist: Setlist,
    onOpen: () -> Unit,
    onPlay: (String, Int) -> Unit,
) {
    val style = LocalAppStyle.current
    val accent = MaterialTheme.colorScheme.primary
    val keys by remember(container, setlist.id) { container.repository.setlistEntries(setlist.id) }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    var hymns by remember(setlist.id) { mutableStateOf<List<HymnSummary>>(emptyList()) }
    LaunchedEffect(keys) { hymns = container.repository.summariesForKeys(keys) }
    val count = pluralStringResource(R.plurals.setlist_hymn_count, setlist.entryCount, setlist.entryCount)
    val firstTitles = remember(hymns) { hymns.take(2).joinToString(", ") { TitleCase.display(it.title) } }
    val playLabel = stringResource(R.string.setlist_play_named, setlist.name)
    StyledCard(onClick = onOpen) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 10.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = LocalAppIcons.current.setlists,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = setlist.name,
                    fontSize = 17.sp,
                    lineHeight = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.size(2.dp))
                Text(
                    text = if (firstTitles.isEmpty()) count else stringResource(R.string.setlist_card_summary, count, firstTitles),
                    fontSize = 13.5.sp,
                    lineHeight = 18.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            val first = hymns.firstOrNull()
            if (first != null) {
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(style.pillActiveBg)
                        .clickable(role = Role.Button) { onPlay(first.bookId, first.number) }
                        .semantics { contentDescription = playLabel },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        tint = style.pillActiveText,
                        modifier = Modifier.size(26.dp),
                    )
                }
            }
        }
    }
}

/**
 * One setlist, inside the Saved tab: "← All setlists", its name and
 * count with Play, the hymns in play order (tap one to play from it;
 * the handle's menu moves or removes it — the menu works with TalkBack
 * too), then Share · Rename · Delete. Leaves through [onBack] once the
 * setlist is gone.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SetlistDetailContent(
    container: AppContainer,
    setlistId: Long,
    onBack: () -> Unit,
    onPlayEntry: (String, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val repository = container.repository
    val setlists by remember(container) { repository.setlists() }
        .collectAsStateWithLifecycle<List<Setlist>?>(initialValue = null)
    val setlist = setlists?.firstOrNull { it.id == setlistId }
    val keys by remember(container, setlistId) { repository.setlistEntries(setlistId) }
        .collectAsStateWithLifecycle<List<EntryKey>?>(initialValue = null)
    val books by remember(container) { repository.books() }.collectAsStateWithLifecycle(initialValue = emptyList())
    val bookTitles = remember(books) { books.associate { it.id to it.title } }
    var rows by remember(setlistId) { mutableStateOf<List<EntryRow>?>(null) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var renaming by remember { mutableStateOf(false) }
    var nameText by remember { mutableStateOf("") }
    var confirmingDelete by remember { mutableStateOf(false) }
    val leave by rememberUpdatedState(onBack)

    LaunchedEffect(keys) { keys?.let { rows = repository.entryRows(it) } }
    LaunchedEffect(setlists, setlist) {
        if (setlists != null && setlist == null) leave()
    }

    val loaded = rows
    val firstPlayable = loaded?.firstOrNull { it.summary != null }?.summary
    val numberWidth = max(40.dp, rememberHymnNumberWidth(loaded?.maxOfOrNull { it.key.number } ?: 0))
    val accent = MaterialTheme.colorScheme.primary

    LazyColumn(
        modifier = modifier.fadeBottom(LocalDockInset.current + 46.dp),
        contentPadding = listPadding(top = 4.dp),
    ) {
        item(key = "back") {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(role = Role.Button, onClick = onBack)
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = LocalAppIcons.current.arrowBack,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.setlists_all),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                )
            }
        }
        item(key = "head") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 6.dp, top = 8.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = setlist?.name.orEmpty(),
                        fontSize = 26.sp,
                        lineHeight = 31.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.semantics { heading() },
                    )
                    val count = keys?.size ?: setlist?.entryCount ?: 0
                    Text(
                        text = pluralStringResource(R.plurals.setlist_hymn_count, count, count),
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (firstPlayable != null) {
                    Spacer(Modifier.width(12.dp))
                    ActionPill(
                        text = stringResource(R.string.setlist_play),
                        onClick = { onPlayEntry(firstPlayable.bookId, firstPlayable.number) },
                        icon = Icons.Filled.PlayArrow,
                        kind = PillKind.PRIMARY,
                    )
                }
            }
        }
        if (loaded != null && loaded.isEmpty()) {
            item(key = "empty") {
                Text(
                    text = stringResource(R.string.setlist_entries_empty),
                    fontSize = 15.5.sp,
                    lineHeight = 22.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 6.dp, end = 6.dp, bottom = 8.dp),
                )
            }
        }
        val entries = loaded.orEmpty()
        itemsIndexed(entries, key = { _, row -> "${row.key.bookId}/${row.key.number}" }) { index, row ->
            SetlistEntryRow(
                index = index,
                row = row,
                bookTitle = bookTitles[row.key.bookId] ?: row.key.bookId,
                position = PanelPosition.of(index, entries.size),
                numberWidth = numberWidth,
                isLast = index == entries.lastIndex,
                onPlay = row.summary?.let { hymn -> { onPlayEntry(hymn.bookId, hymn.number) } },
                onMove = { delta -> scope.launch { repository.moveInSetlist(setlistId, row.key, delta) } },
                onRemove = { scope.launch { repository.removeFromSetlist(setlistId, row.key) } },
            )
        }
        item(key = "actions") {
            FlowRow(
                modifier = Modifier.padding(top = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ActionPill(
                    text = stringResource(R.string.setlist_share),
                    icon = LocalAppIcons.current.share,
                    enabled = firstPlayable != null,
                    onClick = {
                        scope.launch {
                            val text = repository.exportSetlist(setlistId) ?: return@launch
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, text)
                            }
                            context.startActivity(Intent.createChooser(intent, null))
                        }
                    },
                )
                ActionPill(
                    text = stringResource(R.string.setlist_rename),
                    icon = Icons.Filled.Edit,
                    onClick = {
                        nameText = setlist?.name.orEmpty()
                        renaming = true
                    },
                )
                ActionPill(
                    text = stringResource(R.string.setlist_delete_short),
                    icon = Icons.Filled.Delete,
                    kind = PillKind.DANGER,
                    onClick = { confirmingDelete = true },
                )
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
                        scope.launch { repository.renameSetlist(setlistId, name) }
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
            text = { Text(stringResource(R.string.setlist_delete_confirm, setlist?.name.orEmpty())) },
            confirmButton = {
                TextButton(onClick = {
                    confirmingDelete = false
                    scope.launch {
                        repository.deleteSetlist(setlistId)
                        leave()
                    }
                }) { Text(stringResource(R.string.setlist_delete), color = dangerColor()) }
            },
            dismissButton = { TextButton(onClick = { confirmingDelete = false }) { Text(stringResource(R.string.jump_cancel)) } },
        )
    }
}

/** One hymn of an open setlist: play-order badge, number, title and book, and the move/remove handle. */
@Composable
private fun SetlistEntryRow(
    index: Int,
    row: EntryRow,
    bookTitle: String,
    position: PanelPosition,
    numberWidth: Dp,
    isLast: Boolean,
    onPlay: (() -> Unit)?,
    onMove: (Int) -> Unit,
    onRemove: () -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val title = remember(row.summary?.title) { row.summary?.title?.let { TitleCase.display(it) } }
    val name = title ?: stringResource(R.string.entry_withdrawn)
    var menuOpen by remember { mutableStateOf(false) }
    PanelListRow(position = position, onClick = onPlay) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = (index + 1).toString(), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = accent)
        }
        Spacer(Modifier.width(10.dp))
        PanelRowNumber(row.key.number, numberWidth)
        Spacer(Modifier.width(6.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = name,
                fontSize = 16.sp,
                lineHeight = 21.sp,
                color = if (title != null) MaterialTheme.colorScheme.onSurface else muted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = bookTitle,
                fontSize = 13.5.sp,
                lineHeight = 18.sp,
                color = muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Box {
            IconButton(onClick = { menuOpen = true }) {
                Icon(
                    imageVector = Icons.Filled.DragHandle,
                    contentDescription = stringResource(R.string.setlist_entry_options, name),
                    tint = muted,
                )
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.setlist_move_up)) },
                    leadingIcon = { Icon(Icons.Filled.KeyboardArrowUp, contentDescription = null) },
                    enabled = index > 0,
                    onClick = {
                        menuOpen = false
                        onMove(-1)
                    },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.setlist_move_down)) },
                    leadingIcon = { Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null) },
                    enabled = !isLast,
                    onClick = {
                        menuOpen = false
                        onMove(1)
                    },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.setlist_remove_entry)) },
                    leadingIcon = { Icon(Icons.Filled.Close, contentDescription = null) },
                    onClick = {
                        menuOpen = false
                        onRemove()
                    },
                )
            }
        }
    }
}
