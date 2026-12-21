package com.kukilabu.ui.reader

import android.app.Activity
import android.content.ClipData
import android.content.Intent
import android.os.Build
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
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
import com.kukilabu.domain.ChordPro
import com.kukilabu.domain.ChordSheet
import com.kukilabu.domain.ReaderLayoutVariant
import com.kukilabu.domain.SetlistRun
import com.kukilabu.domain.SolfaLine
import com.kukilabu.domain.TitleCase
import com.kukilabu.domain.model.BookInfo
import com.kukilabu.domain.model.EntryKey
import com.kukilabu.domain.model.HymnEntry
import com.kukilabu.domain.model.HymnSummary
import com.kukilabu.domain.model.Setlist
import com.kukilabu.domain.model.FavouriteCollection
import com.kukilabu.domain.model.RemovedFavourite
import com.kukilabu.ui.components.StyledCircleIconButton
import com.kukilabu.ui.components.rememberAppHaptics
import com.kukilabu.ui.components.rememberReduceMotion
import com.kukilabu.ui.library.NumberPadSheet
import com.kukilabu.ui.share.LyricCardLayout
import com.kukilabu.ui.share.LyricCardRenderer
import com.kukilabu.ui.theme.AppType
import com.kukilabu.ui.theme.LocalAppIcons
import com.kukilabu.ui.theme.LocalAppStyle
import com.kukilabu.ui.theme.LocalUiVariants
import com.kukilabu.ui.theme.SurfaceKind
import com.kukilabu.ui.theme.applyGlassOrStyleSurface
import com.kukilabu.ui.theme.shapes
import com.kukilabu.ui.theme.styleCardShape
import com.kukilabu.ui.theme.styleType
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineStart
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
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import kotlin.math.sign
import com.kukilabu.domain.PageSwipe
import kotlinx.coroutines.Job
import com.kukilabu.ui.theme.lyricsLineHeight
import com.kukilabu.ui.theme.lyricsSp

/** The end of the lyrics, under the last verse (tests scroll to it). */
const val READER_END_TEST_TAG = "reader_end"
const val READER_PAGE_TEST_TAG = "reader_page"

/** The space between the page and the neighbouring hymn coming in beside it. */
private val PageGap = 16.dp

/** A release at least this fast (per second) turns the page however short the drag. */
private val PageFlingSpeed = 800.dp

/** "Loading…" appears only when opening a hymn takes longer than this. */
private const val LOADING_SHOWN_AFTER_MS = 400L

/** How long the page takes to slide the rest of the way out once it turns. */
private const val PAGE_TURN_MS = 220

/** The neighbour's verses drawn beside the page; more is never on screen. */
private const val PEEK_VERSES = 3

/**
 * A soft accent wash behind the verse or chorus whose sheet is open,
 * drawn a little past its bounds so nothing moves.
 */
private fun Modifier.sectionHighlight(on: Boolean, color: Color): Modifier =
    if (!on) {
        this
    } else {
        drawBehind {
            val inset = 10.dp.toPx()
            drawRoundRect(
                color = color.copy(alpha = 0.10f),
                topLeft = Offset(-inset, -inset),
                size = Size(size.width + inset * 2, size.height + inset * 2),
                cornerRadius = CornerRadius(22.dp.toPx()),
            )
        }
    }

/**
 * Lets the lyrics run edge to edge: they fade out under the status bar
 * (clear at [statusTop] − 6 dp, full at + 26 dp) and above the dock.
 * Idle, the fade starts 44 dp above the dock and clears at the
 * navigation bar (about a seventh is left by the dock's middle); while
 * auto-scroll runs or is paused it starts 92 dp above the caption and
 * clears at it, so the caption never sits on text. With no dock
 * ([dockHeightPx] null, focus mode) a short fade meets the navigation bar.
 */
private fun Modifier.lyricsFade(statusTop: Dp, dockHeightPx: Int?, navBottom: Dp, autoScroll: Boolean): Modifier =
    graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            val topClear = (statusTop - 6.dp).toPx()
            val topSolid = (statusTop + 26.dp).toPx()
            drawRect(
                brush = Brush.verticalGradient(0f to Color.Transparent, 1f to Color.Black, startY = topClear, endY = topSolid),
                size = Size(size.width, topSolid),
                blendMode = BlendMode.DstIn,
            )
            val navTop = size.height - navBottom.toPx()
            val dockTop = size.height - (dockHeightPx ?: 0)
            val from: Float
            val to: Float
            val midStop: Float
            val midAlpha: Float
            when {
                dockHeightPx == null -> {
                    from = navTop - 32.dp.toPx(); to = navTop; midStop = 0.5f; midAlpha = 0.4f
                }
                autoScroll -> {
                    from = dockTop - 92.dp.toPx(); to = dockTop; midStop = 0.8f; midAlpha = 0.10f
                }
                else -> {
                    from = dockTop - 44.dp.toPx(); to = navTop; midStop = 0.74f; midAlpha = 0.14f
                }
            }
            if (to > from) {
                drawRect(
                    brush = Brush.verticalGradient(
                        0f to Color.Black,
                        midStop to Color.Black.copy(alpha = midAlpha),
                        1f to Color.Transparent,
                        startY = from,
                        endY = to,
                    ),
                    topLeft = Offset(0f, from),
                    size = Size(size.width, size.height - from),
                    blendMode = BlendMode.DstIn,
                )
            }
        }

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

/** Where opening a hymn stands; the reader shows the hymn only when [Loaded]. */
sealed interface ReaderLoad {
    data object Loading : ReaderLoad
    data object Loaded : ReaderLoad

