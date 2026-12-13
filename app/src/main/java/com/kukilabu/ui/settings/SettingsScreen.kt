package com.kukilabu.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FormatLineSpacing
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.HourglassEmpty
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.StayCurrentPortrait
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kukilabu.app.R
import com.kukilabu.data.prefs.FontPreset
import com.kukilabu.data.prefs.ThemeChoice
import com.kukilabu.data.prefs.UiStyle
import com.kukilabu.data.prefs.UserSettings
import com.kukilabu.di.AppContainer
import com.kukilabu.domain.AutoScrollMath
import com.kukilabu.domain.ReadingFormat
import com.kukilabu.domain.ReleaseVersion
import com.kukilabu.ui.components.ActionPill
import com.kukilabu.ui.components.CollapsedTitleBar
import com.kukilabu.ui.components.PillKind
import com.kukilabu.ui.components.ScreenTitle
import com.kukilabu.ui.components.StyledCard
import com.kukilabu.ui.components.StyledCircleIconButton
import com.kukilabu.ui.components.StyledDialogSurface
import com.kukilabu.ui.components.StyledSegmentedTrack
import com.kukilabu.ui.components.StyledSlider
import com.kukilabu.ui.components.StyledValuePill
import com.kukilabu.ui.components.dangerColor
import com.kukilabu.ui.components.styleSheetColor
import com.kukilabu.ui.theme.LocalAppIcons
import com.kukilabu.ui.theme.LocalAppStyle
import com.kukilabu.ui.theme.ReaderLineHeights
import com.kukilabu.ui.theme.ReaderTextSizes
import com.kukilabu.ui.theme.SurfaceKind
import com.kukilabu.ui.theme.fontFamilyFor
import com.kukilabu.ui.theme.panelDividerColor
import com.kukilabu.ui.theme.panelDividerWidth
import com.kukilabu.ui.theme.styleCardShape
import com.kukilabu.ui.theme.styleSpecFor
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** Where a row's text starts inside its card: 14 dp margin, a 40 dp icon tile, a 14 dp gap. */
private val RowTextInset = 68.dp

/** How far the big title scrolls before the small title bar fades in. */
private val CollapseAfter = 56.dp

private val TextSizeRange = UserSettings.MIN_TEXT_SIZE_SP..UserSettings.MAX_TEXT_SIZE_SP

private val DelayOptions = listOf(0, 5, 10, 15)

/** The sheet or dialog open on top of Settings (one at a time). */
private enum class SettingsPopup { FONT, TEXT_SIZE, UPDATES, ABOUT, RESET }

/**
 * Settings: a live Preview of the reading text, then Appearance (Theme ·
 * Font), Reading, Auto-scroll and App groups, and "Reset to default" as
 * a red text button at the very bottom behind a confirm sheet (see
 * docs/DECISIONS.md). Sliders follow the finger and save once on release.
 */
