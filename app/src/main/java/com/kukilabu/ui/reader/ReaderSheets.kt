package com.kukilabu.ui.reader

import androidx.compose.runtime.mutableStateOf
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.kukilabu.app.R
import com.kukilabu.data.prefs.UiStyle
import com.kukilabu.data.prefs.UserSettings
import com.kukilabu.domain.AutoScrollMath
import com.kukilabu.domain.LyricsHeaderStyle
import com.kukilabu.domain.ReadingFormat
import com.kukilabu.ui.components.UndoSnackbar
import com.kukilabu.ui.components.SheetTitleBar
import com.kukilabu.ui.components.StyledSegmentedTrack
import com.kukilabu.ui.components.StyledSlider
import com.kukilabu.ui.components.styleSheetColor
import com.kukilabu.ui.settings.DelayOptions
import com.kukilabu.ui.settings.delayLabel
import com.kukilabu.ui.theme.AppType
import com.kukilabu.ui.theme.LocalAppIcons
import com.kukilabu.ui.theme.LocalAppStyle
import com.kukilabu.ui.theme.ReaderLineHeights
import com.kukilabu.ui.theme.ReaderTextSizes
import com.kukilabu.ui.theme.styleCardShape
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import com.kukilabu.ui.components.rememberAppHaptics
import com.kukilabu.ui.theme.ProvideAppTextScale
import com.kukilabu.ui.theme.Symbols

private val BackgroundNames = listOf(
    R.string.background_auto,
    R.string.background_sky,
    R.string.background_lavender,
    R.string.background_cream,
    R.string.background_mint,
    R.string.background_night,
)

/** The four reader themes and the app style each one picks. */
private enum class ReaderTheme(val label: Int, val uiStyle: UiStyle, val paper: Brush, val ink: Color) {
    LIGHT(R.string.theme_light, UiStyle.LIQUID_GLASS, Brush.linearGradient(listOf(Color.White, Color.White)), Color(0xFFB8C2D6)),
    DARK(R.string.theme_dark, UiStyle.LINEAR_DARK, Brush.linearGradient(listOf(Color(0xFF1E2340), Color(0xFF1E2340))), Color(0xFF8B93B8)),
    SEPIA(R.string.theme_sepia, UiStyle.KINDLE_EINK, Brush.linearGradient(listOf(Color(0xFFF5E7C8), Color(0xFFF5E7C8))), Color(0xFFC9A26E)),
    AURA(R.string.theme_aura, UiStyle.IOS_AURA_PASTEL, Brush.linearGradient(listOf(Color(0xFFFBCFE8), Color(0xFFE9D5FF))), Color(0xFFC084FC)),
}

/**
 * A reader bottom sheet with the shared sheet header (a centred title
 * and a ×, see [SheetTitleBar]); [content] gets a `close` that slides
 * the sheet away and then runs its action.
 * With [skipPartiallyExpanded] false a tall sheet opens at half height
 * (the lyrics stay in view) and drags up to full.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ReaderSheet(
    title: String,
    onDismiss: () -> Unit,
    skipPartiallyExpanded: Boolean = true,
    content: @Composable ColumnScope.(close: (then: () -> Unit) -> Unit) -> Unit,
) {
    val style = LocalAppStyle.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = skipPartiallyExpanded)
    val scope = rememberCoroutineScope()
    // A second tap while the sheet slides away is dropped, so an action
    // (Share, Copy, Lyric card) never runs twice.
    var closing by remember { mutableStateOf(false) }
    val close: (() -> Unit) -> Unit = { then ->
        if (!closing) {
            closing = true
            scope.launch { sheetState.hide() }.invokeOnCompletion {
                onDismiss()
                then()
            }
        }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = styleSheetColor(style),
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        // The sheet is a window of its own: App text size applies again inside it.
        ProvideAppTextScale {
            SheetTitleBar(
                title = title,
                closeDescription = stringResource(R.string.reader_close),
                onClose = { close {} },
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
            )
            content(close)
        }
    }
}

/**
 * The Aa sheet: every reading setting in one place — text size, line
 * spacing, this hymn's auto-scroll time (with the start delay, which is
 * for all hymns), sol-fa and chorus switches, then the look: header,
 * theme and page colour. It opens at half height. Each choice applies
 * at once (a slider when it is let go).
 */
