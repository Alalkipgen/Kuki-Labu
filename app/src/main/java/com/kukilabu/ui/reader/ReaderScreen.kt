package com.kukilabu.ui.reader

import android.app.Activity
import android.content.ClipData
import android.content.Intent
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.ui.graphics.Brush
import com.kukilabu.ui.theme.LocalAppStyle
import com.kukilabu.app.R
import com.kukilabu.data.prefs.UserSettings
import com.kukilabu.di.AppContainer
import com.kukilabu.domain.AutoScrollMath
import com.kukilabu.domain.SetlistRun
import com.kukilabu.domain.model.EntryKey
import com.kukilabu.domain.model.HymnEntry
import com.kukilabu.domain.model.HymnSummary
import com.kukilabu.domain.model.Setlist
import com.kukilabu.ui.share.LyricCardAspect
import com.kukilabu.ui.share.LyricCardRenderer
import com.kukilabu.ui.share.LyricCardStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

private data class SectionSharePayload(
    val fullShareText: String,
    val lyricLines: String,
    val sectionLabel: String,
)

private fun Modifier.sectionLongPress(onLongPress: () -> Unit): Modifier =
    pointerInput(onLongPress) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val touchSlop = viewConfiguration.touchSlop
            val cancelledOrReleased = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == down.id }
                    if (change == null || !change.pressed || change.isConsumed) {
                        return@withTimeoutOrNull true
                    }
                    if ((change.position - down.position).getDistance() > touchSlop) {
                        return@withTimeoutOrNull true
                    }
                }
            }
            if (cancelledOrReleased == null) {
                onLongPress()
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReaderScreen(
    container: AppContainer,
    settings: UserSettings,
    bookId: String,
    number: Int,
    setlistId: Long = -1L,
    onBack: () -> Unit,
    onOpenHymn: (String, Int) -> Unit,
) {
    val vm: ReaderViewModel = viewModel(key = "$bookId/$number/$setlistId") {
        ReaderViewModel(container, bookId, number, setlistId)
    }
    val entry by vm.entry.collectAsStateWithLifecycle()
    val bookTitle by vm.bookTitle.collectAsStateWithLifecycle()
    val fav by vm.isFavourite.collectAsStateWithLifecycle()
    val allSetlists by vm.setlists.collectAsStateWithLifecycle()
    val setlistEntries by vm.setlistEntries.collectAsStateWithLifecycle()
    var nextSummary by remember { mutableStateOf<HymnSummary?>(null) }
    var sectionShare by remember { mutableStateOf<SectionSharePayload?>(null) }
    var cardStyle by remember { mutableStateOf(LyricCardStyle.MIDNIGHT) }
    var cardAspect by remember { mutableStateOf(LyricCardAspect.STORY) }
    var setlistPickerOpen by remember { mutableStateOf(false) }
    var newSetlistName by remember { mutableStateOf("") }
    var shareMenuOpen by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()
    val currentKey = EntryKey(bookId, number)
    val songKey = AutoScrollMath.songKey(bookId, number)
    val savedDuration = settings.perSongAutoScrollSec[songKey] ?: settings.autoScrollDurationSec
    var durationSec by remember(songKey, savedDuration) { mutableIntStateOf(savedDuration) }
    var autoScrollOpen by remember(songKey) { mutableStateOf(false) }
    var autoScrollRunning by remember(songKey) { mutableStateOf(false) }
    var countdownSec by remember(songKey) { mutableIntStateOf(0) }
    var speedMultiplier by remember(songKey) { mutableFloatStateOf(1.0f) }
    var focusMode by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val clipboard = LocalClipboard.current

    DisposableEffect(settings.keepScreenOn, autoScrollRunning) {
        val window = (context as? Activity)?.window
        if (settings.keepScreenOn || autoScrollRunning) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose { window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }

    LaunchedEffect(listState) {
        listState.interactionSource.interactions.collect { interaction ->
            if (interaction is DragInteraction.Start && autoScrollRunning) {
                autoScrollRunning = false
                countdownSec = 0
            }
        }
    }

    LaunchedEffect(autoScrollRunning, durationSec, speedMultiplier) {
        if (!autoScrollRunning) return@LaunchedEffect
        while (countdownSec > 0 && isActive) {
            delay(1_000L)
            countdownSec -= 1
        }
        var lastFrameNanos = withFrameNanos { it }
        while (isActive && autoScrollRunning) {
            val nowNanos = withFrameNanos { it }
            val dtSec = ((nowNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0f, 0.1f)
            lastFrameNanos = nowNanos
            if (!listState.canScrollForward) {
                autoScrollRunning = false
                break
            }
            val layout = listState.layoutInfo
            val visible = layout.visibleItemsInfo
            val avgItemHeight = if (visible.isNotEmpty()) {
                visible.sumOf { it.size }.toFloat() / visible.size
            } else {
                200f
            }
            val estimatedTotal = (avgItemHeight * layout.totalItemsCount - layout.viewportSize.height)
                .coerceAtLeast(1200f)
            val pxPerSec = AutoScrollMath.pixelsPerSecond(estimatedTotal, durationSec, speedMultiplier)
            if (pxPerSec > 0f && dtSec > 0f) {
                listState.scrollBy(pxPerSec * dtSec)
            }
        }
    }

    val e = entry ?: run {
        Column(Modifier.fillMaxSize().padding(24.dp)) { Text(stringResource(R.string.reader_loading)) }
        return
    }
    val textSize = com.kukilabu.ui.theme.ReaderTextSizes[settings.readerTextStep].sp
    val lineHeight = (textSize.value * com.kukilabu.ui.theme.ReaderLineHeights[settings.readerLineHeightStep]).sp
    val chorusLabelText = stringResource(R.string.reader_chorus)
    val shareText = remember(e) { com.kukilabu.domain.ShareText.hymn(e) }
    val fullLyricsText = remember(e, chorusLabelText) { com.kukilabu.domain.ShareText.fullHymn(e, chorusLabelText) }
    val runState = SetlistRun.state(setlistEntries, currentKey)
    LaunchedEffect(runState.next) {
        nextSummary = runState.next?.let { container.repository.summariesForKeys(listOf(it)).firstOrNull() }
    }
    val shareSectionLabel = stringResource(R.string.reader_share_section)

    val goTo: (Int) -> Unit = { delta ->
        autoScrollRunning = false
        countdownSec = 0
        scope.launch { vm.neighbour(delta)?.let { onOpenHymn(it.bookId, it.number) } }
    }

    val toggleAutoScrollPlay: () -> Unit = {
        if (autoScrollRunning && countdownSec > 0) {
            countdownSec = 0
        } else if (autoScrollRunning) {
            autoScrollRunning = false
        } else {
            countdownSec = settings.autoScrollDelaySec
            autoScrollRunning = true
        }
    }

    val adjustDuration: (Int) -> Unit = { deltaSec ->
        val updated = AutoScrollMath.clampDurationSec(durationSec + deltaSec)
        durationSec = updated
        scope.launch { container.settingsStore.setSongAutoScrollSec(bookId, number, updated) }
    }

    val style = LocalAppStyle.current
    Column(Modifier.fillMaxSize().background(style.canvasBg)) {
        if (!focusMode) {
            Surface(color = style.canvasBg) {
                Column {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.reader_back))
                        }
                        Row {
                            IconButton(onClick = { autoScrollOpen = !autoScrollOpen }) {
                                Icon(
                                    Icons.Filled.Timer,
                                    contentDescription = stringResource(R.string.reader_autoscroll_toggle),
                                    tint = if (autoScrollRunning || autoScrollOpen) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            IconButton(onClick = { focusMode = true }) {
                                Icon(Icons.Filled.Fullscreen, contentDescription = stringResource(R.string.reader_focus_enter))
                            }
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
                                                clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("hymn", fullLyricsText)))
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
                                    tint = if (fav) style.heartColor else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }
        Box(
            Modifier.weight(1f).pointerInput(bookId, number) {
                val edgeFraction = 0.2f
                val swipeThreshold = 96.dp.toPx()
                coroutineScope {
                    launch {
                        detectTapGestures(
                            onDoubleTap = { focusMode = !focusMode },
                            onTap = { offset ->
                                when {
                                    offset.x < size.width * edgeFraction -> goTo(-1)
                                    offset.x > size.width * (1 - edgeFraction) -> goTo(1)
                                }
                            },
                        )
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
                if (!focusMode && runState.current != null) {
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
                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 20.dp),
                ) {
                    item {
                        Spacer(Modifier.height(14.dp))
                        Text("${e.number}. ${e.text.title}", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        val tuneLabel = e.text.tune?.let { stringResource(R.string.reader_tune, it) }
                        val meta = listOfNotNull(tuneLabel, e.text.meter, e.text.scripture).joinToString(" · ")
                        if (meta.isNotEmpty()) {
                            Spacer(Modifier.height(4.dp))
                            Text(meta, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        val solfa = e.text.solfa
                        if (settings.showSolfa && !solfa.isNullOrBlank()) {
                            Spacer(Modifier.height(4.dp))
                            val solfaSize = (textSize.value * 0.85f).sp
                            Text(
                                stringResource(R.string.reader_solfa, solfa),
                                fontSize = solfaSize,
                                lineHeight = (solfaSize.value * 1.5f).sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.height(18.dp))
                    }
                    itemsIndexed(e.text.verses) { index, stanza ->
                        val verseLabel = stringResource(R.string.reader_verse, index + 1)
                        val chorusLabel = chorusLabelText
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .sectionLongPress {
                                    sectionShare = SectionSharePayload(
                                        fullShareText = com.kukilabu.domain.ShareText.section(e, bookTitle, verseLabel, stanza),
                                        lyricLines = stanza.joinToString("\n"),
                                        sectionLabel = verseLabel,
                                    )
                                }
                                .semantics {
                                    customActions = listOf(
                                        CustomAccessibilityAction(shareSectionLabel) {
                                            sectionShare = SectionSharePayload(
                                                fullShareText = com.kukilabu.domain.ShareText.section(e, bookTitle, verseLabel, stanza),
                                                lyricLines = stanza.joinToString("\n"),
                                                sectionLabel = verseLabel,
                                            )
                                            true
                                        },
                                    )
                                },
                        ) {
                            Text("${index + 1}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.height(2.dp))
                            stanza.forEach { line -> Text(line, fontSize = textSize, lineHeight = lineHeight) }
                        }
                        val chorus = e.text.chorus
                        if (chorus != null && (e.text.chorusAfterEachVerse || index == 0)) {
                            Spacer(Modifier.height(12.dp))
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min)
                                    .clip(RoundedCornerShape(style.cardRadius))
                                    .background(style.chorusBg)
                                    .border(style.cardBorderWidth, style.chorusBorder, RoundedCornerShape(style.cardRadius))
                                    .sectionLongPress {
                                        sectionShare = SectionSharePayload(
                                            fullShareText = com.kukilabu.domain.ShareText.section(e, bookTitle, chorusLabel, chorus),
                                            lyricLines = chorus.joinToString("\n"),
                                            sectionLabel = chorusLabel,
                                        )
                                    }
                                    .semantics {
                                        customActions = listOf(
                                            CustomAccessibilityAction(shareSectionLabel) {
                                                sectionShare = SectionSharePayload(
                                                    fullShareText = com.kukilabu.domain.ShareText.section(e, bookTitle, chorusLabel, chorus),
                                                    lyricLines = chorus.joinToString("\n"),
                                                    sectionLabel = chorusLabel,
                                                )
                                                true
                                            },
                                        )
                                    },
                            ) {
                                Box(
                                    Modifier
                                        .width(4.dp)
                                        .fillMaxHeight()
                                        .background(Brush.verticalGradient(listOf(style.chorusBarStart, style.chorusBarEnd))),
                                )
                                Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                    Text(
                                        chorusLabel,
                                        fontWeight = FontWeight.Bold,
                                        fontStyle = FontStyle.Italic,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    chorus.forEach { line -> Text(line, fontSize = textSize, lineHeight = lineHeight) }
                                }
                            }
                        }
                        Spacer(Modifier.height(18.dp))
                    }
                    item {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(Modifier.height(8.dp))
                        Text(stringResource(R.string.reader_source, e.text.source), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(28.dp))
                    }
                }
            }
            if (focusMode) {
                IconButton(
                    onClick = { focusMode = false },
                    modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
                ) {
                    Icon(Icons.Filled.FullscreenExit, contentDescription = stringResource(R.string.reader_focus_exit))
                }
            }
        }
        if (autoScrollOpen) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.fillMaxWidth()) {
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Button(onClick = toggleAutoScrollPlay) {
                                Icon(
                                    if (autoScrollRunning && countdownSec == 0) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = if (autoScrollRunning) stringResource(R.string.reader_autoscroll_pause) else stringResource(R.string.reader_autoscroll_play),
                                )
                                Text(
                                    if (autoScrollRunning && countdownSec > 0) stringResource(R.string.reader_autoscroll_countdown, countdownSec)
                                    else AutoScrollMath.formatDuration(durationSec),
                                    modifier = Modifier.padding(start = 6.dp),
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                val fasterLabel = stringResource(R.string.reader_autoscroll_faster)
                                val slowerLabel = stringResource(R.string.reader_autoscroll_slower)
                                TextButton(
                                    onClick = { adjustDuration(-AutoScrollMath.DURATION_STEP_SEC) },
                                    modifier = Modifier.semantics { contentDescription = fasterLabel },
                                ) { Text("−10s") }
                                TextButton(
                                    onClick = { adjustDuration(AutoScrollMath.DURATION_STEP_SEC) },
                                    modifier = Modifier.semantics { contentDescription = slowerLabel },
                                ) { Text("+10s") }
                            }
                        }
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            AutoScrollMath.SPEED_PRESETS.forEach { preset ->
                                FilterChip(
                                    selected = speedMultiplier == preset,
                                    onClick = { speedMultiplier = preset },
                                    label = { Text("${preset}x") },
                                )
                            }
                        }
                    }
                }
            }
        }
        if (!focusMode) {
            val smallerLabel = stringResource(R.string.reader_text_smaller)
            val largerLabel = stringResource(R.string.reader_text_larger)
            Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 14.dp, vertical = 8.dp)) {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = style.navBg,
                    border = BorderStroke(style.cardBorderWidth, style.navBorder),
                    shadowElevation = 6.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(onClick = { goTo(-1) }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.reader_prev))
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
                            Text(stringResource(R.string.reader_next))
                            Spacer(Modifier.width(4.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                        }
                    }
                }
            }
        }
    }

    sectionShare?.let { payload ->
        AlertDialog(
            onDismissRequest = { sectionShare = null },
            title = { Text(stringResource(R.string.reader_share_section)) },
            text = {
                Column {
                    Text(payload.fullShareText)
                    Spacer(Modifier.height(12.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        LyricCardStyle.entries.forEach { st ->
                            FilterChip(
                                selected = cardStyle == st,
                                onClick = { cardStyle = st },
                                label = {
                                    Text(
                                        stringResource(
                                            when (st) {
                                                LyricCardStyle.MIDNIGHT -> R.string.card_style_midnight
                                                LyricCardStyle.FOREST -> R.string.card_style_forest
                                                LyricCardStyle.SUNSET -> R.string.card_style_sunset
                                                LyricCardStyle.PAPER -> R.string.card_style_paper
                                            }
                                        )
                                    )
                                },
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = cardAspect == LyricCardAspect.STORY,
                            onClick = { cardAspect = LyricCardAspect.STORY },
                            label = { Text(stringResource(R.string.card_aspect_story)) },
                        )
                        FilterChip(
                            selected = cardAspect == LyricCardAspect.SQUARE,
                            onClick = { cardAspect = LyricCardAspect.SQUARE },
                            label = { Text(stringResource(R.string.card_aspect_square)) },
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = {
                            sectionShare = null
                            val footer = listOfNotNull(bookTitle, "#${e.number}", payload.sectionLabel, "Kuki-Labu")
                                .joinToString(" · ")
                            val chosenStyle = cardStyle
                            val chosenAspect = cardAspect
                            scope.launch {
                                val file = withContext(Dispatchers.IO) {
                                    LyricCardRenderer.renderToCacheFile(
                                        context = context,
                                        lyricLines = payload.lyricLines,
                                        hymnTitle = e.text.title,
                                        footerMeta = footer,
                                        style = chosenStyle,
                                        aspect = chosenAspect,
                                    )
                                }
                                LyricCardRenderer.launchShareIntent(context, file)
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(stringResource(R.string.reader_share_image_card)) }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    sectionShare = null
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, payload.fullShareText)
                    }
                    context.startActivity(Intent.createChooser(intent, null))
                }) { Text(stringResource(R.string.reader_share_via)) }
            },
            dismissButton = {
                TextButton(onClick = {
                    sectionShare = null
                    scope.launch {
                        clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("hymn", fullLyricsText)))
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
                    if (settings.collections.isNotEmpty()) {
                        HorizontalDivider(Modifier.padding(vertical = 6.dp))
                        Text(stringResource(R.string.collections_title), style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            settings.collections.forEach { col ->
                                FilterChip(
                                    selected = currentKey in col.entries,
                                    onClick = { scope.launch { container.settingsStore.toggleCollectionEntry(col.id, currentKey) } },
                                    label = { Text(col.name) },
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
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
