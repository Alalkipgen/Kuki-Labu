package com.kukilabu.ui.setlists

import androidx.compose.foundation.layout.fillMaxSize
import com.kukilabu.ui.components.UndoSnackbar
import androidx.compose.runtime.saveable.rememberSaveable
import android.content.Intent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.scrollBy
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
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kukilabu.app.R
import com.kukilabu.di.AppContainer
import com.kukilabu.domain.SetlistOrder
import com.kukilabu.domain.SetlistShare
import com.kukilabu.domain.TitleCase
import com.kukilabu.domain.model.EntryKey
import com.kukilabu.domain.model.EntryRow
import com.kukilabu.domain.model.HymnSummary
import com.kukilabu.domain.model.Setlist
import com.kukilabu.domain.model.SetlistImportResult
import com.kukilabu.ui.components.ActionPill
import com.kukilabu.ui.components.AppDialog
import com.kukilabu.ui.components.DialogTextField
import com.kukilabu.ui.components.EmptyStateCard
import com.kukilabu.ui.components.LocalDockInset
import com.kukilabu.ui.components.PanelListRow
import com.kukilabu.ui.components.PanelRowNumber
import com.kukilabu.ui.components.PillKind
import com.kukilabu.ui.components.StyledCard
import com.kukilabu.ui.components.fadeBottom
import com.kukilabu.ui.components.rememberAppHaptics
import com.kukilabu.ui.components.rememberHymnNumberWidth
import com.kukilabu.ui.theme.AppType
import com.kukilabu.ui.theme.LocalAppIcons
import com.kukilabu.ui.theme.LocalAppStyle
import com.kukilabu.ui.theme.PanelPosition
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import com.kukilabu.ui.theme.ProvideAppTextScale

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
    // Dialogs and what is typed in them survive rotation.
    var creating by rememberSaveable { mutableStateOf(false) }
    var newName by rememberSaveable { mutableStateOf("") }
    var importing by rememberSaveable { mutableStateOf(false) }
    var importText by rememberSaveable { mutableStateOf("") }
    var importResult by remember { mutableStateOf<SetlistImportResult?>(null) }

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
        AppDialog(
            title = stringResource(R.string.setlists_new),
            dismissLabel = stringResource(R.string.jump_cancel),
            confirmLabel = stringResource(R.string.setlists_create),
            confirmEnabled = newName.isNotBlank(),
            onConfirm = {
                val name = newName.trim()
                creating = false
                newName = ""
                scope.launch {
                    val id = container.repository.createSetlist(name)
                    onOpenSetlist(id)
                }
            },
            onDismiss = { creating = false },
        ) {
            DialogTextField(
                value = newName,
                onValueChange = { newName = it },
                label = stringResource(R.string.setlists_name_label),
            )
        }
    }

    if (importing) {
        AppDialog(
            title = stringResource(R.string.setlist_import_title),
            dismissLabel = stringResource(R.string.jump_cancel),
            confirmLabel = stringResource(R.string.setlists_import),
            confirmEnabled = importText.isNotBlank(),
            onConfirm = {
                val pasted = importText
                importing = false
                importText = ""
                scope.launch { importResult = container.repository.importSetlist(pasted) }
            },
            onDismiss = { importing = false },
        ) {
            DialogTextField(
                value = importText,
                onValueChange = { importText = it },
                label = stringResource(R.string.setlist_import_hint),
                singleLine = false,
            )
        }
    }

    importResult?.let { result ->
        // Formatted here, not in the click handler, so the counts get their plural forms.
        val message = when (result) {
            SetlistImportResult.NotASetlist -> stringResource(R.string.setlist_import_failed)
            SetlistImportResult.TooLarge -> stringResource(R.string.setlist_import_too_large, SetlistShare.MAX_ENTRIES)
            is SetlistImportResult.Imported -> {
                val added = pluralStringResource(R.plurals.setlist_import_added, result.import.added, result.import.added)
                val unknown = result.import.unknown.size
                if (unknown == 0) {
                    stringResource(R.string.setlist_import_result, result.import.name, added)
                } else {
                    stringResource(R.string.setlist_import_result_unknown, result.import.name, added, unknown)
                }
            }
        }
        AppDialog(
            title = stringResource(R.string.setlist_import_title),
            body = message,
            confirmLabel = stringResource(R.string.setlist_import_ok),
            onConfirm = { importResult = null },
            onDismiss = { importResult = null },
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
                    style = AppType.rowTitleStrong,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.size(2.dp))
                Text(
                    text = if (firstTitles.isEmpty()) count else stringResource(R.string.setlist_card_summary, count, firstTitles),
                    style = AppType.supporting,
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
    var renaming by rememberSaveable { mutableStateOf(false) }
    var nameText by rememberSaveable { mutableStateOf("") }
    var confirmingDelete by rememberSaveable { mutableStateOf(false) }
    // The last hymn taken out, for Undo: it goes back where it was.
    var removed by remember(setlistId) { mutableStateOf<RemovedEntry?>(null) }
    val leave by rememberUpdatedState(onBack)

    LaunchedEffect(keys) { keys?.let { rows = repository.entryRows(it) } }
    LaunchedEffect(setlists, setlist) {
        if (setlists != null && setlist == null) leave()
    }

    // Drag to reorder (D-61): the handle lifts its row, which follows the
    // finger; passing the middle of a neighbour swaps them in [rows], and
    // letting go saves the new order once. The handle's tap still opens
    // Move up / Move down / Remove, which TalkBack users rely on.
    val listState = rememberLazyListState()
    val haptics = rememberAppHaptics()
    var draggedKey by remember(setlistId) { mutableStateOf<EntryKey?>(null) }
    var dragStartTop by remember { mutableFloatStateOf(0f) }
    var dragDelta by remember { mutableFloatStateOf(0f) }
    val edgeScroll = remember { Channel<Float>(Channel.CONFLATED) }
    LaunchedEffect(listState) { for (px in edgeScroll) listState.scrollBy(px) }

    fun itemInfo(key: EntryKey) = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == entryItemKey(key) }

    var settle by remember { mutableStateOf<Job?>(null) }

    fun startDrag(key: EntryKey) {
        settle?.cancel()
        val info = itemInfo(key) ?: return
        dragStartTop = info.offset.toFloat()
        dragDelta = 0f
        draggedKey = key
        haptics.longPress()
    }

    fun dragBy(dy: Float) {
        val key = draggedKey ?: return
        val list = rows ?: return
        val info = itemInfo(key) ?: return
        dragDelta += dy
        val top = dragStartTop + dragDelta
        val middle = (top + info.size / 2f).toInt()
        val entryKeys = list.map { entryItemKey(it.key) }
        val draggedItemKey = entryItemKey(key)
        val target = listState.layoutInfo.visibleItemsInfo.firstOrNull { item ->
            val k = item.key
            k is String && k != draggedItemKey && k in entryKeys && middle in item.offset..(item.offset + item.size)
        }
        if (target != null) {
            // Keeps the list from jumping when the top visible row moves.
            if (info.index == listState.firstVisibleItemIndex || target.index == listState.firstVisibleItemIndex) {
                scope.launch { listState.scrollToItem(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset) }
            }
            rows = SetlistOrder.moved(list, entryKeys.indexOf(draggedItemKey), entryKeys.indexOf(target.key as String))
            haptics.segment()
        } else {
            val layout = listState.layoutInfo
            val overshoot = when {
                dragDelta > 0f -> (top + info.size - (layout.viewportEndOffset - layout.afterContentPadding)).coerceAtLeast(0f)
                dragDelta < 0f -> (top - layout.viewportStartOffset).coerceAtMost(0f)
                else -> 0f
            }
            if (overshoot != 0f) edgeScroll.trySend(overshoot)
        }
    }

    fun endDrag() {
        val key = draggedKey ?: return
        val order = rows?.map { it.key }
        if (order != null && order != keys) container.write { repository.reorderSetlist(setlistId, order) }
        // The row glides into its new slot, then sets down.
        settle = scope.launch {
            itemInfo(key)?.let { info ->
                animate(dragDelta, info.offset - dragStartTop, animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) { v, _ ->
                    dragDelta = v
                }
            }
            draggedKey = null
            dragDelta = 0f
        }
    }

    /** How far the lifted row is drawn from where the list has placed it. */
    fun dragTranslation(key: EntryKey): Float =
        itemInfo(key)?.let { dragStartTop + dragDelta - it.offset } ?: 0f

    val loaded = rows
    val firstPlayable = loaded?.firstOrNull { it.summary != null }?.summary
    val numberWidth = max(40.dp, rememberHymnNumberWidth(loaded?.maxOfOrNull { it.key.number } ?: 0))
    val accent = MaterialTheme.colorScheme.primary
    // Opaque under the lifted row, so glass panels don't show rows through.
    val liftedFill = LocalAppStyle.current.canvasBg

    Box(modifier) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().fadeBottom(LocalDockInset.current + 46.dp),
            state = listState,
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
                        style = AppType.button,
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
                            style = AppType.title,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.semantics { heading() },
                        )
                        val count = keys?.size ?: setlist?.entryCount ?: 0
                        Text(
                            text = pluralStringResource(R.plurals.setlist_hymn_count, count, count),
                            style = AppType.supporting,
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
                        style = AppType.body,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 6.dp, end = 6.dp, bottom = 8.dp),
                    )
                }
            }
            val entries = loaded.orEmpty()
            itemsIndexed(entries, key = { _, row -> entryItemKey(row.key) }) { index, row ->
                val lifted = draggedKey == row.key
                SetlistEntryRow(
                    modifier = if (lifted) {
                        Modifier
                            .zIndex(1f)
                            .graphicsLayer {
                                translationY = dragTranslation(row.key)
                                scaleX = 1.02f
                                scaleY = 1.02f
                            }
                            .background(liftedFill, RoundedCornerShape(14.dp))
                            .border(1.5.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                    } else {
                        Modifier.animateItem(fadeInSpec = null, fadeOutSpec = null)
                    },
                    handleModifier = Modifier.pointerInput(row.key) {
                        detectVerticalDragGestures(
                            onDragStart = { startDrag(row.key) },
                            onDragEnd = { endDrag() },
                            onDragCancel = { endDrag() },
                        ) { change, dy ->
                            change.consume()
                            dragBy(dy)
                        }
                    },
                    index = index,
                    row = row,
                    bookTitle = bookTitles[row.key.bookId] ?: row.key.bookId,
                    position = PanelPosition.of(index, entries.size),
                    numberWidth = numberWidth,
                    isLast = index == entries.lastIndex,
                    onPlay = row.summary?.let { hymn -> { onPlayEntry(hymn.bookId, hymn.number) } },
                    onMove = { delta -> container.write { repository.moveInSetlist(setlistId, row.key, delta) } },
                    onRemove = {
                        removed = RemovedEntry(row.key, index)
                        container.write { repository.removeFromSetlist(setlistId, row.key) }
                    },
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

        removed?.let { pending ->
            UndoSnackbar(
                message = stringResource(R.string.setlist_entry_removed),
                actionLabel = stringResource(R.string.undo),
                onAction = {
                    container.write { repository.restoreToSetlist(setlistId, pending.key, pending.index) }
                    removed = null
                },
                onTimeout = { removed = null },
                key = pending.id,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = LocalDockInset.current),
            )
        }
    }

    if (renaming) {
        AppDialog(
            title = stringResource(R.string.setlist_rename),
            dismissLabel = stringResource(R.string.jump_cancel),
            confirmLabel = stringResource(R.string.setlist_save),
            confirmEnabled = nameText.isNotBlank(),
            onConfirm = {
                val name = nameText.trim()
                container.write { repository.renameSetlist(setlistId, name) }
                renaming = false
            },
            onDismiss = { renaming = false },
        ) {
            DialogTextField(
                value = nameText,
                onValueChange = { nameText = it },
                label = stringResource(R.string.setlists_name_label),
            )
        }
    }

    if (confirmingDelete) {
        AppDialog(
            title = stringResource(R.string.setlist_delete),
            body = stringResource(R.string.setlist_delete_confirm, setlist?.name.orEmpty()),
            dismissLabel = stringResource(R.string.jump_cancel),
            confirmLabel = stringResource(R.string.setlist_delete),
            danger = true,
            onConfirm = {
                confirmingDelete = false
                scope.launch {
                    repository.deleteSetlist(setlistId)
                    leave()
                }
            },
            onDismiss = { confirmingDelete = false },
        )
    }
}

