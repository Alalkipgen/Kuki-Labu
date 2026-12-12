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
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kukilabu.app.R
import com.kukilabu.data.prefs.UserSettings
import com.kukilabu.di.AppContainer
import com.kukilabu.domain.AccentColorVariant
import com.kukilabu.domain.BadgeStyleOverride
import com.kukilabu.domain.CardBorderWeight
import com.kukilabu.domain.CardStyleOverride
import com.kukilabu.domain.CornerRadiusVariant
import com.kukilabu.domain.DockStyleOverride
import com.kukilabu.domain.IconPackVariant
import com.kukilabu.domain.ListDensityVariant
import com.kukilabu.domain.LyricsNumberStyle
import com.kukilabu.domain.LyricsPlayerDockStyle
import com.kukilabu.domain.LyricsSolfaStyle
import com.kukilabu.domain.LyricsTitleStyle
import com.kukilabu.domain.PlayButtonStyle
import com.kukilabu.domain.ReaderLayoutVariant
import com.kukilabu.domain.SliderStyleVariant
import com.kukilabu.domain.UiVariantOverrides
import com.kukilabu.ui.components.HymnNumberBadge
import com.kukilabu.ui.components.MiniSliderPreview
import com.kukilabu.ui.components.StyledCircleIconButton
import com.kukilabu.ui.components.StyledSegmentedTrack
import com.kukilabu.ui.components.StyledSlider
import com.kukilabu.ui.components.StyledValuePill
import com.kukilabu.ui.theme.AppStyleSpec
import com.kukilabu.ui.theme.LocalAppIcons
import com.kukilabu.ui.theme.LocalAppStyle
import com.kukilabu.ui.theme.SurfaceKind
import com.kukilabu.ui.theme.appIconSetFor
import com.kukilabu.ui.theme.applyGlassOrStyleSurface
import com.kukilabu.ui.theme.applyVariantOverrides
import com.kukilabu.ui.theme.styleCardShape
import com.kukilabu.ui.theme.styleSpecFor
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private enum class CustomizerTab(val label: String) {
    SURFACE("Surface"),
    SLIDERS("Sliders"),
    ICONS("Icons"),
    LYRICS("Lyrics"),
}

@Composable
fun StyleCustomizerScreen(
    container: AppContainer,
    settings: UserSettings,
    onBack: () -> Unit,
) {
    val style = LocalAppStyle.current
    val icons = LocalAppIcons.current
    val scope = rememberCoroutineScope()
    var activeTab by remember { mutableStateOf(CustomizerTab.SURFACE) }
    var draft by remember(settings.variantOverrides) { mutableStateOf(settings.variantOverrides) }

    val basePresetSpec = remember(settings.uiStyle) { styleSpecFor(settings.uiStyle) }
    val previewSpec = remember(basePresetSpec, draft) { basePresetSpec.applyVariantOverrides(draft) }

    fun updateDraft(transform: (UiVariantOverrides) -> UiVariantOverrides) {
        draft = transform(draft)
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
            if (draft.hasCustomizations()) {
                StyledValuePill("MODIFIED")
            }
        }

        // Sticky Live Mini Preview Card reflecting unsaved draft
        LiveMiniPreviewCard(
            previewSpec = previewSpec,
            overrides = draft,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
        )

        Spacer(Modifier.height(8.dp))

        // 4-Tab Segmented Switcher: Surface | Sliders | Icons | Lyrics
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
                CustomizerTab.SURFACE -> SurfaceTabContent(
                    baseSpec = basePresetSpec,
                    overrides = draft,
                    onUpdate = ::updateDraft,
                )
                CustomizerTab.SLIDERS -> SlidersAndLayoutTabContent(
                    overrides = draft,
                    onUpdate = ::updateDraft,
                )
                CustomizerTab.ICONS -> IconsTabContent(
                    baseSpec = basePresetSpec,
                    overrides = draft,
                    onUpdate = ::updateDraft,
                )
                CustomizerTab.LYRICS -> LyricsTabContent(
                    overrides = draft,
                    onUpdate = ::updateDraft,
                )
            }
            Spacer(Modifier.height(8.dp))
        }

        // Clean 2-Button Bottom Bar: Reset + Apply (no Save Theme popup!)
        val btnShape = when (style.surfaceKind) {
            SurfaceKind.SWISS_GRID -> RoundedCornerShape(4.dp)
            SurfaceKind.BRUTAL -> RoundedCornerShape(8.dp)
            SurfaceKind.CYBER_CUT -> CutCornerShape(10.dp)
            else -> RoundedCornerShape(50)
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                shape = btnShape,
                color = style.pillInactiveBg,
                border = BorderStroke(1.2.dp, style.cardBorder),
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp)
                    .clip(btnShape)
                    .clickable {
                        draft = UiVariantOverrides()
                        scope.launch { container.settingsStore.resetVariantOverrides() }
                    },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "Reset",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
            Button(
                onClick = {
                    val toCommit = draft
                    scope.launch {
                        container.settingsStore.setVariantOverrides(toCommit)
                        onBack()
                    }
                },
                shape = btnShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = style.pillActiveBg,
                    contentColor = style.pillActiveText,
                ),
                modifier = Modifier
                    .weight(1.5f)
                    .height(46.dp),
            ) {
                Text(
                    text = "Apply",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                )
            }
        }
    }
}

