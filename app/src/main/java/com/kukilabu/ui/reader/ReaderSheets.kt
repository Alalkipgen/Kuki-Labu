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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.kukilabu.app.R
import com.kukilabu.data.prefs.ThemeChoice
import com.kukilabu.data.prefs.UiStyle
import com.kukilabu.data.prefs.UserSettings
import com.kukilabu.domain.AutoScrollMath
import com.kukilabu.domain.ChordPalette
import com.kukilabu.domain.LyricsChorusStyle
import com.kukilabu.domain.LyricsHeaderStyle
import com.kukilabu.domain.LyricsVerseStyle
import com.kukilabu.domain.ReadingFormat
import com.kukilabu.ui.components.StyledBottomSheet
import com.kukilabu.ui.components.SheetTitleBar
import com.kukilabu.ui.components.StyledSegmentedTrack
import com.kukilabu.ui.components.StyledSlider
import com.kukilabu.ui.settings.DelayOptions
import com.kukilabu.ui.settings.RoundStepButton
import com.kukilabu.ui.settings.SheetCardDivider
import com.kukilabu.ui.settings.delayLabel
import com.kukilabu.ui.theme.AppType
import com.kukilabu.ui.theme.LocalAppIcons
import com.kukilabu.ui.theme.LocalAppStyle
import com.kukilabu.ui.theme.ReaderLineHeights
import com.kukilabu.ui.theme.ReaderTextSizes
import com.kukilabu.ui.theme.shapes
import com.kukilabu.ui.theme.styleCardShape
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import com.kukilabu.ui.components.rememberAppHaptics
import com.kukilabu.ui.theme.Symbols
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import com.kukilabu.ui.components.SheetControlHeight
import com.kukilabu.ui.components.sheetChosenText
import com.kukilabu.ui.components.sheetControlLabel
import com.kukilabu.ui.components.sheetControlSurface
import com.kukilabu.ui.components.sheetTileSurface

private val BackgroundNames = listOf(
    R.string.background_auto,
    R.string.background_sky,
    R.string.background_lavender,
    R.string.background_cream,
    R.string.background_mint,
    R.string.background_night,
)

/** The four reader themes and the app style each one picks (only the style: customizations stay). */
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
    StyledBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        SheetTitleBar(
            title = title,
            closeDescription = stringResource(R.string.reader_close),
            onClose = { close {} },
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
        )
        content(close)
    }
}

