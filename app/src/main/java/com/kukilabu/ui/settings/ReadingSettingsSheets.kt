package com.kukilabu.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kukilabu.app.R
import com.kukilabu.data.prefs.FontPreset
import com.kukilabu.data.prefs.UserSettings
import com.kukilabu.domain.AutoScrollMath
import com.kukilabu.domain.ReadingFormat
import com.kukilabu.domain.SolfaLine
import com.kukilabu.ui.components.AppSwitch
import com.kukilabu.ui.components.StyledSegmentedTrack
import com.kukilabu.ui.components.StyledSlider
import com.kukilabu.ui.components.rememberAppHaptics
import com.kukilabu.ui.components.sheetChosenText
import com.kukilabu.ui.components.sheetControlSurface
import com.kukilabu.ui.components.sheetTileSurface
import com.kukilabu.ui.theme.AppType
import com.kukilabu.ui.theme.LocalAppIcons
import com.kukilabu.ui.theme.LocalAppStyle
import com.kukilabu.ui.theme.ReaderLineHeights
import com.kukilabu.ui.theme.Symbols
import com.kukilabu.ui.theme.fontFamilyFor
import com.kukilabu.ui.theme.lyricsLineHeight
import com.kukilabu.ui.theme.lyricsSp
import com.kukilabu.ui.theme.styleCardShape
import kotlin.math.roundToInt

/** The start delays offered, in seconds (0 = none). */
internal val DelayOptions = listOf(0, 5, 10, 15)

internal val TextSizeRange = UserSettings.MIN_TEXT_SIZE_SP..UserSettings.MAX_TEXT_SIZE_SP

/** The preview's sol-fa line as the lyrics page writes it ("Doh is B♭ · sₗ"). */
@Composable
internal fun previewSolfa(): String = SolfaLine.display(stringResource(R.string.settings_preview_solfa_sample))

/** "1.5×" for a line spacing step. */
@Composable
internal fun lineSpacingLabel(step: Int): String = stringResource(
    R.string.settings_line_spacing_value,
    ReadingFormat.lineSpacing(ReaderLineHeights[step.coerceIn(0, ReaderLineHeights.lastIndex)]),
)

/** "Off" or "5s". */
@Composable
internal fun delayLabel(sec: Int): String =
    if (sec == 0) stringResource(R.string.settings_delay_none) else stringResource(R.string.settings_delay_seconds, sec)

/**
 * Text & spacing: a live preview (two lines, and the sol-fa chip while
 * Show sol-fa is on), Text size (−, slider, + and a pill that takes a
 * typed size) and Line spacing. Each change saves at once — the slider
 * when it is let go — so the Settings row and the lyrics page follow.
 */
@Composable
internal fun TextSpacingSheet(
    font: FontPreset,
    sizeSp: Int,
    lineStep: Int,
    showSolfa: Boolean,
    onSize: (Int) -> Unit,
    onLineStep: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var sizeDraft by remember(sizeSp) { mutableIntStateOf(sizeSp) }
    var typing by remember { mutableStateOf(false) }
    fun save(sp: Int) {
        val next = sp.coerceIn(TextSizeRange.first, TextSizeRange.last)
        sizeDraft = next
        onSize(next)
    }
    val step = lineStep.coerceIn(0, ReaderLineHeights.lastIndex)
    val sizeLabel = stringResource(R.string.settings_text_size)
    SettingsSheet(header = SheetHeader(stringResource(R.string.settings_text_spacing)), onDismiss = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 18.dp, end = 18.dp, bottom = 24.dp),
        ) {
            SheetCard {
                Column(Modifier.padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 16.dp)) {
                    SheetCaps(stringResource(R.string.settings_preview))
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.settings_preview_text),
                        fontFamily = fontFamilyFor(font),
                        // The lyrics' own size, as on the lyrics page.
                        fontSize = lyricsSp(sizeDraft.toFloat()),
                        lineHeight = lyricsLineHeight(ReaderLineHeights[step]),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (showSolfa) {
                        Spacer(Modifier.height(12.dp))
                        SolfaChip(previewSolfa())
                    }
                }
            }

            Row(
                modifier = Modifier.padding(start = 4.dp, end = 0.dp, top = 20.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SheetLabel(stringResource(R.string.settings_text_size), Modifier.weight(1f))
                SoftPill(
                    text = stringResource(R.string.settings_text_size_value, sizeDraft),
                    height = 34.dp,
                    onClick = { typing = true },
                    contentDescription = stringResource(R.string.settings_text_size_edit, sizeDraft),
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                RoundStepButton(
                    icon = Symbols.Remove,
                    contentDescription = stringResource(R.string.reader_text_smaller),
                    onClick = { save(sizeDraft - 1) },
                    enabled = sizeDraft > TextSizeRange.first,
                )
                Text(
                    "A",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clearAndSetSemantics { },
                )
                val sizeBubble = stringResource(R.string.settings_text_size_value, sizeDraft)
                StyledSlider(
                    value = sizeDraft.toFloat(),
                    onValueChange = { v -> sizeDraft = v.roundToInt().coerceIn(TextSizeRange.first, TextSizeRange.last) },
                    onValueChangeFinished = { save(sizeDraft) },
                    valueRange = TextSizeRange.first.toFloat()..TextSizeRange.last.toFloat(),
                    valueLabel = { sizeBubble },
                    modifier = Modifier
                        .weight(1f)
                        .semantics { contentDescription = sizeLabel },
                )
                Text(
                    "A",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clearAndSetSemantics { },
                )
                RoundStepButton(
                    icon = Symbols.Add,
                    contentDescription = stringResource(R.string.reader_text_larger),
                    onClick = { save(sizeDraft + 1) },
                    enabled = sizeDraft < TextSizeRange.last,
                )
            }

            SheetLabel(
                stringResource(R.string.settings_line_spacing),
                Modifier.padding(start = 4.dp, top = 22.dp, bottom = 8.dp),
            )
            StyledSegmentedTrack(
                options = ReaderLineHeights.indices.toList(),
                selected = step,
                labelOf = { lineSpacingLabel(it) },
                onSelect = onLineStep,
                sheet = true,
            )
        }
    }
    if (typing) {
        CustomTextSizeDialog(
            initial = sizeDraft,
            onApply = { sp ->
                save(sp)
                typing = false
            },
            onDismiss = { typing = false },
        )
    }
}

