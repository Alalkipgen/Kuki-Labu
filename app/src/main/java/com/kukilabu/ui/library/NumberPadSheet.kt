package com.kukilabu.ui.library

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kukilabu.app.R
import com.kukilabu.domain.TitleCase
import com.kukilabu.domain.model.BookInfo
import com.kukilabu.domain.model.HymnSummary
import com.kukilabu.ui.components.StyledSegmentedTrack
import com.kukilabu.ui.components.rememberAppHaptics
import com.kukilabu.ui.components.rememberReduceMotion
import com.kukilabu.ui.components.styleSheetColor
import com.kukilabu.ui.theme.AppStyleSpec
import com.kukilabu.ui.theme.LocalAppStyle
import com.kukilabu.ui.components.DesignSample
import com.kukilabu.ui.settings.SheetButton
import com.kukilabu.ui.theme.PanelPosition
import com.kukilabu.ui.theme.SurfaceKind
import com.kukilabu.ui.theme.panelSegment
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import com.kukilabu.ui.components.SampleCentredTitleRow
import com.kukilabu.ui.components.SampleCloseButton

const val NUMPAD_TEST_TAG = "numpad"
const val NUMPAD_PREVIEW_TEST_TAG = "numpad_preview"
const val NUMPAD_OPEN_TEST_TAG = "numpad_open"
const val NUMPAD_BACKSPACE_TEST_TAG = "numpad_backspace"
fun numpadKeyTestTag(digit: Int) = "numpad_key_$digit"

/**
 * The Go to hymn number sheet, opened by the Library's round "#" button
 * and by the hymn number on the lyrics page (docs/DECISIONS.md): pick a
 * book — a chip, or a swipe left or right across the sheet — tap the
 * number, see the title before opening, so a misheard number is caught
 * before the reader opens; a number the book doesn't have says so and
 * Open stays disabled. The typed number stays when the book changes.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NumberPadSheet(
    books: List<BookInfo>,
    initialBookId: String,
    hymnsInBook: (String) -> Flow<List<HymnSummary>>,
    onDismiss: () -> Unit,
    onOpen: (bookId: String, number: Int) -> Unit,
) {
    val style = LocalAppStyle.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var bookId by rememberSaveable { mutableStateOf(initialBookId) }
    var input by rememberSaveable { mutableStateOf("") }
    val book = books.firstOrNull { it.id == bookId } ?: books.first()
    val hymns by remember(book.id) { hymnsInBook(book.id) }.collectAsState(initial = null)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = numberPadSheetColor(style),
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 18.dp, end = 18.dp, bottom = 22.dp),
        ) {
            if (DesignSample.centredTitles) SampleCentredTitleRow(
                title = "Hymn number",
                fontSize = 26.sp,
                closeDescription = stringResource(R.string.jump_close),
                onClose = onDismiss,
            ) else Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.jump_number_title),
                    fontSize = if (DesignSample.sharedSheets) 26.sp else 21.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                SampleCloseButton(stringResource(R.string.jump_close), onDismiss)
            }
            Spacer(Modifier.height(12.dp))
            NumberPadContent(
                books = books,
                book = book,
                onSelectBook = { bookId = it.id },
                hymns = hymns,
                input = input,
                onInput = { input = it },
                onOpen = onOpen,
            )
        }
    }
}

internal fun numberPadSheetColor(style: AppStyleSpec): Color = styleSheetColor(style)

/**
 * Book chips, the typed number, its title, the keypad, Open. With more
 * than one book a horizontal swipe anywhere on it steps to the next or
 * previous book, like tapping the neighbouring chip; the number and its
 * title lean with the finger. [hymns] is null while loading.
 */
