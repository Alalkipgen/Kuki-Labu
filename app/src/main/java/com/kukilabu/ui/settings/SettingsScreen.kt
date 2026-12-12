package com.kukilabu.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MusicNote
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.kukilabu.ui.components.StyledCircleIconButton
import com.kukilabu.ui.components.StyledSegmentedTrack
import com.kukilabu.ui.components.StyledValuePill
import com.kukilabu.ui.theme.LocalAppIcons
import com.kukilabu.ui.theme.LocalAppStyle
import com.kukilabu.ui.theme.ReaderLineHeights
import com.kukilabu.ui.theme.ReaderTextSizes
import com.kukilabu.ui.theme.SurfaceKind
import com.kukilabu.ui.theme.applyGlassOrStyleSurface
import com.kukilabu.ui.theme.fontFamilyFor
import com.kukilabu.ui.theme.styleCardShape
import com.kukilabu.ui.theme.styleSpecFor
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    container: AppContainer,
    settings: UserSettings,
    onOpenStyleStudio: () -> Unit = {},
    onOpenFontStudio: () -> Unit = {},
) {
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
        // Section 1: Appearance — Clean Outer Rows opening dedicated Inner Studio Screens
        SettingsSectionCard(title = "Appearance") {
            val activePreview = styleSpecFor(settings.uiStyle)
            val iconShape = when (style.surfaceKind) {
                SurfaceKind.SWISS_GRID -> RoundedCornerShape(6.dp)
                SurfaceKind.BRUTAL -> RoundedCornerShape(6.dp)
                SurfaceKind.CYBER_CUT -> CutCornerShape(8.dp)
                else -> RoundedCornerShape(12.dp)
            }

            // Outer Row 1: UI Style Studio -> Inner 12-Design Studio
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onOpenStyleStudio)
                    .padding(vertical = 8.dp, horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(iconShape)
                        .background(Brush.linearGradient(listOf(activePreview.heroStart, activePreview.heroEnd)))
                        .border(1.dp, activePreview.heroBorder.takeIf { it != Color.Transparent } ?: style.cardBorder, iconShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(activePreview.heroArrowBg),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "UI Style Studio",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "${settings.uiStyle.label}${if (settings.variantOverrides.hasCustomizations()) " (Custom)" else ""} · ${UiStyle.entries.size} Designs",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(
                    imageVector = Icons.Filled.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 4.dp),
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
            )

            // Outer Row 2: Font Studio -> Inner 10-Font Studio
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onOpenFontStudio)
                    .padding(vertical = 8.dp, horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(iconShape)
                        .background(style.badgeBg.takeIf { it != Color.Transparent } ?: style.chorusBg)
                        .border(1.dp, style.badgeBorder ?: style.cardBorder, iconShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Aa",
                        fontFamily = fontFamilyFor(settings.fontPreset),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = style.badgeText,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Font Studio",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "${settings.fontPreset.label} · ${FontPreset.entries.size} Fonts",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(
                    imageVector = Icons.Filled.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        // Section 2: Reading Experience (Redesigned)
        SettingsSectionCard(title = "Reading") {
            val sizeSp = ReaderTextSizes[settings.readerTextStep]
            val lineHeight = ReaderLineHeights[settings.readerLineHeightStep]

            // Live Mini Lyric Preview Card
            Surface(
                shape = styleCardShape(style, 14.dp),
                color = style.chorusBg,
                border = BorderStroke(1.dp, style.chorusBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.settings_sample_line),
                        fontSize = sizeSp.sp,
                        lineHeight = (sizeSp * lineHeight).sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.Filled.MusicNote,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Text size",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                StyledValuePill("${sizeSp.toInt()}sp")
            }
            Slider(
                value = settings.readerTextStep.toFloat(),
                onValueChange = { v -> scope.launch { container.settingsStore.setTextStep(v.roundToInt()) } },
                valueRange = 0f..(ReaderTextSizes.lastIndex.toFloat()),
                steps = ReaderTextSizes.size - 2,
            )

            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Line spacing",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                StyledValuePill("${lineHeight}×")
            }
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
                icon = Icons.Filled.LightMode,
                label = stringResource(R.string.settings_keep_screen_on),
                checked = settings.keepScreenOn,
                onCheckedChange = { on -> scope.launch { container.settingsStore.setKeepScreenOn(on) } },
            )
            Spacer(Modifier.height(8.dp))
            SettingsSwitchRow(
                icon = Icons.Filled.MusicNote,
                label = stringResource(R.string.settings_show_solfa),
                checked = settings.showSolfa,
                onCheckedChange = { on -> scope.launch { container.settingsStore.setShowSolfa(on) } },
            )
        }

        // Section 3: Auto-Scroll (Redesigned with Pill Readout & Full-Width Segmented Delay Track)
        SettingsSectionCard(title = "Auto-scroll") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Default duration",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                StyledValuePill(AutoScrollMath.formatDuration(settings.autoScrollDurationSec))
            }
            Slider(
                value = settings.autoScrollDurationSec.toFloat(),
                onValueChange = { v ->
                    val snapped = ((v / 10f).roundToInt() * 10)
                        .coerceIn(AutoScrollMath.MIN_DURATION_SEC, AutoScrollMath.MAX_DURATION_SEC)
                    scope.launch { container.settingsStore.setAutoScrollDurationSec(snapped) }
                },
                valueRange = AutoScrollMath.MIN_DURATION_SEC.toFloat()..AutoScrollMath.MAX_DURATION_SEC.toFloat(),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.settings_autoscroll_delay),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            val delayOptions = listOf(0, 5, 10, 15)
            StyledSegmentedTrack(
                options = delayOptions,
                selected = settings.autoScrollDelaySec,
                labelOf = { sec ->
                    if (sec == 0) stringResource(R.string.settings_delay_none)
                    else stringResource(R.string.settings_delay_seconds, sec)
                },
                onSelect = { sec -> scope.launch { container.settingsStore.setAutoScrollDelaySec(sec) } },
            )
        }

        // Section 4: About & Credits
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