@Composable
fun SettingsScreen(
    container: AppContainer,
    settings: UserSettings,
    onOpenTheme: () -> Unit = {},
) {
    val scope = rememberCoroutineScope()
    val store = container.settingsStore
    val icons = LocalAppIcons.current
    val context = LocalContext.current
    val versionName = remember(context) {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull()
            ?: "unknown"
    }
    // Never invent a version: a build without one shows "unknown" (see docs/DECISIONS.md).
    val versionLabel = ReleaseVersion.displayLabel(versionName)

    val scroll = rememberScrollState()
    val collapseAfterPx = with(LocalDensity.current) { CollapseAfter.toPx() }
    val collapsed by remember(collapseAfterPx) { derivedStateOf { scroll.value > collapseAfterPx } }

    // Slider drafts: the value follows the finger (and the Preview with it)
    // and is saved once when the drag ends; a re-read of the saved value resets them.
    val savedSize = settings.effectiveReaderTextSizeSp(ReaderTextSizes).roundToInt()
        .coerceIn(TextSizeRange.first, TextSizeRange.last)
    var sizeDraft by remember(savedSize) { mutableIntStateOf(savedSize) }
    var durationDraft by remember(settings.autoScrollDurationSec) {
        mutableIntStateOf(settings.autoScrollDurationSec)
    }
    val lineStep = settings.readerLineHeightStep.coerceIn(0, ReaderLineHeights.lastIndex)
    var popup by remember { mutableStateOf<SettingsPopup?>(null) }

    fun saveSize(sp: Int) {
        val next = sp.coerceIn(TextSizeRange.first, TextSizeRange.last)
        sizeDraft = next
        scope.launch { store.setCustomTextSizeSp(next) }
    }

    Box(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scroll)
                .padding(bottom = 96.dp),
        ) {
            ScreenTitle(stringResource(R.string.settings_title))
            Column(Modifier.padding(horizontal = 14.dp)) {
                PreviewCard(
                    font = settings.fontPreset,
                    sizeSp = sizeDraft,
                    lineHeight = ReaderLineHeights[lineStep],
                )

                GroupLabel(stringResource(R.string.settings_group_appearance))
                StyledCard {
                    SettingsRow(
                        title = stringResource(R.string.settings_theme),
                        value = settings.uiStyle.label,
                        onClick = onOpenTheme,
                        leading = { IconTile(Icons.Rounded.Palette) },
                    )
                    RowDivider()
                    SettingsRow(
                        title = stringResource(R.string.settings_font),
                        value = settings.fontPreset.label,
                        onClick = { popup = SettingsPopup.FONT },
                        leading = {
                            Tile {
                                Text(
                                    text = "Aa",
                                    fontFamily = fontFamilyFor(settings.fontPreset),
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        },
                    )
                }

                GroupLabel(stringResource(R.string.settings_group_reading))
                StyledCard {
                    SettingsRow(
                        title = stringResource(R.string.settings_text_size),
                        onClick = null,
                        leading = { IconTile(Icons.Rounded.FormatSize) },
                        trailing = {
                            ValuePill(
                                text = sizeDraft.toString(),
                                contentDescription = stringResource(R.string.settings_text_size_edit, sizeDraft),
                                onClick = { popup = SettingsPopup.TEXT_SIZE },
                            )
                        },
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = RowTextInset - 12.dp, end = 4.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SizeStepButton(
                            fontSize = 14.sp,
                            contentDescription = stringResource(R.string.reader_text_smaller),
                            onClick = { saveSize(sizeDraft - 1) },
                        )
                        StyledSlider(
                            value = sizeDraft.toFloat(),
                            onValueChange = { v ->
                                sizeDraft = v.roundToInt().coerceIn(TextSizeRange.first, TextSizeRange.last)
                            },
                            onValueChangeFinished = { saveSize(sizeDraft) },
                            valueRange = TextSizeRange.first.toFloat()..TextSizeRange.last.toFloat(),
                            modifier = Modifier.weight(1f),
                        )
                        SizeStepButton(
                            fontSize = 24.sp,
                            contentDescription = stringResource(R.string.reader_text_larger),
                            onClick = { saveSize(sizeDraft + 1) },
                        )
                    }
                    RowDivider()
                    SettingsRow(
                        title = stringResource(R.string.settings_line_spacing),
                        onClick = null,
                        leading = { IconTile(Icons.Rounded.FormatLineSpacing) },
                    )
                    StyledSegmentedTrack(
                        options = ReaderLineHeights.indices.toList(),
                        selected = lineStep,
                        labelOf = { step ->
                            stringResource(
                                R.string.settings_line_spacing_value,
                                ReadingFormat.lineSpacing(ReaderLineHeights[step]),
                            )
                        },
                        onSelect = { step -> scope.launch { store.setLineHeightStep(step) } },
                        modifier = Modifier.padding(start = RowTextInset, end = 16.dp, bottom = 14.dp),
                    )
                    RowDivider()
                    ToggleRow(
                        icon = Icons.Rounded.StayCurrentPortrait,
                        title = stringResource(R.string.settings_keep_screen_on),
                        checked = settings.keepScreenOn,
                        onCheckedChange = { on -> scope.launch { store.setKeepScreenOn(on) } },
                    )
                    RowDivider()
                    ToggleRow(
                        icon = icons.musicNote,
                        title = stringResource(R.string.settings_show_solfa),
                        checked = settings.showSolfa,
                        onCheckedChange = { on -> scope.launch { store.setShowSolfa(on) } },
                    )
                }

                GroupLabel(stringResource(R.string.settings_group_autoscroll))
                StyledCard {
                    SettingsRow(
                        title = stringResource(R.string.settings_duration),
                        onClick = null,
                        leading = { IconTile(icons.timer) },
                        trailing = { ValuePill(AutoScrollMath.formatDuration(durationDraft)) },
                    )
                    StyledSlider(
                        value = durationDraft.toFloat(),
                        onValueChange = { v ->
                            durationDraft = ((v / 10f).roundToInt() * 10)
                                .coerceIn(AutoScrollMath.MIN_DURATION_SEC, AutoScrollMath.MAX_DURATION_SEC)
                        },
                        onValueChangeFinished = {
                            val chosen = durationDraft
                            scope.launch { store.setAutoScrollDurationSec(chosen) }
                        },
                        valueRange = AutoScrollMath.MIN_DURATION_SEC.toFloat()..AutoScrollMath.MAX_DURATION_SEC.toFloat(),
                        modifier = Modifier.padding(start = RowTextInset, end = 16.dp, bottom = 10.dp),
                    )
                    RowDivider()
                    SettingsRow(
                        title = stringResource(R.string.settings_autoscroll_delay),
                        onClick = null,
                        leading = { IconTile(Icons.Rounded.HourglassEmpty) },
                    )
                    StyledSegmentedTrack(
                        options = DelayOptions,
                        selected = settings.autoScrollDelaySec,
                        labelOf = { sec ->
                            if (sec == 0) {
                                stringResource(R.string.settings_delay_none)
                            } else {
                                stringResource(R.string.settings_delay_seconds, sec)
                            }
                        },
                        onSelect = { sec -> scope.launch { store.setAutoScrollDelaySec(sec) } },
                        modifier = Modifier.padding(start = RowTextInset, end = 16.dp, bottom = 14.dp),
                    )
                }

                GroupLabel(stringResource(R.string.settings_group_app))
                StyledCard {
                    SettingsRow(
                        title = stringResource(R.string.settings_check_updates),
                        value = versionLabel,
                        onClick = { popup = SettingsPopup.UPDATES },
                        leading = { IconTile(Icons.Rounded.Refresh) },
                    )
                    RowDivider()
                    SettingsRow(
                        title = stringResource(R.string.settings_about),
                        onClick = { popup = SettingsPopup.ABOUT },
                        leading = { IconTile(Icons.Rounded.Info) },
                    )
                }

                ResetButton(onClick = { popup = SettingsPopup.RESET })
            }
        }
        CollapsedTitleBar(
            text = stringResource(R.string.settings_title),
            visible = collapsed,
            modifier = Modifier.align(Alignment.TopCenter),
        )
    }

    val dismiss = { popup = null }
    when (popup) {
        SettingsPopup.FONT -> FontSheet(
            selected = settings.fontPreset,
            onSelect = { preset -> scope.launch { store.setFontPreset(preset) } },
            onDismiss = dismiss,
        )
        SettingsPopup.TEXT_SIZE -> CustomTextSizeDialog(
            initial = sizeDraft,
            onApply = { sp ->
                saveSize(sp)
                popup = null
            },
            onDismiss = dismiss,
        )
        SettingsPopup.UPDATES -> AppUpdateDialog(
            updater = container.appUpdater,
            currentVersionName = versionName,
            onDismiss = dismiss,
        )
        SettingsPopup.ABOUT -> AboutDialog(
            container = container,
            versionName = versionName,
            dataVersion = settings.importedDataVersion,
            onDismiss = dismiss,
        )
        SettingsPopup.RESET -> ResetSheet(
            onReset = { scope.launch { store.resetAllToDefaults() } },
            onDismiss = dismiss,
        )
        null -> Unit
    }
}