@Composable
internal fun ReadingSheet(
    settings: UserSettings,
    headerStyle: LyricsHeaderStyle,
    durationSec: Int,
    onTextSize: (Int) -> Unit,
    onLineStep: (Int) -> Unit,
    onHeaderStyle: (LyricsHeaderStyle) -> Unit,
    onTheme: (UiStyle) -> Unit,
    /** Set while "Customizations reset · Undo" shows under the themes; a new value restarts its timer. */
    themeResetKey: Long?,
    onUndoThemeReset: () -> Unit,
    onThemeResetTimeout: () -> Unit,
    onBackground: (Int) -> Unit,
    onShowSolfa: (Boolean) -> Unit,
    onRepeatChorus: (Boolean) -> Unit,
    /** True when this hymn has chords that match its lyrics; only then the Show chords row. */
    hasChords: Boolean,
    /** The hymn's key, shown in the Show chords row when there is one. */
    chordKey: String?,
    onShowChords: (Boolean) -> Unit,
    /** Opens the chord editor (Add chords, or Edit chords when the hymn has some). */
    onEditChords: () -> Unit,
    onDuration: (Int) -> Unit,
    onResetDuration: () -> Unit,
    onDelay: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val savedSize = settings.effectiveReaderTextSizeSp(ReaderTextSizes).roundToInt()
        .coerceIn(UserSettings.MIN_TEXT_SIZE_SP, UserSettings.MAX_TEXT_SIZE_SP)
    var sizeDraft by remember(savedSize) { mutableIntStateOf(savedSize) }
    val lineStep = settings.readerLineHeightStep.coerceIn(0, ReaderLineHeights.lastIndex)
    fun saveSize(sp: Int) {
        val next = sp.coerceIn(UserSettings.MIN_TEXT_SIZE_SP, UserSettings.MAX_TEXT_SIZE_SP)
        sizeDraft = next
        onTextSize(next)
    }
    val minDuration = AutoScrollMath.MIN_DURATION_SEC
    val maxDuration = AutoScrollMath.MAX_DURATION_SEC
    var durationDraft by remember(durationSec) { mutableIntStateOf(durationSec.coerceIn(minDuration, maxDuration)) }
    fun saveDuration(sec: Int) {
        val next = AutoScrollMath.snapDurationSec(sec)
        durationDraft = next
        onDuration(next)
    }
    val step = AutoScrollMath.DURATION_STEP_SEC

    ReaderSheet(
        title = stringResource(R.string.reader_sheet_reading),
        onDismiss = onDismiss,
        skipPartiallyExpanded = false,
    ) { close ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
        ) {
            val textSizeLabel = stringResource(R.string.settings_text_size)
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionLabel(textSizeLabel, Modifier.weight(1f))
                ValueChip(sizeDraft.toString())
            }
            Row(
                modifier = Modifier.padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                val sizeBubble = stringResource(R.string.settings_text_size_value, sizeDraft)
                StepPill(
                    text = stringResource(R.string.reader_text_smaller_mark),
                    description = stringResource(R.string.reader_text_smaller),
                    enabled = sizeDraft > UserSettings.MIN_TEXT_SIZE_SP,
                ) { saveSize(sizeDraft - 1) }
                StyledSlider(
                    value = sizeDraft.toFloat(),
                    onValueChange = { v ->
                        sizeDraft = v.roundToInt().coerceIn(UserSettings.MIN_TEXT_SIZE_SP, UserSettings.MAX_TEXT_SIZE_SP)
                    },
                    onValueChangeFinished = { saveSize(sizeDraft) },
                    valueRange = UserSettings.MIN_TEXT_SIZE_SP.toFloat()..UserSettings.MAX_TEXT_SIZE_SP.toFloat(),
                    modifier = Modifier
                        .weight(1f)
                        .semantics { contentDescription = textSizeLabel },
                    valueLabel = { sizeBubble },
                )
                StepPill(
                    text = stringResource(R.string.reader_text_larger_mark),
                    description = stringResource(R.string.reader_text_larger),
                    enabled = sizeDraft < UserSettings.MAX_TEXT_SIZE_SP,
                ) { saveSize(sizeDraft + 1) }
            }

            SectionLabel(stringResource(R.string.settings_line_spacing), Modifier.padding(top = 14.dp, bottom = 10.dp))
            StyledSegmentedTrack(
                options = ReaderLineHeights.indices.toList(),
                selected = lineStep,
                labelOf = { step ->
                    stringResource(R.string.settings_line_spacing_value, ReadingFormat.lineSpacing(ReaderLineHeights[step]))
                },
                onSelect = onLineStep,
                large = true,
            )

            // This hymn's own auto-scroll time: −10s / +10s or the slider
            // (saved when let go), and back to the Settings default.
            val hymnTimeLabel = stringResource(R.string.reader_autoscroll_this_hymn)
            val durationText = AutoScrollMath.formatDuration(durationDraft)
            Row(Modifier.padding(top = 22.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                SectionLabel(hymnTimeLabel, Modifier.weight(1f))
                ValueChip(durationText)
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                StepPill(
                    text = stringResource(R.string.reader_autoscroll_step_less, step),
                    description = stringResource(R.string.reader_autoscroll_faster, step),
                    enabled = durationDraft > minDuration,
                    minWidth = 56.dp,
                ) { saveDuration(durationDraft - step) }
                StyledSlider(
                    value = durationDraft.toFloat(),
                    onValueChange = { v -> durationDraft = AutoScrollMath.snapDurationSec(v.roundToInt()) },
                    onValueChangeFinished = { saveDuration(durationDraft) },
                    valueRange = minDuration.toFloat()..maxDuration.toFloat(),
                    valueLabel = { durationText },
                    modifier = Modifier
                        .weight(1f)
                        .semantics {
                            contentDescription = hymnTimeLabel
                            stateDescription = durationText
                        },
                )
                StepPill(
                    text = stringResource(R.string.reader_autoscroll_step_more, step),
                    description = stringResource(R.string.reader_autoscroll_slower, step),
                    enabled = durationDraft < maxDuration,
                    minWidth = 56.dp,
                ) { saveDuration(durationDraft + step) }
            }
            Row(Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 2.dp)) {
                HintText(stringResource(R.string.reader_autoscroll_faster_short), Modifier.weight(1f))
                HintText(stringResource(R.string.reader_autoscroll_slower_short))
            }

            Row(Modifier.padding(top = 14.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                SectionLabel(stringResource(R.string.settings_autoscroll_delay), Modifier.weight(1f))
                HintText(stringResource(R.string.reader_all_hymns))
            }
            StyledSegmentedTrack(
                options = DelayOptions,
                selected = settings.autoScrollDelaySec,
                labelOf = { delayLabel(it) },
                onSelect = onDelay,
                large = true,
            )
            val primary = MaterialTheme.colorScheme.primary
            Box(
                modifier = Modifier
                    .padding(top = 6.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(role = Role.Button) {
                        durationDraft = settings.autoScrollDurationSec.coerceIn(minDuration, maxDuration)
                        onResetDuration()
                    }
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Text(
                    text = stringResource(
                        R.string.reader_autoscroll_reset,
                        AutoScrollMath.formatDuration(settings.autoScrollDurationSec),
                    ),
                    style = AppType.button,
                    color = primary,
                )
            }

            Spacer(Modifier.height(8.dp))
            val icons = LocalAppIcons.current
            ToggleRow(
                icon = icons.musicNote,
                label = stringResource(R.string.reader_show_solfa),
                checked = settings.showSolfa,
                onChange = onShowSolfa,
            )
            if (hasChords) {
                ToggleRow(
                    icon = Symbols.Piano,
                    label = if (chordKey != null) {
                        stringResource(R.string.reader_show_chords_key, chordKey)
                    } else {
                        stringResource(R.string.reader_show_chords)
                    },
                    checked = settings.showChords,
                    onChange = onShowChords,
                )
            }
            LinkRow(
                icon = if (hasChords) Symbols.Edit else Symbols.Piano,
                label = stringResource(if (hasChords) R.string.reader_edit_chords else R.string.reader_add_chords),
            ) { close(onEditChords) }
            ToggleRow(
                icon = Symbols.Repeat,
                label = stringResource(R.string.reader_repeat_chorus),
                checked = settings.repeatChorusFull,
                onChange = onRepeatChorus,
            )

            // The look: how the lyrics page is laid out and coloured.
            HorizontalDivider(
                modifier = Modifier.padding(top = 20.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
            )
            Text(
                text = stringResource(R.string.reader_look).uppercase(),
                style = AppType.caps,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .padding(top = 16.dp)
                    .semantics { heading() },
            )

            SectionLabel(stringResource(R.string.reader_header), Modifier.padding(top = 12.dp, bottom = 10.dp))
            LyricsHeaderPicker(selected = headerStyle, onSelect = onHeaderStyle)

            SectionLabel(stringResource(R.string.reader_theme), Modifier.padding(top = 22.dp, bottom = 10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReaderTheme.entries.forEach { theme ->
                    ThemeCard(theme, selected = settings.uiStyle == theme.uiStyle) { onTheme(theme.uiStyle) }
                }
            }
            if (themeResetKey != null) {
                UndoSnackbar(
                    message = stringResource(R.string.theme_customizations_reset),
                    actionLabel = stringResource(R.string.undo),
                    onAction = onUndoThemeReset,
                    onTimeout = onThemeResetTimeout,
                    key = themeResetKey,
                )
            }

            val bgIndex = settings.readerBackground.coerceIn(0, ReaderBackgrounds.lastIndex)
            Row(Modifier.padding(top = 22.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                SectionLabel(stringResource(R.string.reader_background), Modifier.weight(1f))
                Text(
                    text = stringResource(BackgroundNames[bgIndex]),
                    style = AppType.rowTitle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                ReaderBackgrounds.forEachIndexed { index, colour ->
                    BackgroundSwatch(
                        colour = colour,
                        name = stringResource(BackgroundNames[index]),
                        selected = index == bgIndex,
                        onClick = { onBackground(index) },
                    )
                }
            }
        }
    }
}

/**
 * The ⋮ sheet: the hymn (number tile, title on up to two lines, book),
 * then Add to setlist · Lyric card · Share · Copy as list rows, a
 * long-press tip and Cancel. Each action closes the sheet first.
 */
@Composable
internal fun MoreSheet(
    number: Int,
    title: String,
    bookTitle: String?,
    onAddToSetlist: () -> Unit,
    onLyricCard: () -> Unit,
    onShare: () -> Unit,
    onCopy: () -> Unit,
    onDismiss: () -> Unit,
    /** Shares the hymn's chords as a .cho file; null when it has none. */
    onShareChords: (() -> Unit)? = null,
    /** Picks a .cho file to read chords from; null hides the row. */
    onImportChords: (() -> Unit)? = null,
) {
    val icons = LocalAppIcons.current
    val primary = MaterialTheme.colorScheme.primary
    ReaderSheet(title = stringResource(R.string.reader_more_options), onDismiss = onDismiss) { close ->
        // Scrolls when large text makes it taller than the screen.
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Brush.verticalGradient(listOf(primary.copy(alpha = 0.85f), primary))),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = number.toString(),
                        style = moreTileNumberStyle(number),
                        color = MaterialTheme.colorScheme.onPrimary,
                        maxLines = 1,
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = AppType.section,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (bookTitle != null) {
                        Text(
                            text = bookTitle,
                            style = AppType.supporting,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
            }
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 14.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
            )
            Column {
                ActionRow(
                    icon = icons.playlistAdd,
                    label = stringResource(R.string.reader_add_to_setlist),
                    description = stringResource(R.string.reader_add_to_setlist),
                    onClick = { close(onAddToSetlist) },
                )
                RowDivider()
                ActionRow(
                    icon = Symbols.Image,
                    label = stringResource(R.string.reader_lyric_card),
                    description = stringResource(R.string.reader_lyric_card),
                    onClick = { close(onLyricCard) },
                )
                RowDivider()
                ActionRow(
                    icon = icons.share,
                    label = stringResource(R.string.reader_share_short),
                    description = stringResource(R.string.reader_share),
                    onClick = { close(onShare) },
                )
                RowDivider()
                ActionRow(
                    icon = Symbols.ContentCopy,
                    label = stringResource(R.string.reader_copy_short),
                    description = stringResource(R.string.reader_copy),
                    onClick = { close(onCopy) },
                )
                onShareChords?.let { share ->
                    RowDivider()
                    ActionRow(
                        icon = Symbols.Piano,
                        label = stringResource(R.string.reader_share_chords),
                        description = stringResource(R.string.reader_share_chords),
                        onClick = { close(share) },
                    )
                }
                onImportChords?.let { import ->
                    RowDivider()
                    ActionRow(
                        icon = Symbols.Download,
                        label = stringResource(R.string.reader_import_chords),
                        description = stringResource(R.string.reader_import_chords),
                        onClick = { close(import) },
                    )
                }
            }
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 14.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Symbols.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = stringResource(R.string.reader_tip_long_press),
                    style = AppType.supporting,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** A switch row: icon, label and a switch; the whole row toggles. */
@Composable
private fun ToggleRow(icon: ImageVector, label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val haptics = rememberAppHaptics()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = { on ->
                    haptics.toggle(on)
                    onChange(on)
                },
            )
            .heightIn(min = 52.dp)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(12.dp))
        Text(
            text = label,
            style = AppType.rowTitle,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Switch(checked = checked, onCheckedChange = null)
    }
}

/** A row that opens something, its label in the accent: Add chords, Edit chords. */
@Composable
private fun LinkRow(icon: ImageVector, label: String, onClick: () -> Unit) {
    val primary = MaterialTheme.colorScheme.primary
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 52.dp)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = primary, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(12.dp))
        Text(text = label, style = AppType.rowTitleStrong, color = primary, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = AppType.section,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = modifier,
    )
}

/** The size readout ("22") in a soft accent pill. */
@Composable
private fun ValueChip(text: String) {
    Box(
        modifier = Modifier
            .sizeIn(minWidth = 52.dp, minHeight = 32.dp)
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
            .padding(horizontal = 12.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = AppType.button, color = MaterialTheme.colorScheme.primary, maxLines = 1)
    }
}

/**
 * A small pill step button beside a slider: "A−" / "A+" (one sp) or
 * "−10s" / "+10s" (ten seconds); dimmed at the end of the range.
 */
@Composable
private fun StepPill(
    text: String,
    description: String,
    enabled: Boolean,
    minWidth: Dp = 48.dp,
    onClick: () -> Unit,
) {
    val style = LocalAppStyle.current
    val shape = RoundedCornerShape(19.dp)
    Box(
        modifier = Modifier
            .heightIn(min = 38.dp)
            .widthIn(min = minWidth)
            .clip(shape)
            .background(if (style.isDark) Color.White.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.85f))
            .border(1.dp, style.cardBorder, shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = description
                role = Role.Button
                if (enabled) onClick { onClick(); true } else disabled()
            }
            .alpha(if (enabled) 1f else 0.4f)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = AppType.button,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
    }
}

