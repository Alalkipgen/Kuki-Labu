package com.kukilabu.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kukilabu.app.R
import com.kukilabu.data.prefs.UserSettings
import com.kukilabu.di.AppContainer
import com.kukilabu.domain.AccentColorVariant
import com.kukilabu.domain.BadgeStyleOverride
import com.kukilabu.domain.CardStyleOverride
import com.kukilabu.domain.CornerRadiusVariant
import com.kukilabu.domain.DockStyleOverride
import com.kukilabu.domain.IconPackVariant
import com.kukilabu.domain.ListDensityVariant
import com.kukilabu.domain.ReaderLayoutVariant
import com.kukilabu.domain.UiVariantOverrides
import com.kukilabu.ui.components.HymnNumberBadge
import com.kukilabu.ui.components.StyledCircleIconButton
import com.kukilabu.ui.components.StyledDialogSurface
import com.kukilabu.ui.components.StyledSegmentedTrack
import com.kukilabu.ui.components.StyledValuePill
import com.kukilabu.ui.theme.LocalAppIcons
import com.kukilabu.ui.theme.LocalAppStyle
import com.kukilabu.ui.theme.SurfaceKind
import com.kukilabu.ui.theme.appIconSetFor
import com.kukilabu.ui.theme.applyGlassOrStyleSurface
import com.kukilabu.ui.theme.styleCardShape
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private enum class CustomizerTab(val label: String) {
    SURFACE("Surface"),
    ICONS("Icons"),
    LAYOUT("Layout"),
    COLORS("Colors"),
}