/**
 * Settings › App text size: 80 %, 90 %, 100 %, 115 % or 130 % of the
 * phone's font size for menus, lists, buttons and titles, as five tiles
 * (see [AppTextSizeTiles]), applied at once: the new size fades in
 * over the old one, this sheet growing with it (see
 * [com.kukilabu.ui.theme.AppTextScaleFade]). The lyrics keep their
 * Text & spacing size.
 */
@Composable
internal fun AppTextSizeSheet(
    percent: Int,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    SettingsSheet(header = SheetHeader(stringResource(R.string.settings_app_text_size)), onDismiss = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 18.dp, end = 18.dp, bottom = 24.dp),
        ) {
            AppTextSizeTiles(percent = percent, onSelect = onSelect)
        }
    }
}

/** The "Aa" of each App text size tile, smallest to largest; drawn in dp, so it never grows with the text. */
private val AppTextSizeGlyphs = listOf(15.dp, 18.dp, 21.dp, 25.dp, 29.dp)

/**
 * App text size's five tiles, one per step, side by side: an "Aa" drawn
 * at the step's size over its number ("115%"), the chosen tile in the
 * accent like the sheets' other picture tiles (Neo-Brutal: its yellow,
 * like its other sheet choices). When the numbers do not fit under the
 * tiles (a very large phone font size), they drop their % sign, and
 * TalkBack still says it; on a phone too narrow even for that, they
 * shrink.
 */
@Composable
internal fun AppTextSizeTiles(percent: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val style = LocalAppStyle.current
    val primary = MaterialTheme.colorScheme.primary
    val density = LocalDensity.current
    val haptics = rememberAppHaptics()
    val shape = styleCardShape(style, 16.dp)
    val brutal = style.brutalShadow != null
    val chosenInk = if (brutal) style.sheetChosenText else primary
    val scales = UserSettings.APP_TEXT_SCALES
    val full = scales.map { stringResource(R.string.settings_app_text_size_value, it) }
    val labelStyle = AppType.label.copy(fontFeatureSettings = "tnum")
    val measurer = rememberTextMeasurer()
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val gap = 8.dp
        val labelRoom = with(density) {
            ((maxWidth - gap * (scales.size - 1)) / scales.size - TileSidePad * 2).roundToPx()
        }
        val fits = full.all {
            measurer.measure(
                it,
                labelStyle.copy(fontWeight = FontWeight.SemiBold),
                maxLines = 1,
                softWrap = false,
            ).size.width <= labelRoom
        }
        Row(
            Modifier
                .fillMaxWidth()
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(gap),
        ) {
            scales.forEachIndexed { index, step ->
                val chosen = step == percent
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .then(
                            if (brutal) Modifier.sheetControlSurface(style, shape, chosen)
                            else Modifier.sheetTileSurface(style, shape, chosen),
                        )
                        .selectable(
                            selected = chosen,
                            role = Role.RadioButton,
                            onClick = {
                                if (!chosen) haptics.segment()
                                onSelect(step)
                            },
                        )
                        .padding(horizontal = TileSidePad, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(Modifier.height(40.dp), contentAlignment = Alignment.BottomCenter) {
                        val glyph = AppTextSizeGlyphs[index]
                        Text(
                            text = "Aa",
                            fontSize = with(density) { glyph.toSp() },
                            lineHeight = with(density) { (glyph * 1.2f).toSp() },
                            fontWeight = FontWeight.SemiBold,
                            color = if (chosen) chosenInk else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.clearAndSetSemantics { },
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = if (fits) full[index] else step.toString(),
                        style = labelStyle,
                        fontWeight = if (chosen) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (chosen) chosenInk else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                        autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = labelStyle.fontSize),
                        modifier = if (fits) Modifier
                        else Modifier.clearAndSetSemantics { text = AnnotatedString(full[index]) },
                    )
                }
            }
        }
    }
}

