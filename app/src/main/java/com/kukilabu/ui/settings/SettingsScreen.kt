package com.kukilabu.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kukilabu.app.R
import com.kukilabu.data.prefs.FontPreset
import com.kukilabu.data.prefs.ThemeChoice
import com.kukilabu.data.prefs.UiStyle
import com.kukilabu.data.prefs.UserSettings
import com.kukilabu.di.AppContainer
import com.kukilabu.domain.AutoScrollMath
import com.kukilabu.ui.theme.LocalAppStyle
import com.kukilabu.ui.theme.ReaderLineHeights
import com.kukilabu.ui.theme.ReaderTextSizes
import com.kukilabu.ui.theme.fontFamilyFor
import com.kukilabu.ui.theme.applyGlassOrStyleSurface
import com.kukilabu.ui.theme.styleCardShape
import com.kukilabu.ui.theme.styleSpecFor
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(container: AppContainer, settings: UserSettings) {
    val scope = rememberCoroutineScope()
    val books by container.repository.books().collectAsState(initial = emptyList())
    val style = LocalAppStyle.current
    val context = LocalContext.current
    val versionName = runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "0.1.0"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Section 1: 12-Style UI Studio (Visual Preview Grid)
        SettingsSectionCard(title = "UI Style Studio (12 Designs)") {
            val styles = UiStyle.entries
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                styles.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        pair.forEach { preset ->
                            UiStylePreviewCard(
                                preset = preset,
                                selected = settings.uiStyle == preset && settings.theme != ThemeChoice.DYNAMIC,
                                onClick = {
                                    scope.launch {
                                        container.settingsStore.setUiStyle(preset)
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
            }
        }

        // Section 2: Font Studio (10 Live-Preview Google Fonts)
        SettingsSectionCard(title = "Font Studio (10 Fonts)") {
            val fonts = FontPreset.entries
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                fonts.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        pair.forEach { preset ->
                            FontPreviewCard(
                                preset = preset,
                                selected = settings.fontPreset == preset,
                                onClick = {
                                    scope.launch { container.settingsStore.setFontPreset(preset) }
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        // Section 3: Reading Experience
        SettingsSectionCard(title = "Reading") {
            val sizeSp = ReaderTextSizes[settings.readerTextStep]
            val lineHeight = ReaderLineHeights[settings.readerLineHeightStep]

            Text(
                text = stringResource(R.string.settings_text_size, sizeSp.toInt()),
                style = MaterialTheme.typography.titleSmall,
            )
            Slider(
                value = settings.readerTextStep.toFloat(),
                onValueChange = { v -> scope.launch { container.settingsStore.setTextStep(v.roundToInt()) } },
                valueRange = 0f..(ReaderTextSizes.lastIndex.toFloat()),
                steps = ReaderTextSizes.size - 2,
            )
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = style.chorusBg,
                border = BorderStroke(1.dp, style.chorusBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(R.string.settings_sample_line),
                    fontSize = sizeSp.sp,
                    lineHeight = (sizeSp * lineHeight).sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                )
            }

            Spacer(Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.settings_line_spacing, lineHeight.toString()),
                style = MaterialTheme.typography.titleSmall,
            )
            Slider(
                value = settings.readerLineHeightStep.toFloat(),
                onValueChange = { v -> scope.launch { container.settingsStore.setLineHeightStep(v.roundToInt()) } },
                valueRange = 0f..(ReaderLineHeights.lastIndex.toFloat()),
                steps = ReaderLineHeights.size - 2,
            )

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 8.dp),
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
            )
            SettingsSwitchRow(
                label = stringResource(R.string.settings_keep_screen_on),
                checked = settings.keepScreenOn,
                onCheckedChange = { on -> scope.launch { container.settingsStore.setKeepScreenOn(on) } },
            )
            Spacer(Modifier.height(6.dp))
            SettingsSwitchRow(
                label = stringResource(R.string.settings_show_solfa),
                checked = settings.showSolfa,
                onCheckedChange = { on -> scope.launch { container.settingsStore.setShowSolfa(on) } },
            )
        }

        // Section 4: Auto-Scroll
        SettingsSectionCard(title = "Auto-scroll") {
            Text(
                text = stringResource(
                    R.string.settings_autoscroll_duration,
                    AutoScrollMath.formatDuration(settings.autoScrollDurationSec),
                ),
                style = MaterialTheme.typography.titleSmall,
            )
            Slider(
                value = settings.autoScrollDurationSec.toFloat(),
                onValueChange = { v ->
                    val snapped = ((v / 10f).roundToInt() * 10)
                        .coerceIn(AutoScrollMath.MIN_DURATION_SEC, AutoScrollMath.MAX_DURATION_SEC)
                    scope.launch { container.settingsStore.setAutoScrollDurationSec(snapped) }
                },
                valueRange = AutoScrollMath.MIN_DURATION_SEC.toFloat()..AutoScrollMath.MAX_DURATION_SEC.toFloat(),
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.settings_autoscroll_delay),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0, 5, 10, 15).forEach { sec ->
                    FilterChip(
                        selected = settings.autoScrollDelaySec == sec,
                        onClick = { scope.launch { container.settingsStore.setAutoScrollDelaySec(sec) } },
                        label = {
                            Text(
                                if (sec == 0) stringResource(R.string.settings_delay_none)
                                else stringResource(R.string.settings_delay_seconds, sec),
                                maxLines = 1,
                                softWrap = false,
                            )
                        },
                    )
                }
            }
        }

        // Section 5: About & Credits
        SettingsSectionCard(title = stringResource(R.string.settings_about)) {
            Text(
                text = stringResource(R.string.settings_version, versionName, settings.importedDataVersion),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
            )
            container.importError?.let { err ->
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.settings_import_failed, err),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            Spacer(Modifier.height(4.dp))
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
                Text(
                    text = stringResource(R.string.settings_credits),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                    if (idx < books.lastIndex) Spacer(Modifier.height(8.dp))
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
            )
        }
    }
}

