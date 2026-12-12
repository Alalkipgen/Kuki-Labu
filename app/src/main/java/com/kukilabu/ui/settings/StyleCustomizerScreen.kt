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
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.ui.graphics.Brush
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
import com.kukilabu.ui.theme.applyVariantOverrides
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
    val icons = LocalAppIcons.current

    // 1. Card Surface Style — each card shows a miniature live visual sample!
    CustomizerCard(title = "Card Surface Style") {
        CardStyleOverride.entries.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                pair.forEach { option ->
                    val selected = overrides.cardStyle == option
                    val sampleSpec = remember(style, overrides, option) {
                        style.applyVariantOverrides(overrides.copy(cardStyle = option))
                    }
                    val outerShape = styleCardShape(style, 14.dp)
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(outerShape)
                            .clickable {
                                onUpdate { cur ->
                                    cur.copy(cardStyle = if (cur.cardStyle == option) null else option)
                                }
                            },
                        shape = outerShape,
                        color = if (selected) style.chorusBg else style.cardBg,
                        border = BorderStroke(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else style.cardBorder,
                        ),
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            // Mini visual sample box showing how this surface style looks
                            val previewBg = when (option) {
                                CardStyleOverride.GLASS -> Brush.linearGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                                        Color(0xFF38BDF8).copy(alpha = 0.22f),
                                        Color(0xFFA855F7).copy(alpha = 0.20f),
                                    ),
                                )
                                else -> Brush.linearGradient(listOf(sampleSpec.canvasBg, sampleSpec.canvasBg))
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(previewBg)
                                    .padding(horizontal = 7.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (option == CardStyleOverride.EDITORIAL_FLAT) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.Center,
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .width(12.dp)
                                                    .height(4.dp)
                                                    .clip(CircleShape)
                                                    .background(sampleSpec.colors.primary),
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(4.dp)
                                                    .clip(CircleShape)
                                                    .background(sampleSpec.colors.onSurface.copy(alpha = 0.65f)),
                                            )
                                        }
                                        Spacer(Modifier.height(7.dp))
                                        HorizontalDivider(thickness = 1.dp, color = sampleSpec.cardBorder)
                                        Spacer(Modifier.height(7.dp))
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .width(12.dp)
                                                    .height(4.dp)
                                                    .clip(CircleShape)
                                                    .background(sampleSpec.colors.primary.copy(alpha = 0.7f)),
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(0.7f)
                                                    .height(4.dp)
                                                    .clip(CircleShape)
                                                    .background(sampleSpec.colors.onSurface.copy(alpha = 0.45f)),
                                            )
                                        }
                                    }
                                } else {
                                    val miniShape = when (option) {
                                        CardStyleOverride.CYBER_CUT -> CutCornerShape(8.dp)
                                        CardStyleOverride.BRUTAL -> RoundedCornerShape(5.dp)
                                        CardStyleOverride.CLAY -> RoundedCornerShape(12.dp)
                                        else -> RoundedCornerShape(9.dp)
                                    }
                                    Box(modifier = Modifier.fillMaxWidth()) {
                                        if (option == CardStyleOverride.BRUTAL && sampleSpec.brutalShadow != null) {
                                            Box(
                                                modifier = Modifier
                                                    .matchParentSize()
                                                    .offset(x = 3.dp, y = 3.dp)
                                                    .clip(miniShape)
                                                    .background(sampleSpec.brutalShadow),
                                            )
                                        }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(28.dp)
                                                .clip(miniShape)
                                                .background(
                                                    when (option) {
                                                        CardStyleOverride.GLASS -> if (style.isDark) Color(0x66122242) else Color(0xAAFFFFFF)
                                                        CardStyleOverride.CLAY -> if (style.isDark) Color(0xFF1F2A40) else Color(0xFFF3F7FC)
                                                        else -> sampleSpec.cardBg
                                                    },
                                                )
                                                .border(
                                                    width = when (option) {
                                                        CardStyleOverride.BRUTAL -> 2.dp
                                                        CardStyleOverride.GLASS -> 1.25.dp
                                                        CardStyleOverride.CYBER_CUT -> 1.25.dp
                                                        else -> 1.dp
                                                    },
                                                    color = when (option) {
                                                        CardStyleOverride.GLASS -> if (style.isDark) Color(0xAA7DD3FC) else Color.White
                                                        CardStyleOverride.CLAY -> if (style.isDark) Color(0x55FFFFFF) else Color.White
                                                        else -> sampleSpec.cardBorder
                                                    },
                                                    shape = miniShape,
                                                )
                                                .padding(horizontal = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(12.dp)
                                                    .clip(if (option == CardStyleOverride.CLAY) CircleShape else RoundedCornerShape(3.dp))
                                                    .background(sampleSpec.colors.primary.copy(alpha = 0.25f)),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(5.dp)
                                                        .clip(CircleShape)
                                                        .background(sampleSpec.colors.primary),
                                                )
                                            }
                                            Spacer(Modifier.width(6.dp))
                                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                Box(
                                                    modifier = Modifier
                                                        .width(46.dp)
                                                        .height(3.5.dp)
                                                        .clip(CircleShape)
                                                        .background(sampleSpec.colors.onSurface.copy(alpha = 0.7f)),
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .width(28.dp)
                                                        .height(2.5.dp)
                                                        .clip(CircleShape)
                                                        .background(sampleSpec.colors.onSurfaceVariant.copy(alpha = 0.5f)),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(7.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = option.label,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (selected) {
                                    Icon(
                                        imageVector = icons.check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }

    // 2. Corner Radius — visual corner shape preview boxes!
    CustomizerCard(title = "Corner Radius") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CornerRadiusVariant.entries.forEach { corner ->
                val selected = overrides.cornerRadius == corner
                val outerShape = styleCardShape(style, 14.dp)
                val demoShape = RoundedCornerShape(corner.radiusDp.dp)
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(outerShape)
                        .clickable {
                            onUpdate { cur ->
                                cur.copy(cornerRadius = if (cur.cornerRadius == corner) null else corner)
                            }
                        },
                    shape = outerShape,
                    color = if (selected) style.chorusBg else style.cardBg,
                    border = BorderStroke(
                        width = if (selected) 2.dp else 1.dp,
                        color = if (selected) MaterialTheme.colorScheme.primary else style.cardBorder,
                    ),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(30.dp)
                                .clip(demoShape)
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                    else style.canvasBg,
                                )
                                .border(
                                    width = 1.75.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                    shape = demoShape,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "${corner.radiusDp}dp",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = corner.label,
                            fontSize = 11.5.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }

    // 3. Glass Blur Intensity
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
    val icons = LocalAppIcons.current

    // 1. Icon Pack — 4 live icons per pack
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

    // 2. Number Badge Style — live HymnNumberBadge(12) preview inside each card!
    CustomizerCard(title = "Number Badge Style") {
        BadgeStyleOverride.entries.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                pair.forEach { badge ->
                    val selected = overrides.badgeStyle == badge
                    val badgeSpec = remember(style, overrides, badge) {
                        style.applyVariantOverrides(overrides.copy(badgeStyle = badge))
                    }
                    val shape = styleCardShape(style, 14.dp)
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(shape)
                            .clickable {
                                onUpdate { cur ->
                                    cur.copy(badgeStyle = if (cur.badgeStyle == badge) null else badge)
                                }
                            },
                        shape = shape,
                        color = if (selected) style.chorusBg else style.cardBg,
                        border = BorderStroke(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else style.cardBorder,
                        ),
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(38.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                HymnNumberBadge(style = badgeSpec, number = 12)
                                Spacer(Modifier.width(8.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(0.85f)
                                            .height(4.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(0.55f)
                                            .height(3.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)),
                                    )
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = badge.label,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (selected) {
                                    Icon(
                                        imageVector = icons.check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            }
                        }
                    }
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
    val icons = LocalAppIcons.current

    // 1. List Density — 3 visual wireframe cards showing row height & spacing!
    CustomizerCard(title = "List Density") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ListDensityVariant.entries.forEach { density ->
                val selected = overrides.listDensity == density
                val shape = styleCardShape(style, 14.dp)
                val (rowCount, barHeight, gap) = when (density) {
                    ListDensityVariant.COMPACT -> Triple(4, 6.dp, 3.dp)
                    ListDensityVariant.BALANCED -> Triple(3, 9.dp, 5.dp)
                    ListDensityVariant.COZY -> Triple(2, 14.dp, 7.dp)
                }
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(shape)
                        .clickable { onUpdate { it.copy(listDensity = density) } },
                    shape = shape,
                    color = if (selected) style.chorusBg else style.cardBg,
                    border = BorderStroke(
                        width = if (selected) 2.dp else 1.dp,
                        color = if (selected) MaterialTheme.colorScheme.primary else style.cardBorder,
                    ),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp),
                            verticalArrangement = Arrangement.spacedBy(gap, Alignment.CenterVertically),
                        ) {
                            repeat(rowCount) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(barHeight)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(
                                            if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.20f),
                                        ),
                                )
                            }
                        }
                        Spacer(Modifier.height(7.dp))
                        Text(
                            text = density.label,
                            fontSize = 11.5.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }

    // 2. Navigation Dock — 4 miniature bottom dock previews!
    CustomizerCard(title = "Navigation Dock") {
        DockStyleOverride.entries.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                pair.forEach { dock ->
                    val selected = overrides.dockStyle == dock
                    val shape = styleCardShape(style, 14.dp)
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(shape)
                            .clickable {
                                onUpdate { cur ->
                                    cur.copy(dockStyle = if (cur.dockStyle == dock) null else dock)
                                }
                            },
                        shape = shape,
                        color = if (selected) style.chorusBg else style.cardBg,
                        border = BorderStroke(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else style.cardBorder,
                        ),
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            // Mini dock wireframe sample
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(38.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(style.canvasBg),
                                contentAlignment = Alignment.BottomCenter,
                            ) {
                                when (dock) {
                                    DockStyleOverride.FLAT_EDITORIAL -> {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(style.navBg),
                                        ) {
                                            HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                                            MiniDockDotsRow(showLabels = true)
                                        }
                                    }
                                    DockStyleOverride.ICON_ONLY -> {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 6.dp, vertical = 5.dp)
                                                .clip(RoundedCornerShape(50))
                                                .background(style.navBg)
                                                .border(1.dp, style.navBorder, RoundedCornerShape(50)),
                                        ) {
                                            MiniDockDotsRow(showLabels = false)
                                        }
                                    }
                                    DockStyleOverride.GLASS_PILL -> {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 6.dp, vertical = 5.dp)
                                                .clip(RoundedCornerShape(50))
                                                .background(
                                                    Brush.horizontalGradient(
                                                        listOf(
                                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                                                            Color(0xFF38BDF8).copy(alpha = 0.22f),
                                                        ),
                                                    ),
                                                )
                                                .border(1.25.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(50)),
                                        ) {
                                            MiniDockDotsRow(showLabels = true)
                                        }
                                    }
                                    DockStyleOverride.STANDARD_PILL -> {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 6.dp, vertical = 5.dp)
                                                .clip(RoundedCornerShape(50))
                                                .background(style.cardBg)
                                                .border(1.dp, style.cardBorder, RoundedCornerShape(50)),
                                        ) {
                                            MiniDockDotsRow(showLabels = true)
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(7.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = dock.label,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (selected) {
                                    Icon(
                                        imageVector = icons.check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }

    // 3. Lyrics Reader Layout — with miniature lyrics page thumbnail on left!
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
                            .padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // Miniature Lyrics Page Thumbnail
                        MiniReaderThumbnail(layout = layout, active = selected)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = layout.label,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = layout.subtitle,
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (selected) {
                            Icon(
                                imageVector = icons.check,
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

    // 4. Home Visibility Toggles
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
private fun MiniDockDotsRow(showLabels: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = if (showLabels) 4.dp else 7.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(4) { idx ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(if (showLabels) 7.dp else 9.dp)
                        .clip(CircleShape)
                        .background(
                            if (idx == 0) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                        ),
                )
                if (showLabels) {
                    Spacer(Modifier.height(2.5.dp))
                    Box(
                        modifier = Modifier
                            .width(12.dp)
                            .height(2.dp)
                            .clip(CircleShape)
                            .background(
                                if (idx == 0) MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                            ),
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniReaderThumbnail(
    layout: ReaderLayoutVariant,
    active: Boolean,
) {
    val style = LocalAppStyle.current
    val primary = MaterialTheme.colorScheme.primary
    val textLine = MaterialTheme.colorScheme.onSurface.copy(alpha = if (active) 0.7f else 0.45f)
    val thumbShape = RoundedCornerShape(9.dp)

    Column(
        modifier = Modifier
            .width(54.dp)
            .height(52.dp)
            .clip(thumbShape)
            .background(style.canvasBg)
            .border(1.dp, if (active) primary.copy(alpha = 0.6f) else style.cardBorder, thumbShape)
            .padding(5.dp),
        horizontalAlignment = if (layout == ReaderLayoutVariant.CENTERED) Alignment.CenterHorizontally else Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        when (layout) {
            ReaderLayoutVariant.CARDED -> {
                // Framed header card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(11.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(style.cardBg)
                        .border(0.75.dp, primary.copy(alpha = 0.5f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 3.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.75f)
                            .height(3.dp)
                            .clip(CircleShape)
                            .background(primary),
                    )
                }
                // Verse lines
                Box(Modifier.fillMaxWidth(0.85f).height(2.5.dp).clip(CircleShape).background(textLine))
                Box(Modifier.fillMaxWidth(0.65f).height(2.5.dp).clip(CircleShape).background(textLine))
                // Accented chorus card with left bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(primary.copy(alpha = 0.14f)),
                ) {
                    Box(Modifier.width(2.5.dp).fillMaxHeight().background(primary))
                    Column(
                        modifier = Modifier.padding(horizontal = 3.dp, vertical = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Box(Modifier.fillMaxWidth(0.7f).height(2.dp).clip(CircleShape).background(primary.copy(alpha = 0.8f)))
                        Box(Modifier.fillMaxWidth(0.5f).height(2.dp).clip(CircleShape).background(textLine))
                    }
                }
            }

            ReaderLayoutVariant.BOOK_PAGE -> {
                // Clean title + divider + classic book lines
                Box(Modifier.fillMaxWidth(0.8f).height(3.5.dp).clip(CircleShape).background(primary))
                HorizontalDivider(thickness = 0.75.dp, color = style.cardBorder)
                Spacer(Modifier.height(1.dp))
                Box(Modifier.fillMaxWidth(0.92f).height(2.5.dp).clip(CircleShape).background(textLine))
                Box(Modifier.fillMaxWidth(0.75f).height(2.5.dp).clip(CircleShape).background(textLine))
                Box(Modifier.fillMaxWidth(0.85f).height(2.5.dp).clip(CircleShape).background(textLine))
                Box(Modifier.fillMaxWidth(0.60f).height(2.5.dp).clip(CircleShape).background(textLine))
            }

            ReaderLayoutVariant.CENTERED -> {
                // Centered worship projection lines
                Box(Modifier.fillMaxWidth(0.7f).height(3.5.dp).clip(CircleShape).background(primary))
                Box(Modifier.fillMaxWidth(0.45f).height(2.5.dp).clip(CircleShape).background(primary.copy(alpha = 0.45f)))
                Spacer(Modifier.height(1.dp))
                Box(Modifier.fillMaxWidth(0.85f).height(2.5.dp).clip(CircleShape).background(textLine))
                Box(Modifier.fillMaxWidth(0.65f).height(2.5.dp).clip(CircleShape).background(textLine))
                Box(Modifier.fillMaxWidth(0.75f).height(2.5.dp).clip(CircleShape).background(textLine))
            }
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
