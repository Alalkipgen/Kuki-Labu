package com.kukilabu.ui.reader

import android.app.Activity
import android.content.ClipData
import android.content.Intent
import android.view.WindowManager
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import com.kukilabu.app.R
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kukilabu.data.prefs.UserSettings
import com.kukilabu.di.AppContainer
import com.kukilabu.domain.model.EntryKey
import com.kukilabu.domain.model.HymnEntry
import com.kukilabu.domain.model.HymnSummary
import com.kukilabu.domain.model.Setlist
import com.kukilabu.domain.SetlistRun
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Long-press that does not steal taps: tap-edge paging lives on an
 * ancestor gesture detector, so a press that ends as a tap must pass
 * through untouched. Only a press still down at the long-press
 * timeout is claimed — and its release is swallowed, so the ancestor
 * never sees that tap either.
 */
private fun Modifier.sectionLongPress(onLongPress: () -> Unit): Modifier =
    pointerInput(onLongPress) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false)
            val released = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                waitForUpOrCancellation()
            }
            if (released == null) {
                onLongPress()
                // Claim the rest of this gesture: consume every change
                // until the pointer goes up.
                var event = awaitPointerEvent()
                while (event.changes.any { it.pressed }) {
                    event.changes.forEach { it.consume() }
                    event = awaitPointerEvent()
                }
                event.changes.forEach { it.consume() }
            }
        }
    }

class ReaderViewModel(
    private val container: AppContainer,
    private val bookId: String,
    private val number: Int,
    private val setlistId: Long = -1L,
) : ViewModel() {
    private val key = EntryKey(bookId, number)
    val entry = MutableStateFlow<HymnEntry?>(null)
    /** The book's display title, for section shares (a lone verse needs its context). */
    val bookTitle = MutableStateFlow<String?>(null)
    val isFavourite: StateFlow<Boolean> = container.repository.isFavourite(key)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)
    val setlists: StateFlow<List<Setlist>> = container.repository.setlists()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val setlistEntries: StateFlow<List<EntryKey>> = if (setlistId > 0) {
        container.repository.setlistEntries(setlistId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    } else {
        MutableStateFlow(emptyList())
    }

    init {
        viewModelScope.launch {
            entry.value = container.repository.hymnByNumber(bookId, number)
            bookTitle.value = container.repository.books().first()
                .firstOrNull { it.id == bookId }?.title
            container.repository.recordView(key)
        }
    }

    fun toggleFavourite() {
        viewModelScope.launch {
            container.repository.setFavourite(key, !isFavourite.value)
        }
    }

    fun addToSetlist(setlistId: Long) {
        viewModelScope.launch { container.repository.addToSetlist(setlistId, key) }
    }

    fun createSetlistAndAdd(name: String) {
        viewModelScope.launch {
            val id = container.repository.createSetlist(name)
            container.repository.addToSetlist(id, key)
        }
    }

    /**
     * The adjacent entry for prev/next: in setlist mode, the neighbours
     * in the setlist's play order; otherwise the adjacent existing
     * entry in this book, stepping over numbering gaps.
     */
    suspend fun neighbour(delta: Int): EntryKey? {
        if (setlistId > 0) {
            val (prev, next) = container.repository.setlistNeighbours(setlistId, key)
            return if (delta < 0) prev else next
        }
        val (prev, next) = container.repository.neighbours(bookId, number)
        val target = if (delta < 0) prev else next
        return target?.let { EntryKey(it.bookId, it.number) }
    }
}