/**
 * The Aa sheet: every reading setting on the sheet's own page in four
 * sections, a hairline between them — Text (size: − · a small A ·
 * slider · a big A · +, then Line spacing in words), Show (Sol-fa,
 * Chords and Full chorus as on / off chips, then Add / Edit chords as
 * a row), Auto-scroll (this hymn's time with −10s / +10s, then Start
 * delay and Reset as a quiet text button) and Look (lyrics header,
 * verse and chorus, theme, background). Each section starts with an
 * accent icon and a heading; Text and Auto-scroll show the current
 * value at its end, so the half-open sheet tells the state. A small
 * muted caption names each control under it. Each choice applies at
 * once (a slider when it is let go). The controls are the sheets' own
 * set: the − / + buttons are Settings › Text size's, the choices the
 * shared segmented track and tiles (see docs/DECISIONS.md).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ReadingSheet(
    settings: UserSettings,
    headerStyle: LyricsHeaderStyle,
    verseStyle: LyricsVerseStyle,
    chorusStyle: LyricsChorusStyle,
    /** The verse and chorus pickers, shown for the default layout (the one they change). */
    showVerseChorusStyles: Boolean,
    durationSec: Int,
    onTextSize: (Int) -> Unit,
    onLineStep: (Int) -> Unit,
    onHeaderStyle: (LyricsHeaderStyle) -> Unit,
    onVerseStyle: (LyricsVerseStyle) -> Unit,
    onChorusStyle: (LyricsChorusStyle) -> Unit,
    /** Switches the theme only; the reader's customizations stay. */
    onTheme: (UiStyle) -> Unit,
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
            // Text: the size, then the line spacing.
            val textSizeLabel = stringResource(R.string.settings_text_size)
            val sizeText = stringResource(R.string.settings_text_size_value, sizeDraft)
            SectionHeading(Symbols.FormatSize, stringResource(R.string.reader_card_text), value = sizeText)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                RoundStepButton(
                    icon = Symbols.Remove,
                    contentDescription = stringResource(R.string.reader_text_smaller),
                    onClick = { saveSize(sizeDraft - 1) },
                    enabled = sizeDraft > UserSettings.MIN_TEXT_SIZE_SP,
                )
                SizeMark(15.sp)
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
                    valueLabel = { sizeText },
                )
                SizeMark(26.sp)
                RoundStepButton(
                    icon = Symbols.Add,
                    contentDescription = stringResource(R.string.reader_text_larger),
                    onClick = { saveSize(sizeDraft + 1) },
                    enabled = sizeDraft < UserSettings.MAX_TEXT_SIZE_SP,
                )
            }
            ControlCaption(stringResource(R.string.settings_line_spacing), Modifier.padding(top = 14.dp))
            val spacingWords = listOf(R.string.reader_spacing_tight, R.string.reader_spacing_normal, R.string.reader_spacing_relaxed)
            StyledSegmentedTrack(
                options = ReaderLineHeights.indices.toList(),
                selected = lineStep,
                labelOf = { step -> stringResource(spacingWords[step.coerceIn(0, spacingWords.lastIndex)]) },
                contentDescriptionOf = { step ->
                    stringResource(
                        R.string.reader_spacing_description,
                        stringResource(spacingWords[step.coerceIn(0, spacingWords.lastIndex)]),
                        stringResource(R.string.settings_line_spacing_value, ReadingFormat.lineSpacing(ReaderLineHeights[step])),
                    )
                },
                onSelect = onLineStep,
                sheet = true,
            )

            SectionDivider()
            // Show: the on / off chips, then Add / Edit chords.
            SectionHeading(Symbols.Tune, stringResource(R.string.reader_card_show), value = null)
            // Each chip is 40 dp inside a 48 dp touch, so wrapped rows sit 8 dp apart.
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChipToggle(stringResource(R.string.reader_chip_solfa), settings.showSolfa, onShowSolfa)
                if (hasChords) {
                    FilterChipToggle(
                        if (chordKey != null) {
                            stringResource(R.string.reader_chip_chords_key, ChordPalette.display(chordKey))
                        } else {
                            stringResource(R.string.reader_chip_chords)
                        },
                        settings.showChords,
                        onShowChords,
                    )
                }
                FilterChipToggle(stringResource(R.string.reader_chip_full_chorus), settings.repeatChorusFull, onRepeatChorus)
            }
            OpenRow(
                icon = Symbols.Piano,
                label = stringResource(if (hasChords) R.string.reader_edit_chords else R.string.reader_add_chords),
                modifier = Modifier.padding(top = 4.dp),
            ) { close(onEditChords) }

            SectionDivider()
            // This hymn's own auto-scroll time: −10s / +10s or the slider
            // (saved when let go); then the start delay and back to the Settings default.
            val hymnTimeLabel = stringResource(R.string.reader_autoscroll_this_hymn)
            val durationText = AutoScrollMath.formatDuration(durationDraft)
            SectionHeading(
                icon = Symbols.Timer,
                title = hymnTimeLabel,
                value = durationText,
                subtitle = stringResource(R.string.reader_autoscroll_hymn_only),
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                StepPill(
                    text = stringResource(R.string.reader_autoscroll_step_less, step),
                    description = stringResource(R.string.reader_autoscroll_faster, step),
                    enabled = durationDraft > minDuration,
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
                ) { saveDuration(durationDraft + step) }
            }
            ControlCaption(stringResource(R.string.settings_autoscroll_delay), Modifier.padding(top = 14.dp))
            StyledSegmentedTrack(
                options = DelayOptions,
                selected = settings.autoScrollDelaySec,
                labelOf = { delayLabel(it) },
                onSelect = onDelay,
                sheet = true,
            )
            QuietTextButton(
                icon = Symbols.RestartAlt,
                text = stringResource(
                    R.string.reader_autoscroll_reset,
                    AutoScrollMath.formatDuration(settings.autoScrollDurationSec),
                ),
                modifier = Modifier.padding(top = 6.dp),
            ) {
                durationDraft = settings.autoScrollDurationSec.coerceIn(minDuration, maxDuration)
                onResetDuration()
            }

            SectionDivider()
            // The look: how the lyrics page is laid out and coloured, each row named.
            SectionHeading(Symbols.Palette, stringResource(R.string.reader_look), value = null)
            ControlCaption(stringResource(R.string.customizer_lyrics_header))
            LyricsHeaderPicker(selected = headerStyle, onSelect = onHeaderStyle, inSheet = true)
            if (showVerseChorusStyles) {
                ControlCaption(stringResource(R.string.customizer_lyrics_verse), Modifier.padding(top = 14.dp))
                LyricsVersePicker(selected = verseStyle, onSelect = onVerseStyle, inSheet = true)
                ControlCaption(stringResource(R.string.customizer_lyrics_chorus), Modifier.padding(top = 14.dp))
                LyricsChorusPicker(selected = chorusStyle, onSelect = onChorusStyle, inSheet = true)
            }
            ControlCaption(stringResource(R.string.settings_theme), Modifier.padding(top = 14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReaderTheme.entries.forEach { theme ->
                    // With the old Dynamic colour on, none is the look in use (as in the theme grid).
                    val chosen = settings.uiStyle == theme.uiStyle && settings.theme != ThemeChoice.DYNAMIC
                    ThemeCard(theme, selected = chosen) { onTheme(theme.uiStyle) }
                }
            }
            ControlCaption(stringResource(R.string.reader_look_background), Modifier.padding(top = 14.dp))
            val bgIndex = settings.readerBackground.coerceIn(0, ReaderBackgrounds.lastIndex)
            Row(Modifier.fillMaxWidth()) {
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

/** A section heading's icon size, and the gap to its title (a subtitle starts there too). */
private val SectionIconSize = 20.dp
private val SectionIconGap = 12.dp

/**
 * A section's heading: the accent icon, the title (16 sp SemiBold, a
 * heading for TalkBack) and, at the end, the current [value] when it
 * has one; a muted [subtitle] under the title when given.
 */
@Composable
private fun SectionHeading(icon: ImageVector, title: String, value: String?, subtitle: String? = null) {
    Column(Modifier.padding(bottom = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(SectionIconSize))
            Spacer(Modifier.width(SectionIconGap))
            Text(
                text = title,
                style = AppType.section,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            if (value != null) ValueChip(value)
        }
        if (subtitle != null) {
            Text(
                text = subtitle,
                style = AppType.supporting,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = SectionIconSize + SectionIconGap),
            )
        }
    }
}

/** The hairline between two sections, with room above and below. */
@Composable
private fun SectionDivider() {
    Box(Modifier.padding(vertical = 18.dp)) { SheetCardDivider() }
}

/** The small muted name over a control ("Line spacing", "Start delay", "Theme"); a heading for TalkBack. */
@Composable
private fun ControlCaption(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = AppType.supporting,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
            .padding(bottom = 8.dp)
            .semantics { heading() },
    )
}

