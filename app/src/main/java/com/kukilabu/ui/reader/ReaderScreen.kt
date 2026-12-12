package com.kukilabu.ui.reader

import android.app.Activity
import android.content.ClipData
import android.content.Intent
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material3.Surface
import androidx.compose.material.icons.rounded.Close
import androidx.compose.foundation.clickable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kukilabu.app.R
import com.kukilabu.data.prefs.UserSettings
import com.kukilabu.di.AppContainer
import com.kukilabu.domain.AutoScrollMath
import com.kukilabu.domain.ReaderLayoutVariant
import com.kukilabu.domain.SetlistRun
import com.kukilabu.domain.model.EntryKey
import com.kukilabu.domain.model.HymnEntry
import com.kukilabu.domain.model.HymnSummary
import com.kukilabu.domain.model.Setlist
import com.kukilabu.ui.components.StyledCircleIconButton
import com.kukilabu.ui.components.StyledDialogSurface
import com.kukilabu.ui.share.LyricCardRenderer
import com.kukilabu.ui.share.MAX_SPOTIFY_SHARE_LINES
import com.kukilabu.ui.share.SelectableLyricLine
import com.kukilabu.ui.share.SpotifyLyricShareDialog
import com.kukilabu.ui.theme.DockKind
import com.kukilabu.ui.theme.LocalAppIcons
import com.kukilabu.ui.theme.LocalAppStyle
import com.kukilabu.ui.theme.LocalUiVariants
import com.kukilabu.ui.theme.SurfaceKind
import com.kukilabu.ui.theme.applyGlassOrStyleSurface
import com.kukilabu.ui.theme.styleCardShape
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
import kotlin.math.roundToInt