/** The Preview card: two real hymn lines in the chosen font, size and line spacing. */
@Composable
private fun PreviewCard(font: FontPreset, sizeSp: Int, lineHeight: Float) {
    val spacing = stringResource(R.string.settings_line_spacing_value, ReadingFormat.lineSpacing(lineHeight))
    StyledCard {
        Column(Modifier.padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 16.dp)) {
            Text(
                text = stringResource(R.string.settings_preview).uppercase(),
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.settings_preview_text),
                fontFamily = fontFamilyFor(font),
                fontSize = sizeSp.sp,
                lineHeight = (sizeSp * lineHeight).sp,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.settings_preview_caption, font.label, sizeSp, spacing),
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** A group label above a card ("APPEARANCE"): 12.5 sp bold, spaced capitals, muted. */
@Composable
private fun GroupLabel(text: String) {
    Text(
        text = text.uppercase(),
        fontSize = 12.5.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .padding(start = 8.dp, top = 24.dp, bottom = 10.dp)
            .semantics { heading() },
    )
}

private fun tileShape(kind: SurfaceKind): Shape = when (kind) {
    SurfaceKind.SWISS_GRID, SurfaceKind.BRUTAL -> RoundedCornerShape(6.dp)
    SurfaceKind.CYBER_CUT -> CutCornerShape(8.dp)
    else -> RoundedCornerShape(12.dp)
}

/** The 40 dp soft accent tile at the start of a row. */
@Composable
private fun Tile(content: @Composable () -> Unit) {
    val shape = tileShape(LocalAppStyle.current.surfaceKind)
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
private fun IconTile(icon: ImageVector) {
    Tile {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp),
        )
    }
}