/** The small or big accent "A" beside the text size slider; the − / + buttons say what they do. */
@Composable
private fun SizeMark(size: TextUnit) {
    Text(
        text = stringResource(R.string.reader_text_size_mark),
        fontSize = size,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
        maxLines = 1,
        modifier = Modifier.clearAndSetSemantics { },
    )
}

/**
 * A quiet text button ("Reset to 2:30"): the accent icon and label, no
 * fill and no outline, its icon in line with the controls above, 40 dp
 * tall (the touch stays 48 dp) — the least-used action reads as the
 * quietest.
 */
@Composable
private fun QuietTextButton(icon: ImageVector, text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val style = LocalAppStyle.current
    val primary = MaterialTheme.colorScheme.primary
    Row(
        modifier = modifier
            .offset(x = -QuietButtonPad)
            .heightIn(min = SheetControlHeight)
            .clip(style.shapes.actionButton())
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = QuietButtonPad),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = primary, modifier = Modifier.size(19.dp))
        Spacer(Modifier.width(6.dp))
        Text(text, style = sheetControlLabel(chosen = true), color = primary)
    }
}

/** A quiet text button's side padding: its ripple reaches this far past the icon. */
private val QuietButtonPad = 8.dp

/**
 * An on / off chip (Sol-fa, Chords, Full chorus), 40 dp in the theme's
 * shape, its label only: on, the sheet's chosen fill with its soft glow,
 * just like Start delay's chosen option (Neo-Brutal: its yellow and hard
 * shadow); off, the quiet fill. No ✓ and no icon, so a chip keeps its
 * width when tapped (see docs/DECISIONS.md).
 */