/** The space each side of an App text size tile's number. */
private val TileSidePad = 4.dp

/**
 * Settings › Show & hide: the switches for what the lyrics page shows
 * (Keep screen on, Show sol-fa, Show chords, Full chorus) and what Home
 * shows (Show Hymn of the Day, Show Continue card), in two captioned
 * cards. Each saves at once.
 */
@Composable
internal fun ShowHideSheet(
    settings: UserSettings,
    onKeepScreenOn: (Boolean) -> Unit,
    onShowSolfa: (Boolean) -> Unit,
    onShowChords: (Boolean) -> Unit,
    onFullChorus: (Boolean) -> Unit,
    onShowHymnOfDay: (Boolean) -> Unit,
    onShowContinueCard: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    SettingsSheet(header = SheetHeader(stringResource(R.string.settings_show_hide)), onDismiss = onDismiss) {
        ShowHideSwitches(
            settings = settings,
            onKeepScreenOn = onKeepScreenOn,
            onShowSolfa = onShowSolfa,
            onShowChords = onShowChords,
            onFullChorus = onFullChorus,
            onShowHymnOfDay = onShowHymnOfDay,
            onShowContinueCard = onShowContinueCard,
        )
    }
}

/** The body of [ShowHideSheet]: a LYRICS PAGE card and a HOME card of switches. */
@Composable
internal fun ShowHideSwitches(
    settings: UserSettings,
    onKeepScreenOn: (Boolean) -> Unit,
    onShowSolfa: (Boolean) -> Unit,
    onShowChords: (Boolean) -> Unit,
    onFullChorus: (Boolean) -> Unit,
    onShowHymnOfDay: (Boolean) -> Unit,
    onShowContinueCard: (Boolean) -> Unit,
) {
    val icons = LocalAppIcons.current
    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(start = 18.dp, end = 18.dp, bottom = 24.dp),
    ) {
        SheetCaps(
            stringResource(R.string.settings_show_hide_lyrics_page),
            Modifier
                .fillMaxWidth()
                .padding(start = 6.dp, top = 4.dp, bottom = 7.dp),
        )
        SheetCard {
            ToggleRow(
                icon = Symbols.StayCurrentPortrait,
                title = stringResource(R.string.settings_keep_screen_on),
                checked = settings.keepScreenOn,
                onCheckedChange = onKeepScreenOn,
            )
            SheetCardDivider(start = RowTextInset)
            ToggleRow(
                icon = icons.musicNote,
                title = stringResource(R.string.settings_show_solfa),
                checked = settings.showSolfa,
                onCheckedChange = onShowSolfa,
            )
            SheetCardDivider(start = RowTextInset)
            ToggleRow(
                icon = Symbols.Piano,
                title = stringResource(R.string.settings_show_chords),
                checked = settings.showChords,
                onCheckedChange = onShowChords,
            )
            SheetCardDivider(start = RowTextInset)
            ToggleRow(
                icon = Symbols.Repeat,
                title = stringResource(R.string.settings_full_chorus),
                checked = settings.repeatChorusFull,
                onCheckedChange = onFullChorus,
            )
        }
        SheetCaps(
            stringResource(R.string.settings_show_hide_home),
            Modifier
                .fillMaxWidth()
                .padding(start = 6.dp, top = 18.dp, bottom = 7.dp),
        )
        SheetCard {
            ToggleRow(
                icon = Symbols.Today,
                title = stringResource(R.string.settings_show_hymn_of_day),
                checked = settings.variantOverrides.showHymnOfDay,
                onCheckedChange = onShowHymnOfDay,
            )
            SheetCardDivider(start = RowTextInset)
            ToggleRow(
                icon = icons.history,
                title = stringResource(R.string.settings_show_continue_card),
                checked = settings.variantOverrides.showContinueCard,
                onCheckedChange = onShowContinueCard,
            )
        }
    }
}

