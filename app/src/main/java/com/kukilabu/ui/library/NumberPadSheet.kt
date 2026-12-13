package com.kukilabu.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kukilabu.app.R
import com.kukilabu.domain.TitleCase
import com.kukilabu.domain.model.BookInfo
import com.kukilabu.domain.model.HymnSummary
import com.kukilabu.ui.components.StyledCircleIconButton
import com.kukilabu.ui.components.StyledSegmentedTrack
import com.kukilabu.ui.theme.LocalAppIcons
import com.kukilabu.ui.theme.LocalAppStyle
import com.kukilabu.ui.theme.PanelPosition
import com.kukilabu.ui.theme.SurfaceKind
import com.kukilabu.ui.theme.panelSegment
import kotlinx.coroutines.flow.Flow

const val NUMPAD_PREVIEW_TEST_TAG = "numpad_preview"
const val NUMPAD_OPEN_TEST_TAG = "numpad_open"
const val NUMPAD_BACKSPACE_TEST_TAG = "numpad_backspace"
fun numpadKeyTestTag(digit: Int) = "numpad_key_$digit"

/**
 * The "# Number" keypad (D-40): pick a book, tap the number, see the
 * title before opening, so a misheard number is caught before the
 * reader opens. A number the book doesn't have says so and Open stays
 * disabled.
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
        NumberPadContent(
            books = books,
            book = book,
            onSelectBook = { bookId = it.id },
            hymns = hymns,
            input = input,
            onInput = { input = it },
            onDismiss = onDismiss,
            onOpen = onOpen,
        )
    }
}

internal fun numberPadSheetColor(style: com.kukilabu.ui.theme.AppStyleSpec): Color = when {
    style.surfaceKind == SurfaceKind.GLASS && style.isDark -> Color(0xF20D1B35)
    style.surfaceKind == SurfaceKind.GLASS -> Color(0xF7F4F7FF)
    else -> style.colors.surfaceContainerHigh
}

/** The keypad sheet's content; [hymns] is null while the book is loading. */
@Composable
internal fun NumberPadContent(
    books: List<BookInfo>,
    book: BookInfo,
    onSelectBook: (BookInfo) -> Unit,
    hymns: List<HymnSummary>?,
    input: String,
    onInput: (String) -> Unit,
    onDismiss: () -> Unit,
    onOpen: (bookId: String, number: Int) -> Unit,
) {
    val style = LocalAppStyle.current
    val byNumber = remember(hymns) { hymns?.associateBy { it.number } ?: emptyMap() }
    val maxDigits = maxOf(3, (byNumber.keys.maxOrNull() ?: 0).toString().length)
    val number = input.toIntOrNull()
    val match = number?.let { byNumber[it] }
    val loaded = hymns != null
    // Smaller phones get a shorter keypad so the whole sheet fits.
    val windowHeight = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }
    val short = windowHeight < 700.dp
    val keyHeight = if (short) 52.dp else 62.dp
    val displaySize = if (short) 60.sp else 82.sp

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(start = 18.dp, end = 18.dp, bottom = 18.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.jump_title),
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            StyledCircleIconButton(
                icon = Icons.Rounded.Close,
                contentDescription = stringResource(R.string.jump_close),
                onClick = onDismiss,
            )
        }
        Spacer(Modifier.height(12.dp))
        if (books.size > 1) {
            StyledSegmentedTrack(
                options = books,
                selected = book,
                labelOf = { it.title },
                onSelect = onSelectBook,
                large = true,
            )
            Spacer(Modifier.height(4.dp))
        }

        // The typed number, with a caret.
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 96.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = input.ifEmpty { "0" },
                fontSize = displaySize,
                lineHeight = displaySize,
                fontWeight = FontWeight.Bold,
                fontFamily = if (style.badgeMonospace) FontFamily.Monospace else null,
                color = if (input.isEmpty()) {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1,
            )
            Spacer(Modifier.width(4.dp))
            Box(
                Modifier
                    .width(3.dp)
                    .height(if (short) 50.dp else 66.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(MaterialTheme.colorScheme.primary),
            )
        }

        // What the number opens, before it opens.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .panelSegment(style, PanelPosition.ONLY, 22.dp)
                .heightIn(min = 68.dp)
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }
                .testTag(NUMPAD_PREVIEW_TEST_TAG),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            when {
                number == null -> Text(
                    text = stringResource(R.string.jump_hint),
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                match != null -> {
                    Text(
                        text = remember(match.title) { TitleCase.display(match.title) },
                        fontSize = 19.sp,
                        lineHeight = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.jump_preview_meta, book.title, match.number),
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
                loaded -> Text(
                    text = stringResource(R.string.jump_no_hymn, number),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                )
            }
        }
        Spacer(Modifier.height(12.dp))

        // 3 × 4 keypad: 1–9, then delete · 0 · Open.
        val keyShape: Shape = when (style.surfaceKind) {
            SurfaceKind.SWISS_GRID -> RoundedCornerShape(6.dp)
            SurfaceKind.BRUTAL -> RoundedCornerShape(10.dp)
            SurfaceKind.CYBER_CUT -> CutCornerShape(10.dp)
            else -> RoundedCornerShape(24.dp)
        }
        fun type(d: Int) {
            if (input.isEmpty() && d == 0) return
            if (input.length < maxDigits) onInput(input + d)
        }
        listOf(listOf(1, 2, 3), listOf(4, 5, 6), listOf(7, 8, 9)).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { d ->
                    DigitKey(d, keyHeight, keyShape, Modifier.weight(1f)) { type(d) }
                }
            }
            Spacer(Modifier.height(10.dp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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
                    modifier = Modifier.size(28.dp),
                )
            }
            DigitKey(0, keyHeight, keyShape, Modifier.weight(1f)) { type(0) }
            OpenKey(
                enabled = match != null,
                height = keyHeight,
                shape = keyShape,
                onClick = { match?.let { onOpen(book.id, it.number) } },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun DigitKey(digit: Int, height: androidx.compose.ui.unit.Dp, shape: Shape, modifier: Modifier, onClick: () -> Unit) {
    PadKey(
        height = height,
        shape = shape,
        onClick = onClick,
        modifier = modifier.testTag(numpadKeyTestTag(digit)),
    ) {
        Text(
            text = digit.toString(),
            fontSize = 30.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun PadKey(
    height: androidx.compose.ui.unit.Dp,
    shape: Shape,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val style = LocalAppStyle.current
    Box(
        modifier = modifier
            .height(height)
            .panelSegment(style, PanelPosition.ONLY, keyRadius(style.surfaceKind))
            .clip(shape)
            .combinedClickable(role = Role.Button, onClick = onClick, onLongClick = onLongClick),
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
private fun OpenKey(
    enabled: Boolean,
    height: androidx.compose.ui.unit.Dp,
    shape: Shape,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = LocalAppStyle.current
    Box(
        modifier = modifier
            .height(height)
            .alpha(if (enabled) 1f else 0.4f)
            .clip(shape)
            .background(style.pillActiveBg)
            .combinedClickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .testTag(NUMPAD_OPEN_TEST_TAG),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.jump_open),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = style.pillActiveText,
                maxLines = 1,
            )
            Spacer(Modifier.width(6.dp))
            Icon(
                imageVector = LocalAppIcons.current.arrowForward,
                contentDescription = null,
                tint = style.pillActiveText,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

private fun keyRadius(kind: SurfaceKind) = when (kind) {
    SurfaceKind.SWISS_GRID -> 6.dp
    SurfaceKind.BRUTAL -> 10.dp
    SurfaceKind.CYBER_CUT -> 10.dp
    else -> 24.dp
}