@Composable
private fun FilterChipToggle(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val style = LocalAppStyle.current
    val haptics = rememberAppHaptics()
    val shape = style.shapes.track()
    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .padding(vertical = 4.dp)
            .heightIn(min = SheetControlHeight)
            .sheetControlSurface(style, shape, chosen = checked)
            .toggleable(
                value = checked,
                role = Role.Checkbox,
                onValueChange = { on ->
                    haptics.toggle(on)
                    onChange(on)
                },
            )
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        // The label is SemiBold when on; a hidden SemiBold copy holds
        // that width, so the chip never shifts when tapped.
        Text(
            label,
            style = sheetControlLabel(chosen = true),
            color = Color.Transparent,
            maxLines = 1,
            modifier = Modifier.clearAndSetSemantics {},
        )
        Text(
            label,
            style = sheetControlLabel(chosen = checked),
            color = if (checked) style.sheetChosenText else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
    }
}

/**
 * The ⋮ sheet: the hymn (number tile, title on up to two lines, book),
 * then Add to setlist · Add to collection · Lyric card · Share · Copy as list rows, a
 * long-press tip and Cancel. Each action closes the sheet first.
 */
@Composable
internal fun MoreSheet(
    number: Int,
    title: String,
    bookTitle: String?,
    onAddToSetlist: () -> Unit,
    onAddToCollection: () -> Unit,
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
                ActionRowDivider()
                ActionRow(
                    icon = Symbols.CollectionsBookmark,
                    label = stringResource(R.string.reader_add_to_collection),
                    description = stringResource(R.string.reader_add_to_collection),
                    onClick = { close(onAddToCollection) },
                )
                ActionRowDivider()
                ActionRow(
                    icon = Symbols.Image,
                    label = stringResource(R.string.reader_lyric_card),
                    description = stringResource(R.string.reader_lyric_card),
                    onClick = { close(onLyricCard) },
                )
                ActionRowDivider()
                ActionRow(
                    icon = icons.share,
                    label = stringResource(R.string.reader_share_text),
                    description = stringResource(R.string.reader_share),
                    onClick = { close(onShare) },
                )
                ActionRowDivider()
                ActionRow(
                    icon = Symbols.ContentCopy,
                    label = stringResource(R.string.reader_copy_short),
                    description = stringResource(R.string.reader_copy),
                    onClick = { close(onCopy) },
                )
                onShareChords?.let { share ->
                    ActionRowDivider()
                    ActionRow(
                        icon = Symbols.Piano,
                        label = stringResource(R.string.reader_share_chords_short),
                        description = stringResource(R.string.reader_share_chords),
                        onClick = { close(share) },
                    )
                }
                onImportChords?.let { import ->
                    ActionRowDivider()
                    ActionRow(
                        icon = Symbols.Download,
                        label = stringResource(R.string.reader_import_chords_short),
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

/**
 * A row that opens something (Add chords, Edit chords), like a list
 * row: a plain icon in the text colour, the label and a muted ›.
 */
@Composable
private fun OpenRow(icon: ImageVector, label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val style = LocalAppStyle.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(style.shapes.settingsTile())
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(SectionIconSize))
        Spacer(Modifier.width(SectionIconGap))
        Text(
            text = label,
            style = AppType.rowTitleStrong.copy(fontSize = 15.sp),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Icon(
            LocalAppIcons.current.chevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
    }
}

/**
 * A section's current value ("19 sp", "2:30") in a small accent
 * badge: 26 dp, 13 sp SemiBold with even-width digits, so it reads as a
 * value, not as a control; the theme's value-pill shape.
 */
@Composable
private fun ValueChip(text: String) {
    val style = LocalAppStyle.current
    Box(
        modifier = Modifier
            .heightIn(min = 26.dp)
            .clip(style.shapes.valuePill())
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f))
            .padding(horizontal = 10.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            style = AppType.label.copy(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
        )
    }
}

/**
 * "−10s" / "+10s" beside the auto-scroll slider (ten seconds faster /
 * slower; TalkBack says which): a pill as tall as the text size's − / +
 * buttons, with their fill and fine rim; dimmed at the end of the range.
 */
@Composable
private fun StepPill(
    text: String,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val style = LocalAppStyle.current
    Box(
        modifier = Modifier
            .heightIn(min = StepButtonSize)
            .widthIn(min = 58.dp)
            .alpha(if (enabled) 1f else 0.4f)
            .clip(CircleShape)
            .background(style.cardBg)
            .border(1.dp, style.cardBorder, CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = description
                role = Role.Button
                if (enabled) onClick { onClick(); true } else disabled()
            }
            .padding(horizontal = 12.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = sheetControlLabel(chosen = true),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
    }
}

/** The − / + buttons' size ([RoundStepButton]'s), which the step pills match. */
private val StepButtonSize = 44.dp

/**
 * One action in the ⋮ sheet and the verse sheet: an accent icon tile, a
 * one-line label (centred on the tile, like every other row) and ›; at
 * least 56 dp tall.
 */
@Composable
internal fun ActionRow(
    icon: ImageVector,
    label: String,
    description: String,
    onClick: () -> Unit,
) {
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
            .padding(horizontal = ActionRowPad, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(ActionRowTile)
                .clip(RoundedCornerShape(13.dp))
                .background(primary.copy(alpha = 0.13f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = primary, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(ActionRowGap))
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

/** An [ActionRow]'s side padding, tile and gap: its label starts this far in. */
private val ActionRowPad = 2.dp
private val ActionRowTile = 40.dp
private val ActionRowGap = 14.dp

/** The hairline between [ActionRow]s, from the label start to the edge. */
@Composable
internal fun ActionRowDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = ActionRowPad + ActionRowTile + ActionRowGap),
        thickness = 1.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
    )
}

@Composable
private fun RowScope.ThemeCard(theme: ReaderTheme, selected: Boolean, onClick: () -> Unit) {
    val style = LocalAppStyle.current
    val primary = MaterialTheme.colorScheme.primary
    val shape = styleCardShape(style, 16.dp)
    Column(
        modifier = Modifier
            .weight(1f)
            .sheetTileSurface(style, shape, chosen = selected)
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

/**
 * A page colour: its round swatch (the accent ring when chosen) over
 * its name (accent and SemiBold when chosen), one sixth of the row; a
 * long name shrinks to fit rather than being cut.
 */
@Composable
private fun RowScope.BackgroundSwatch(colour: Color?, name: String, selected: Boolean, onClick: () -> Unit) {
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
    Column(
        modifier = Modifier
            .weight(1f)
            .clip(style.shapes.settingsTile())
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .then(if (selected) Modifier.border(2.5.dp, primary, CircleShape) else Modifier),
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
        Spacer(Modifier.height(4.dp))
        Text(
            text = name,
            style = AppType.smallLabel.copy(fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium),
            color = if (selected) primary else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            softWrap = false,
            autoSize = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = 12.sp),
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