    /** The key is not in the installed pack (an old link, or a book this edition does not carry). */
    data object NotFound : ReaderLoad
    data class Failed(val message: String) : ReaderLoad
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
    /** The hymn's book, for the go-to-number keypad (searches this book only). */
    val book = MutableStateFlow<BookInfo?>(null)
    val isFavourite: StateFlow<Boolean> = container.repository.isFavourite(key)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)
    /** The reader's own chords for this hymn as a ChordPro document, or null. */
    val ownChords: StateFlow<String?> = container.repository.userChords(key)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val setlists: StateFlow<List<Setlist>> = container.repository.setlists()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val collections: StateFlow<List<FavouriteCollection>> = container.repository.collections()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    /** The collections this hymn is in. */
    val inCollections: StateFlow<Set<Long>> = container.repository.collectionIdsOf(key)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())
    /** The setlists this hymn is already in. */
    val inSetlists: StateFlow<Set<Long>> = container.repository.setlistIdsOf(key)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())
    val setlistEntries: StateFlow<List<EntryKey>> = if (setlistId > 0) {
        container.repository.setlistEntries(setlistId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    } else {
        MutableStateFlow(emptyList())
    }

    val load = MutableStateFlow<ReaderLoad>(ReaderLoad.Loading)

    /** Every book, for the book names on the setlist's next card. */
    val books: StateFlow<List<BookInfo>> = container.repository.books()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** The hymns before and after this one (in the setlist during a run), for the dock's ‹ n and n ›. */
    val neighbours = MutableStateFlow<Pair<EntryKey?, EntryKey?>>(null to null)

    /** True once [neighbours] are looked up: a null side is then truly the end. */
    val neighboursKnown = MutableStateFlow(false)

    /** The hymns before and after in full, for the page that comes in beside this one on a swipe. */
    val neighbourEntries = MutableStateFlow<Pair<HymnEntry?, HymnEntry?>>(null to null)

    init {
        viewModelScope.launch {
            // A missing hymn or a failed read used to leave "Loading…" on
            // screen for ever; now each ends in its own state with a way back.
            val found = try {
                container.repository.hymnByNumber(bookId, number)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                load.value = ReaderLoad.Failed(e.message ?: e.javaClass.simpleName)
                return@launch
            }
            if (found == null) {
                load.value = ReaderLoad.NotFound
                return@launch
            }
            entry.value = found
            load.value = ReaderLoad.Loaded
            try {
                val info = container.repository.books().first().firstOrNull { it.id == bookId }
                book.value = info
                bookTitle.value = info?.title
                container.repository.recordView(key)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // The book title and history are extras: the hymn is already on screen.
            }
            try {
                val (prev, next) = neighbour(-1) to neighbour(1)
                neighbours.value = prev to next
                neighboursKnown.value = true
                neighbourEntries.value =
                    prev?.let { container.repository.hymnByNumber(it.bookId, it.number) } to
                    next?.let { container.repository.hymnByNumber(it.bookId, it.number) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Without them the dock shows plain ‹ and ›; swipes still look them up.
            }
        }
    }

    fun setFavourite(favourite: Boolean) {
        container.write { container.repository.setFavourite(key, favourite) }
    }

    /** Un-favourites the hymn, which also takes it out of its collections; [then] gets what Undo puts back. */
    fun removeFavourite(then: (RemovedFavourite) -> Unit) {
        container.write { container.repository.removeFavourite(key)?.let(then) }
    }

    fun restoreFavourite(removed: RemovedFavourite) {
        container.write { container.repository.restoreFavourite(removed) }
    }

    fun setInCollection(collectionId: Long, on: Boolean) {
        container.write {
            if (on) container.repository.addToCollection(collectionId, key)
            else container.repository.removeFromCollection(collectionId, key)
        }
    }

    fun createCollectionAndAdd(name: String) {
        container.write {
            container.repository.createCollection(name)?.let { container.repository.addToCollection(it, key) }
        }
    }

    fun addToSetlist(setlistId: Long) {
        container.write { container.repository.addToSetlist(setlistId, key) }
    }

    fun createSetlistAndAdd(name: String) {
        container.write {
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

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun ReaderScreen(
    container: AppContainer,
    settings: UserSettings,
    bookId: String,
    number: Int,
    setlistId: Long = -1L,
    onBack: () -> Unit,
    onOpenHymn: (String, Int) -> Unit,
    /** Opens a hymn picked on the keypad; outside a setlist run, unlike prev/next. */
    onJumpToHymn: (String, Int) -> Unit = onOpenHymn,
) {
    val vm: ReaderViewModel = viewModel(key = "$bookId/$number/$setlistId") {
        ReaderViewModel(container, bookId, number, setlistId)
    }
    val entry by vm.entry.collectAsStateWithLifecycle()
    val load by vm.load.collectAsStateWithLifecycle()
    val bookTitle by vm.bookTitle.collectAsStateWithLifecycle()
    val book by vm.book.collectAsStateWithLifecycle()
    val fav by vm.isFavourite.collectAsStateWithLifecycle()
    val ownSheet by vm.ownChords.collectAsStateWithLifecycle()
    val allSetlists by vm.setlists.collectAsStateWithLifecycle()
    val setlistEntries by vm.setlistEntries.collectAsStateWithLifecycle()
    val neighbours by vm.neighbours.collectAsStateWithLifecycle()
    val neighboursKnown by vm.neighboursKnown.collectAsStateWithLifecycle()
    val neighbourEntries by vm.neighbourEntries.collectAsStateWithLifecycle()
    val books by vm.books.collectAsStateWithLifecycle()
    var nextSummary by remember { mutableStateOf<HymnSummary?>(null) }
    var setlistPickerOpen by remember { mutableStateOf(false) }
    var collectionPickerOpen by remember { mutableStateOf(false) }
    // The part of the hymn (an index into its sections) whose long-press sheet is open.
    var verseSheetFor by remember { mutableStateOf<Int?>(null) }
    var lyricCardFor by remember { mutableStateOf<Int?>(null) }
    val snackbar = remember { SnackbarHostState() }
    var moreSheetOpen by remember { mutableStateOf(false) }
    var readingSheetOpen by remember { mutableStateOf(false) }
    var chordEditorOpen by rememberSaveable(bookId, number) { mutableStateOf(false) }
    var chordsOutOfDateAsk by rememberSaveable(bookId, number) { mutableStateOf(false) }
    var numberPadOpen by remember { mutableStateOf(false) }
    val readerBgOverride = ReaderBackgrounds.getOrNull(settings.readerBackground)

    val listState = rememberLazyListState()
    val currentKey = EntryKey(bookId, number)
    val songKey = AutoScrollMath.songKey(bookId, number)
    val savedDuration = settings.perSongAutoScrollSec[songKey] ?: settings.autoScrollDurationSec
    var durationSec by remember(songKey, savedDuration) { mutableIntStateOf(savedDuration) }
    var autoScrollRunning by remember(songKey) { mutableStateOf(false) }
    // Started and not yet finished: paused, the dock offers "Resume · m:ss".
    var autoScrollActive by remember(songKey) { mutableStateOf(false) }
    var countdownSec by remember(songKey) { mutableIntStateOf(0) }
    // Setlist auto-advance (D-62): seconds until the next hymn opens, or null.
    var advanceInSec by remember(songKey) { mutableStateOf<Int?>(null) }
    val runState = SetlistRun.state(setlistEntries, currentKey)
    var focusMode by remember { mutableStateOf(false) }
    // Focus mode's Exit button fades after 3 s; a tap on the page wakes it.
    var focusExitWake by remember { mutableIntStateOf(0) }
    var focusExitDim by remember { mutableStateOf(false) }
    LaunchedEffect(focusMode, focusExitWake) {
        focusExitDim = false
        if (focusMode) {
            delay(3_000)
            focusExitDim = true
        }
    }

    val scope = rememberCoroutineScope()
    val haptics = rememberAppHaptics()
    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val resources = LocalResources.current

    DisposableEffect(settings.keepScreenOn, autoScrollRunning) {
        val window = (context as? Activity)?.window
        if (settings.keepScreenOn || autoScrollRunning) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose { window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }

    LaunchedEffect(listState) {
        listState.interactionSource.interactions.collect { interaction ->
            if (interaction is DragInteraction.Start) {
                // A finger on the page stays on this hymn.
                advanceInSec = null
                if (autoScrollRunning) {
                    autoScrollRunning = false
                    countdownSec = 0
                }
            }
        }
    }

    // Remove animations (Android's accessibility setting) turns the glide
    // into a jump of about three lyric lines at a time, same total time.
    val reduceMotion = rememberReduceMotion()
    val jumpLine = lyricsSp(
        settings.effectiveReaderTextSizeSp(com.kukilabu.ui.theme.ReaderTextSizes) *
            com.kukilabu.ui.theme.ReaderLineHeights[settings.readerLineHeightStep],
    )
    val jumpPx by rememberUpdatedState(
        with(LocalDensity.current) { jumpLine.toPx() * AutoScrollMath.REDUCED_MOTION_JUMP_LINES },
    )

    // The end of a run in a setlist, with Settings › Auto-scroll › Next
    // setlist hymn on: wait as long as one more screen would take at this
    // pace (the last screen still gets sung, at least 5 s), then go on.
    val onAutoScrollEnd by rememberUpdatedState { holdSec: Int ->
        if (settings.setlistAutoAdvance && runState.next != null) advanceInSec = holdSec
    }

    LaunchedEffect(autoScrollRunning, durationSec) {
        if (!autoScrollRunning) return@LaunchedEffect
        advanceInSec = null
        while (countdownSec > 0 && isActive) {
            delay(1_000L)
            countdownSec -= 1
        }
        var owedPx = 0f
        var lastPxPerSec = 0f
        var lastFrameNanos = withFrameNanos { it }
        while (isActive && autoScrollRunning) {
            val nowNanos = withFrameNanos { it }
            val dtSec = ((nowNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0f, 0.1f)
            lastFrameNanos = nowNanos
            if (!listState.canScrollForward) {
                autoScrollRunning = false
                autoScrollActive = false
                onAutoScrollEnd(
                    AutoScrollMath.setlistAdvanceHoldSec(listState.layoutInfo.viewportSize.height.toFloat(), lastPxPerSec),
                )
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
            val pxPerSec = AutoScrollMath.pixelsPerSecond(estimatedTotal, durationSec)
            lastPxPerSec = pxPerSec
            if (pxPerSec > 0f && dtSec > 0f) {
                if (reduceMotion) {
                    owedPx += pxPerSec * dtSec
                    val jump = AutoScrollMath.reducedMotionJump(owedPx, jumpPx)
                    if (jump > 0f) {
                        listState.scrollBy(jump)
                        owedPx = 0f
                    }
                } else {
                    listState.scrollBy(pxPerSec * dtSec)
                }
            }
        }
    }

    val e = entry ?: run {
        ReaderUnavailable(load, bookId, number, onBack)
        return
    }
    val effectiveSizeSp = settings.effectiveReaderTextSizeSp(com.kukilabu.ui.theme.ReaderTextSizes)
    // The lyrics keep their Text & spacing size whatever the App text size.
    val textSize = lyricsSp(effectiveSizeSp)
    val chorusLabelText = stringResource(R.string.reader_chorus)
    val hymnShareText = remember(e) { com.kukilabu.domain.ShareText.hymn(e) }
    // Chords: the reader's own where they fit the words, else the book's,
    // each only when every chord line matches its lyric line (DESIGN.md, chords).
    val ownChords = remember(e, ownSheet) {
        ownSheet?.let { ChordSheet.read(it, e.text.verses, e.text.chorus) }?.takeIf { ChordSheet.hasChords(it.chords) }
    }
    val bookChords = remember(e) { ChordPro.forHymn(e.text.verses, e.text.chords, e.text.chorus, e.text.chorusChords) }
    // Own chords saved before a hymn update changed the words: hidden, kept until replaced (D-201).
    val ownOutOfDate = remember(e, ownSheet) { ChordSheet.outOfDate(ownSheet, e.text.verses, e.text.chorus) }
    val chordHymn = ownChords?.chords ?: bookChords
    val chordKeyShown = when {
        ownChords != null -> ownChords.key
        bookChords != null -> e.text.key?.takeIf(ChordPro::isKey)
        else -> null
    }
    val shownChords = if (settings.showChords) chordHymn else null
    val fullLyricsText = remember(e, chorusLabelText) { com.kukilabu.domain.ShareText.fullHymn(e, chorusLabelText) }
    LaunchedEffect(runState.next) {
        nextSummary = runState.next?.let { container.repository.summariesForKeys(listOf(it)).firstOrNull() }
    }
    val shareSectionLabel = stringResource(R.string.reader_share_section)
    // Verse 1, the chorus, verse 2… — what the verse and lyric card sheets share.
    val sectionParts = remember(e) { com.kukilabu.domain.ShareText.sections(e) }
    val lyricSections = sectionParts.map { part ->
        LyricSection(
            label = part.verse?.let { stringResource(R.string.reader_verse, it) } ?: chorusLabelText,
            lines = part.lines,
            short = part.verse?.toString() ?: chorusLabelText,
        )
    }
    val chorusSection = sectionParts.indexOfFirst { it.verse == null }

    fun showMessage(message: String, action: String? = null, onAction: () -> Unit = {}) {
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            val result = snackbar.showSnackbar(message, actionLabel = action, duration = SnackbarDuration.Short)
            if (result == SnackbarResult.ActionPerformed) onAction()
        }
    }

    val copiedLabel = stringResource(R.string.reader_copied)
    fun copyText(text: String) {
        scope.launch { clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("hymn", text))) }
        // Android 13 and later confirm a copy themselves.
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.S_V2) showMessage(copiedLabel)
    }

    fun shareText(text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, null))
    }

    // Chords to and from a .cho file (⋮ sheet).
    val importedLabel = stringResource(R.string.chords_imported)
    val mismatchLabel = stringResource(R.string.chords_import_mismatch)
    val unreadableLabel = stringResource(R.string.chords_import_failed)
    val shareFailedLabel = stringResource(R.string.chords_share_failed)
    val chordUndoLabel = stringResource(R.string.undo)
    val chordsDeletedLabel = stringResource(R.string.chords_deleted)
    val chordFilePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val text = withContext(Dispatchers.IO) { ChordFiles.read(context, uri) }
            val parsed = text?.let { ChordSheet.read(it, e.text.verses, e.text.chorus) }?.takeIf { ChordSheet.hasChords(it.chords) }
            when {
                text == null -> showMessage(unreadableLabel)
                parsed == null -> showMessage(mismatchLabel)
                else -> {
                    val entryKey = EntryKey(bookId, number)
                    val before = ownSheet
                    container.write {
                        container.repository.saveUserChords(entryKey, ChordSheet.write(parsed.key, parsed.chords))
                        if (!settings.showChords) container.settingsStore.setShowChords(true)
                    }
                    showMessage(importedLabel, chordUndoLabel) {
                        container.write {
                            if (before != null) {
                                container.repository.saveUserChords(entryKey, before)
                            } else {
                                container.repository.removeUserChords(entryKey)
                            }
                        }
                    }
                }
            }
        }
    }

    fun sectionText(section: LyricSection): String =
        com.kukilabu.domain.ShareText.section(e, bookTitle, section.label, section.lines) + "\n\n— Kuki Labu"

    val favAddedLabel = stringResource(R.string.reader_fav_added)
    val favRemovedLabel = stringResource(R.string.favourites_removed)
    val undoLabel = stringResource(R.string.undo)
    val toggleFavourite: () -> Unit = {
        val nowFavourite = !fav
        haptics.toggle(nowFavourite)
        if (nowFavourite) {
            vm.setFavourite(true)
            showMessage(favAddedLabel, undoLabel) { vm.setFavourite(false) }
        } else {
            // Un-favouriting also leaves every collection; the message says how many, and Undo puts all back.
            vm.removeFavourite { removed ->
                val left = removed.collectionIds.size
                val message = if (left == 0) favRemovedLabel
                else resources.getQuantityString(R.plurals.favourites_removed_with_collections, left, left)
                showMessage(message, undoLabel) { vm.restoreFavourite(removed) }
            }
        }
    }

    // ⏮ / ⏭ on the dock; a run going here starts again there, after the countdown.
    val goTo: (Int) -> Unit = { delta ->
        val carryOn = autoScrollRunning
        autoScrollRunning = false
        autoScrollActive = false
        countdownSec = 0
        scope.launch {
            vm.neighbour(delta)?.let {
                if (carryOn) SetlistAutoAdvance.pending = it
                haptics.press()
                onOpenHymn(it.bookId, it.number)
            }
        }
    }

    // The page follows a sideways drag, the neighbouring hymn beside it
    // (docs/DECISIONS.md). 0 = at rest; negative = dragged left, to the next.
    var pageDragX by remember(bookId, number) { mutableFloatStateOf(0f) }
    var pageTurning by remember(bookId, number) { mutableStateOf(false) }
    var pageSettle by remember(bookId, number) { mutableStateOf<Job?>(null) }
    // A side with no hymn stretches; until the lookup is done both sides may turn.
    val canPrev by rememberUpdatedState(!neighboursKnown || neighbours.first != null)
    val canNext by rememberUpdatedState(!neighboursKnown || neighbours.second != null)
    val pageGapPx = with(LocalDensity.current) { PageGap.toPx() }
    val settlePage: (Float) -> Unit = { from ->
        pageSettle = scope.launch {
            animate(from, 0f, animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) { v, _ -> pageDragX = v }
        }
    }
    // Slides the page out and the neighbour in, then opens it; if there
    // turns out to be no hymn that way, the page springs back.
    val turnPage: (Int, Float) -> Unit = { delta, widthPx ->
        pageTurning = true
        scope.launch {
            val target = vm.neighbour(delta)
            if (target == null) {
                pageTurning = false
                animate(pageDragX, 0f, animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) { v, _ -> pageDragX = v }
                return@launch
            }
            val end = if (delta > 0) -(widthPx + pageGapPx) else widthPx + pageGapPx
            animate(pageDragX, end, animationSpec = tween(PAGE_TURN_MS)) { v, _ -> pageDragX = v }
            autoScrollRunning = false
            autoScrollActive = false
            countdownSec = 0
            haptics.press()
            onOpenHymn(target.bookId, target.number)
        }
    }

    // Opens the next setlist hymn with auto-scroll running there too.
    val advanceToNext: () -> Unit = {
        advanceInSec = null
        scope.launch {
            vm.neighbour(1)?.let {
                SetlistAutoAdvance.pending = it
                haptics.press()
                onOpenHymn(it.bookId, it.number)
            }
        }
    }
    LaunchedEffect(advanceInSec) {
        val left = advanceInSec ?: return@LaunchedEffect
        if (left > 0) {
            delay(1_000L)
            advanceInSec = left - 1
        } else {
            advanceToNext()
        }
    }

    // ▶ starts from here after the countdown (from the top when the end
    // is already in view); after a pause it resumes at once.
    val playAutoScroll: () -> Unit = {
        haptics.press()
        if (autoScrollActive) {
            autoScrollRunning = true
        } else {
            scope.launch {
                if (!listState.canScrollForward) listState.scrollToItem(0)
                countdownSec = settings.autoScrollDelaySec
                autoScrollActive = true
                autoScrollRunning = true
            }
        }
    }
    val pauseAutoScroll: () -> Unit = {
        haptics.press()
        autoScrollRunning = false
        countdownSec = 0
    }
    // × on the paused dock: the run ends where it is and the dock is back to normal.
    val stopAutoScroll: () -> Unit = {
        haptics.press()
        autoScrollRunning = false
        autoScrollActive = false
        countdownSec = 0
    }
    // Opened by setlist auto-advance or by ⏮ / ⏭ during a run: the run
    // carries on here, after the usual start countdown.
    LaunchedEffect(songKey) {
        if (SetlistAutoAdvance.consume(currentKey)) {
            snapshotFlow { listState.layoutInfo.totalItemsCount }.first { it > 0 }
            playAutoScroll()
        }
    }

    // This hymn's own run length, from the dock's −10s / +10s or the Aa sheet.
    val setDuration: (Int) -> Unit = { sec ->
        val updated = AutoScrollMath.clampDurationSec(sec)
        durationSec = updated
        container.write { container.settingsStore.setSongAutoScrollSec(bookId, number, updated) }
    }
    val adjustDuration: (Int) -> Unit = { deltaSec ->
        haptics.press()
        setDuration(durationSec + deltaSec)
    }
    val resetDuration: () -> Unit = {
        durationSec = settings.autoScrollDurationSec
        container.write { container.settingsStore.clearSongAutoScrollSec(bookId, number) }
    }

    val style = LocalAppStyle.current
    val icons = LocalAppIcons.current
    val variants = LocalUiVariants.current
    val readerLayout = variants.readerLayout

    // Per-layout visual tokens across all 10 Lyrics Page UI Designs
    val isCenteredReader = readerLayout == ReaderLayoutVariant.CENTERED || readerLayout == ReaderLayoutVariant.STAGE_PRO
    val isSplitCards = readerLayout == ReaderLayoutVariant.SPLIT_CARDS || readerLayout == ReaderLayoutVariant.APPLE_GLOW
    val isDropCap = readerLayout == ReaderLayoutVariant.EDITORIAL_DROP

    val isDarkBgOverride = settings.readerBackground == NIGHT_BACKGROUND
    // Light text on a dark page: Night, the dark layouts, or a dark theme.
    val lyricsOnDark = isDarkBgOverride || (
        readerBgOverride == null && readerLayout != ReaderLayoutVariant.MANUSCRIPT &&
            (readerLayout == ReaderLayoutVariant.SPOTIFY_FULL || readerLayout == ReaderLayoutVariant.STAGE_PRO || style.isDark)
        )
    val setlistName = allSetlists.firstOrNull { it.id == setlistId }?.name ?: stringResource(R.string.setlists_title)
    val readerCanvasModifier = if (readerBgOverride != null) {
        Modifier.background(readerBgOverride)
    } else when (readerLayout) {
        ReaderLayoutVariant.SPOTIFY_FULL -> Modifier.background(Brush.verticalGradient(SpotifyPageStops))
        ReaderLayoutVariant.STAGE_PRO -> Modifier.background(StagePage)
        ReaderLayoutVariant.MANUSCRIPT -> Modifier.background(ManuscriptPaper)
        ReaderLayoutVariant.APPLE_GLOW -> Modifier.background(
            Brush.verticalGradient(
                listOf(
                    MaterialTheme.colorScheme.primary.copy(alpha = appleGlowTopAlpha(style.isDark)),
                    Color.Transparent,
                    Color(0xFFA855F7).copy(alpha = if (style.isDark) 0.18f else 0.10f),
                ),
            ),
        )
        else -> Modifier.background(Color.Transparent)
    }

    val lyricTextColor = when {
        isDarkBgOverride -> ReaderPageColors.NightText
        readerBgOverride != null -> ReaderPageColors.TintText
        readerLayout == ReaderLayoutVariant.SPOTIFY_FULL || readerLayout == ReaderLayoutVariant.STAGE_PRO -> Color(0xFFF8FAFC)
        readerLayout == ReaderLayoutVariant.MANUSCRIPT -> Color(0xFF2B2118)
        else -> MaterialTheme.colorScheme.onSurface
    }
    val lyricAccentColor = when {
        // A light accent on the Night tint, a deep one on the pale tints.
        isDarkBgOverride -> ReaderPageColors.NightAccent
        readerBgOverride != null -> ReaderPageColors.TintAccent
        readerLayout == ReaderLayoutVariant.SPOTIFY_FULL -> Color(0xFF93C5FD)
        readerLayout == ReaderLayoutVariant.STAGE_PRO -> Color(0xFFFDE047)
        readerLayout == ReaderLayoutVariant.MANUSCRIPT -> Color(0xFF9A3412)
        else -> MaterialTheme.colorScheme.primary
    }
    val lyricMetaColor = when {
        isDarkBgOverride -> ReaderPageColors.NightMeta
        readerBgOverride != null -> ReaderPageColors.TintMeta
        readerLayout == ReaderLayoutVariant.SPOTIFY_FULL || readerLayout == ReaderLayoutVariant.STAGE_PRO -> Color(0xCCCBD5E1)
        readerLayout == ReaderLayoutVariant.MANUSCRIPT -> Color(0xFF6B5A47)
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    // What the verse badges sit on: the page (a split card's fill in the
    // split layouts), so their colours read on the page actually shown.
    val lyricPage = when {
        readerBgOverride != null -> readerBgOverride
        readerLayout == ReaderLayoutVariant.SPOTIFY_FULL -> SpotifyPageStops[1]
        readerLayout == ReaderLayoutVariant.STAGE_PRO -> StagePage
        readerLayout == ReaderLayoutVariant.MANUSCRIPT -> ManuscriptPaper
        else -> style.canvasBg
    }
    val splitCardFill = if (readerBgOverride != null) readerTintCardFill(readerBgOverride, lyricTextColor) else style.cardBg
    val verseBadgeBackdrop = if (isSplitCards) splitCardFill.compositeOver(lyricPage) else lyricPage
    val (verseBadgeFill, verseBadgeInk) = readerVerseBadgeColors(verseBadgeBackdrop, lyricAccentColor, lyricTextColor, lyricsOnDark)
    // The top of the page, under the top bar (the gradient pages start there).
    val topBarPage = readerTopBarPage(readerLayout, readerBgOverride, lyricPage, MaterialTheme.colorScheme.primary, style.isDark)
    // The theme's badge outline belongs on the theme's own page only.
    val verseBadgeBorder = style.badgeBorder.takeIf { lyricPage == style.canvasBg }
    // Elsewhere the Card header takes the setlist card's colours (D-164).
    val headerCardColors = if (lyricPage == style.canvasBg) null else PageCardColors(
        fill = if (lyricsOnDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.55f),
        border = if (lyricsOnDark) Color.White.copy(alpha = 0.16f) else style.cardBorder,
    )
    val lyricFontWeight = when (readerLayout) {
        ReaderLayoutVariant.SPOTIFY_FULL, ReaderLayoutVariant.STAGE_PRO -> FontWeight.Bold
        else -> FontWeight.Normal
    }

    val headerCardShape = styleCardShape(style, style.cardRadius)
    val chorusShape = styleCardShape(style, style.cardRadius)
    val verseBadgeShape = style.shapes.verseBadge()

    val lyricText = LyricTextStyle(
        textSize,
        lyricsLineHeight(com.kukilabu.ui.theme.ReaderLineHeights[settings.readerLineHeightStep]),
        lyricTextColor,
        lyricFontWeight,
    )
    val verseGapSp = lyricsSp(effectiveSizeSp * 1.15f)
    val verseGap = with(LocalDensity.current) { verseGapSp.toDp() }
    // Repeats of the chorus the reader has opened from their folded pill.
    var expandedChoruses by rememberSaveable(bookId, number) { mutableStateOf(emptyList<Int>()) }
    val chorusLook = when {
        readerBgOverride != null -> ChorusLook(
            shape = chorusShape,
            foldedShape = chorusShape,
            fillColor = readerTintChorusFill(lyricAccentColor, isDarkBgOverride),
            borderColor = Color.Transparent,
            borderWidth = 0.dp,
        )
        readerLayout == ReaderLayoutVariant.SPOTIFY_FULL || readerLayout == ReaderLayoutVariant.STAGE_PRO || readerLayout == ReaderLayoutVariant.MANUSCRIPT -> ChorusLook(
            shape = chorusShape,
            foldedShape = chorusShape,
            fillColor = when (readerLayout) {
                ReaderLayoutVariant.SPOTIFY_FULL -> Color.White.copy(alpha = 0.12f)
                ReaderLayoutVariant.STAGE_PRO -> Color(0xFF111827)
                else -> Color(0xFFF3E7CE)
            },
            borderColor = lyricAccentColor.copy(alpha = 0.40f),
            borderWidth = style.cardBorderWidth,
        )
        else -> ChorusLook(
            shape = chorusShape,
            foldedShape = chorusShape,
            fillColor = style.chorusBg,
            borderColor = style.chorusBorder,
            borderWidth = style.cardBorderWidth,
        )
    }
    val headerStyle = variants.lyricsHeaderStyle
    // The default layout's verse and chorus styles (Aa › Look, Customize › Lyrics).
    val verseStyle = variants.lyricsVerseStyle
    val chorusStyle = variants.lyricsChorusStyle
    val verseStart = verseTextStart(verseStyle, lyricText, e.text.verses.size)
    val displayTitle = remember(e.text.title) { TitleCase.display(e.text.title) }
    val numberGoToLabel = stringResource(R.string.reader_number_go_to, e.number)
    val openNumberPad: () -> Unit = { numberPadOpen = true }
    val showSetlistBanner = !focusMode && runState.current != null
    // The setlist run loads after the first frame, and leaving focus mode
    // brings the banner back. Keyed items keep the header in place when the
    // banner arrives above it, which hid the banner under the top bar; at the
    // top of the page, the banner is scrolled into view instead.
    val bannerWasShown = remember(listState) { booleanArrayOf(false) }
    SideEffect {
        if (showSetlistBanner && !bannerWasShown[0] &&
            listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
        ) {
            listState.requestScrollToItem(0)
        }
        bannerWasShown[0] = showSetlistBanner
    }
    // The bar turns into its pill once the title has scrolled under it.
    var titleBottomPx by remember(bookId, number) { mutableIntStateOf(Int.MAX_VALUE) }
    val headerIndex = if (showSetlistBanner) 1 else 0
    val barCollapsed by remember(listState, headerIndex) {
        derivedStateOf {
            val first = listState.firstVisibleItemIndex
            first > headerIndex || (first == headerIndex && listState.firstVisibleItemScrollOffset > titleBottomPx)
        }
    }
    // Rough reading progress for the pill's line: items vary in height, so
    // the visible ones stand in for the rest.
    val readProgress: () -> Float = remember(listState) {
        {
            val layout = listState.layoutInfo
            val visible = layout.visibleItemsInfo
            when {
                !listState.canScrollForward -> 1f
                visible.isEmpty() -> 0f
                else -> {
                    val avg = visible.sumOf { it.size }.toFloat() / visible.size
                    val scrolled = listState.firstVisibleItemIndex * avg + listState.firstVisibleItemScrollOffset
                    val total = avg * layout.totalItemsCount - layout.viewportSize.height
                    if (total <= 0f) 1f else (scrolled / total).coerceIn(0f, 1f)
                }
            }
        }
    }

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    var dockHeightPx by remember { mutableIntStateOf(0) }
    val dockHeight = with(LocalDensity.current) { dockHeightPx.toDp() }
    val dockMode = when {
        autoScrollRunning -> DockMode.RUNNING
        autoScrollActive -> DockMode.PAUSED
        else -> DockMode.IDLE
    }

    // The lyrics run edge to edge, under the status bar and the dock, and
    // fade out at both; the top bar and the dock float over them.
    Box(Modifier.fillMaxSize().then(readerCanvasModifier)) {
        Box(
            Modifier.fillMaxSize().testTag(READER_PAGE_TEST_TAG).pointerInput(bookId, number) {
                val edgeFraction = 0.2f
                val swipeThreshold = 96.dp.toPx()
                // Compose starts this block on the page's first touch and hands
                // that touch over as soon as the block suspends. Both detectors
                // start undispatched so they are already listening by then; a
                // plain launch began after it, and the first tap or swipe on a
                // freshly opened hymn did nothing.
                coroutineScope {
                    launch(start = CoroutineStart.UNDISPATCHED) {
                        detectTapGestures(
                            onDoubleTap = { focusMode = !focusMode },
                            onTap = { offset ->
                                // Any tap brings the faded focus Exit button back.
                                if (focusMode) focusExitWake++
                                when {
                                    // A touch while the page scrolls itself only pauses it.
                                    autoScrollRunning -> pauseAutoScroll()
                                    offset.x < size.width * edgeFraction -> goTo(-1)
                                    offset.x > size.width * (1 - edgeFraction) -> goTo(1)
                                }
                            },
                        )
                    }
                    launch(start = CoroutineStart.UNDISPATCHED) {
                        // With Remove animations on, the page holds still and a
                        // long enough drag turns it on release, as it always did.
                        var totalDrag = 0f
                        val velocity = VelocityTracker()
                        detectHorizontalDragGestures(
                            onDragStart = {
                                totalDrag = 0f
                                velocity.resetTracking()
                                pageSettle?.cancel()
                            },
                            onHorizontalDrag = { change, amount ->
                                if (!pageTurning) {
                                    change.consume()
                                    velocity.addPosition(change.uptimeMillis, change.position)
                                    totalDrag += amount
                                    if (!reduceMotion) {
                                        pageDragX = PageSwipe.follow(pageDragX, amount, canPrev, canNext, size.width.toFloat())
                                    }
                                }
                            },
                            onDragEnd = {
                                if (pageTurning) return@detectHorizontalDragGestures
                                if (reduceMotion) {
                                    when {
                                        totalDrag <= -swipeThreshold -> goTo(1)
                                        totalDrag >= swipeThreshold -> goTo(-1)
                                    }
                                } else {
                                    val turn = PageSwipe.settle(
                                        offset = pageDragX,
                                        velocity = velocity.calculateVelocity().x,
                                        canPrev = canPrev,
                                        canNext = canNext,
                                        width = size.width.toFloat(),
                                        flingSpeed = PageFlingSpeed.toPx(),
                                    )
                                    if (turn != 0) turnPage(turn, size.width.toFloat()) else settlePage(pageDragX)
                                }
                            },
                            onDragCancel = { if (!pageTurning) settlePage(pageDragX) },
                        )
                    }
                }
            },
        ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { translationX = pageDragX }
                        .lyricsFade(
                            statusTop = statusTop,
                            dockHeightPx = if (focusMode) null else dockHeightPx,
                            navBottom = navBottom,
                            autoScroll = dockMode != DockMode.IDLE,
                        )
                        .padding(horizontal = 16.dp),
                    // The floating top bar sits over the first 74 dp below the
                    // status bar; focus mode hides it, so the lyrics start near
                    // the top. The end stays clear of the dock (and of the
                    // caption above it while auto-scroll is on).
                    contentPadding = PaddingValues(
                        top = statusTop + if (focusMode) 8.dp else ReaderTopBarHeight,
                        bottom = when {
                            // Room for the focus Exit button below the last line.
                            focusMode -> navBottom + 80.dp
                            dockMode == DockMode.IDLE -> dockHeight + 40.dp
                            else -> dockHeight + 72.dp
                        },
                    ),
                ) {
                    // Every item is keyed: focus mode takes the setlist banner
                    // out above the lyrics, and with index keys the list then kept
                    // its index and jumped a verse ahead.
                    if (showSetlistBanner) item(key = "setlist_banner") {
                        SetlistBanner(
                            name = setlistName,
                            position = runState.position + 1,
                            total = runState.total,
                            accentColor = lyricAccentColor,
                            textColor = lyricTextColor,
                            dark = lyricsOnDark,
                            onExit = { onJumpToHymn(bookId, number) },
                            modifier = Modifier.padding(vertical = 4.dp),
                        )
                    }

                    // The header: number, book, title, tune and sol-fa.
                    item(key = "header") {
                        val tuneLabel = e.text.tune?.let { stringResource(R.string.reader_tune, it) }
                        val solfa = e.text.solfa
                        ReaderHeader(
                            headerStyle = headerStyle,
                            number = e.number,
                            bookTitle = bookTitle,
                            title = displayTitle,
                            meta = listOfNotNull(tuneLabel, e.text.meter, e.text.scripture).joinToString(" · "),
                            solfa = if (settings.showSolfa && !solfa.isNullOrBlank()) SolfaLine.display(solfa) else null,
                            textSizeSp = effectiveSizeSp,
                            centered = isCenteredReader,
                            textColor = lyricTextColor,
                            accentColor = lyricAccentColor,
                            metaColor = lyricMetaColor,
                            numberLabel = numberGoToLabel,
                            onNumberClick = openNumberPad,
                            onTitleBottom = { titleBottomPx = it },
                            showNumber = focusMode,
                            pageCard = headerCardColors,
                        )
                    }

                    // Verses, each followed by the chorus where the text repeats it.
                    itemsIndexed(e.text.verses, key = { index, _ -> "verse/$index" }) { index, stanza ->
                        val verseSection = sectionParts.indexOfFirst { it.verse == index + 1 }
                        val chorusLabel = chorusLabelText
                        val verseNumberLabel = stringResource(R.string.reader_verse, index + 1)

                        val verseWrapperMod = if (isSplitCards) {
                            Modifier
                                .fillMaxWidth()
                                .applyGlassOrStyleSurface(
                                    style = if (readerBgOverride != null) style.copy(surfaceKind = SurfaceKind.STANDARD) else style,
                                    shape = headerCardShape,
                                    fillColor = splitCardFill,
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
                            Modifier
                                .sectionHighlight(verseSection >= 0 && verseSheetFor == verseSection, lyricAccentColor)
                                .then(verseWrapperMod)
                                .sectionLongPress {
                                    if (verseSection >= 0) {
                                        haptics.longPress()
                                        verseSheetFor = verseSection
                                    }
                                }
                                .semantics {
                                    customActions = listOf(
                                        CustomAccessibilityAction(shareSectionLabel) {
                                            if (verseSection >= 0) verseSheetFor = verseSection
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
                                        modifier = Modifier.width(34.dp).clearAndSetSemantics { contentDescription = verseNumberLabel },
                                    )
                                    LyricLines(stanza, lyricText, chords = shownChords?.verses?.getOrNull(index), chordColor = lyricAccentColor, centered = false, modifier = Modifier.weight(1f))
                                }
                            } else if (readerLayout == ReaderLayoutVariant.CARDED) {
                                // The default layout: the verse in the chosen style.
                                StyledVerse(
                                    style = verseStyle,
                                    number = index + 1,
                                    lines = stanza,
                                    text = lyricText,
                                    accentColor = lyricAccentColor,
                                    metaColor = lyricMetaColor,
                                    pageColor = lyricPage,
                                    verseCount = e.text.verses.size,
                                    chords = shownChords?.verses?.getOrNull(index),
                                )
                            } else {
                                // Verse Number Badge (omitted in Minimal Zen for ultra-clean feel, shown in others)
                                if (readerLayout != ReaderLayoutVariant.MINIMAL_ZEN) {
                                    // Grows with the font size from 24 dp; colours from the page (D-93).
                                    Box(
                                        modifier = Modifier
                                            .sizeIn(minWidth = 24.dp, minHeight = 24.dp)
                                            .clearAndSetSemantics { contentDescription = verseNumberLabel }
                                            .clip(verseBadgeShape)
                                            .background(verseBadgeFill)
                                            .then(
                                                if (verseBadgeBorder != null) Modifier.border(1.dp, verseBadgeBorder, verseBadgeShape)
                                                else Modifier,
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = "${index + 1}",
                                            style = AppType.smallLabel.copy(fontFeatureSettings = "tnum"),
                                            fontFamily = style.styleType.numberFamily,
                                            color = verseBadgeInk,
                                            modifier = Modifier.padding(horizontal = 4.dp),
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                } else {
                                    Text(
                                        text = "${index + 1}.",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = lyricMetaColor,
                                        modifier = Modifier.clearAndSetSemantics { contentDescription = verseNumberLabel },
                                    )
                                    Spacer(Modifier.height(2.dp))
                                }
                                LyricLines(stanza, lyricText, chords = shownChords?.verses?.getOrNull(index), chordColor = lyricAccentColor, centered = isCenteredReader, modifier = Modifier.fillMaxWidth())
                            }
                            if (readerLayout == ReaderLayoutVariant.MANUSCRIPT) {
                                Spacer(Modifier.height(8.dp))
                                HorizontalDivider(thickness = 0.6.dp, color = lyricAccentColor.copy(alpha = 0.22f))
                            }
                        }

                        val chorus = e.text.chorus
                        if (chorus != null && (e.text.chorusAfterEachVerse || index == 0)) {
                            Spacer(Modifier.height(verseGap))
                            // The first chorus is shown in full; its repeats fold
                            // to a pill unless "Repeat chorus in full" is on.
                            val canFold = index > 0 && !settings.repeatChorusFull
                            val chorusModifier = Modifier
                                .sectionHighlight(chorusSection >= 0 && verseSheetFor == chorusSection, lyricAccentColor)
                                .sectionLongPress {
                                    if (chorusSection >= 0) {
                                        haptics.longPress()
                                        verseSheetFor = chorusSection
                                    }
                                }
                                .semantics {
                                    customActions = listOf(
                                        CustomAccessibilityAction(shareSectionLabel) {
                                            if (chorusSection >= 0) verseSheetFor = chorusSection
                                            true
                                        },
                                    )
                                }
                            val onFold: (() -> Unit)? = if (canFold) {
                                { expandedChoruses = expandedChoruses - index }
                            } else {
                                null
                            }
                            if (readerLayout == ReaderLayoutVariant.CARDED) {
                                if (canFold && index !in expandedChoruses) {
                                    StyledFoldedChorus(
                                        style = chorusStyle,
                                        label = chorusLabel,
                                        firstLine = chorus.firstOrNull().orEmpty(),
                                        text = lyricText,
                                        accentColor = lyricAccentColor,
                                        metaColor = lyricMetaColor,
                                        pageColor = lyricPage,
                                        verseTextStart = verseStart,
                                        pageCard = headerCardColors,
                                        onExpand = { expandedChoruses = expandedChoruses + index },
                                    )
                                } else {
                                    StyledChorus(
                                        style = chorusStyle,
                                        label = chorusLabel,
                                        lines = chorus,
                                        chords = shownChords?.chorus,
                                        text = lyricText,
                                        accentColor = lyricAccentColor,
                                        pageColor = lyricPage,
                                        verseTextStart = verseStart,
                                        pageCard = headerCardColors,
                                        onFold = onFold,
                                        modifier = chorusModifier,
                                    )
                                }
                            } else if (canFold && index !in expandedChoruses) {
                                FoldedChorus(
                                    label = chorusLabel,
                                    firstLine = chorus.firstOrNull().orEmpty(),
                                    accentColor = lyricAccentColor,
                                    metaColor = lyricMetaColor,
                                    look = chorusLook,
                                    onExpand = { expandedChoruses = expandedChoruses + index },
                                )
                            } else {
                                ChorusCard(
                                    label = chorusLabel,
                                    lines = chorus,
                                    chords = shownChords?.chorus,
                                    text = lyricText,
                                    accentColor = lyricAccentColor,
                                    centered = isCenteredReader,
                                    look = chorusLook,
                                    onFold = onFold,
                                    modifier = chorusModifier,
                                )
                            }
                        }
                        Spacer(Modifier.height(verseGap))
                    }

                    // The lyrics end with the last verse: no source line (D-56);
                    // the book and number are in the top bar, the sources in About.
                    // Keyed, so a test can jump straight to it.
                    item(key = READER_END_TEST_TAG) {
                        Spacer(
                            Modifier
                                .fillMaxWidth()
                                .height(16.dp)
                                .testTag(READER_END_TEST_TAG),
                        )
                    }

                    // In a setlist run: the next hymn, or the end of the list.
                    if (runState.current != null) item(key = "setlist_next") {
                        val cardFill = when {
                            lyricsOnDark -> Color.White.copy(alpha = 0.08f)
                            readerBgOverride != null -> Color.White.copy(alpha = 0.55f)
                            else -> style.cardBg
                        }
                        val cardBorder = if (lyricsOnDark) Color.White.copy(alpha = 0.16f) else style.cardBorder
                        val next = runState.next
                        if (next != null) {
                            val nextBook = books.firstOrNull { it.id == next.bookId }?.title ?: next.bookId
                            SetlistNextCard(
                                overline = stringResource(R.string.reader_next_in_setlist),
                                number = next.number,
                                title = nextSummary?.let { TitleCase.display(it.title) }.orEmpty(),
                                meta = stringResource(R.string.reader_setlist_position, nextBook, runState.position + 2, runState.total),
                                action = advanceInSec?.let { stringResource(R.string.reader_setlist_next_in, it) }
                                    ?: stringResource(R.string.reader_setlist_next),
                                showChevron = true,
                                accentColor = lyricAccentColor,
                                textColor = lyricTextColor,
                                metaColor = lyricMetaColor,
                                fillColor = cardFill,
                                borderColor = cardBorder,
                                onAction = { if (advanceInSec != null) advanceToNext() else goTo(1) },
                            )
                        } else {
                            SetlistNextCard(
                                overline = null,
                                number = null,
                                title = stringResource(R.string.reader_setlist_finished),
                                meta = stringResource(
                                    R.string.reader_setlist_finished_meta,
                                    setlistName,
                                    pluralStringResource(R.plurals.setlist_hymn_count, runState.total, runState.total),
                                ),
                                action = stringResource(R.string.reader_setlist_done),
                                showChevron = false,
                                accentColor = lyricAccentColor,
                                textColor = lyricTextColor,
                                metaColor = lyricMetaColor,
                                fillColor = cardFill,
                                borderColor = cardBorder,
                                onAction = onBack,
                            )
                        }
                        Spacer(Modifier.height(24.dp))
                    }
                }

                // The neighbouring hymn beside the page while it is dragged:
                // its header and first verses where its own page will put them.
                // Only a picture — TalkBack and taps never reach it.
                val peekSide by remember(bookId, number) { derivedStateOf { sign(pageDragX).toInt() } }
                val peek = when (peekSide) {
                    -1 -> neighbourEntries.second
                    1 -> neighbourEntries.first
                    else -> null
                }
                if (peek != null) {
                    Column(
                        Modifier
                            .fillMaxSize()
                            .graphicsLayer { translationX = pageDragX - peekSide * (size.width + pageGapPx) }
                            .clearAndSetSemantics {}
                            .lyricsFade(
                                statusTop = statusTop,
                                dockHeightPx = if (focusMode) null else dockHeightPx,
                                navBottom = navBottom,
                                autoScroll = dockMode != DockMode.IDLE,
                            )
                            .padding(horizontal = 16.dp)
                            .verticalScroll(rememberScrollState(), enabled = false)
                            .padding(top = statusTop + if (focusMode) 8.dp else ReaderTopBarHeight),
                    ) {
                        if (showSetlistBanner) {
                            SetlistBanner(
                                name = setlistName,
                                position = runState.position + 1 - peekSide,
                                total = runState.total,
                                accentColor = lyricAccentColor,
                                textColor = lyricTextColor,
                                dark = lyricsOnDark,
                                onExit = {},
                                modifier = Modifier.padding(vertical = 4.dp),
                            )
                        }
                        val peekText = peek.text
                        ReaderHeader(
                            headerStyle = headerStyle,
                            number = peek.number,
                            bookTitle = books.firstOrNull { it.id == peek.bookId }?.title,
                            title = remember(peekText.title) { TitleCase.display(peekText.title) },
                            meta = listOfNotNull(
                                peekText.tune?.let { stringResource(R.string.reader_tune, it) },
                                peekText.meter,
                                peekText.scripture,
                            ).joinToString(" · "),
                            solfa = peekText.solfa?.takeIf { settings.showSolfa && it.isNotBlank() }?.let { SolfaLine.display(it) },
                            textSizeSp = effectiveSizeSp,
                            centered = isCenteredReader,
                            textColor = lyricTextColor,
                            accentColor = lyricAccentColor,
                            metaColor = lyricMetaColor,
                            numberLabel = "",
                            onNumberClick = {},
                            onTitleBottom = {},
                            showNumber = focusMode,
                            pageCard = headerCardColors,
                        )
                        val peekVerseStart = verseTextStart(verseStyle, lyricText, peekText.verses.size)
                        peekText.verses.take(PEEK_VERSES).forEachIndexed { index, stanza ->
                            if (readerLayout == ReaderLayoutVariant.CARDED) {
                                StyledVerse(
                                    style = verseStyle,
                                    number = index + 1,
                                    lines = stanza,
                                    text = lyricText,
                                    accentColor = lyricAccentColor,
                                    metaColor = lyricMetaColor,
                                    pageColor = lyricPage,
                                    verseCount = peekText.verses.size,
                                    modifier = Modifier.padding(horizontal = 4.dp),
                                )
                            } else {
                                LyricLines(
                                    stanza,
                                    lyricText,
                                    centered = isCenteredReader,
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                                )
                            }
                            val chorus = peekText.chorus
                            if (index == 0 && chorus != null && readerLayout == ReaderLayoutVariant.CARDED) {
                                Spacer(Modifier.height(verseGap))
                                StyledChorus(
                                    style = chorusStyle,
                                    label = chorusLabelText,
                                    lines = chorus,
                                    text = lyricText,
                                    accentColor = lyricAccentColor,
                                    pageColor = lyricPage,
                                    verseTextStart = peekVerseStart,
                                    pageCard = headerCardColors,
                                    onFold = null,
                                )
                            } else if (index == 0 && chorus != null) {
                                Spacer(Modifier.height(verseGap))
                                ChorusCard(
                                    label = chorusLabelText,
                                    lines = chorus,
                                    text = lyricText,
                                    accentColor = lyricAccentColor,
                                    centered = isCenteredReader,
                                    look = chorusLook,
                                    onFold = null,
                                )
                            }
                            Spacer(Modifier.height(verseGap))
                        }
                    }
                }
            }
            if (!focusMode && !autoScrollRunning) {
                ReaderTopBar(
                    headerStyle = headerStyle,
                    numberStyle = variants.lyricsNumberStyle,
                    number = e.number,
                    title = displayTitle,
                    collapsed = barCollapsed,
                    progress = readProgress,
                    // Paused, the dock's own line shows how far the run got.
                    showProgress = !autoScrollActive,
                    accentColor = lyricAccentColor,
                    textColor = lyricTextColor,
                    pageColor = topBarPage,
                    onBack = onBack,
                    onNumberClick = openNumberPad,
                    onOpenReading = { readingSheetOpen = true },
                    onOpenMore = { moreSheetOpen = true },
                    modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding(),
                )
            }
            if (focusMode) {
                // Bottom right, clear of the sol-fa chip; it fades after 3 s
                // and any tap on the page brings it back.
                val exitAlpha by animateFloatAsState(if (focusExitDim) 0.4f else 0.8f, label = "focusExit")
                StyledCircleIconButton(
                    icon = icons.fullscreenExit,
                    contentDescription = stringResource(R.string.reader_focus_exit),
                    onClick = { focusMode = false },
                    size = 44.dp,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .navigationBarsPadding()
                        .padding(16.dp)
                        .alpha(exitAlpha),
                )
            }

        if (!focusMode) {
            val remainingSec by remember(readProgress, durationSec) {
                derivedStateOf { AutoScrollMath.remainingSec(durationSec, readProgress()) }
            }
            ReaderDock(
                mode = dockMode,
                dockStyle = variants.lyricsPlayerDockStyle,
                playButtonStyle = variants.playButtonStyle,
                navButtonStyle = variants.navButtonStyle,
                autoScrollButtons = variants.autoScrollButtons,
                isFavourite = fav,
                prevNumber = neighbours.first?.number,
                nextNumber = neighbours.second?.number,
                durationSec = durationSec,
                remainingSec = remainingSec,
                countdownSec = countdownSec,
                progress = readProgress,
                onToggleFavourite = toggleFavourite,
                onPrev = { goTo(-1) },
                onNext = { goTo(1) },
                onPlay = playAutoScroll,
                onPause = pauseAutoScroll,
                onStop = stopAutoScroll,
                // − shortens the run (scrolls faster), + lengthens it (slower).
                onFaster = { adjustDuration(-AutoScrollMath.DURATION_STEP_SEC) },
                onSlower = { adjustDuration(AutoScrollMath.DURATION_STEP_SEC) },
                onEnterFocus = { focusMode = true },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .onSizeChanged { dockHeightPx = it.height }
                    // Taps on the dock's empty parts must not reach the lyrics
                    // below (an edge tap there turns the page).
                    .pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent() } },
            )
        }
        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = if (focusMode) navBottom else dockHeight)
                .padding(horizontal = 16.dp, vertical = 6.dp),
        ) { data ->
            Snackbar(
                snackbarData = data,
                shape = RoundedCornerShape(18.dp),
                containerColor = Color(0xF00E1B4D),
                contentColor = Color.White,
                actionColor = Color(0xFF9DBBFF),
            )
        }
    }

    if (collectionPickerOpen) {
        val allCollections by vm.collections.collectAsStateWithLifecycle()
        val inCollections by vm.inCollections.collectAsStateWithLifecycle()
        AddToCollectionSheet(
            collections = allCollections,
            memberOf = inCollections,
            onToggle = { collection, on -> vm.setInCollection(collection.id, on) },
            onCreate = { name ->
                vm.createCollectionAndAdd(name)
                showMessage(resources.getString(R.string.reader_added_to_setlist, name))
            },
            onDismiss = { collectionPickerOpen = false },
        )
    }

    if (setlistPickerOpen) {
        val inSetlists by vm.inSetlists.collectAsStateWithLifecycle()
        AddToSetlistSheet(
            setlists = allSetlists,
            memberOf = inSetlists,
            onAdd = { setlist ->
                vm.addToSetlist(setlist.id)
                showMessage(resources.getString(R.string.reader_added_to_setlist, setlist.name))
            },
            onCreate = { name ->
                vm.createSetlistAndAdd(name)
                showMessage(resources.getString(R.string.reader_added_to_setlist, name))
            },
            onDismiss = { setlistPickerOpen = false },
        )
    }

    verseSheetFor?.let { index ->
        val section = lyricSections.getOrNull(index)
        if (section != null) {
            VerseSheet(
                section = section,
                onLyricCard = { lyricCardFor = index },
                onShareText = { shareText(sectionText(section)) },
                onCopy = { copyText(sectionText(section)) },
                onDismiss = { verseSheetFor = null },
            )
        }
    }

    lyricCardFor?.let { index ->
        val cardFailedLabel = stringResource(R.string.reader_card_failed)
        val cardSolfa = e.text.solfa?.takeIf { it.isNotBlank() }?.let(SolfaLine::display)
        val repeatBadge = stringResource(R.string.reader_repeat_badge)
        LyricCardSheet(
            number = e.number,
            title = displayTitle,
            bookTitle = bookTitle,
            solfa = cardSolfa,
            sections = lyricSections,
            initialSection = index,
            initialStyle = LyricCardLayout.storedStyle(settings.lyricCardStyle),
            initialAspect = LyricCardLayout.storedAspect(settings.lyricCardAspect),
            onShare = { section, cardStyle, cardAspect ->
                // Only a shared card sets the next card's colour and size (D-48).
                container.write { container.settingsStore.setLyricCardChoice(cardStyle.name, cardAspect.name) }
                scope.launch {
                    // A full disk or too little memory for the bitmap ends in a
                    // message, not a crash.
                    val file = try {
                        withContext(Dispatchers.IO) {
                            LyricCardRenderer.renderToCacheFile(
                                context = context,
                                lyricLines = section.lines.joinToString("\n"),
                                hymnTitle = displayTitle,
                                subtitle = LyricCardLayout.subtitle(bookTitle, section.label),
                                solfa = cardSolfa,
                                style = cardStyle,
                                aspect = cardAspect,
                                repeatBadge = repeatBadge,
                                hymnNumber = e.number,
                            )
                        }
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        null
                    } catch (_: OutOfMemoryError) {
                        null
                    }
                    if (file != null) LyricCardRenderer.launchShareIntent(context, file) else showMessage(cardFailedLabel)
                }
            },
            onDismiss = { lyricCardFor = null },
        )
    }

    if (readingSheetOpen) {
        ReadingSheet(
            settings = settings,
            headerStyle = headerStyle,
            verseStyle = verseStyle,
            chorusStyle = chorusStyle,
            showVerseChorusStyles = readerLayout == ReaderLayoutVariant.CARDED,
            onTextSize = { sp -> container.write { container.settingsStore.setCustomTextSizeSp(sp) } },
            onLineStep = { step -> container.write { container.settingsStore.setLineHeightStep(step) } },
            onHeaderStyle = { chosen ->
                container.write { container.settingsStore.updateVariantOverrides { it.copy(lyricsHeaderStyle = chosen) } }
            },
            onVerseStyle = { chosen ->
                container.write { container.settingsStore.updateVariantOverrides { it.copy(lyricsVerseStyle = chosen) } }
            },
            onChorusStyle = { chosen ->
                container.write { container.settingsStore.updateVariantOverrides { it.copy(lyricsChorusStyle = chosen) } }
            },
            // Only the theme changes: the reader's customizations stay (D-177).
            onTheme = { theme -> container.write { container.settingsStore.selectReaderTheme(theme) } },
            onBackground = { index -> container.write { container.settingsStore.setReaderBackground(index) } },
            onShowSolfa = { on -> container.write { container.settingsStore.setShowSolfa(on) } },
            chordKey = chordKeyShown,
            hasChords = chordHymn != null,
            onShowChords = { on -> container.write { container.settingsStore.setShowChords(on) } },
            // The editor saves as it goes, so it asks before replacing chords that no longer fit (D-201).
            onEditChords = { if (ownOutOfDate) chordsOutOfDateAsk = true else chordEditorOpen = true },
            onRepeatChorus = { on -> container.write { container.settingsStore.setRepeatChorusFull(on) } },
            durationSec = durationSec,
            onDuration = setDuration,
            onResetDuration = resetDuration,
            onDelay = { sec -> container.write { container.settingsStore.setAutoScrollDelaySec(sec) } },
            onDismiss = { readingSheetOpen = false },
        )
    }

    if (chordsOutOfDateAsk) {
        ChordsOutOfDateDialog(
            onShareOld = {
                // As saved: they no longer fit, so they go out without being read against the words.
                val title = "${e.number}. $displayTitle"
                val sheet = ownSheet
                if (sheet == null || !ChordFiles.share(context, ChordSheet.fileName(e.number, displayTitle), "{title: $title}\n$sheet")) {
                    showMessage(shareFailedLabel)
                }
            },
            onReplace = {
                chordsOutOfDateAsk = false
                chordEditorOpen = true
            },
            onDismiss = { chordsOutOfDateAsk = false },
        )
    }

    if (chordEditorOpen) {
        val entryKey = EntryKey(bookId, number)
        ChordEditor(
            initial = remember(e) {
                ownSheet?.let { ChordSheet.read(it, e.text.verses, e.text.chorus) }?.chords
                    ?: bookChords ?: ChordSheet.blank(e.text.verses, e.text.chorus)
            },
            // No key known: the chord sheet starts at Major / Minor.
            initialKey = remember(e) {
                ownChords?.key ?: e.text.key?.takeIf(ChordPro::isKey) ?: ChordSheet.keyFromSolfa(e.text.solfa)
            },
            hasOwnChords = ownSheet != null,
            bookHasChords = bookChords != null,
            text = lyricText,
            chordColor = lyricAccentColor,
            onChange = { chordKey, chords ->
                container.write {
                    if (ChordSheet.hasChords(chords)) {
                        container.repository.saveUserChords(entryKey, ChordSheet.write(chordKey, chords))
                    } else {
                        container.repository.removeUserChords(entryKey)
                    }
                }
            },
            onDeleteAll = {
                chordEditorOpen = false
                // The book's own chords, if any, show again; sync carries the removal.
                container.write { container.repository.removeUserChords(entryKey) }
                showMessage(chordsDeletedLabel)
            },
            onDone = {
                chordEditorOpen = false
                // Chords just written should show; turning them off stays a choice in Aa.
                if (!settings.showChords) container.write { container.settingsStore.setShowChords(true) }
            },
        )
    }

    if (moreSheetOpen) {
        MoreSheet(
            number = e.number,
            title = displayTitle,
            bookTitle = bookTitle,
            onAddToSetlist = { setlistPickerOpen = true },
            onAddToCollection = { collectionPickerOpen = true },
            onLyricCard = { lyricCardFor = 0 },
            onShare = { shareText(hymnShareText) },
            onCopy = { copyText(fullLyricsText) },
            onDismiss = { moreSheetOpen = false },
            onShareChords = chordHymn?.let { chords ->
                {
                    val title = "${e.number}. $displayTitle"
                    val shared = ChordFiles.share(context, ChordSheet.fileName(e.number, displayTitle), ChordSheet.write(chordKeyShown, chords, title))
                    if (!shared) showMessage(shareFailedLabel)
                }
            },
            // Any file: chord sheets come as .cho, .txt or with no type at all.
            onImportChords = { chordFilePicker.launch(arrayOf("text/*", "application/octet-stream", "*/*")) },
        )
    }

    if (numberPadOpen) {
        // Every book, opening on this one: another book's hymn is a chip
        // (or a swipe) away. Until the book list loads, just this book.
        val padBook = book ?: BookInfo(bookId, bookTitle ?: bookId, null, "", 0)
        NumberPadSheet(
            books = books.takeIf { list -> list.any { it.id == bookId } } ?: listOf(padBook),
            initialBookId = bookId,
            hymnsInBook = { id -> container.repository.hymnsInBook(id) },
            onDismiss = { numberPadOpen = false },
            onOpen = { pickedBook, picked ->
                numberPadOpen = false
                if (pickedBook != bookId || picked != number) {
                    autoScrollRunning = false
                    autoScrollActive = false
                    countdownSec = 0
                    onJumpToHymn(pickedBook, picked)
                }
            },
        )
    }
}

/** Loading, not-found and failed states, each with a way back except plain loading. */
@Composable
private fun ReaderUnavailable(load: ReaderLoad, bookId: String, number: Int, onBack: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(24.dp),
    ) {
        // Opening a hymn takes a few milliseconds: "Loading…" shows only
        // when it takes longer, so it does not flash as the page slides in.
        var loadingShown by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) {
            delay(LOADING_SHOWN_AFTER_MS)
            loadingShown = true
        }
        if (load == ReaderLoad.Loading && !loadingShown) return@Column
        val message = when (load) {
            is ReaderLoad.Failed -> stringResource(R.string.reader_load_failed, load.message)
            ReaderLoad.NotFound -> stringResource(R.string.reader_not_found, bookId, number)
            else -> stringResource(R.string.reader_loading)
        }
        Text(message, color = MaterialTheme.colorScheme.onBackground)
        if (load is ReaderLoad.NotFound || load is ReaderLoad.Failed) {
            Spacer(Modifier.height(16.dp))
            Button(onClick = onBack) { Text(stringResource(R.string.reader_back)) }
        }
    }
}