@Composable
private fun LiveMiniPreviewCard(
    previewSpec: AppStyleSpec,
    overrides: UiVariantOverrides,
    modifier: Modifier = Modifier,
) {
    val previewIcons = remember(overrides.iconPack) { appIconSetFor(overrides.iconPack) }
    val shape = styleCardShape(previewSpec)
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
            color = previewSpec.colors.primary,
            modifier = Modifier.padding(start = 2.dp, bottom = 5.dp),
        )
        Box(modifier = Modifier.fillMaxWidth()) {
            if (previewSpec.brutalShadow != null) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .offset(x = 3.5.dp, y = 3.5.dp)
                        .clip(shape)
                        .background(previewSpec.brutalShadow),
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .applyGlassOrStyleSurface(
                        style = previewSpec,
                        shape = shape,
                        fillColor = previewSpec.cardBg,
                        borderWidth = previewSpec.cardBorderWidth,
                        borderColor = previewSpec.cardBorder,
                    )
                    .padding(horizontal = 12.dp, vertical = verticalPad),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HymnNumberBadge(style = previewSpec, number = 1)
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "LEISET CHUNGA CHENG MIJOUSEN",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = previewSpec.colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(2.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = previewIcons.musicNote,
                                contentDescription = null,
                                tint = previewSpec.colors.primary,
                                modifier = Modifier.size(12.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "${overrides.sliderStyle.label} · ${overrides.readerLayout.label}",
                                fontSize = 11.sp,
                                color = previewSpec.colors.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        imageVector = previewIcons.favourites,
                        contentDescription = null,
                        tint = previewSpec.heartColor,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        imageVector = previewIcons.chevronRight,
                        contentDescription = null,
                        tint = previewSpec.colors.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SurfaceTabContent(
    baseSpec: AppStyleSpec,
    overrides: UiVariantOverrides,
    onUpdate: ((UiVariantOverrides) -> UiVariantOverrides) -> Unit,
) {
    val style = LocalAppStyle.current
    val icons = LocalAppIcons.current

    // 1. Card Architecture (7 Dramatic Designs with Visual Mini-Samples)
    CustomizerCard(title = "Card Architecture") {
        CardStyleOverride.entries.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                pair.forEach { option ->
                    val selected = overrides.cardStyle == option
                    val sampleSpec = remember(baseSpec, overrides, option) {
                        baseSpec.applyVariantOverrides(overrides.copy(cardStyle = option))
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
                            val previewBg = when (option) {
                                CardStyleOverride.GLASS -> Brush.linearGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                                        Color(0xFF38BDF8).copy(alpha = 0.22f),
                                        Color(0xFFA855F7).copy(alpha = 0.20f),
                                    ),
                                )
                                CardStyleOverride.GRADIENT_GLOW -> Brush.linearGradient(
                                    listOf(
                                        Color(0xFFEC4899).copy(alpha = 0.24f),
                                        Color(0xFF8B5CF6).copy(alpha = 0.26f),
                                        Color(0xFF06B6D4).copy(alpha = 0.24f),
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
                                            Box(Modifier.width(12.dp).height(4.dp).clip(CircleShape).background(sampleSpec.colors.primary))
                                            Spacer(Modifier.width(6.dp))
                                            Box(Modifier.weight(1f).height(4.dp).clip(CircleShape).background(sampleSpec.colors.onSurface.copy(alpha = 0.65f)))
                                        }
                                        Spacer(Modifier.height(7.dp))
                                        HorizontalDivider(thickness = 1.dp, color = sampleSpec.cardBorder)
                                        Spacer(Modifier.height(7.dp))
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(Modifier.width(12.dp).height(4.dp).clip(CircleShape).background(sampleSpec.colors.primary.copy(alpha = 0.7f)))
                                            Spacer(Modifier.width(6.dp))
                                            Box(Modifier.fillMaxWidth(0.7f).height(4.dp).clip(CircleShape).background(sampleSpec.colors.onSurface.copy(alpha = 0.45f)))
                                        }
                                    }
                                } else {
                                    val miniShape = when (option) {
                                        CardStyleOverride.CYBER_CUT -> CutCornerShape(8.dp)
                                        CardStyleOverride.BRUTAL -> RoundedCornerShape(5.dp)
                                        CardStyleOverride.CLAY -> RoundedCornerShape(12.dp)
                                        CardStyleOverride.GRADIENT_GLOW -> RoundedCornerShape(11.dp)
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
                                        } else if (option == CardStyleOverride.STANDARD) {
                                            Box(
                                                modifier = Modifier
                                                    .matchParentSize()
                                                    .offset(y = 3.dp)
                                                    .clip(miniShape)
                                                    .background(Color.Black.copy(alpha = if (style.isDark) 0.42f else 0.14f)),
                                            )
                                        }
                                        val borderMod = if (option == CardStyleOverride.GRADIENT_GLOW) {
                                            Modifier.border(
                                                width = 1.75.dp,
                                                brush = Brush.horizontalGradient(listOf(Color(0xFFEC4899), Color(0xFF8B5CF6), Color(0xFF06B6D4))),
                                                shape = miniShape,
                                            )
                                        } else {
                                            Modifier.border(
                                                width = when (option) {
                                                    CardStyleOverride.BRUTAL -> 2.dp
                                                    CardStyleOverride.GLASS, CardStyleOverride.CYBER_CUT -> 1.25.dp
                                                    else -> 1.dp
                                                },
                                                color = when (option) {
                                                    CardStyleOverride.GLASS -> if (style.isDark) Color(0xAA7DD3FC) else Color.White
                                                    CardStyleOverride.CLAY -> if (style.isDark) Color(0x55FFFFFF) else Color.White
                                                    else -> sampleSpec.cardBorder
                                                },
                                                shape = miniShape,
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
                                                .then(borderMod)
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
                                                Box(Modifier.size(5.dp).clip(CircleShape).background(sampleSpec.colors.primary))
                                            }
                                            Spacer(Modifier.width(6.dp))
                                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                Box(Modifier.width(46.dp).height(3.5.dp).clip(CircleShape).background(sampleSpec.colors.onSurface.copy(alpha = 0.7f)))
                                                Box(Modifier.width(28.dp).height(2.5.dp).clip(CircleShape).background(sampleSpec.colors.onSurfaceVariant.copy(alpha = 0.5f)))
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
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
        }
    }

    // 2. Corner Radius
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

    // 2b. Card Border Weight (Borderless | Hairline | Bold Frame)
    CustomizerCard(title = "Card Border Weight") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CardBorderWeight.entries.forEach { weight ->
                val selected = overrides.cardBorderWeight == weight
                val outerShape = styleCardShape(style, 14.dp)
                val demoShape = RoundedCornerShape(10.dp)
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(outerShape)
                        .clickable {
                            onUpdate { cur ->
                                cur.copy(cardBorderWeight = if (cur.cardBorderWeight == weight) null else weight)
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
                                    if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                    else style.canvasBg,
                                )
                                .then(
                                    if (weight.widthDp > 0f) {
                                        Modifier.border(
                                            width = weight.widthDp.dp,
                                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                                            shape = demoShape,
                                        )
                                    } else Modifier,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = if (weight == CardBorderWeight.NONE) "0dp" else "${weight.widthDp}dp",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = weight.label,
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }

    // 3. Glass Blur Intensity (using sleek StyledSlider!)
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
        Spacer(Modifier.height(4.dp))
        StyledSlider(
            value = currentBlur.toFloat(),
            onValueChange = { v ->
                val snapped = (v / 2f).roundToInt() * 2
                onUpdate { it.copy(glassBlurDp = snapped.coerceIn(8, 32)) }
            },
            valueRange = 8f..32f,
            sliderStyle = overrides.sliderStyle,
        )
    }

    // 4. Accent Color Override (9 Swatches)
    CustomizerCard(title = "Accent Color") {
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
                            .padding(vertical = 5.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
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
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = swatch.label,
                            fontSize = 10.5.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
private fun SlidersAndLayoutTabContent(
    overrides: UiVariantOverrides,
    onUpdate: ((UiVariantOverrides) -> UiVariantOverrides) -> Unit,
) {
    val style = LocalAppStyle.current
    val icons = LocalAppIcons.current

    // 1. Slider Bar Designs (5 Sleek Visual Options!)
    CustomizerCard(title = "Slider Bar Style") {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SliderStyleVariant.entries.forEach { sliderVariant ->
                val selected = overrides.sliderStyle == sliderVariant
                val shape = styleCardShape(style, 14.dp)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .clickable { onUpdate { it.copy(sliderStyle = sliderVariant) } },
                    shape = shape,
                    color = if (selected) style.chorusBg else style.cardBg,
                    border = BorderStroke(
                        width = if (selected) 2.dp else 1.dp,
                        color = if (selected) MaterialTheme.colorScheme.primary else style.cardBorder,
                    ),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = sliderVariant.label,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = sliderVariant.subtitle,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (selected) {
                                Icon(
                                    imageVector = icons.check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                        Spacer(Modifier.height(5.dp))
                        MiniSliderPreview(variant = sliderVariant)
                    }
                }
            }
        }
    }

    // 2. List Density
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

    // 3. Navigation Dock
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
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(36.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(style.canvasBg),
                                contentAlignment = Alignment.BottomCenter,
                            ) {
                                when (dock) {
                                    DockStyleOverride.FLAT_EDITORIAL -> {
                                        Column(Modifier.fillMaxWidth().background(style.navBg)) {
                                            HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                                            MiniDockDotsRow(showLabels = true)
                                        }
                                    }
                                    DockStyleOverride.ICON_ONLY -> {
                                        Box(
                                            Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 6.dp, vertical = 5.dp)
                                                .clip(RoundedCornerShape(50))
                                                .background(style.navBg)
                                                .border(1.dp, style.navBorder, RoundedCornerShape(50)),
                                        ) { MiniDockDotsRow(showLabels = false) }
                                    }
                                    DockStyleOverride.GLASS_PILL -> {
                                        Box(
                                            Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 6.dp, vertical = 5.dp)
                                                .clip(RoundedCornerShape(50))
                                                .background(
                                                    Brush.horizontalGradient(
                                                        listOf(MaterialTheme.colorScheme.primary.copy(alpha = 0.18f), Color(0xFF38BDF8).copy(alpha = 0.22f)),
                                                    ),
                                                )
                                                .border(1.25.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(50)),
                                        ) { MiniDockDotsRow(showLabels = true) }
                                    }
                                    DockStyleOverride.STANDARD_PILL -> {
                                        Box(
                                            Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 6.dp, vertical = 5.dp)
                                                .clip(RoundedCornerShape(50))
                                                .background(style.cardBg)
                                                .border(1.dp, style.cardBorder, RoundedCornerShape(50)),
                                        ) { MiniDockDotsRow(showLabels = true) }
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
                                    Icon(icons.check, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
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
private fun IconsTabContent(
    baseSpec: AppStyleSpec,
    overrides: UiVariantOverrides,
    onUpdate: ((UiVariantOverrides) -> UiVariantOverrides) -> Unit,
) {
    val style = LocalAppStyle.current
    val icons = LocalAppIcons.current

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
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(style.canvasBg.copy(alpha = 0.72f))
                                    .padding(horizontal = 8.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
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
                                        modifier = Modifier.size(21.dp),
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
                    val badgeSpec = remember(baseSpec, overrides, badge) {
                        baseSpec.applyVariantOverrides(overrides.copy(badgeStyle = badge))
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
                                    Box(Modifier.fillMaxWidth(0.85f).height(4.dp).clip(CircleShape).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)))
                                    Box(Modifier.fillMaxWidth(0.55f).height(3.dp).clip(CircleShape).background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)))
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
                                    Icon(icons.check, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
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
private fun LyricsTabContent(
    overrides: UiVariantOverrides,
    onUpdate: ((UiVariantOverrides) -> UiVariantOverrides) -> Unit,
) {
    val style = LocalAppStyle.current
    val icons = LocalAppIcons.current
    val primary = MaterialTheme.colorScheme.primary

    // 1. Title Style (4 Unmistakably Distinct Designs)
    CustomizerCard(title = "Title Style") {
        LyricsTitleStyle.entries.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                pair.forEach { option ->
                    val selected = overrides.lyricsTitleStyle == option
                    LyricsOptionTile(
                        label = option.label,
                        selected = selected,
                        onClick = { onUpdate { it.copy(lyricsTitleStyle = option) } },
                        modifier = Modifier.weight(1f),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(style.canvasBg)
                                .padding(horizontal = 7.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            when (option) {
                                LyricsTitleStyle.EDITORIAL_CLEAN -> {
                                    Column(Modifier.fillMaxWidth()) {
                                        Text(
                                            "LEISET CHUNGA",
                                            fontSize = 8.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        HorizontalDivider(thickness = 0.75.dp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f))
                                    }
                                }
                                LyricsTitleStyle.GRADIENT_BANNER -> {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Brush.horizontalGradient(listOf(primary.copy(alpha = 0.25f), primary.copy(alpha = 0.08f))))
                                            .border(0.75.dp, primary.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                                            .padding(horizontal = 6.dp, vertical = 5.dp),
                                    ) {
                                        Text(
                                            "LEISET CHUNGA",
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                LyricsTitleStyle.ACCENT_LEFT_BAR -> {
                                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        Box(Modifier.width(3.dp).height(18.dp).clip(CircleShape).background(primary))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            "LEISET CHUNGA",
                                            fontSize = 8.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                LyricsTitleStyle.CENTERED_CLASSIC -> {
                                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            "LEISET CHUNGA",
                                            fontSize = 8.5.sp,
                                            fontFamily = FontFamily.Serif,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Spacer(Modifier.height(3.dp))
                                        Box(Modifier.width(24.dp).height(1.5.dp).clip(CircleShape).background(primary.copy(alpha = 0.7f)))
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }

    // 2. Top Bar Number Style (4 Unmistakably Distinct Designs)
    CustomizerCard(title = "Top Bar Number") {
        LyricsNumberStyle.entries.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                pair.forEach { option ->
                    val selected = overrides.lyricsNumberStyle == option
                    LyricsOptionTile(
                        label = option.label,
                        selected = selected,
                        onClick = { onUpdate { it.copy(lyricsNumberStyle = option) } },
                        modifier = Modifier.weight(1f),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(38.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(style.canvasBg),
                            contentAlignment = Alignment.Center,
                        ) {
                            when (option) {
                                LyricsNumberStyle.GLASS_PILL -> {
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(style.navBg)
                                            .border(1.dp, style.navBorder, RoundedCornerShape(50))
                                            .padding(horizontal = 8.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text("#1", fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold, color = primary)
                                        Text(" · Houbungla", fontSize = 8.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                    }
                                }
                                LyricsNumberStyle.SOLID_ACCENT -> {
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(style.pillActiveBg)
                                            .padding(horizontal = 8.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text("#1", fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold, color = style.pillActiveText)
                                        Text(" · Houbungla", fontSize = 8.5.sp, color = style.pillActiveText.copy(alpha = 0.85f), maxLines = 1)
                                    }
                                }
                                LyricsNumberStyle.SWISS_MONO -> {
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(style.cardBg)
                                            .border(1.dp, primary.copy(alpha = 0.7f), RoundedCornerShape(3.dp))
                                            .padding(horizontal = 6.dp, vertical = 2.5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text("[ 01 ]", fontSize = 9.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black, color = primary)
                                    }
                                }
                                LyricsNumberStyle.MINIMAL_SLASH -> {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text("01", fontSize = 11.sp, fontWeight = FontWeight.Black, color = primary)
                                        Text(" / Houbungla", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }

    // 3. Sol-fa Style (4 Compact Tiny Designs)
    CustomizerCard(title = "Sol-fa Style") {
        LyricsSolfaStyle.entries.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                pair.forEach { option ->
                    val selected = overrides.lyricsSolfaStyle == option
                    LyricsOptionTile(
                        label = option.label,
                        selected = selected,
                        onClick = { onUpdate { it.copy(lyricsSolfaStyle = option) } },
                        modifier = Modifier.weight(1f),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(style.canvasBg)
                                .padding(horizontal = 7.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            when (option) {
                                LyricsSolfaStyle.RIGHT_WHISPER -> {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                                        Text("♪ Doh is G", fontSize = 8.5.sp, fontStyle = FontStyle.Italic, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                LyricsSolfaStyle.DARK_MICRO_CHIP -> {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .background(Color(0xFF0F172A))
                                                .padding(horizontal = 7.dp, vertical = 2.dp),
                                        ) {
                                            Text("♪ Doh is G", fontSize = 8.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFF8FAFC))
                                        }
                                    }
                                }
                                LyricsSolfaStyle.CENTERED_QUOTE -> {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                                        Box(Modifier.width(10.dp).height(1.dp).background(primary.copy(alpha = 0.4f)))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Doh is G", fontSize = 8.5.sp, fontFamily = FontFamily.Serif, fontStyle = FontStyle.Italic, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Spacer(Modifier.width(4.dp))
                                        Box(Modifier.width(10.dp).height(1.dp).background(primary.copy(alpha = 0.4f)))
                                    }
                                }
                                LyricsSolfaStyle.LEFT_MONO_BAR -> {
                                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        Box(Modifier.width(2.dp).height(12.dp).clip(CircleShape).background(primary))
                                        Spacer(Modifier.width(5.dp))
                                        Text("Doh is G", fontSize = 8.5.sp, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }

    // 4. Player Dock Style (4 Unmistakably Distinct Designs)
    CustomizerCard(title = "Player Dock Style") {
        LyricsPlayerDockStyle.entries.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                pair.forEach { option ->
                    val selected = overrides.lyricsPlayerDockStyle == option
                    LyricsOptionTile(
                        label = option.label,
                        selected = selected,
                        onClick = { onUpdate { it.copy(lyricsPlayerDockStyle = option) } },
                        modifier = Modifier.weight(1f),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(38.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(style.canvasBg)
                                .padding(horizontal = 6.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            when (option) {
                                LyricsPlayerDockStyle.FLOATING_GLASS -> {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(22.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(style.navBg)
                                            .border(1.dp, style.navBorder, RoundedCornerShape(50))
                                            .padding(horizontal = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(Modifier.size(5.dp).clip(CircleShape).background(style.heartColor))
                                        Box(Modifier.size(12.dp).clip(CircleShape).background(primary))
                                        Box(Modifier.size(5.dp).clip(CircleShape).background(MaterialTheme.colorScheme.onSurfaceVariant))
                                    }
                                }
                                LyricsPlayerDockStyle.SPLIT_THREE_POD -> {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(Modifier.size(18.dp).clip(CircleShape).background(style.navBg).border(1.dp, style.navBorder, CircleShape), contentAlignment = Alignment.Center) {
                                            Box(Modifier.size(5.dp).clip(CircleShape).background(style.heartColor))
                                        }
                                        Box(Modifier.width(42.dp).height(20.dp).clip(RoundedCornerShape(50)).background(style.navBg).border(1.dp, style.navBorder, RoundedCornerShape(50)), contentAlignment = Alignment.Center) {
                                            Box(Modifier.size(11.dp).clip(CircleShape).background(primary))
                                        }
                                        Box(Modifier.size(18.dp).clip(CircleShape).background(style.navBg).border(1.dp, style.navBorder, CircleShape), contentAlignment = Alignment.Center) {
                                            Box(Modifier.size(5.dp).clip(CircleShape).background(MaterialTheme.colorScheme.onSurfaceVariant))
                                        }
                                    }
                                }
                                LyricsPlayerDockStyle.NEO_BRUTAL -> {
                                    val ink = if (style.isDark) Color(0xFFF8FAFC) else Color(0xFF0F172A)
                                    Box(Modifier.fillMaxWidth().height(22.dp)) {
                                        Box(Modifier.matchParentSize().offset(2.dp, 2.dp).clip(RoundedCornerShape(4.dp)).background(ink))
                                        Row(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(style.cardBg)
                                                .border(1.5.dp, ink, RoundedCornerShape(4.dp))
                                                .padding(horizontal = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Box(Modifier.size(5.dp).clip(CircleShape).background(style.heartColor))
                                            Box(Modifier.size(12.dp).clip(RoundedCornerShape(3.dp)).background(primary))
                                            Box(Modifier.size(5.dp).clip(CircleShape).background(ink))
                                        }
                                    }
                                }
                                LyricsPlayerDockStyle.FRAMELESS_MINIMAL -> {
                                    Column(Modifier.fillMaxWidth()) {
                                        HorizontalDivider(thickness = 0.75.dp, color = MaterialTheme.colorScheme.outlineVariant)
                                        Spacer(Modifier.height(5.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Box(Modifier.size(5.dp).clip(CircleShape).background(style.heartColor))
                                            Box(Modifier.size(12.dp).clip(CircleShape).background(primary))
                                            Box(Modifier.size(5.dp).clip(CircleShape).background(MaterialTheme.colorScheme.onSurfaceVariant))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }

    // 5. Auto-Scroll Play Button (4 Unmistakably Distinct Designs)
    CustomizerCard(title = "Auto-Scroll Play Button") {
        PlayButtonStyle.entries.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                pair.forEach { option ->
                    val selected = overrides.playButtonStyle == option
                    LyricsOptionTile(
                        label = option.label,
                        selected = selected,
                        onClick = { onUpdate { it.copy(playButtonStyle = option) } },
                        modifier = Modifier.weight(1f),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(style.canvasBg),
                            contentAlignment = Alignment.Center,
                        ) {
                            when (option) {
                                PlayButtonStyle.SPOTIFY_CIRCLE -> {
                                    Box(
                                        modifier = Modifier.size(32.dp).clip(CircleShape).background(style.pillActiveBg),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(Icons.Rounded.PlayArrow, null, tint = style.pillActiveText, modifier = Modifier.size(20.dp))
                                    }
                                }
                                PlayButtonStyle.APPLE_GLASS_ORB -> {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(Brush.verticalGradient(listOf(primary.copy(alpha = 0.25f), primary.copy(alpha = 0.10f))))
                                            .border(1.25.dp, Color.White.copy(alpha = 0.9f), CircleShape),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(Icons.Rounded.PlayArrow, null, tint = primary, modifier = Modifier.size(20.dp))
                                    }
                                }
                                PlayButtonStyle.SQUIRCLE_STUDIO -> {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(Color(0xFF0F172A))
                                            .border(1.25.dp, primary.copy(alpha = 0.8f), RoundedCornerShape(9.dp)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(20.dp))
                                    }
                                }
                                PlayButtonStyle.NEON_VINYL -> {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF090D16))
                                            .border(
                                                1.75.dp,
                                                Brush.sweepGradient(listOf(primary, Color(0xFF38BDF8), Color(0xFFA855F7), primary)),
                                                CircleShape,
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(Icons.Rounded.PlayArrow, null, tint = Color(0xFF38BDF8), modifier = Modifier.size(19.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }

    // 6. Full-Page Lyrics Layouts (10 Designs)
    CustomizerCard(title = "Lyrics Page Layout (${ReaderLayoutVariant.entries.size} Designs)") {
        ReaderLayoutVariant.entries.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                pair.forEach { layout ->
                    val selected = overrides.readerLayout == layout
                    val shape = styleCardShape(style, 14.dp)
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(shape)
                            .clickable { onUpdate { it.copy(readerLayout = layout) } },
                        shape = shape,
                        color = if (selected) style.chorusBg else style.cardBg,
                        border = BorderStroke(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else style.cardBorder,
                        ),
                    ) {
                        Column(modifier = Modifier.padding(9.dp)) {
                            MiniReaderThumbnail(
                                layout = layout,
                                active = selected,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(Modifier.height(7.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = layout.label,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                if (selected) {
                                    Icon(icons.check, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                                }
                            }
                            Text(
                                text = layout.subtitle,
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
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
    modifier: Modifier = Modifier,
) {
    val style = LocalAppStyle.current
    val primary = MaterialTheme.colorScheme.primary
    val textLine = MaterialTheme.colorScheme.onSurface.copy(alpha = if (active) 0.72f else 0.45f)
    val thumbShape = RoundedCornerShape(9.dp)

    val bgBrush = when (layout) {
        ReaderLayoutVariant.SPOTIFY_FULL -> Brush.linearGradient(listOf(Color(0xFF1E3A8A), Color(0xFF312E81)))
        ReaderLayoutVariant.APPLE_GLOW -> Brush.linearGradient(listOf(primary.copy(alpha = 0.25f), Color(0xFFA855F7).copy(alpha = 0.22f)))
        ReaderLayoutVariant.STAGE_PRO -> Brush.linearGradient(listOf(Color(0xFF090D16), Color(0xFF111827)))
        ReaderLayoutVariant.MANUSCRIPT -> Brush.linearGradient(listOf(Color(0xFFFAF3E3), Color(0xFFF3E7CE)))
        else -> Brush.linearGradient(listOf(style.canvasBg, style.canvasBg))
    }
    val lineColor = when (layout) {
        ReaderLayoutVariant.SPOTIFY_FULL, ReaderLayoutVariant.STAGE_PRO -> Color.White.copy(alpha = 0.85f)
        ReaderLayoutVariant.MANUSCRIPT -> Color(0xFF3E2F20).copy(alpha = 0.75f)
        else -> textLine
    }
    val accentLine = when (layout) {
        ReaderLayoutVariant.SPOTIFY_FULL -> Color(0xFF93C5FD)
        ReaderLayoutVariant.STAGE_PRO -> Color(0xFFFDE047)
        ReaderLayoutVariant.MANUSCRIPT -> Color(0xFF9A3412)
        else -> primary
    }

    Column(
        modifier = modifier
            .height(54.dp)
            .clip(thumbShape)
            .background(bgBrush)
            .border(1.dp, if (active) primary.copy(alpha = 0.7f) else style.cardBorder, thumbShape)
            .padding(6.dp),
        horizontalAlignment = if (layout == ReaderLayoutVariant.CENTERED || layout == ReaderLayoutVariant.STAGE_PRO) Alignment.CenterHorizontally else Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(3.5.dp),
    ) {
        when (layout) {
            ReaderLayoutVariant.CARDED -> {
                Box(
                    Modifier.fillMaxWidth().height(11.dp).clip(RoundedCornerShape(4.dp)).background(style.cardBg)
                        .border(0.75.dp, primary.copy(alpha = 0.5f), RoundedCornerShape(4.dp)).padding(horizontal = 4.dp),
                    contentAlignment = Alignment.CenterStart,
                ) { Box(Modifier.fillMaxWidth(0.7f).height(3.dp).clip(CircleShape).background(accentLine)) }
                Box(Modifier.fillMaxWidth(0.85f).height(2.5.dp).clip(CircleShape).background(lineColor))
                Row(Modifier.fillMaxWidth().height(13.dp).clip(RoundedCornerShape(3.dp)).background(primary.copy(alpha = 0.14f))) {
                    Box(Modifier.width(2.5.dp).fillMaxHeight().background(primary))
                    Column(Modifier.padding(horizontal = 4.dp, vertical = 2.5.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Box(Modifier.fillMaxWidth(0.65f).height(2.dp).clip(CircleShape).background(primary))
                        Box(Modifier.fillMaxWidth(0.45f).height(2.dp).clip(CircleShape).background(lineColor))
                    }
                }
            }
            ReaderLayoutVariant.BOOK_PAGE -> {
                Box(Modifier.fillMaxWidth(0.75f).height(3.5.dp).clip(CircleShape).background(accentLine))
                HorizontalDivider(thickness = 0.75.dp, color = style.cardBorder)
                Box(Modifier.fillMaxWidth(0.9f).height(2.5.dp).clip(CircleShape).background(lineColor))
                Box(Modifier.fillMaxWidth(0.7f).height(2.5.dp).clip(CircleShape).background(lineColor))
                Box(Modifier.fillMaxWidth(0.82f).height(2.5.dp).clip(CircleShape).background(lineColor))
            }
            ReaderLayoutVariant.CENTERED, ReaderLayoutVariant.STAGE_PRO -> {
                Box(Modifier.fillMaxWidth(0.65f).height(4.dp).clip(CircleShape).background(accentLine))
                Spacer(Modifier.height(1.dp))
                Box(Modifier.fillMaxWidth(0.85f).height(3.dp).clip(CircleShape).background(lineColor))
                Box(Modifier.fillMaxWidth(0.62f).height(3.dp).clip(CircleShape).background(lineColor))
                Box(Modifier.fillMaxWidth(0.76f).height(3.dp).clip(CircleShape).background(lineColor))
            }
            ReaderLayoutVariant.SPOTIFY_FULL -> {
                Box(Modifier.fillMaxWidth(0.55f).height(3.dp).clip(CircleShape).background(accentLine))
                Spacer(Modifier.height(1.dp))
                Box(Modifier.fillMaxWidth(0.9f).height(4.dp).clip(CircleShape).background(lineColor))
                Box(Modifier.fillMaxWidth(0.75f).height(4.dp).clip(CircleShape).background(lineColor))
                Box(Modifier.fillMaxWidth(0.6f).height(3.5.dp).clip(CircleShape).background(lineColor.copy(alpha = 0.5f)))
            }
            ReaderLayoutVariant.APPLE_GLOW -> {
                Box(
                    Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(6.dp)).background(Color.White.copy(alpha = if (style.isDark) 0.10f else 0.55f))
                        .padding(5.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Box(Modifier.fillMaxWidth(0.6f).height(3.dp).clip(CircleShape).background(accentLine))
                        Box(Modifier.fillMaxWidth(0.9f).height(2.5.dp).clip(CircleShape).background(lineColor))
                        Box(Modifier.fillMaxWidth(0.72f).height(2.5.dp).clip(CircleShape).background(lineColor))
                    }
                }
            }
            ReaderLayoutVariant.SPLIT_CARDS -> {
                repeat(2) {
                    Box(
                        Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(5.dp)).background(style.cardBg)
                            .border(0.75.dp, style.cardBorder, RoundedCornerShape(5.dp)).padding(horizontal = 5.dp, vertical = 3.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Box(Modifier.fillMaxWidth(0.8f).height(2.5.dp).clip(CircleShape).background(lineColor))
                            Box(Modifier.fillMaxWidth(0.55f).height(2.dp).clip(CircleShape).background(accentLine.copy(alpha = 0.6f)))
                        }
                    }
                }
            }
            ReaderLayoutVariant.MINIMAL_ZEN -> {
                Spacer(Modifier.height(2.dp))
                Box(Modifier.fillMaxWidth(0.5f).height(3.dp).clip(CircleShape).background(accentLine))
                Spacer(Modifier.height(2.dp))
                Box(Modifier.fillMaxWidth(0.82f).height(2.5.dp).clip(CircleShape).background(lineColor))
                Box(Modifier.fillMaxWidth(0.68f).height(2.5.dp).clip(CircleShape).background(lineColor))
            }
            ReaderLayoutVariant.EDITORIAL_DROP -> {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                    Text("1", fontSize = 16.sp, fontWeight = FontWeight.Black, color = accentLine, lineHeight = 16.sp)
                    Spacer(Modifier.width(5.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.padding(top = 2.dp)) {
                        Box(Modifier.fillMaxWidth(0.9f).height(2.5.dp).clip(CircleShape).background(lineColor))
                        Box(Modifier.fillMaxWidth(0.75f).height(2.5.dp).clip(CircleShape).background(lineColor))
                        Box(Modifier.fillMaxWidth(0.85f).height(2.5.dp).clip(CircleShape).background(lineColor))
                    }
                }
            }
            ReaderLayoutVariant.MANUSCRIPT -> {
                Box(Modifier.fillMaxWidth(0.7f).height(3.dp).clip(CircleShape).background(accentLine))
                HorizontalDivider(thickness = 0.75.dp, color = accentLine.copy(alpha = 0.35f))
                Box(Modifier.fillMaxWidth(0.88f).height(2.5.dp).clip(CircleShape).background(lineColor))
                HorizontalDivider(thickness = 0.5.dp, color = accentLine.copy(alpha = 0.22f))
                Box(Modifier.fillMaxWidth(0.72f).height(2.5.dp).clip(CircleShape).background(lineColor))
            }
        }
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
private fun LyricsOptionTile(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    preview: @Composable () -> Unit,
) {
    val style = LocalAppStyle.current
    val icons = LocalAppIcons.current
    val shape = styleCardShape(style, 13.dp)
    Surface(
        modifier = modifier
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = if (selected) style.chorusBg else style.cardBg,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else style.cardBorder,
        ),
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            preview()
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = label,
                    fontSize = 11.5.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (selected) {
                    Icon(icons.check, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(13.dp))
                }
            }
        }
    }
}
