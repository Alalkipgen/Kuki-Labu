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
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.StayCurrentPortrait
import androidx.compose.material.icons.rounded.Vibration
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
import com.kukilabu.ui.components.fadeBottom
import com.kukilabu.ui.components.LocalDockInset
import com.kukilabu.data.prefs.SettingsSnapshot
import com.kukilabu.ui.components.UndoSnackbar
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.ui.text.TextStyle
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.material3.LocalTextStyle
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
import com.kukilabu.ui.components.rememberAppHaptics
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

/** The sheet or dialog open on top of Settings (one at a time). */
private enum class SettingsPopup { FONT, TEXT_SPACING, AUTO_SCROLL, UPDATES, ABOUT, LICENCES, RESET }

/**
 * Settings: a live Preview of the reading text, then Appearance (Theme ·
 * Font), Reading (Text & spacing › · Auto-scroll › · Keep screen on ·
 * Show sol-fa) and App (Check for updates › · About ›) groups, and
 * "Reset to default" as a red text button at the very bottom behind a
 * confirm sheet. Every › opens a bottom sheet (D-49).
 */
@Composable
fun SettingsScreen(
    container: AppContainer,
    settings: UserSettings,
    onOpenTheme: () -> Unit = {},
    onOpenBook: (bookId: String) -> Unit = {},
    onOpenCustomizer: () -> Unit = {},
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

    val sizeSp = settings.effectiveReaderTextSizeSp(ReaderTextSizes).roundToInt()
        .coerceIn(TextSizeRange.first, TextSizeRange.last)
    val lineStep = settings.readerLineHeightStep.coerceIn(0, ReaderLineHeights.lastIndex)
    val delaySec = settings.autoScrollDelaySec
    var popup by remember { mutableStateOf<SettingsPopup?>(null) }
    // What Reset to default cleared, while its snackbar can still undo it (D-52).
    var resetUndo by remember { mutableStateOf<Pair<SettingsSnapshot, Long>?>(null) }
    val dock = LocalDockInset.current

    Box(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .fadeBottom(dock + 46.dp)
                .verticalScroll(scroll)
                .padding(bottom = dock + 26.dp),
        ) {
            ScreenTitle(stringResource(R.string.settings_title))
            Column(Modifier.padding(horizontal = 14.dp)) {
                PreviewCard(
                    font = settings.fontPreset,
                    sizeSp = sizeSp,
                    lineStep = lineStep,
                    showSolfa = settings.showSolfa,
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
                    // One tap from Settings; Theme keeps its Customize card too.
                    SettingsRow(
                        title = stringResource(R.string.settings_customize_theme),
                        onClick = onOpenCustomizer,
                        leading = { IconTile(icons.tune) },
                        trailing = if (settings.variantOverrides.hasCustomizations()) {
                            { StyledValuePill(stringResource(R.string.settings_custom_badge)) }
                        } else {
                            null
                        },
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
                    RowDivider()
                    ToggleRow(
                        icon = Icons.Rounded.Vibration,
                        title = stringResource(R.string.settings_haptics),
                        checked = settings.hapticsEnabled,
                        onCheckedChange = { on -> scope.launch { store.setHapticsEnabled(on) } },
                    )
                }

                GroupLabel(stringResource(R.string.settings_group_reading))
                StyledCard {
                    SettingsRow(
                        title = stringResource(R.string.settings_text_spacing),
                        value = stringResource(R.string.settings_text_spacing_value, sizeSp, lineSpacingLabel(lineStep)),
                        onClick = { popup = SettingsPopup.TEXT_SPACING },
                        leading = { IconTile(Icons.Rounded.FormatSize) },
                    )
                    RowDivider()
                    SettingsRow(
                        title = stringResource(R.string.settings_autoscroll),
                        value = if (delaySec == 0) {
                            stringResource(
                                R.string.settings_autoscroll_value_no_delay,
                                AutoScrollMath.formatDuration(settings.autoScrollDurationSec),
                            )
                        } else {
                            stringResource(
                                R.string.settings_autoscroll_value_delay,
                                AutoScrollMath.formatDuration(settings.autoScrollDurationSec),
                                delaySec,
                            )
                        },
                        onClick = { popup = SettingsPopup.AUTO_SCROLL },
                        leading = { IconTile(Icons.Rounded.Schedule) },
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

                ResetRow(onClick = { popup = SettingsPopup.RESET })
            }
        }
        CollapsedTitleBar(
            text = stringResource(R.string.settings_title),
            visible = collapsed,
            modifier = Modifier.align(Alignment.TopCenter),
        )
        resetUndo?.let { (snapshot, id) ->
            UndoSnackbar(
                message = stringResource(R.string.settings_reset_done),
                actionLabel = stringResource(R.string.undo),
                onAction = {
                    scope.launch { store.restoreSettings(snapshot) }
                    resetUndo = null
                },
                onTimeout = { resetUndo = null },
                key = id,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = dock),
            )
        }
    }

    val dismiss = { popup = null }
    when (popup) {
        SettingsPopup.FONT -> FontSheet(
            selected = settings.fontPreset,
            onSelect = { preset -> scope.launch { store.setFontPreset(preset) } },
            onDismiss = dismiss,
        )
        SettingsPopup.TEXT_SPACING -> TextSpacingSheet(
            font = settings.fontPreset,
            sizeSp = sizeSp,
            lineStep = lineStep,
            showSolfa = settings.showSolfa,
            onSize = { sp -> scope.launch { store.setCustomTextSizeSp(sp) } },
            onLineStep = { step -> scope.launch { store.setLineHeightStep(step) } },
            onDismiss = dismiss,
        )
        SettingsPopup.AUTO_SCROLL -> AutoScrollSheet(
            durationSec = settings.autoScrollDurationSec,
            delaySec = delaySec,
            setlistAutoAdvance = settings.setlistAutoAdvance,
            onDuration = { sec -> scope.launch { store.setAutoScrollDurationSec(sec) } },
            onDelay = { sec -> scope.launch { store.setAutoScrollDelaySec(sec) } },
            onSetlistAutoAdvance = { on -> scope.launch { store.setSetlistAutoAdvance(on) } },
            onDismiss = dismiss,
        )
        SettingsPopup.UPDATES -> AppUpdateSheet(
            updater = container.appUpdater,
            currentVersionName = versionName,
            onDismiss = dismiss,
        )
        SettingsPopup.ABOUT -> {
            val books by container.repository.books().collectAsStateWithLifecycle(initialValue = emptyList())
            AboutSheet(
                books = books,
                versionLabel = versionLabel,
                dataVersion = settings.importedDataVersion,
                importError = container.importError,
                onOpenBook = { id ->
                    popup = null
                    onOpenBook(id)
                },
                onOpenLicences = { popup = SettingsPopup.LICENCES },
                onDismiss = dismiss,
            )
        }
        SettingsPopup.LICENCES -> LicencesSheet(
            onBackToAbout = { popup = SettingsPopup.ABOUT },
            onDismiss = dismiss,
        )
        SettingsPopup.RESET -> ResetDialog(
            onReset = {
                popup = null
                scope.launch { resetUndo = store.resetAllToDefaults() to System.nanoTime() }
            },
            onDismiss = dismiss,
        )
        null -> Unit
    }
}

/**
 * The Preview card: the sol-fa line (while Show sol-fa is on) and a real
 * hymn line in the chosen font, size and line spacing, then
 * "Inter · 16 sp · 1.5×".
 */
@Composable
private fun PreviewCard(font: FontPreset, sizeSp: Int, lineStep: Int, showSolfa: Boolean) {
    val lineHeight = ReaderLineHeights[lineStep]
    StyledCard {
        Column(Modifier.padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 14.dp)) {
            Text(
                text = stringResource(R.string.settings_preview).uppercase(),
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (showSolfa) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.settings_preview_solfa, previewSolfa()),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.settings_preview_text).substringBefore('\n'),
                fontFamily = fontFamilyFor(font),
                fontSize = sizeSp.sp,
                lineHeight = (sizeSp * lineHeight).sp,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.settings_preview_caption, font.label, sizeSp, lineSpacingLabel(lineStep)),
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
        SettingsRowText(title = title, value = value, modifier = Modifier.weight(1f))
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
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

/**
 * A row's title and value (D-52), measured rather than squeezed: when
 * "title + 12 dp + value" fits the width they share one line, value at
 * the end; when not, the value moves under the title (14 sp) and the
 * title wraps at word breaks, so no word is ever cut in the middle
 * ("Auto-sc | roll") at a large font size.
 */
@Composable
private fun SettingsRowText(title: String, value: String?, modifier: Modifier = Modifier) {
    val onSurface = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val base = LocalTextStyle.current
    val titleStyle = base.merge(RowTitleStyle)
    if (value == null) {
        Text(text = title, style = titleStyle, color = onSurface, modifier = modifier)
        return
    }
    val valueStyle = base.merge(RowValueStyle)
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    BoxWithConstraints(modifier) {
        val gap = with(density) { RowValueGap.roundToPx() }
        val titleWidth = remember(title, titleStyle, density) {
            measurer.measure(title, titleStyle, maxLines = 1, softWrap = false).size.width
        }
        val valueWidth = remember(value, valueStyle, density) {
            measurer.measure(value, valueStyle, maxLines = 1, softWrap = false).size.width
        }
        if (titleWidth + gap + valueWidth <= constraints.maxWidth) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = title, style = titleStyle, color = onSurface, maxLines = 1, modifier = Modifier.weight(1f))
                Spacer(Modifier.width(RowValueGap))
                Text(text = value, style = valueStyle, color = muted, maxLines = 1)
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(text = title, style = titleStyle, color = onSurface)
                Text(text = value, style = base.merge(RowStackedValueStyle), color = muted)
            }
        }
    }
}