private data class ShareStudioLaunch(
    val initialSelectedIds: List<Int>,
    val startAtPreview: Boolean = false,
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
    var shareStudioLaunch by remember { mutableStateOf<ShareStudioLaunch?>(null) }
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
    val effectiveSizeSp = settings.effectiveReaderTextSizeSp(com.kukilabu.ui.theme.ReaderTextSizes)
    val textSize = effectiveSizeSp.sp
    val lineHeight = (effectiveSizeSp * com.kukilabu.ui.theme.ReaderLineHeights[settings.readerLineHeightStep]).sp
    val chorusLabelText = stringResource(R.string.reader_chorus)
    val shareText = remember(e) { com.kukilabu.domain.ShareText.hymn(e) }
    val fullLyricsText = remember(e, chorusLabelText) { com.kukilabu.domain.ShareText.fullHymn(e, chorusLabelText) }
    val runState = SetlistRun.state(setlistEntries, currentKey)
    LaunchedEffect(runState.next) {
        nextSummary = runState.next?.let { container.repository.summariesForKeys(listOf(it)).firstOrNull() }
    }
    val shareSectionLabel = stringResource(R.string.reader_share_section)

    // Flatten all hymn lines for Spotify-style 1–5 line selector
    val allSelectableLines = remember(e, chorusLabelText) {
        val out = mutableListOf<SelectableLyricLine>()
        var nextId = 0
        e.text.verses.forEachIndexed { idx, stanza ->
            val vLabel = "Verse ${idx + 1}"
            stanza.forEach { line ->
                out.add(SelectableLyricLine(nextId++, vLabel, line))
            }
            if (idx == 0 && e.text.chorus != null) {
                e.text.chorus.forEach { line ->
                    out.add(SelectableLyricLine(nextId++, chorusLabelText, line))
                }
            }
        }
        out
    }

    fun launchShareForSection(sectionLabel: String) {
        val ids = allSelectableLines
            .filter { it.sectionLabel == sectionLabel }
            .take(MAX_SPOTIFY_SHARE_LINES)
            .map { it.id }
        shareStudioLaunch = ShareStudioLaunch(initialSelectedIds = ids, startAtPreview = false)
    }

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
    val icons = LocalAppIcons.current
    val readerLayout = LocalUiVariants.current.readerLayout

    // Per-layout visual tokens across all 10 Lyrics Page UI Designs
    val isCenteredReader = readerLayout == ReaderLayoutVariant.CENTERED || readerLayout == ReaderLayoutVariant.STAGE_PRO
    val isFlatHeader = style.surfaceKind == SurfaceKind.EDITORIAL_FLAT ||
        readerLayout == ReaderLayoutVariant.BOOK_PAGE ||
        readerLayout == ReaderLayoutVariant.MINIMAL_ZEN ||
        readerLayout == ReaderLayoutVariant.MANUSCRIPT
    val isSplitCards = readerLayout == ReaderLayoutVariant.SPLIT_CARDS || readerLayout == ReaderLayoutVariant.APPLE_GLOW
    val isDropCap = readerLayout == ReaderLayoutVariant.EDITORIAL_DROP

    val readerCanvasModifier = when (readerLayout) {
        ReaderLayoutVariant.SPOTIFY_FULL -> Modifier.background(
            Brush.verticalGradient(listOf(Color(0xFF1E3A8A), Color(0xFF172554), Color(0xFF0F172A))),
        )
        ReaderLayoutVariant.STAGE_PRO -> Modifier.background(Color(0xFF070B12))
        ReaderLayoutVariant.MANUSCRIPT -> Modifier.background(Color(0xFFFAF3E3))
        ReaderLayoutVariant.APPLE_GLOW -> Modifier.background(
            Brush.verticalGradient(
                listOf(
                    MaterialTheme.colorScheme.primary.copy(alpha = if (style.isDark) 0.22f else 0.14f),
                    Color.Transparent,
                    Color(0xFFA855F7).copy(alpha = if (style.isDark) 0.18f else 0.10f),
                ),
            ),
        )
        else -> Modifier.background(Color.Transparent)
    }

    val lyricTextColor = when (readerLayout) {
        ReaderLayoutVariant.SPOTIFY_FULL, ReaderLayoutVariant.STAGE_PRO -> Color(0xFFF8FAFC)
        ReaderLayoutVariant.MANUSCRIPT -> Color(0xFF2B2118)
        else -> MaterialTheme.colorScheme.onSurface
    }
    val lyricAccentColor = when (readerLayout) {
        ReaderLayoutVariant.SPOTIFY_FULL -> Color(0xFF93C5FD)
        ReaderLayoutVariant.STAGE_PRO -> Color(0xFFFDE047)
        ReaderLayoutVariant.MANUSCRIPT -> Color(0xFF9A3412)
        else -> MaterialTheme.colorScheme.primary
    }
    val lyricMetaColor = when (readerLayout) {
        ReaderLayoutVariant.SPOTIFY_FULL, ReaderLayoutVariant.STAGE_PRO -> Color(0xCCCBD5E1)
        ReaderLayoutVariant.MANUSCRIPT -> Color(0xFF6B5A47)
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val lyricFontWeight = when (readerLayout) {
        ReaderLayoutVariant.SPOTIFY_FULL, ReaderLayoutVariant.STAGE_PRO -> FontWeight.Bold
        else -> FontWeight.Normal
    }

    val actionPillShape: Shape = when (style.dockKind) {
        DockKind.SWISS_TECH -> RoundedCornerShape(4.dp)
        DockKind.BRUTAL_BOX -> RoundedCornerShape(8.dp)
        DockKind.CYBER_CHAMFER -> CutCornerShape(10.dp)
        DockKind.LINEAR_SLIM -> RoundedCornerShape(14.dp)
        else -> RoundedCornerShape(24.dp)
    }
    val headerCardShape = styleCardShape(style, style.cardRadius)
    val chorusShape = styleCardShape(style, style.cardRadius)
    val solfaPillShape: Shape = when (style.surfaceKind) {
        SurfaceKind.SWISS_GRID -> RoundedCornerShape(4.dp)
        SurfaceKind.BRUTAL -> RoundedCornerShape(6.dp)
        SurfaceKind.CYBER_CUT -> CutCornerShape(6.dp)
        else -> RoundedCornerShape(50)
    }
    val verseBadgeShape: Shape = when (style.surfaceKind) {
        SurfaceKind.SWISS_GRID -> RoundedCornerShape(3.dp)
        SurfaceKind.BRUTAL -> RoundedCornerShape(5.dp)
        SurfaceKind.CYBER_CUT -> CutCornerShape(5.dp)
        else -> CircleShape
    }

    Column(Modifier.fillMaxSize().then(readerCanvasModifier)) {
        if (!focusMode) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StyledCircleIconButton(
                    icon = icons.arrowBack,
                    contentDescription = stringResource(R.string.reader_back),
                    onClick = onBack,
                )
                Box {
                    if (style.brutalShadow != null) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .offset(x = 2.5.dp, y = 2.5.dp)
                                .clip(actionPillShape)
                                .background(style.brutalShadow),
                        )
                    }
                    Row(
                        modifier = Modifier
                            .applyGlassOrStyleSurface(
                                style = style,
                                shape = actionPillShape,
                                fillColor = style.navBg,
                                borderWidth = style.cardBorderWidth,
                                borderColor = style.navBorder,
                                cornerRadiusForClay = 20.dp,
                            )
                            .padding(horizontal = 4.dp, vertical = 1.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = { autoScrollOpen = !autoScrollOpen },
                            modifier = Modifier.size(38.dp),
                        ) {
                            Icon(
                                icons.timer,
                                contentDescription = stringResource(R.string.reader_autoscroll_toggle),
                                tint = if (autoScrollRunning || autoScrollOpen) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        IconButton(
                            onClick = { focusMode = true },
                            modifier = Modifier.size(38.dp),
                        ) {
                            Icon(
                                icons.fullscreen,
                                contentDescription = stringResource(R.string.reader_focus_enter),
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Box {
                            IconButton(
                                onClick = { shareMenuOpen = true },
                                modifier = Modifier.size(38.dp),
                            ) {
                                Icon(
                                    icons.share,
                                    contentDescription = stringResource(R.string.reader_share),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            DropdownMenu(
                                expanded = shareMenuOpen,
                                onDismissRequest = { shareMenuOpen = false },
                                shape = styleCardShape(style, 14.dp),
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Share Lyric Card") },
                                    onClick = {
                                        shareMenuOpen = false
                                        val defaultIds = allSelectableLines.take(2).map { it.id }
                                        shareStudioLaunch = ShareStudioLaunch(initialSelectedIds = defaultIds)
                                    },
                                )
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
                        IconButton(
                            onClick = { setlistPickerOpen = true },
                            modifier = Modifier.size(38.dp),
                        ) {
                            Icon(
                                icons.playlistAdd,
                                contentDescription = stringResource(R.string.reader_add_to_setlist),
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        IconButton(
                            onClick = { vm.toggleFavourite() },
                            modifier = Modifier.size(38.dp),
                        ) {
                            Icon(
                                if (fav) icons.favourites else icons.favouriteBorder,
                                contentDescription = if (fav) stringResource(R.string.reader_fav_remove) else stringResource(R.string.reader_fav_add),
                                tint = if (fav) style.heartColor else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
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
                    Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .applyGlassOrStyleSurface(
                                    style = style,
                                    shape = headerCardShape,
                                    fillColor = style.cardBg,
                                    borderWidth = style.cardBorderWidth,
                                    borderColor = style.cardBorder,
                                )
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    stringResource(R.string.reader_setlist_position, runState.position + 1, runState.total),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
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
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = style.pillActiveBg,
                                    contentColor = style.pillActiveText,
                                ),
                            ) {
                                Text(stringResource(if (runState.hasNext) R.string.reader_advance else R.string.reader_advance_done))
                            }
                        }
                    }
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp),
                ) {
                    // Header (compact on default CARDED so 200% fontScale ReaderArmingTest stays green)
                    item {
                        Spacer(Modifier.height(4.dp))
                        val headerFill = when (readerLayout) {
                            ReaderLayoutVariant.SPOTIFY_FULL -> Color.White.copy(alpha = 0.10f)
                            ReaderLayoutVariant.STAGE_PRO -> Color(0xFF111827)
                            ReaderLayoutVariant.APPLE_GLOW -> style.cardBg.copy(alpha = 0.85f)
                            else -> style.cardBg
                        }
                        Box(modifier = Modifier.fillMaxWidth()) {
                            if (style.brutalShadow != null && !isFlatHeader && readerLayout == ReaderLayoutVariant.CARDED) {
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .offset(x = 3.5.dp, y = 3.5.dp)
                                        .clip(headerCardShape)
                                        .background(style.brutalShadow),
                                )
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (isFlatHeader) {
                                            Modifier.padding(vertical = 4.dp)
                                        } else {
                                            Modifier
                                                .applyGlassOrStyleSurface(
                                                    style = style,
                                                    shape = headerCardShape,
                                                    fillColor = headerFill,
                                                    borderWidth = style.cardBorderWidth,
                                                    borderColor = if (readerLayout == ReaderLayoutVariant.SPOTIFY_FULL || readerLayout == ReaderLayoutVariant.STAGE_PRO) {
                                                        lyricAccentColor.copy(alpha = 0.35f)
                                                    } else {
                                                        style.cardBorder
                                                    },
                                                )
                                                .padding(horizontal = 14.dp, vertical = 10.dp)
                                        },
                                    ),
                                horizontalAlignment = if (isCenteredReader) Alignment.CenterHorizontally else Alignment.Start,
                            ) {
                                Text(
                                    text = "${e.number}. ${e.text.title}",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = if (style.surfaceKind == SurfaceKind.BRUTAL || readerLayout == ReaderLayoutVariant.SPOTIFY_FULL) FontWeight.Black else FontWeight.Bold,
                                    color = lyricTextColor,
                                    textAlign = if (isCenteredReader) TextAlign.Center else TextAlign.Start,
                                    modifier = if (isCenteredReader) Modifier.fillMaxWidth() else Modifier,
                                )
                                val tuneLabel = e.text.tune?.let { stringResource(R.string.reader_tune, it) }
                                val meta = listOfNotNull(tuneLabel, e.text.meter, e.text.scripture).joinToString(" · ")
                                if (meta.isNotEmpty()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = meta,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = lyricMetaColor,
                                    )
                                }
                                val solfa = e.text.solfa
                                if (settings.showSolfa && !solfa.isNullOrBlank()) {
                                    Spacer(Modifier.height(6.dp))
                                    val solfaSize = (textSize.value * 0.72f).coerceIn(12f, 20f).sp
                                    Row(
                                        modifier = Modifier
                                            .clip(solfaPillShape)
                                            .background(
                                                if (readerLayout == ReaderLayoutVariant.SPOTIFY_FULL || readerLayout == ReaderLayoutVariant.STAGE_PRO) {
                                                    lyricAccentColor.copy(alpha = 0.18f)
                                                } else {
                                                    style.badgeBg.takeIf { it != Color.Transparent } ?: style.chorusBg
                                                },
                                            )
                                            .border(
                                                width = 1.dp,
                                                color = if (readerLayout == ReaderLayoutVariant.SPOTIFY_FULL || readerLayout == ReaderLayoutVariant.STAGE_PRO) {
                                                    lyricAccentColor.copy(alpha = 0.45f)
                                                } else {
                                                    style.badgeBorder ?: style.chorusBorder
                                                },
                                                shape = solfaPillShape,
                                            )
                                            .padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            imageVector = icons.musicNote,
                                            contentDescription = null,
                                            tint = if (readerLayout == ReaderLayoutVariant.SPOTIFY_FULL || readerLayout == ReaderLayoutVariant.STAGE_PRO) lyricAccentColor else style.badgeText,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = stringResource(R.string.reader_solfa, solfa),
                                            fontSize = solfaSize,
                                            lineHeight = (solfaSize.value * 1.35f).sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (readerLayout == ReaderLayoutVariant.SPOTIFY_FULL || readerLayout == ReaderLayoutVariant.STAGE_PRO) lyricAccentColor else style.badgeText,
                                        )
                                    }
                                }
                            }
                        }
                        if (isFlatHeader) {
                            Spacer(Modifier.height(4.dp))
                            HorizontalDivider(
                                thickness = 0.75.dp,
                                color = if (readerLayout == ReaderLayoutVariant.MANUSCRIPT) lyricAccentColor.copy(alpha = 0.3f) else style.cardBorder,
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                    }

                    // Verses & Chorus rendered across all 10 ReaderLayoutVariant designs
                    itemsIndexed(e.text.verses) { index, stanza ->
                        val verseSectionKey = "Verse ${index + 1}"
                        val chorusLabel = chorusLabelText

                        val verseWrapperMod = if (isSplitCards) {
                            Modifier
                                .fillMaxWidth()
                                .applyGlassOrStyleSurface(
                                    style = style,
                                    shape = headerCardShape,
                                    fillColor = style.cardBg,
                                    borderWidth = style.cardBorderWidth,
                                    borderColor = style.cardBorder,
                                )
                                .padding(horizontal = 14.dp, vertical = 11.dp)
                        } else {
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp)
                        }

                        Column(
                            verseWrapperMod
                                .sectionLongPress { launchShareForSection(verseSectionKey) }
                                .semantics {
                                    customActions = listOf(
                                        CustomAccessibilityAction(shareSectionLabel) {
                                            launchShareForSection(verseSectionKey)
                                            true
                                        },
                                    )
                                },
                            horizontalAlignment = if (isCenteredReader) Alignment.CenterHorizontally else Alignment.Start,
                        ) {
                            if (isDropCap) {
                                // Editorial Drop-Cap layout: large numeral on left beside stanza lines
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Text(
                                        text = "${index + 1}",
                                        fontSize = 30.sp,
                                        lineHeight = 32.sp,
                                        fontWeight = FontWeight.Black,
                                        color = lyricAccentColor,
                                        modifier = Modifier.width(34.dp),
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        stanza.forEach { line ->
                                            Text(
                                                text = line,
                                                fontSize = textSize,
                                                lineHeight = lineHeight,
                                                color = lyricTextColor,
                                                fontWeight = lyricFontWeight,
                                            )
                                        }
                                    }
                                }
                            } else {
                                // Verse Number Badge (omitted in Minimal Zen for ultra-clean feel, shown in others)
                                if (readerLayout != ReaderLayoutVariant.MINIMAL_ZEN) {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(verseBadgeShape)
                                            .background(
                                                if (readerLayout == ReaderLayoutVariant.SPOTIFY_FULL || readerLayout == ReaderLayoutVariant.STAGE_PRO) {
                                                    lyricAccentColor.copy(alpha = 0.20f)
                                                } else {
                                                    style.badgeBg.takeIf { it != Color.Transparent } ?: style.chorusBg
                                                },
                                            )
                                            .then(
                                                if (style.badgeBorder != null) Modifier.border(1.dp, style.badgeBorder, verseBadgeShape)
                                                else Modifier,
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = "${index + 1}",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = if (style.badgeMonospace) FontFamily.Monospace else null,
                                            color = if (readerLayout == ReaderLayoutVariant.SPOTIFY_FULL || readerLayout == ReaderLayoutVariant.STAGE_PRO) lyricAccentColor else style.badgeText,
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                } else {
                                    Text(
                                        text = "${index + 1}.",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = lyricMetaColor,
                                    )
                                    Spacer(Modifier.height(2.dp))
                                }
                                stanza.forEach { line ->
                                    Text(
                                        text = line,
                                        fontSize = textSize,
                                        lineHeight = lineHeight,
                                        color = lyricTextColor,
                                        fontWeight = lyricFontWeight,
                                        textAlign = if (isCenteredReader) TextAlign.Center else TextAlign.Start,
                                        modifier = if (isCenteredReader) Modifier.fillMaxWidth() else Modifier,
                                    )
                                }
                            }
                            if (readerLayout == ReaderLayoutVariant.MANUSCRIPT) {
                                Spacer(Modifier.height(8.dp))
                                HorizontalDivider(thickness = 0.6.dp, color = lyricAccentColor.copy(alpha = 0.22f))
                            }
                        }

                        val chorus = e.text.chorus
                        if (chorus != null && (e.text.chorusAfterEachVerse || index == 0)) {
                            Spacer(Modifier.height(12.dp))
                            val chorusFill = when (readerLayout) {
                                ReaderLayoutVariant.SPOTIFY_FULL -> Color.White.copy(alpha = 0.12f)
                                ReaderLayoutVariant.STAGE_PRO -> Color(0xFF111827)
                                ReaderLayoutVariant.MANUSCRIPT -> Color(0xFFF3E7CE)
                                else -> style.chorusBg
                            }
                            Box(modifier = Modifier.fillMaxWidth()) {
                                if (style.brutalShadow != null && readerLayout == ReaderLayoutVariant.CARDED) {
                                    Box(
                                        modifier = Modifier
                                            .matchParentSize()
                                            .offset(x = 3.5.dp, y = 3.5.dp)
                                            .clip(chorusShape)
                                            .background(style.brutalShadow),
                                    )
                                }
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .height(IntrinsicSize.Min)
                                        .applyGlassOrStyleSurface(
                                            style = style,
                                            shape = chorusShape,
                                            fillColor = chorusFill,
                                            borderWidth = style.cardBorderWidth,
                                            borderColor = if (readerLayout == ReaderLayoutVariant.SPOTIFY_FULL || readerLayout == ReaderLayoutVariant.STAGE_PRO || readerLayout == ReaderLayoutVariant.MANUSCRIPT) {
                                                lyricAccentColor.copy(alpha = 0.40f)
                                            } else {
                                                style.chorusBorder
                                            },
                                        )
                                        .sectionLongPress { launchShareForSection(chorusLabel) }
                                        .semantics {
                                            customActions = listOf(
                                                CustomAccessibilityAction(shareSectionLabel) {
                                                    launchShareForSection(chorusLabel)
                                                    true
                                                },
                                            )
                                        },
                                ) {
                                    Box(
                                        Modifier
                                            .width(4.5.dp)
                                            .fillMaxHeight()
                                            .background(
                                                if (readerLayout == ReaderLayoutVariant.SPOTIFY_FULL || readerLayout == ReaderLayoutVariant.STAGE_PRO || readerLayout == ReaderLayoutVariant.MANUSCRIPT) {
                                                    Brush.verticalGradient(listOf(lyricAccentColor, lyricAccentColor.copy(alpha = 0.6f)))
                                                } else {
                                                    Brush.verticalGradient(listOf(style.chorusBarStart, style.chorusBarEnd))
                                                },
                                            ),
                                    )
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 11.dp),
                                        horizontalAlignment = if (isCenteredReader) Alignment.CenterHorizontally else Alignment.Start,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .clip(solfaPillShape)
                                                .background(
                                                    if (readerLayout == ReaderLayoutVariant.SPOTIFY_FULL || readerLayout == ReaderLayoutVariant.STAGE_PRO) {
                                                        lyricAccentColor.copy(alpha = 0.2f)
                                                    } else {
                                                        style.badgeBg.takeIf { it != Color.Transparent } ?: style.cardBg
                                                    },
                                                )
                                                .padding(horizontal = 8.dp, vertical = 2.dp),
                                        ) {
                                            Text(
                                                text = chorusLabel.uppercase(),
                                                fontSize = 11.sp,
                                                letterSpacing = 0.8.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontStyle = FontStyle.Italic,
                                                color = if (readerLayout == ReaderLayoutVariant.SPOTIFY_FULL || readerLayout == ReaderLayoutVariant.STAGE_PRO) lyricAccentColor else style.badgeText,
                                            )
                                        }
                                        Spacer(Modifier.height(5.dp))
                                        chorus.forEach { line ->
                                            Text(
                                                text = line,
                                                fontSize = textSize,
                                                lineHeight = lineHeight,
                                                color = lyricTextColor,
                                                fontWeight = lyricFontWeight,
                                                textAlign = if (isCenteredReader) TextAlign.Center else TextAlign.Start,
                                                modifier = if (isCenteredReader) Modifier.fillMaxWidth() else Modifier,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                    }

                    item {
                        HorizontalDivider(color = lyricMetaColor.copy(alpha = 0.25f))
                        Spacer(Modifier.height(8.dp))
                        Text(
                            stringResource(R.string.reader_source, e.text.source),
                            style = MaterialTheme.typography.bodySmall,
                            color = lyricMetaColor,
                        )
                        Spacer(Modifier.height(24.dp))
                    }
                }
            }
            if (focusMode) {
                StyledCircleIconButton(
                    icon = Icons.Filled.FullscreenExit,
                    contentDescription = stringResource(R.string.reader_focus_exit),
                    onClick = { focusMode = false },
                    modifier = Modifier.align(Alignment.TopEnd).padding(12.dp),
                )
            }
        }

        if (autoScrollOpen) {
            Box(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp)) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .applyGlassOrStyleSurface(
                            style = style,
                            shape = headerCardShape,
                            fillColor = style.navBg,
                            borderWidth = style.cardBorderWidth,
                            borderColor = style.navBorder,
                        )
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Button(
                            onClick = toggleAutoScrollPlay,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = style.pillActiveBg,
                                contentColor = style.pillActiveText,
                            ),
                        ) {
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

        if (!focusMode) {
            val smallerLabel = stringResource(R.string.reader_text_smaller)
            val largerLabel = stringResource(R.string.reader_text_larger)
            Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 14.dp, vertical = 6.dp)) {
                if (style.brutalShadow != null) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .offset(x = 3.5.dp, y = 3.5.dp)
                            .clip(actionPillShape)
                            .background(style.brutalShadow),
                    )
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .applyGlassOrStyleSurface(
                            style = style,
                            shape = actionPillShape,
                            fillColor = style.navBg,
                            borderWidth = style.cardBorderWidth,
                            borderColor = style.navBorder,
                            cornerRadiusForClay = 24.dp,
                        )
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = { goTo(-1) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.reader_prev), fontWeight = FontWeight.SemiBold)
                    }
                    Row {
                        TextButton(
                            onClick = {
                                val next = (effectiveSizeSp.roundToInt() - 2).coerceIn(10, 40)
                                scope.launch { container.settingsStore.setCustomTextSizeSp(next) }
                            },
                            modifier = Modifier.semantics { contentDescription = smallerLabel },
                        ) { Text("A−", fontWeight = FontWeight.Bold) }
                        TextButton(
                            onClick = {
                                val next = (effectiveSizeSp.roundToInt() + 2).coerceIn(10, 40)
                                scope.launch { container.settingsStore.setCustomTextSizeSp(next) }
                            },
                            modifier = Modifier.semantics { contentDescription = largerLabel },
                        ) { Text("A+", fontWeight = FontWeight.Bold) }
                    }
                    TextButton(onClick = { goTo(1) }) {
                        Text(stringResource(R.string.reader_next), fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                    }
                }
            }
        }
    }

    // Spotify-Style 1–5 Line Lyrics Share Studio
    shareStudioLaunch?.let { launch ->
        SpotifyLyricShareDialog(
            hymnTitle = e.text.title,
            hymnNumber = e.number,
            bookTitle = bookTitle,
            allLines = allSelectableLines,
            initialSelectedIds = launch.initialSelectedIds,
            startAtPreview = launch.startAtPreview,
            onDismiss = { shareStudioLaunch = null },
            onShareImage = { selectedLinesText, sectionMeta, chosenStyle, chosenAspect ->
                shareStudioLaunch = null
                val footer = listOfNotNull(bookTitle, "#${e.number}", sectionMeta.takeIf { it.isNotBlank() }, "Kuki Labu")
                    .joinToString(" · ")
                scope.launch {
                    val file = withContext(Dispatchers.IO) {
                        LyricCardRenderer.renderToCacheFile(
                            context = context,
                            lyricLines = selectedLinesText,
                            hymnTitle = e.text.title,
                            footerMeta = footer,
                            style = chosenStyle,
                            aspect = chosenAspect,
                            hymnNumber = e.number,
                        )
                    }
                    LyricCardRenderer.launchShareIntent(context, file)
                }
            },
            onCopyText = { selectedLinesText ->
                shareStudioLaunch = null
                val formatted = buildString {
                    append("${e.number}. ${e.text.title}")
                    bookTitle?.let { append(" — $it") }
                    append("\n\n")
                    append(selectedLinesText)
                    append("\n\n— Kuki Labu")
                }
                scope.launch {
                    clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("hymn", formatted)))
                }
            },
            onShareText = { selectedLinesText ->
                shareStudioLaunch = null
                val formatted = buildString {
                    append("${e.number}. ${e.text.title}")
                    bookTitle?.let { append(" — $it") }
                    append("\n\n")
                    append(selectedLinesText)
                    append("\n\n— Kuki Labu")
                }
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, formatted)
                }
                context.startActivity(Intent.createChooser(intent, null))
            },
        )
    }

    if (setlistPickerOpen) {
        val btnShape = when (style.surfaceKind) {
            SurfaceKind.SWISS_GRID -> RoundedCornerShape(4.dp)
            SurfaceKind.BRUTAL -> RoundedCornerShape(8.dp)
            SurfaceKind.CYBER_CUT -> androidx.compose.foundation.shape.CutCornerShape(8.dp)
            else -> RoundedCornerShape(50)
        }
        StyledDialogSurface(onDismissRequest = { setlistPickerOpen = false }) {
            // Rich Header: Accent Icon Tile + Title + Current Hymn Subtitle + Close
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(styleCardShape(style, 12.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                            styleCardShape(style, 12.dp),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icons.playlistAdd,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.reader_add_to_setlist),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "#${e.number} · ${e.text.title}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(
                    onClick = { setlistPickerOpen = false },
                    modifier = Modifier.size(34.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.jump_cancel),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Existing Setlists List (styled interactive cards)
            if (allSetlists.isNotEmpty()) {
                Text(
                    text = "YOUR SETLISTS",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.9.sp,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 2.dp, bottom = 6.dp),
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 196.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    allSetlists.forEach { setlist ->
                        val rowShape = styleCardShape(style, 13.dp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(rowShape)
                                .background(style.cardBg)
                                .border(1.dp, style.cardBorder, rowShape)
                                .clickable {
                                    vm.addToSetlist(setlist.id)
                                    setlistPickerOpen = false
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = icons.musicNote,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = setlist.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                            ) {
                                Text(
                                    text = "+ Add",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            } else {
                Surface(
                    shape = styleCardShape(style, 13.dp),
                    color = style.pillInactiveBg,
                    border = BorderStroke(1.dp, style.cardBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "No setlists yet — create your first worship setlist below.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    )
                }
                Spacer(Modifier.height(12.dp))
            }

            // Optional Collections Chips
            if (settings.collections.isNotEmpty()) {
                HorizontalDivider(
                    thickness = 0.75.dp,
                    color = style.cardBorder,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.collections_title).uppercase(),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.9.sp,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 2.dp, bottom = 6.dp),
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    settings.collections.forEach { col ->
                        val isIn = currentKey in col.entries
                        FilterChip(
                            selected = isIn,
                            onClick = { scope.launch { container.settingsStore.toggleCollectionEntry(col.id, currentKey) } },
                            label = {
                                Text(
                                    text = col.name,
                                    fontWeight = if (isIn) FontWeight.Bold else FontWeight.Medium,
                                )
                            },
                            leadingIcon = if (isIn) {
                                {
                                    Icon(
                                        imageVector = icons.check,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp),
                                    )
                                }
                            } else null,
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
            }

            // Create New Setlist Section
            HorizontalDivider(thickness = 0.75.dp, color = style.cardBorder)
            Spacer(Modifier.height(10.dp))
            Text(
                text = "CREATE NEW SETLIST",
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.9.sp,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 2.dp, bottom = 6.dp),
            )
            OutlinedTextField(
                value = newSetlistName,
                onValueChange = { newSetlistName = it },
                label = { Text(stringResource(R.string.setlists_name_label)) },
                singleLine = true,
                shape = styleCardShape(style, 14.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = btnShape,
                    color = style.pillInactiveBg,
                    border = BorderStroke(1.dp, style.cardBorder),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(btnShape)
                        .clickable { setlistPickerOpen = false },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = stringResource(R.string.jump_cancel),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.5.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                Button(
                    enabled = newSetlistName.isNotBlank(),
                    onClick = {
                        vm.createSetlistAndAdd(newSetlistName.trim())
                        newSetlistName = ""
                        setlistPickerOpen = false
                    },
                    shape = btnShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = style.pillActiveBg,
                        contentColor = style.pillActiveText,
                    ),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(44.dp),
                ) {
                    Text(
                        text = stringResource(R.string.setlists_create),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp,
                    )
                }
            }
        }
    }
}