/** The sol-fa chip of the previews: a note and "Doh is B♭ · sₗ" in a soft accent pill. */
@Composable
internal fun SolfaChip(text: String) {
    val primary = MaterialTheme.colorScheme.primary
    Row(
        modifier = Modifier
            .heightIn(min = 34.dp)
            .clip(RoundedCornerShape(17.dp))
            .background(primary.copy(alpha = 0.14f))
            .padding(start = 10.dp, end = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(LocalAppIcons.current.musicNote, contentDescription = null, tint = primary, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(text, style = AppType.label, color = primary)
    }
}

/**
 * Auto-scroll: the default time to scroll one whole hymn (−/+ ten
 * seconds, or the slider, 0:30–10:00) and the countdown before it starts.
 * Each change saves at once — the slider when it is let go.
 */
@Composable
internal fun AutoScrollSheet(
    durationSec: Int,
    delaySec: Int,
    setlistAutoAdvance: Boolean,
    onDuration: (Int) -> Unit,
    onDelay: (Int) -> Unit,
    onSetlistAutoAdvance: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val min = AutoScrollMath.MIN_DURATION_SEC
    val max = AutoScrollMath.MAX_DURATION_SEC
    var draft by remember(durationSec) { mutableIntStateOf(durationSec.coerceIn(min, max)) }
    fun save(sec: Int) {
        val next = (((sec + 5) / 10) * 10).coerceIn(min, max)
        draft = next
        onDuration(next)
    }
    val durationLabel = stringResource(R.string.settings_default_duration)
    SettingsSheet(
        header = SheetHeader(stringResource(R.string.settings_autoscroll)),
        onDismiss = onDismiss,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 18.dp, end = 18.dp, bottom = 24.dp),
        ) {
            SheetLabel(stringResource(R.string.settings_default_duration), Modifier.padding(start = 4.dp, bottom = 8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                RoundStepButton(
                    icon = Symbols.Remove,
                    contentDescription = stringResource(R.string.settings_duration_less),
                    onClick = { save(draft - AutoScrollMath.DURATION_STEP_SEC) },
                    size = 56.dp,
                    enabled = draft > min,
                )
                Text(
                    text = AutoScrollMath.formatDuration(draft),
                    // Even-width digits, so the time doesn't jiggle as it steps.
                    style = AppType.display.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                RoundStepButton(
                    icon = Symbols.Add,
                    contentDescription = stringResource(R.string.settings_duration_more),
                    onClick = { save(draft + AutoScrollMath.DURATION_STEP_SEC) },
                    size = 56.dp,
                    enabled = draft < max,
                )
            }
            StyledSlider(
                value = draft.toFloat(),
                onValueChange = { v -> draft = ((v / 10f).roundToInt() * 10).coerceIn(min, max) },
                onValueChangeFinished = { save(draft) },
                valueRange = min.toFloat()..max.toFloat(),
                valueLabel = { AutoScrollMath.formatDuration(draft) },
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { contentDescription = durationLabel },
            )
            Row(Modifier.fillMaxWidth().padding(horizontal = 2.dp)) {
                Text(
                    AutoScrollMath.formatDuration(min),
                    style = AppType.caption,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    AutoScrollMath.formatDuration(max),
                    style = AppType.caption,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            SheetCaption(
                stringResource(R.string.settings_duration_caption),
                Modifier.padding(start = 4.dp, end = 4.dp, top = 10.dp),
            )
            Spacer(Modifier.height(18.dp))
            SheetCardDivider()

            SheetLabel(
                stringResource(R.string.settings_autoscroll_delay),
                Modifier.padding(start = 4.dp, top = 20.dp, bottom = 8.dp),
            )
            StyledSegmentedTrack(
                options = DelayOptions,
                selected = delaySec,
                labelOf = { delayLabel(it) },
                onSelect = onDelay,
                sheet = true,
            )
            SheetCaption(
                stringResource(R.string.settings_delay_caption),
                Modifier.padding(start = 4.dp, end = 4.dp, top = 10.dp),
            )
            Spacer(Modifier.height(18.dp))
            SheetCardDivider()

            // Opt-in (D-62): in a setlist, the end of one hymn opens the next.
            val haptics = rememberAppHaptics()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .toggleable(
                        value = setlistAutoAdvance,
                        role = Role.Switch,
                        onValueChange = { on ->
                            haptics.toggle(on)
                            onSetlistAutoAdvance(on)
                        },
                    )
                    .heightIn(min = 56.dp)
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.settings_setlist_auto_advance),
                    style = AppType.rowTitle,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp),
                )
                AppSwitch(checked = setlistAutoAdvance)
            }
            SheetCaption(
                stringResource(R.string.settings_setlist_auto_advance_caption),
                Modifier.padding(start = 4.dp, end = 4.dp, top = 4.dp, bottom = 22.dp),
            )
        }
    }
}