/** Dedicated Inner Screen for UI Style Studio (12 Designs). */
@Composable
fun UiStyleStudioScreen(
    container: AppContainer,
    settings: UserSettings,
    onBack: () -> Unit,
    onOpenCustomizer: () -> Unit = {},
) {
    val scope = rememberCoroutineScope()
    val style = LocalAppStyle.current
    val icons = LocalAppIcons.current
    var showSaveDialog by remember { mutableStateOf(false) }
    var saveName by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .navigationBarsPadding(),
    ) {
        StudioTopBar(
            title = "UI Style Studio (${UiStyle.entries.size} Designs)",
            onBack = onBack,
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Top Customize Current Style Card
            val customizerShape = styleCardShape(style, 18.dp)
            Box(modifier = Modifier.fillMaxWidth()) {
                if (style.brutalShadow != null) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .offset(x = 3.5.dp, y = 3.5.dp)
                            .clip(customizerShape)
                            .background(style.brutalShadow),
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .applyGlassOrStyleSurface(
                            style = style,
                            shape = customizerShape,
                            fillColor = style.chorusBg,
                            borderWidth = 1.5.dp,
                            borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                        )
                        .clickable(onClick = onOpenCustomizer)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(style.pillActiveBg),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = icons.tune,
                            contentDescription = null,
                            tint = style.pillActiveText,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Customize Current Style",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            if (settings.variantOverrides.hasCustomizations()) {
                                Spacer(Modifier.width(6.dp))
                                StyledValuePill("CUSTOM")
                            }
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Cards, corners, blur, icons, badges, dock & colors",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Icon(
                        imageVector = icons.chevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            // My Saved Themes Strip
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "MY SAVED THEMES",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.9.sp,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 2.dp, bottom = 6.dp),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val chipShape = RoundedCornerShape(14.dp)
                    Row(
                        modifier = Modifier
                            .clip(chipShape)
                            .background(style.pillActiveBg)
                            .clickable {
                                saveName = ""
                                showSaveDialog = true
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = null,
                            tint = style.pillActiveText,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Save Current",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = style.pillActiveText,
                        )
                    }
                    settings.savedCustomThemes.forEach { saved ->
                        val isMatch = saved.baseStyleName == settings.uiStyle.name &&
                            saved.overrides == settings.variantOverrides
                        Row(
                            modifier = Modifier
                                .clip(chipShape)
                                .background(if (isMatch) style.chorusBg else style.cardBg)
                                .border(
                                    width = if (isMatch) 1.5.dp else 1.dp,
                                    color = if (isMatch) MaterialTheme.colorScheme.primary else style.cardBorder,
                                    shape = chipShape,
                                )
                                .clickable {
                                    scope.launch { container.settingsStore.applyCustomTheme(saved) }
                                }
                                .padding(start = 12.dp, end = 6.dp, top = 7.dp, bottom = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = saved.name,
                                fontSize = 12.sp,
                                fontWeight = if (isMatch) FontWeight.Bold else FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        scope.launch { container.settingsStore.deleteCustomTheme(saved.id) }
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Delete theme",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(13.dp),
                                )
                            }
                        }
                    }
                }
            }

            Text(
                text = "12 CURATED PRESETS",
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.9.sp,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 2.dp),
            )

            UiStyle.entries.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    pair.forEach { preset ->
                        UiStylePreviewCard(
                            preset = preset,
                            selected = settings.uiStyle == preset &&
                                settings.theme != ThemeChoice.DYNAMIC &&
                                !settings.variantOverrides.hasCustomizations(),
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

    if (showSaveDialog) {
        SaveCustomThemeDialog(
            name = saveName,
            onNameChange = { saveName = it },
            onDismiss = { showSaveDialog = false },
            onSave = {
                val trimmed = saveName.trim()
                if (trimmed.isNotEmpty()) {
                    scope.launch {
                        container.settingsStore.saveCustomTheme(trimmed, settings.uiStyle, settings.variantOverrides)
                    }
                    showSaveDialog = false
                }
            },
        )
    }
}

/** Dedicated Inner Screen for Font Studio (10 Live-Preview Fonts). */
@Composable
fun FontStudioScreen(
    container: AppContainer,
    settings: UserSettings,
    onBack: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .navigationBarsPadding(),
    ) {
        StudioTopBar(
            title = "Font Studio (${FontPreset.entries.size} Fonts)",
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
            FontPreset.entries.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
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
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun StudioTopBar(
    title: String,
    onBack: () -> Unit,
) {
    val style = LocalAppStyle.current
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
private fun FontPreviewCard(
    preset: FontPreset,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = LocalAppStyle.current
    val family = fontFamilyFor(preset)
    val shape = styleCardShape(style, 16.dp)
    Box(modifier = modifier) {
        if (style.brutalShadow != null) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = 3.dp, y = 3.dp)
                    .clip(shape)
                    .background(style.brutalShadow),
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .applyGlassOrStyleSurface(
                    style = style,
                    shape = shape,
                    fillColor = if (selected) style.chorusBg else style.cardBg,
                    borderWidth = if (selected) 2.dp else style.cardBorderWidth,
                    borderColor = if (selected) MaterialTheme.colorScheme.primary else style.cardBorder,
                )
                .clickable(onClick = onClick)
                .padding(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Aa",
                    fontFamily = family,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                )
                if (selected) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(style.pillActiveBg),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            tint = style.pillActiveText,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = preset.label,
                fontFamily = family,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = preset.subtitle,
                fontFamily = family,
                fontSize = 10.5.sp,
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

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit,
) {
    val style = LocalAppStyle.current
    val shape = styleCardShape(style)
    Box(modifier = Modifier.fillMaxWidth()) {
        if (style.brutalShadow != null) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = 3.5.dp, y = 3.5.dp)
                    .clip(shape)
                    .background(style.brutalShadow),
            )
        }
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
                    text = title.uppercase(),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.9.sp,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.height(10.dp))
                content()
            }
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val style = LocalAppStyle.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(style.badgeBg.takeIf { it != Color.Transparent } ?: style.chorusBg),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = style.badgeText,
                modifier = Modifier.size(16.dp),
            )
        }
        Spacer(Modifier.width(10.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f).padding(end = 10.dp),
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
