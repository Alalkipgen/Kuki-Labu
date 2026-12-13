package com.kukilabu.ui.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Repeat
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kukilabu.app.R
import com.kukilabu.data.prefs.UiStyle
import com.kukilabu.data.prefs.UserSettings
import com.kukilabu.domain.LyricsHeaderStyle
import com.kukilabu.domain.ReadingFormat
import com.kukilabu.ui.components.StyledCircleIconButton
import com.kukilabu.ui.components.StyledSegmentedTrack
import com.kukilabu.ui.components.StyledSlider
import com.kukilabu.ui.components.styleSheetColor
import com.kukilabu.ui.theme.LocalAppIcons
import com.kukilabu.ui.theme.LocalAppStyle
import com.kukilabu.ui.theme.ReaderLineHeights
import com.kukilabu.ui.theme.ReaderTextSizes
import com.kukilabu.ui.theme.styleCardShape
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** The lyrics page backgrounds: index 0 follows the theme, then Sky, Lavender, Cream, Mint and Night. */
internal val ReaderBackgrounds: List<Color?> = listOf(
    null,
    Color(0xFFE0F2FE),
    Color(0xFFEDE9FE),
    Color(0xFFFEF3C7),
    Color(0xFFDCFCE7),
    Color(0xFF0F172A),
)

/** The dark background (Night), on which the lyrics turn white. */
internal const val NIGHT_BACKGROUND = 5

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
 * A reader bottom sheet: a big title and a round close button; [content]
 * gets a `close` that slides the sheet away and then runs its action.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ReaderSheet(
    title: String?,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.(close: (then: () -> Unit) -> Unit) -> Unit,
) {
    val style = LocalAppStyle.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val close: (() -> Unit) -> Unit = { then ->
        scope.launch { sheetState.hide() }.invokeOnCompletion {
            onDismiss()
            then()
        }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        containerColor = styleSheetColor(style),
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        if (title != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 22.dp, end = 16.dp, bottom = 8.dp),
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
                    contentDescription = stringResource(R.string.reader_close),
                    onClick = { close {} },
                    size = 40.dp,
                )
            }
        }
        content(close)
    }
}

/**
 * The Aa sheet: every reading setting in one place — text size,
 * line spacing, the lyrics header, theme, background and sol-fa.
 * Each choice applies at once (the size when the slider is let go).
 */
@Composable
internal fun ReadingSheet(
    settings: UserSettings,
    headerStyle: LyricsHeaderStyle,
    onTextSize: (Int) -> Unit,
    onLineStep: (Int) -> Unit,
    onHeaderStyle: (LyricsHeaderStyle) -> Unit,
    onTheme: (UiStyle) -> Unit,
    onBackground: (Int) -> Unit,
    onShowSolfa: (Boolean) -> Unit,
    onRepeatChorus: (Boolean) -> Unit,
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

    ReaderSheet(title = stringResource(R.string.reader_sheet_reading), onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionLabel(stringResource(R.string.settings_text_size), Modifier.weight(1f))
                ValueChip(sizeDraft.toString())
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                SizeStep("A", 15.sp, stringResource(R.string.reader_text_smaller)) { saveSize(sizeDraft - 1) }
                StyledSlider(
                    value = sizeDraft.toFloat(),
                    onValueChange = { v ->
                        sizeDraft = v.roundToInt().coerceIn(UserSettings.MIN_TEXT_SIZE_SP, UserSettings.MAX_TEXT_SIZE_SP)
                    },
                    onValueChangeFinished = { saveSize(sizeDraft) },
                    valueRange = UserSettings.MIN_TEXT_SIZE_SP.toFloat()..UserSettings.MAX_TEXT_SIZE_SP.toFloat(),
                    modifier = Modifier.weight(1f),
                )
                SizeStep("A", 28.sp, stringResource(R.string.reader_text_larger)) { saveSize(sizeDraft + 1) }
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

            SectionLabel(stringResource(R.string.reader_header), Modifier.padding(top = 22.dp, bottom = 10.dp))
            LyricsHeaderPicker(selected = headerStyle, onSelect = onHeaderStyle)

            SectionLabel(stringResource(R.string.reader_theme), Modifier.padding(top = 22.dp, bottom = 10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReaderTheme.entries.forEach { theme ->
                    ThemeCard(theme, selected = settings.uiStyle == theme.uiStyle) { onTheme(theme.uiStyle) }
                }
            }

            val bgIndex = settings.readerBackground.coerceIn(0, ReaderBackgrounds.lastIndex)
            Row(Modifier.padding(top = 22.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                SectionLabel(stringResource(R.string.reader_background), Modifier.weight(1f))
                Text(
                    text = stringResource(BackgroundNames[bgIndex]),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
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

            Spacer(Modifier.height(18.dp))
            val icons = LocalAppIcons.current
            ToggleRow(
                icon = icons.musicNote,
                label = stringResource(R.string.reader_show_solfa),
                checked = settings.showSolfa,
                onChange = onShowSolfa,
            )
            ToggleRow(
                icon = Icons.Rounded.Repeat,
                label = stringResource(R.string.reader_repeat_chorus),
                checked = settings.repeatChorusFull,
                onChange = onRepeatChorus,
            )
        }
    }
}

/**
 * The ⋮ sheet: the hymn (number tile, title, book), then Add to
 * setlist · Lyric card · Share · Copy, a long-press tip and Cancel.
 * Each action closes the sheet first.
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
) {
    val icons = LocalAppIcons.current
    val primary = MaterialTheme.colorScheme.primary
    ReaderSheet(title = null, onDismiss = onDismiss) { close ->
        Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 20.dp)) {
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
                        fontSize = if (number >= 100) 20.sp else 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = title,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (bookTitle != null) {
                        Text(
                            text = bookTitle,
                            fontSize = 15.sp,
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
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ActionTile(
                    icon = icons.playlistAdd,
                    label = stringResource(R.string.reader_add_to_setlist),
                    description = stringResource(R.string.reader_add_to_setlist),
                    onClick = { close(onAddToSetlist) },
                )
                ActionTile(
                    icon = Icons.Rounded.Image,
                    label = stringResource(R.string.reader_lyric_card),
                    description = stringResource(R.string.reader_lyric_card),
                    onClick = { close(onLyricCard) },
                )
                ActionTile(
                    icon = icons.share,
                    label = stringResource(R.string.reader_share_short),
                    description = stringResource(R.string.reader_share),
                    onClick = { close(onShare) },
                )
                ActionTile(
                    icon = Icons.Rounded.ContentCopy,
                    label = stringResource(R.string.reader_copy_short),
                    description = stringResource(R.string.reader_copy),
                    onClick = { close(onCopy) },
                )
            }
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 14.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = stringResource(R.string.reader_tip_long_press),
                    fontSize = 14.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(16.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(primary.copy(alpha = 0.10f))
                    .clickable(role = Role.Button) { close {} },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.jump_cancel),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

/** A switch row: icon, label and a switch; the whole row toggles. */
@Composable
private fun ToggleRow(icon: ImageVector, label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .heightIn(min = 52.dp)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(12.dp))
        Text(
            text = label,
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable
private fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        fontSize = 17.sp,
        fontWeight = FontWeight.Bold,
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
        Text(text, fontSize = 16.5.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
    }
}

/** The small and big "A" beside the size slider: one sp smaller or larger. */
@Composable
private fun SizeStep(text: String, fontSize: androidx.compose.ui.unit.TextUnit, description: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .clearAndSetSemantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Text(text, fontSize = fontSize, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
    }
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
            fontSize = 14.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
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
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