/** A small grey note: "faster", "slower", "all hymns". */
@Composable
private fun HintText(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = AppType.supporting,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}

/** One of the ⋮ sheet's actions: an accent icon tile, the label and ›; at least 56 dp tall. */
@Composable
private fun ActionRow(icon: ImageVector, label: String, description: String, onClick: () -> Unit) {
    val primary = MaterialTheme.colorScheme.primary
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = description
                role = Role.Button
                onClick { onClick(); true }
            }
            .padding(horizontal = 2.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(primary.copy(alpha = 0.13f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = primary, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(14.dp))
        Text(
            text = label,
            style = AppType.rowTitleStrong,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Icon(
            imageVector = LocalAppIcons.current.chevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
private fun RowDivider() {
    HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
}

@Composable
private fun RowScope.ThemeCard(theme: ReaderTheme, selected: Boolean, onClick: () -> Unit) {
    val style = LocalAppStyle.current
    val primary = MaterialTheme.colorScheme.primary
    val shape = styleCardShape(style, 16.dp)
    Column(
        modifier = Modifier
            .weight(1f)
            .clip(shape)
            .background(if (selected) primary.copy(alpha = 0.07f) else style.cardBg)
            .border(if (selected) 2.dp else 1.dp, if (selected) primary else style.cardBorder, shape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(theme.paper)
                .padding(horizontal = 9.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            listOf(0.85f, 0.6f, 0.75f).forEach { f ->
                Box(Modifier.fillMaxWidth(f).height(3.5.dp).clip(RoundedCornerShape(50)).background(theme.ink))
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(theme.label),
            style = AppType.label,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            softWrap = false,
            // A tile is a quarter of the sheet: at large font sizes the
            // name shrinks to fit rather than being cut ("Sepi…").
            autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = 14.sp),
        )
    }
}

@Composable
private fun BackgroundSwatch(colour: Color?, name: String, selected: Boolean, onClick: () -> Unit) {
    val style = LocalAppStyle.current
    val primary = MaterialTheme.colorScheme.primary
    val fill: Brush = if (colour != null) {
        Brush.linearGradient(listOf(colour, colour))
    } else {
        // Auto: half white, half the theme's own background.
        Brush.linearGradient(
            0f to Color.White,
            0.5f to Color.White,
            0.5f to primary.copy(alpha = 0.22f),
            1f to primary.copy(alpha = 0.22f),
        )
    }
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .then(if (selected) Modifier.border(2.5.dp, primary, CircleShape) else Modifier)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = name },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(if (selected) 38.dp else 42.dp)
                .clip(CircleShape)
                .background(fill)
                .border(1.dp, if (style.isDark) Color.White.copy(alpha = 0.25f) else Color(0x1F0E1B4D), CircleShape),
        )
    }
}

/** One of the ⋮ sheet's four tiles: a soft accent box with an icon, the label below. */
@Composable
internal fun RowScope.ActionTile(icon: ImageVector, label: String, description: String, onClick: () -> Unit) {
    val primary = MaterialTheme.colorScheme.primary
    Column(
        modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(18.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .clearAndSetSemantics { contentDescription = description }
            .padding(bottom = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(primary.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = primary, modifier = Modifier.size(26.dp))
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = label,
            style = AppType.label,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** The number in More options' tile is this tall whatever the font size, so it stays inside its 56 dp tile… */
internal val MoreTileNumberSize = 24.dp

/** …and this tall from three digits on. */
internal val MoreTileNumberSizeLong = 22.dp

/**
 * The number in More options' tile: the headline role, held at
 * [MoreTileNumberSize] (or [MoreTileNumberSizeLong] for 100 and up)
 * whatever the phone's font size.
 */
@Composable
internal fun moreTileNumberStyle(number: Int): TextStyle {
    val role = AppType.headline
    val size = if (number >= 100) MoreTileNumberSizeLong else MoreTileNumberSize
    return role.copy(
        fontSize = with(LocalDensity.current) { size.toSp() },
        lineHeight = (role.lineHeight.value / role.fontSize.value).em,
    )
}