/**
 * One settings row: icon tile, title, an optional muted value and a
 * chevron when the row opens something; [trailing] replaces value and
 * chevron (the size pill).
 */
@Composable
private fun SettingsRow(
    title: String,
    onClick: (() -> Unit)?,
    leading: @Composable () -> Unit,
    value: String? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .heightIn(min = 62.dp)
            .padding(start = 14.dp, end = if (onClick != null) 12.dp else 16.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leading()
        Spacer(Modifier.width(14.dp))
        Text(
            text = title,
            fontSize = 16.5.sp,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
        }
        if (value != null) {
            Spacer(Modifier.width(8.dp))
            Text(
                text = value,
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 180.dp),
            )
        }
        if (onClick != null) {
            Spacer(Modifier.width(6.dp))
            Icon(
                imageVector = LocalAppIcons.current.chevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

/** A switch row; the whole row toggles, and TalkBack reads it as one switch. */
@Composable
private fun ToggleRow(
    icon: ImageVector,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .heightIn(min = 62.dp)
            .padding(start = 14.dp, end = 16.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTile(icon)
        Spacer(Modifier.width(14.dp))
        Text(
            text = title,
            fontSize = 16.5.sp,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .weight(1f)
                .padding(end = 10.dp),
        )
        Switch(checked = checked, onCheckedChange = null)
    }
}

/** The hairline between rows, from the text start to the card's inner edge. */
@Composable
private fun RowDivider() {
    val style = LocalAppStyle.current
    HorizontalDivider(
        modifier = Modifier.padding(start = RowTextInset, end = 14.dp),
        thickness = style.panelDividerWidth(),
        color = style.panelDividerColor(),
    )
}

/** A soft accent pill with a value ("16", "2:30"); tappable when [onClick] is set. */
@Composable
private fun ValuePill(
    text: String,
    contentDescription: String? = null,
    onClick: (() -> Unit)? = null,
) {
    val shape = RoundedCornerShape(50)
    Box(
        modifier = Modifier
            .sizeIn(minWidth = 56.dp, minHeight = 34.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
            .then(
                if (onClick != null) {
                    Modifier
                        .clickable(role = Role.Button, onClick = onClick)
                        .semantics { if (contentDescription != null) this.contentDescription = contentDescription }
                } else {
                    Modifier
                },
            )
            .padding(horizontal = 14.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            fontSize = 16.5.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            modifier = if (onClick != null && contentDescription != null) Modifier.clearAndSetSemantics { } else Modifier,
        )
    }
}

/** The small "A" and the big "A" beside the size slider: one sp smaller or larger. */
@Composable
private fun SizeStepButton(
    fontSize: TextUnit,
    contentDescription: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "A",
            fontSize = fontSize,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.clearAndSetSemantics { },
        )
    }
}

/** "Reset to default" as a red text button with its caption, kept apart at the very bottom. */
@Composable
private fun ResetButton(onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .clickable(role = Role.Button, onClick = onClick)
                .heightIn(min = 46.dp)
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.settings_reset),
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = dangerColor(),
            )
        }
        Text(
            text = stringResource(R.string.settings_reset_caption),
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 20.dp),
        )
    }
}