@Composable
private fun FontPreviewCard(
    preset: FontPreset,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = LocalAppStyle.current
    val family = fontFamilyFor(preset)
    val shape = RoundedCornerShape(14.dp)
    Surface(
        modifier = modifier
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = if (selected) style.chorusBg else style.canvasBg,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else style.cardBorder,
        ),
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Aa",
                    fontFamily = family,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                )
                if (selected) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(style.pillActiveBg),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            tint = style.pillActiveText,
                            modifier = Modifier.size(12.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = preset.label,
                fontFamily = family,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = preset.subtitle,
                fontFamily = family,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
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
    val shape = RoundedCornerShape(14.dp)
    Surface(
        modifier = modifier
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = preview.canvasBg,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else preview.cardBorder,
        ),
    ) {
        Column(modifier = Modifier.padding(9.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(18.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Brush.horizontalGradient(listOf(preview.heroStart, preview.heroEnd)))
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Box(
                    modifier = Modifier
                        .width(34.dp)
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
            Spacer(Modifier.height(5.dp))
            repeat(2) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(12.dp)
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
                            .background(preview.badgeBg),
                    )
                    Spacer(Modifier.width(4.dp))
                    Box(
                        modifier = Modifier
                            .width(42.dp)
                            .height(3.dp)
                            .clip(CircleShape)
                            .background(preview.colors.onSurface.copy(alpha = 0.45f)),
                    )
                }
                Spacer(Modifier.height(3.dp))
            }
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = preset.label,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = preview.colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = preset.subtitle,
                        fontSize = 10.sp,
                        color = preview.colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (selected) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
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

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit,
) {
    val style = LocalAppStyle.current
    val shape = styleCardShape(style)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .applyGlassOrStyleSurface(
                style = style,
                shape = shape,
                fillColor = style.cardBg,
                borderWidth = style.cardBorderWidth,
                borderColor = style.cardBorder,
            ),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f).padding(end = 12.dp),
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