@Composable
internal fun NumberPadContent(
    books: List<BookInfo>,
    book: BookInfo,
    onSelectBook: (BookInfo) -> Unit,
    hymns: List<HymnSummary>?,
    input: String,
    onInput: (String) -> Unit,
    onOpen: (bookId: String, number: Int) -> Unit,
) {
    val style = LocalAppStyle.current
    val byNumber = remember(hymns) { hymns?.associateBy { it.number } ?: emptyMap() }
    val maxDigits = maxOf(3, (byNumber.keys.maxOrNull() ?: 0).toString().length)
    val number = input.toIntOrNull()
    val match = number?.let { byNumber[it] }
    val loaded = hymns != null
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    // Smaller phones get a shorter keypad so the whole sheet fits.
    val windowHeight = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }
    val keyHeight = if (windowHeight < 700.dp) 48.dp else 54.dp
    // How far the finger has dragged, for the lean; it springs back on release.
    var dragPx by remember { mutableFloatStateOf(0f) }
    val swipe = rememberBookSwipe(books, book, onSelectBook) { dragPx = it }

    Column(Modifier.fillMaxWidth().then(swipe).testTag(NUMPAD_TEST_TAG)) {
        if (books.size > 1) {
            StyledSegmentedTrack(
                options = books,
                selected = book,
                labelOf = { it.title },
                onSelect = onSelectBook,
                small = true,
            )
        }

        // The typed number; a faded 0 until the first digit.
        Text(
            text = input.ifEmpty { "0" },
            fontSize = 42.sp,
            lineHeight = 48.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
            fontFamily = if (style.badgeMonospace) FontFamily.Monospace else null,
            color = if (input.isEmpty()) muted.copy(alpha = 0.45f) else MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer { translationX = dragPx }
                .padding(top = 12.dp, bottom = 2.dp),
        )

        // What the number opens, before it opens.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .graphicsLayer { translationX = dragPx }
                .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }
                .testTag(NUMPAD_PREVIEW_TEST_TAG),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            when {
                number == null -> Text(
                    text = stringResource(R.string.jump_hint),
                    fontSize = 14.sp,
                    color = muted,
                    textAlign = TextAlign.Center,
                )
                match != null -> {
                    Text(
                        text = remember(match.title) { TitleCase.display(match.title) },
                        fontSize = 16.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(R.string.jump_preview_meta, book.title, match.number),
                        fontSize = 14.sp,
                        color = muted,
                        textAlign = TextAlign.Center,
                    )
                }
                loaded -> Text(
                    text = stringResource(R.string.jump_no_hymn, number),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                )
            }
        }
        Spacer(Modifier.height(12.dp))

        // 3 × 4 keypad: 1–9, then a blank · 0 · delete.
        val keyShape = keyShape(style.surfaceKind, 18.dp)
        fun type(d: Int) {
            if (input.isEmpty() && d == 0) return
            if (input.length < maxDigits) onInput(input + d)
        }
        listOf(listOf(1, 2, 3), listOf(4, 5, 6), listOf(7, 8, 9)).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { d ->
                    DigitKey(d, keyHeight, keyShape, Modifier.weight(1f)) { type(d) }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Spacer(Modifier.weight(1f))
            DigitKey(0, keyHeight, keyShape, Modifier.weight(1f)) { type(0) }
            PadKey(
                height = keyHeight,
                shape = keyShape,
                onClick = { onInput(input.dropLast(1)) },
                onLongClick = { onInput("") },
                modifier = Modifier.weight(1f).testTag(NUMPAD_BACKSPACE_TEST_TAG),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Backspace,
                    contentDescription = stringResource(R.string.jump_backspace),
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(26.dp),
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        OpenButton(
            enabled = match != null,
            onClick = { match?.let { onOpen(book.id, it.number) } },
        )
    }
}

/**
 * The sheet's book swipe: past [SWIPE_STEP] (or a quick fling) a drag
 * to the left picks the next book in [books], to the right the previous
 * one (mirrored right-to-left); at either end nothing happens. [onLean]
 * gets a damped drag offset while the finger is down and eases it back
 * to 0 after — always 0 with Remove animations on. A key under a drag
 * is not pressed: the drag consumes the pointer, which cancels the tap.
 */