@Composable
fun StyleCustomizerScreen(
    container: AppContainer,
    settings: UserSettings,
    onBack: () -> Unit,
) {
    val style = LocalAppStyle.current
    val icons = LocalAppIcons.current
    val overrides = settings.variantOverrides
    val scope = rememberCoroutineScope()
    var activeTab by remember { mutableStateOf(CustomizerTab.SURFACE) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var themeNameInput by remember { mutableStateOf("") }

    fun update(transform: (UiVariantOverrides) -> UiVariantOverrides) {
        scope.launch { container.settingsStore.updateVariantOverrides(transform) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .navigationBarsPadding(),
    ) {
        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StyledCircleIconButton(
                icon = icons.arrowBack,
                contentDescription = stringResource(R.string.reader_back),
                onClick = onBack,
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Style Customizer",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "Base: ${settings.uiStyle.label}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (overrides.hasCustomizations()) {
                val pillShape = RoundedCornerShape(50)
                Box(
                    modifier = Modifier
                        .clip(pillShape)
                        .background(style.pillInactiveBg)
                        .border(1.dp, style.cardBorder, pillShape)
                        .clickable { scope.launch { container.settingsStore.resetVariantOverrides() } }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = "Reset",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }

        // Sticky Live Mini Preview Card
        LiveMiniPreviewCard(
            overrides = overrides,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
        )

        Spacer(Modifier.height(8.dp))

        // 4-Tab Segmented Switcher
        StyledSegmentedTrack(
            options = CustomizerTab.entries,
            selected = activeTab,
            labelOf = { it.label },
            onSelect = { activeTab = it },
            modifier = Modifier.padding(horizontal = 14.dp),
        )

        Spacer(Modifier.height(10.dp))

        // Scrollable Tab Controls
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (activeTab) {
                CustomizerTab.SURFACE -> SurfaceTabContent(overrides = overrides, onUpdate = ::update)
                CustomizerTab.ICONS -> IconsTabContent(overrides = overrides, onUpdate = ::update)
                CustomizerTab.LAYOUT -> LayoutTabContent(overrides = overrides, onUpdate = ::update)
                CustomizerTab.COLORS -> ColorsTabContent(overrides = overrides, onUpdate = ::update)
            }
            Spacer(Modifier.height(8.dp))
        }

        // Bottom Save Action Bar
        val btnShape = when (style.surfaceKind) {
            SurfaceKind.SWISS_GRID -> RoundedCornerShape(4.dp)
            SurfaceKind.BRUTAL -> RoundedCornerShape(8.dp)
            SurfaceKind.CYBER_CUT -> CutCornerShape(10.dp)
            else -> RoundedCornerShape(50)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Button(
                onClick = {
                    themeNameInput = ""
                    showSaveDialog = true
                },
                shape = btnShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = style.pillActiveBg,
                    contentColor = style.pillActiveText,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                Text(
                    text = "Save as Custom Theme",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                )
            }
        }
    }

    if (showSaveDialog) {
        SaveCustomThemeDialog(
            name = themeNameInput,
            onNameChange = { themeNameInput = it },
            onDismiss = { showSaveDialog = false },
            onSave = {
                val trimmed = themeNameInput.trim()
                if (trimmed.isNotEmpty()) {
                    scope.launch {
                        container.settingsStore.saveCustomTheme(trimmed, settings.uiStyle, overrides)
                    }
                    showSaveDialog = false
                }
            },
        )
    }
}

@Composable
private fun LiveMiniPreviewCard(
    overrides: UiVariantOverrides,
    modifier: Modifier = Modifier,
) {
    val style = LocalAppStyle.current
    val icons = LocalAppIcons.current
    val shape = styleCardShape(style)
    val verticalPad = when (overrides.listDensity) {
        ListDensityVariant.COMPACT -> 7.dp
        ListDensityVariant.BALANCED -> 10.dp
        ListDensityVariant.COZY -> 14.dp
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = "LIVE PREVIEW",
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.9.sp,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 2.dp, bottom = 5.dp),
        )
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
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .applyGlassOrStyleSurface(
                        style = style,
                        shape = shape,
                        fillColor = style.cardBg,
                        borderWidth = style.cardBorderWidth,
                        borderColor = style.cardBorder,
                    )
                    .padding(horizontal = 12.dp, vertical = verticalPad),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HymnNumberBadge(style = style, number = 1)
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "LEISET CHUNGA CHENG MIJOUSEN",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(2.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = icons.musicNote,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(12.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "Doh is G · ${overrides.readerLayout.label}",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        imageVector = icons.favourites,
                        contentDescription = null,
                        tint = style.heartColor,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        imageVector = icons.chevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SurfaceTabContent(
    overrides: UiVariantOverrides,
    onUpdate: ((UiVariantOverrides) -> UiVariantOverrides) -> Unit,
) {
    val style = LocalAppStyle.current
    CustomizerCard(title = "Card Surface Style") {
        CardStyleOverride.entries.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                pair.forEach { option ->
                    val selected = overrides.cardStyle == option
                    VariantOptionChip(
                        label = option.label,
                        selected = selected,
                        onClick = {
                            onUpdate { cur ->
                                cur.copy(cardStyle = if (cur.cardStyle == option) null else option)
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }

    CustomizerCard(title = "Corner Radius") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CornerRadiusVariant.entries.forEach { corner ->
                val selected = overrides.cornerRadius == corner
                VariantOptionChip(
                    label = "${corner.label} ${corner.radiusDp}dp",
                    selected = selected,
                    onClick = {
                        onUpdate { cur ->
                            cur.copy(cornerRadius = if (cur.cornerRadius == corner) null else corner)
                        }
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }

    CustomizerCard(title = "Glass Blur Intensity") {
        val currentBlur = overrides.glassBlurDp ?: style.glassBlurRadius.value.roundToInt()
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Backdrop blur radius",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            StyledValuePill("${currentBlur}dp")
        }
        Slider(
            value = currentBlur.toFloat(),
            onValueChange = { v ->
                val snapped = (v / 2f).roundToInt() * 2
                onUpdate { it.copy(glassBlurDp = snapped.coerceIn(8, 32)) }
            },
            valueRange = 8f..32f,
        )
    }
}

@Composable
private fun IconsTabContent(
    overrides: UiVariantOverrides,
    onUpdate: ((UiVariantOverrides) -> UiVariantOverrides) -> Unit,
) {
    val style = LocalAppStyle.current
    CustomizerCard(title = "Icon Pack") {
        IconPackVariant.entries.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                pair.forEach { pack ->
                    val selected = overrides.iconPack == pack
                    val previewIcons = remember(pack) { appIconSetFor(pack) }
                    val shape = styleCardShape(style, 14.dp)
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(shape)
                            .clickable { onUpdate { it.copy(iconPack = pack) } },
                        shape = shape,
                        color = if (selected) style.chorusBg else style.cardBg,
                        border = BorderStroke(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else style.cardBorder,
                        ),
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                listOf(
                                    previewIcons.library,
                                    previewIcons.search,
                                    previewIcons.favourites,
                                    previewIcons.settings,
                                ).forEach { ic ->
                                    Icon(
                                        imageVector = ic,
                                        contentDescription = null,
                                        tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = pack.label,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = pack.subtitle,
                                fontSize = 10.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }

    CustomizerCard(title = "Number Badge Style") {
        BadgeStyleOverride.entries.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                pair.forEach { badge ->
                    val selected = overrides.badgeStyle == badge
                    VariantOptionChip(
                        label = badge.label,
                        selected = selected,
                        onClick = {
                            onUpdate { cur ->
                                cur.copy(badgeStyle = if (cur.badgeStyle == badge) null else badge)
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun LayoutTabContent(
    overrides: UiVariantOverrides,
    onUpdate: ((UiVariantOverrides) -> UiVariantOverrides) -> Unit,
) {
    val style = LocalAppStyle.current
    CustomizerCard(title = "List Density") {
        StyledSegmentedTrack(
            options = ListDensityVariant.entries,
            selected = overrides.listDensity,
            labelOf = { it.label },
            onSelect = { density -> onUpdate { it.copy(listDensity = density) } },
        )
    }

    CustomizerCard(title = "Navigation Dock") {
        DockStyleOverride.entries.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                pair.forEach { dock ->
                    val selected = overrides.dockStyle == dock
                    VariantOptionChip(
                        label = dock.label,
                        selected = selected,
                        onClick = {
                            onUpdate { cur ->
                                cur.copy(dockStyle = if (cur.dockStyle == dock) null else dock)
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }

    CustomizerCard(title = "Lyrics Reader Layout") {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ReaderLayoutVariant.entries.forEach { layout ->
                val selected = overrides.readerLayout == layout
                val shape = styleCardShape(style, 14.dp)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .clickable { onUpdate { it.copy(readerLayout = layout) } },
                    shape = shape,
                    color = if (selected) style.chorusBg else style.cardBg,
                    border = BorderStroke(
                        width = if (selected) 2.dp else 1.dp,
                        color = if (selected) MaterialTheme.colorScheme.primary else style.cardBorder,
                    ),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = layout.label,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = layout.subtitle,
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (selected) {
                            Icon(
                                imageVector = LocalAppIcons.current.check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    CustomizerCard(title = "Home Sections") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Show Hymn of the Day",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            Switch(
                checked = overrides.showHymnOfDay,
                onCheckedChange = { on -> onUpdate { it.copy(showHymnOfDay = on) } },
            )
        }
        HorizontalDivider(
            modifier = Modifier.padding(vertical = 6.dp),
            thickness = 0.5.dp,
            color = MaterialTheme.colorScheme.outlineVariant,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Show Recently Viewed",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            Switch(
                checked = overrides.showRecentlyViewed,
                onCheckedChange = { on -> onUpdate { it.copy(showRecentlyViewed = on) } },
            )
        }
    }
}

@Composable
private fun ColorsTabContent(
    overrides: UiVariantOverrides,
    onUpdate: ((UiVariantOverrides) -> UiVariantOverrides) -> Unit,
) {
    val icons = LocalAppIcons.current
    CustomizerCard(title = "Accent Color Override") {
        AccentColorVariant.entries.chunked(3).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                row.forEach { swatch ->
                    val selected = overrides.accentColor == swatch
                    val color = Color(swatch.hexArgb)
                    val checkTint = if (color.luminance() > 0.5f) Color(0xFF0F172A) else Color.White
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                onUpdate { cur ->
                                    cur.copy(accentColor = if (cur.accentColor == swatch) null else swatch)
                                }
                            }
                            .padding(vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.onSurface else Color.White.copy(alpha = 0.6f),
                                    shape = CircleShape,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = icons.check,
                                    contentDescription = null,
                                    tint = checkTint,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = swatch.label,
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
        }
        if (overrides.accentColor != null) {
            Spacer(Modifier.height(4.dp))
            VariantOptionChip(
                label = "Use Base Preset Color",
                selected = false,
                onClick = { onUpdate { it.copy(accentColor = null) } },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun VariantOptionChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = LocalAppStyle.current
    val shape = when (style.surfaceKind) {
        SurfaceKind.SWISS_GRID -> RoundedCornerShape(4.dp)
        SurfaceKind.BRUTAL -> RoundedCornerShape(6.dp)
        SurfaceKind.CYBER_CUT -> CutCornerShape(8.dp)
        else -> RoundedCornerShape(12.dp)
    }
    Box(
        modifier = modifier
            .clip(shape)
            .background(if (selected) style.pillActiveBg else style.pillInactiveBg)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) style.pillActiveBg else style.cardBorder,
                shape = shape,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) style.pillActiveText else style.pillInactiveText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun CustomizerCard(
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
internal fun SaveCustomThemeDialog(
    name: String,
    onNameChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
) {
    val style = LocalAppStyle.current
    val buttonShape = when (style.surfaceKind) {
        SurfaceKind.SWISS_GRID -> RoundedCornerShape(4.dp)
        SurfaceKind.BRUTAL -> RoundedCornerShape(6.dp)
        SurfaceKind.CYBER_CUT -> CutCornerShape(8.dp)
        else -> RoundedCornerShape(50)
    }
    StyledDialogSurface(onDismissRequest = onDismiss) {
        Text(
            text = "Save Custom Theme",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Give your customized UI style a name so you can switch back to it in 1 tap.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(14.dp))
        OutlinedTextField(
            value = name,
            onValueChange = { if (it.length <= 28) onNameChange(it) },
            placeholder = { Text("e.g., Sunday Night Glass") },
            singleLine = true,
            shape = styleCardShape(style, 14.dp),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            TextButton(
                onClick = onDismiss,
                shape = buttonShape,
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .border(1.dp, style.cardBorder, buttonShape),
            ) {
                Text(
                    text = stringResource(R.string.jump_cancel),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Button(
                onClick = onSave,
                enabled = name.trim().isNotEmpty(),
                shape = buttonShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = style.pillActiveBg,
                    contentColor = style.pillActiveText,
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp),
            ) {
                Text(
                    text = "Save",
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}