/**
 * A bottom sheet with a big title and a round close button; [content]
 * gets a `close` that slides the sheet away before dismissing.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TitledSheet(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.(close: () -> Unit) -> Unit,
) {
    val style = LocalAppStyle.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val close: () -> Unit = {
        scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        containerColor = styleSheetColor(style),
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 22.dp, end = 16.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() },
            )
            StyledCircleIconButton(
                icon = Icons.Rounded.Close,
                contentDescription = stringResource(R.string.settings_close),
                onClick = close,
            )
        }
        content(close)
    }
}

/** The Font sheet: every font, each name written in its own font; picking one saves and closes. */
@Composable
private fun FontSheet(
    selected: FontPreset,
    onSelect: (FontPreset) -> Unit,
    onDismiss: () -> Unit,
) {
    val style = LocalAppStyle.current
    val shape = styleCardShape(style)
    TitledSheet(title = stringResource(R.string.settings_font), onDismiss = onDismiss) { close ->
        Column(
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp)
                .clip(shape)
                .background(style.cardBg)
                .border(style.cardBorderWidth, style.cardBorder, shape)
                .verticalScroll(rememberScrollState())
                .selectableGroup(),
        ) {
            FontPreset.entries.forEachIndexed { index, preset ->
                val isSelected = preset == selected
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectable(
                            selected = isSelected,
                            role = Role.RadioButton,
                            onClick = {
                                onSelect(preset)
                                close()
                            },
                        )
                        .heightIn(min = 54.dp)
                        .padding(start = 18.dp, end = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = preset.label,
                        fontFamily = fontFamilyFor(preset),
                        fontSize = 17.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    RadioButton(selected = isSelected, onClick = null)
                    Spacer(Modifier.width(8.dp))
                }
                if (index < FontPreset.entries.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 18.dp),
                        thickness = style.panelDividerWidth(),
                        color = style.panelDividerColor(),
                    )
                }
            }
        }
    }
}