@Composable
private fun rememberBookSwipe(
    books: List<BookInfo>,
    book: BookInfo,
    onSelectBook: (BookInfo) -> Unit,
    onLean: (Float) -> Unit,
): Modifier {
    if (books.size < 2) return Modifier
    val haptics = rememberAppHaptics()
    val reduceMotion = rememberReduceMotion()
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val scope = rememberCoroutineScope()
    val currentBooks by rememberUpdatedState(books)
    val currentBook by rememberUpdatedState(book)
    val currentOnSelect by rememberUpdatedState(onSelectBook)
    val currentOnLean by rememberUpdatedState(onLean)
    return Modifier.pointerInput(rtl, reduceMotion) {
        val step = SWIPE_STEP.toPx()
        val fling = SWIPE_FLING.toPx()
        var total = 0f
        val velocity = VelocityTracker()
        fun settle() {
            val from = if (reduceMotion) 0f else total * LEAN
            total = 0f
            scope.launch { animate(from, 0f, animationSpec = tween(180)) { v, _ -> currentOnLean(v) } }
        }
        detectHorizontalDragGestures(
            onDragStart = {
                total = 0f
                velocity.resetTracking()
            },
            onDragEnd = {
                val speed = velocity.calculateVelocity().x
                val toward = when {
                    total <= -step || (total < 0f && speed <= -fling) -> 1
                    total >= step || (total > 0f && speed >= fling) -> -1
                    else -> 0
                }.let { if (rtl) -it else it }
                val index = currentBooks.indexOfFirst { it.id == currentBook.id } + toward
                if (toward != 0 && index in currentBooks.indices) {
                    haptics.segment()
                    currentOnSelect(currentBooks[index])
                }
                settle()
            },
            onDragCancel = { settle() },
            onHorizontalDrag = { change, dx ->
                change.consume()
                velocity.addPosition(change.uptimeMillis, change.position)
                total += dx
                if (!reduceMotion) currentOnLean(total * LEAN)
            },
        )
    }
}

/** A drag this long switches book on release; a shorter one needs a fling. */
private val SWIPE_STEP = 56.dp
private val SWIPE_FLING = 600.dp // per second

/** How much of the drag the number and title follow. */
private const val LEAN = 0.3f

@Composable
private fun DigitKey(digit: Int, height: Dp, shape: Shape, modifier: Modifier, onClick: () -> Unit) {
    PadKey(
        height = height,
        shape = shape,
        onClick = onClick,
        modifier = modifier.testTag(numpadKeyTestTag(digit)),
    ) {
        Text(
            text = digit.toString(),
            fontSize = 23.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun PadKey(
    height: Dp,
    shape: Shape,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val style = LocalAppStyle.current
    val haptics = rememberAppHaptics()
    Box(
        modifier = modifier
            .height(height)
            .panelSegment(style, PanelPosition.ONLY, keyRadius(style.surfaceKind, 18.dp))
            .clip(shape)
            // A light tick per key; the long press (⌫ clears) gives its own,
            // through Settings › Haptic feedback rather than the framework's.
            .combinedClickable(
                role = Role.Button,
                onClick = {
                    haptics.key()
                    onClick()
                },
                onLongClick = onLongClick?.let { longClick ->
                    {
                        haptics.longPress()
                        longClick()
                    }
                },
                hapticFeedbackEnabled = false,
            ),
        contentAlignment = Alignment.Center,
    ) { content() }
}

/** The full-width Open pill under the keypad; grey until the number is a hymn. */
@Composable
private fun OpenButton(enabled: Boolean, onClick: () -> Unit) {
    if (DesignSample.sharedSheets) {
        SheetButton(
            text = stringResource(R.string.jump_open),
            filled = true,
            enabled = enabled,
            onClick = onClick,
            modifier = Modifier.fillMaxWidth().testTag(NUMPAD_OPEN_TEST_TAG),
        )
        return
    }
    val style = LocalAppStyle.current
    val shape = keyShape(style.surfaceKind, 24.dp)
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val haptics = rememberAppHaptics()
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(if (enabled) style.pillActiveBg else muted.copy(alpha = 0.22f))
            .combinedClickable(
                enabled = enabled,
                role = Role.Button,
                onClick = {
                    haptics.press()
                    onClick()
                },
            )
            .testTag(NUMPAD_OPEN_TEST_TAG)
            .padding(horizontal = 22.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(R.string.jump_open),
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = if (enabled) style.pillActiveText else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f),
            maxLines = 1,
        )
    }
}

private fun keyRadius(kind: SurfaceKind, round: Dp) = when (kind) {
    SurfaceKind.SWISS_GRID -> 6.dp
    SurfaceKind.BRUTAL -> 10.dp
    SurfaceKind.CYBER_CUT -> 10.dp
    else -> round
}

private fun keyShape(kind: SurfaceKind, round: Dp): Shape = when (kind) {
    SurfaceKind.CYBER_CUT -> CutCornerShape(10.dp)
    else -> RoundedCornerShape(keyRadius(kind, round))
}