private val RowTitleStyle = TextStyle(fontSize = 16.5.sp)
private val RowValueStyle = TextStyle(fontSize = 16.sp)
private val RowStackedValueStyle = TextStyle(fontSize = 14.sp)
private val RowValueGap = 12.dp

/** A switch row; the whole row toggles, and TalkBack reads it as one switch. */
@Composable
private fun ToggleRow(
    icon: ImageVector,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val haptics = rememberAppHaptics()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = { on ->
                    haptics.toggle(on)
                    onCheckedChange(on)
                },
            )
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

/**
 * "Reset to default" as a card row at the very bottom (D-52): a red icon
 * tile and the red title; no chevron, it opens a confirm that says what
 * is reset. The row hugs its one line (D-56): a 36 dp tile, 8 dp above
 * and below, so about 52 dp, never under the 48 dp touch target.
 */
@Composable
private fun ResetRow(onClick: () -> Unit) {
    val danger = dangerColor()
    StyledCard(modifier = Modifier.padding(top = 28.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onClick)
                .heightIn(min = 48.dp)
                .padding(start = 14.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(tileShape(LocalAppStyle.current.surfaceKind))
                    .background(danger.copy(alpha = 0.10f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.RestartAlt,
                    contentDescription = null,
                    tint = danger,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(14.dp))
            Text(
                text = stringResource(R.string.settings_reset),
                fontSize = 16.5.sp,
                fontWeight = FontWeight.Bold,
                color = danger,
                modifier = Modifier.weight(1f),
            )
        }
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
    SettingsSheet(header = SheetHeader(stringResource(R.string.settings_font)), onDismiss = onDismiss) { close ->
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

/**
 * "Reset to default?" as a dialog (D-52): what goes back to default and
 * what stays, then Cancel · Reset. Reset comes with an Undo snackbar.
 */
@Composable
private fun ResetDialog(onReset: () -> Unit, onDismiss: () -> Unit) {
    StyledDialogSurface(onDismissRequest = onDismiss) {
        Text(
            text = stringResource(R.string.settings_reset_confirm_title),
            fontSize = 21.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = stringResource(R.string.settings_reset_confirm_body),
            fontSize = 15.sp,
            lineHeight = 22.5.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
        ) {
            DialogTextButton(
                text = stringResource(R.string.jump_cancel),
                color = MaterialTheme.colorScheme.primary,
                onClick = onDismiss,
            )
            DialogTextButton(
                text = stringResource(R.string.settings_reset_action),
                color = dangerColor(),
                onClick = onReset,
            )
        }
    }
}

@Composable
private fun DialogTextButton(text: String, color: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(22.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 44.dp)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = text, fontSize = 15.5.sp, fontWeight = FontWeight.Bold, color = color, maxLines = 1)
    }
}

/** Type any reader text size inside the allowed range. */
@Composable
internal fun CustomTextSizeDialog(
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