/** "Reset to default?": says what goes back, and that favourites, setlists and history stay. */
@Composable
private fun ResetSheet(onReset: () -> Unit, onDismiss: () -> Unit) {
    TitledSheet(title = stringResource(R.string.settings_reset_confirm_title), onDismiss = onDismiss) { close ->
        Text(
            text = stringResource(R.string.settings_reset_confirm_body),
            fontSize = 16.5.sp,
            lineHeight = 24.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 22.dp),
        )
        Spacer(Modifier.height(22.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ActionPill(
                text = stringResource(R.string.jump_cancel),
                onClick = close,
                kind = PillKind.SECONDARY,
                modifier = Modifier.weight(1f),
            )
            ActionPill(
                text = stringResource(R.string.settings_reset_action),
                onClick = {
                    onReset()
                    close()
                },
                kind = PillKind.DANGER_FILLED,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/** Type any reader text size inside the allowed range. */
@Composable
private fun CustomTextSizeDialog(
    initial: Int,
    onApply: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val style = LocalAppStyle.current
    var input by remember { mutableStateOf(initial.toString()) }
    val parsed = ReadingFormat.parseTextSize(input, TextSizeRange)
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    StyledDialogSurface(onDismissRequest = onDismiss) {
        Text(
            text = stringResource(R.string.settings_custom_size_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.settings_custom_size_body, TextSizeRange.first, TextSizeRange.last),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = input,
            onValueChange = { next -> if (ReadingFormat.acceptsTextSizeInput(next)) input = next },
            label = { Text(stringResource(R.string.settings_custom_size_label, TextSizeRange.first, TextSizeRange.last)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { parsed?.let(onApply) }),
            shape = styleCardShape(style, 14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focus),
        )
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ActionPill(
                text = stringResource(R.string.jump_cancel),
                onClick = onDismiss,
                modifier = Modifier.weight(1f),
            )
            ActionPill(
                text = stringResource(R.string.settings_apply),
                onClick = { parsed?.let(onApply) },
                kind = PillKind.PRIMARY,
                enabled = parsed != null,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/** About: version, data version, rights note, per-book credits and the font licence. */
@Composable
private fun AboutDialog(
    container: AppContainer,
    versionName: String,
    dataVersion: Int,
    onDismiss: () -> Unit,
) {
    val icons = LocalAppIcons.current
    val books by container.repository.books().collectAsStateWithLifecycle(initialValue = emptyList())
    StyledDialogSurface(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 460.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icons.library,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp),
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(4.dp))
            StyledValuePill(stringResource(R.string.settings_version, versionName, dataVersion))
            container.importError?.let { err ->
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.settings_import_failed, err),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.settings_rights_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (books.isNotEmpty()) {
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 10.dp),
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant,
                )
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = stringResource(R.string.settings_credits).uppercase(),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.height(6.dp))
                    books.forEachIndexed { idx, b ->
                        val rightsLabel = when (b.rightsStatus) {
                            "public_domain" -> stringResource(R.string.rights_public_domain)
                            "permission" -> stringResource(R.string.rights_permission)
                            else -> stringResource(R.string.rights_other)
                        }
                        Text(b.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            stringResource(R.string.credits_rights, rightsLabel),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (!b.edition.isNullOrBlank()) {
                            Text(
                                b.edition,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (idx < books.lastIndex) Spacer(Modifier.height(6.dp))
                    }
                }
            }
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 10.dp),
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
            )
            Text(
                text = stringResource(R.string.settings_font_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Spacer(Modifier.height(14.dp))
        ActionPill(
            text = stringResource(R.string.settings_close),
            onClick = onDismiss,
            kind = PillKind.PRIMARY,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Theme: Customize at the top, then every style as a live preview card. */
@Composable
fun UiStyleStudioScreen(
    container: AppContainer,
    settings: UserSettings,
    onBack: () -> Unit,
    onOpenCustomizer: () -> Unit = {},
) {
    val scope = rememberCoroutineScope()
    val icons = LocalAppIcons.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .navigationBarsPadding(),
    ) {
        StudioTopBar(
            title = stringResource(R.string.settings_theme),
            onBack = onBack,
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            StyledCard(onClick = onOpenCustomizer) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 62.dp)
                        .padding(start = 14.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconTile(icons.tune)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = stringResource(R.string.settings_customize),
                                fontSize = 16.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            if (settings.variantOverrides.hasCustomizations()) {
                                Spacer(Modifier.width(8.dp))
                                StyledValuePill(stringResource(R.string.settings_custom_badge))
                            }
                        }
                        Text(
                            text = stringResource(R.string.settings_customize_body),
                            fontSize = 13.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        imageVector = icons.chevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            UiStyle.entries.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    pair.forEach { preset ->
                        UiStylePreviewCard(
                            preset = preset,
                            selected = settings.uiStyle == preset && settings.theme != ThemeChoice.DYNAMIC,
                            onClick = {
                                scope.launch {
                                    container.settingsStore.selectPresetStyle(preset)
                                    if (settings.theme == ThemeChoice.DYNAMIC) {
                                        container.settingsStore.setTheme(ThemeChoice.SYSTEM)
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun StudioTopBar(
    title: String,
    onBack: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StyledCircleIconButton(
            icon = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = stringResource(R.string.reader_back),
            onClick = onBack,
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}


@Composable
private fun UiStylePreviewCard(
    preset: UiStyle,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val preview = styleSpecFor(preset)
    val shape = styleCardShape(preview, 16.dp)
    Surface(
        modifier = modifier
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = preview.canvasBg,
        border = BorderStroke(
            width = if (selected) 2.25.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else preview.cardBorder,
        ),
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(20.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Brush.horizontalGradient(listOf(preview.heroStart, preview.heroEnd)))
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Box(
                    modifier = Modifier
                        .width(36.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(preview.heroTitle.copy(alpha = 0.85f)),
                )
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(preview.heroArrowBg),
                )
            }
            Spacer(Modifier.height(6.dp))
            repeat(2) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(13.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(preview.cardBg)
                        .border(0.5.dp, preview.cardBorder, RoundedCornerShape(4.dp))
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(preview.badgeBg.takeIf { it != Color.Transparent } ?: preview.badgeText),
                    )
                    Spacer(Modifier.width(4.dp))
                    Box(
                        modifier = Modifier
                            .width(46.dp)
                            .height(3.dp)
                            .clip(CircleShape)
                            .background(preview.colors.onSurface.copy(alpha = 0.45f)),
                    )
                }
                Spacer(Modifier.height(3.dp))
            }
            Spacer(Modifier.height(5.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = preset.label,
                        fontSize = 12.5.sp,
                        lineHeight = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = preview.colors.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = preset.subtitle,
                        fontSize = 10.sp,
                        color = preview.colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (selected) {
                    Spacer(Modifier.width(4.dp))
                    Box(
                        modifier = Modifier
                            .size(19.dp)
                            .clip(CircleShape)
                            .background(preview.pillActiveBg),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            tint = preview.pillActiveText,
                            modifier = Modifier.size(12.dp),
                        )
                    }
                }
            }
        }
    }
}