@Composable
fun ReaderScreen(container: AppContainer, settings: UserSettings, bookId: String, number: Int, setlistId: Long = -1L, onBack: () -> Unit, onOpenHymn: (String, Int) -> Unit) {
    val vm: ReaderViewModel = viewModel(key = "$bookId/$number/$setlistId") { ReaderViewModel(container, bookId, number, setlistId) }
    val entry by vm.entry.collectAsStateWithLifecycle()
    val bookTitle by vm.bookTitle.collectAsStateWithLifecycle()
    val fav by vm.isFavourite.collectAsStateWithLifecycle()
    val allSetlists by vm.setlists.collectAsStateWithLifecycle()
    val setlistEntries by vm.setlistEntries.collectAsStateWithLifecycle()
    var nextSummary by remember { mutableStateOf<HymnSummary?>(null) }
    var sectionShare by remember { mutableStateOf<String?>(null) }
    var setlistPickerOpen by remember { mutableStateOf(false) }
    var newSetlistName by remember { mutableStateOf("") }
    var shareMenuOpen by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val clipboard = LocalClipboard.current

    DisposableEffect(settings.keepScreenOn) {
        val window = (context as? Activity)?.window
        if (settings.keepScreenOn) window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }

    val e = entry ?: run {
        Column(Modifier.fillMaxSize().padding(24.dp)) { Text(stringResource(R.string.reader_loading)) }
        return
    }
    val textSize = com.kukilabu.ui.theme.ReaderTextSizes[settings.readerTextStep].sp
    val lineHeight = (textSize.value * com.kukilabu.ui.theme.ReaderLineHeights[settings.readerLineHeightStep]).sp
    val shareText = remember(e) { com.kukilabu.domain.ShareText.hymn(e) }
    val runState = SetlistRun.state(setlistEntries, EntryKey(bookId, number))
    LaunchedEffect(runState.next) {
        nextSummary = runState.next?.let { container.repository.summariesForKeys(listOf(it)).firstOrNull() }
    }
    // Hoisted: the semantics lambdas below are not a composable context.
    val shareSectionLabel = stringResource(R.string.reader_share_section)

    // One navigation path for the buttons, tap-edge zones and swipe —
    // all step to the adjacent existing hymn (see neighbours()).
    val goTo: (Int) -> Unit = { delta ->
        scope.launch { vm.neighbour(delta)?.let { onOpenHymn(it.bookId, it.number) } }
    }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.reader_back)) }
            Row {
                Box {
                    IconButton(onClick = { shareMenuOpen = true }) {
                        Icon(Icons.Filled.Share, contentDescription = stringResource(R.string.reader_share))
                    }
                    DropdownMenu(expanded = shareMenuOpen, onDismissRequest = { shareMenuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.reader_share_via)) },
                            onClick = {
                                shareMenuOpen = false
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, shareText)
                                }
                                context.startActivity(Intent.createChooser(intent, null))
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.reader_copy)) },
                            onClick = {
                                shareMenuOpen = false
                                scope.launch {
                                    clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("hymn", shareText)))
                                }
                            },
                        )
                    }
                }
                IconButton(onClick = { setlistPickerOpen = true }) {
                    Icon(Icons.AutoMirrored.Filled.PlaylistAdd, contentDescription = stringResource(R.string.reader_add_to_setlist))
                }
                IconButton(onClick = { vm.toggleFavourite() }) {
                    Icon(
                        if (fav) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = if (fav) stringResource(R.string.reader_fav_remove) else stringResource(R.string.reader_fav_add),
                    )
                }
            }
        }
        Box(
            Modifier.weight(1f).pointerInput(bookId, number) {
                // Tap-edge paging and horizontal swipe, per docs/DESIGN.md
                // §5: gestures always have the visible buttons below as
                // their alternative. Left edge / swipe right = previous
                // hymn; right edge / swipe left = next hymn.
                val edgeFraction = 0.2f
                val swipeThreshold = 96.dp.toPx()
                coroutineScope {
                    launch {
                        detectTapGestures(onTap = { offset ->
                            when {
                                offset.x < size.width * edgeFraction -> goTo(-1)
                                offset.x > size.width * (1 - edgeFraction) -> goTo(1)
                            }
                        })
                    }
                    launch {
                        var totalDrag = 0f
                        detectHorizontalDragGestures(
                            onDragStart = { totalDrag = 0f },
                            onHorizontalDrag = { _, amount -> totalDrag += amount },
                            onDragEnd = {
                                when {
                                    totalDrag <= -swipeThreshold -> goTo(1)
                                    totalDrag >= swipeThreshold -> goTo(-1)
                                }
                            },
                        )
                    }
                }
            },
        ) {
        Column(Modifier.fillMaxSize()) {
        if (runState.current != null) {
            Card(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
                Row(
                    Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            stringResource(R.string.reader_setlist_position, runState.position + 1, runState.total),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            nextSummary?.let { stringResource(R.string.reader_next_item, it.title) }
                                ?: stringResource(R.string.reader_setlist_complete),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    Button(
                        onClick = { goTo(1) },
                        enabled = runState.hasNext,
                    ) {
                        Text(stringResource(if (runState.hasNext) R.string.reader_advance else R.string.reader_advance_done))
                    }
                }
            }
        }
        LazyColumn(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 20.dp)) {
            item {
                Text("${e.number}. ${e.text.title}", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                val tuneLabel = e.text.tune?.let { stringResource(R.string.reader_tune, it) }
                val meta = listOfNotNull(tuneLabel, e.text.meter, e.text.scripture).joinToString(" · ")
                if (meta.isNotEmpty()) Text(meta, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (runState.current != null) {
                    Text(
                        stringResource(R.string.reader_setlist_position, runState.position + 1, runState.total),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                // The sol-fa line (the printed books' reference line),
                // shown exactly as stored when the hymn carries one —
                // display only; the data is never altered here.
                val solfa = e.text.solfa
                if (settings.showSolfa && !solfa.isNullOrBlank()) {
                    val solfaSize = (textSize.value * 0.85f).sp
                    Text(
                        stringResource(R.string.reader_solfa, solfa),
                        fontSize = solfaSize,
                        lineHeight = (solfaSize.value * 1.5f).sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(16.dp))
            }
            itemsIndexed(e.text.verses) { index, stanza ->
                val verseLabel = stringResource(R.string.reader_verse, index + 1)
                val chorusLabel = stringResource(R.string.reader_chorus)
                // Long-press a verse (or use its TalkBack custom
                // action) to share just that section — the label is
                // hoisted because the semantics lambda is not a
                // composable context.
                Column(
                    Modifier
                        .fillMaxWidth()
                        .sectionLongPress {
                            sectionShare = com.kukilabu.domain.ShareText.section(e, bookTitle, verseLabel, stanza)
                        }
                        .semantics {
                            customActions = listOf(
                                CustomAccessibilityAction(shareSectionLabel) {
                                    sectionShare = com.kukilabu.domain.ShareText.section(e, bookTitle, verseLabel, stanza)
                                    true
                                },
                            )
                        },
                ) {
                    Text("${index + 1}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    stanza.forEach { line -> Text(line, fontSize = textSize, lineHeight = lineHeight) }
                }
                val chorus = e.text.chorus
                if (chorus != null && (e.text.chorusAfterEachVerse || index == 0)) {
                    Spacer(Modifier.height(8.dp))
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .sectionLongPress {
                                sectionShare = com.kukilabu.domain.ShareText.section(e, bookTitle, chorusLabel, chorus)
                            }
                            .semantics {
                                customActions = listOf(
                                    CustomAccessibilityAction(shareSectionLabel) {
                                        sectionShare = com.kukilabu.domain.ShareText.section(e, bookTitle, chorusLabel, chorus)
                                        true
                                    },
                                )
                            },
                    ) {
                        Text(chorusLabel, fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic, color = MaterialTheme.colorScheme.primary)
                        chorus.forEach { line -> Text(line, fontSize = textSize, lineHeight = lineHeight) }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
            item {
                HorizontalDivider()
                Text(stringResource(R.string.reader_source, e.text.source), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(24.dp))
            }
        }
        }
        }
        // The A-/A+ glyphs alone say nothing to a screen reader; the
        // buttons carry spoken labels via semantics (hoisted here —
        // the semantics lambda is not a composable context).
        val smallerLabel = stringResource(R.string.reader_text_smaller)
        val largerLabel = stringResource(R.string.reader_text_larger)
        Row(Modifier.fillMaxWidth().padding(8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = { goTo(-1) }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null); Text(stringResource(R.string.reader_prev))
            }
            Row {
                TextButton(
                    onClick = { scope.launch { container.settingsStore.setTextStep(settings.readerTextStep - 1) } },
                    modifier = Modifier.semantics { contentDescription = smallerLabel },
                ) { Text("A−") }
                TextButton(
                    onClick = { scope.launch { container.settingsStore.setTextStep(settings.readerTextStep + 1) } },
                    modifier = Modifier.semantics { contentDescription = largerLabel },
                ) { Text("A+") }
            }
            TextButton(onClick = { goTo(1) }) {
                Text(stringResource(R.string.reader_next)); Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
            }
        }
    }

    sectionShare?.let { text ->
        AlertDialog(
            onDismissRequest = { sectionShare = null },
            title = { Text(stringResource(R.string.reader_share_section)) },
            text = { Text(text) },
            confirmButton = {
                TextButton(onClick = {
                    sectionShare = null
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, text)
                    }
                    context.startActivity(Intent.createChooser(intent, null))
                }) { Text(stringResource(R.string.reader_share_via)) }
            },
            dismissButton = {
                TextButton(onClick = {
                    sectionShare = null
                    scope.launch {
                        clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("verse", text)))
                    }
                }) { Text(stringResource(R.string.reader_copy)) }
            },
        )
    }

    if (setlistPickerOpen) {
        AlertDialog(
            onDismissRequest = { setlistPickerOpen = false },
            title = { Text(stringResource(R.string.reader_add_to_setlist)) },
            text = {
                Column {
                    allSetlists.forEach { setlist ->
                        TextButton(onClick = { vm.addToSetlist(setlist.id); setlistPickerOpen = false }) {
                            Text(setlist.name)
                        }
                    }
                    OutlinedTextField(
                        value = newSetlistName,
                        onValueChange = { newSetlistName = it },
                        label = { Text(stringResource(R.string.setlists_name_label)) },
                        singleLine = true,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = newSetlistName.isNotBlank(),
                    onClick = {
                        vm.createSetlistAndAdd(newSetlistName.trim())
                        newSetlistName = ""
                        setlistPickerOpen = false
                    },
                ) { Text(stringResource(R.string.setlists_create)) }
            },
            dismissButton = { TextButton(onClick = { setlistPickerOpen = false }) { Text(stringResource(R.string.jump_cancel)) } },
        )
    }
}