/** A hymn just taken out of the open setlist and its place in the play order; [id] restarts the Undo timer. */
private data class RemovedEntry(val key: EntryKey, val index: Int, val id: Long = System.nanoTime())

/** The LazyColumn key of a setlist row. */
private fun entryItemKey(key: EntryKey): String = "${key.bookId}/${key.number}"

/** One hymn of an open setlist: play-order badge, number, title and book, and the move/remove handle. */
@Composable
private fun SetlistEntryRow(
    modifier: Modifier,
    handleModifier: Modifier,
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
    PanelListRow(position = position, onClick = onPlay, modifier = modifier) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = (index + 1).toString(), style = AppType.smallLabel, color = accent)
        }
        Spacer(Modifier.width(10.dp))
        PanelRowNumber(row.key.number, numberWidth)
        Spacer(Modifier.width(6.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = name,
                style = AppType.rowTitle,
                color = if (title != null) MaterialTheme.colorScheme.onSurface else muted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = bookTitle,
                style = AppType.supporting,
                color = muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        // Drag the handle to reorder; tap it for the menu.
        Box(handleModifier) {
            IconButton(onClick = { menuOpen = true }) {
                Icon(
                    imageVector = Icons.Filled.DragHandle,
                    contentDescription = stringResource(R.string.setlist_entry_options, name),
                    tint = muted,
                )
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                // A menu is a window of its own: App text size applies again inside it.
                ProvideAppTextScale {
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
}
