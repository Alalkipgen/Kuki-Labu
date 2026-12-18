@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.kukilabu.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kukilabu.app.R
import com.kukilabu.data.prefs.UserSettings
import com.kukilabu.di.AppContainer
import com.kukilabu.domain.AccentColorVariant
import com.kukilabu.domain.AutoScrollButtons
import com.kukilabu.domain.BadgeStyleOverride
import com.kukilabu.domain.BookBarHeight
import com.kukilabu.domain.BookBarStyle
import com.kukilabu.domain.CardBorderWeight
import com.kukilabu.domain.CardStyleOverride
import com.kukilabu.domain.CornerRadiusVariant
import com.kukilabu.domain.DockStyleOverride
import com.kukilabu.domain.HymnListLayout
import com.kukilabu.domain.IconPackVariant
import com.kukilabu.domain.ListDensityVariant
import com.kukilabu.domain.LyricsHeaderStyle
import com.kukilabu.domain.LyricsNumberStyle
import com.kukilabu.domain.LyricsPlayerDockStyle
import com.kukilabu.domain.NavButtonStyle
import com.kukilabu.domain.PlayButtonStyle
import com.kukilabu.domain.ReaderLayoutVariant
import com.kukilabu.domain.SliderStyleVariant
import com.kukilabu.domain.UiVariantOverrides
import com.kukilabu.domain.VariantCodec
import com.kukilabu.ui.components.AppDialog
import com.kukilabu.ui.components.CategoryPager
import com.kukilabu.ui.components.HymnNumberBadge
import com.kukilabu.ui.components.MiniSliderPreview
import com.kukilabu.ui.components.StyledCircleIconButton
import com.kukilabu.ui.components.StyledSegmentedTrack
import com.kukilabu.ui.components.StyledSlider
import com.kukilabu.ui.components.StyledValuePill
import com.kukilabu.ui.reader.GlyphNext
import com.kukilabu.ui.reader.GlyphPrevious
import com.kukilabu.ui.reader.LyricsChorusPicker
import com.kukilabu.ui.reader.LyricsHeaderPicker
import com.kukilabu.ui.reader.LyricsVersePicker
import com.kukilabu.ui.reader.NavSide
import com.kukilabu.ui.reader.SideLook
import com.kukilabu.ui.reader.TopBarNumber
import com.kukilabu.ui.reader.sideButtonLook
import com.kukilabu.ui.theme.AmbientStyleBackdrop
import com.kukilabu.ui.theme.AppStyleSpec
import com.kukilabu.ui.theme.AppType
import com.kukilabu.ui.theme.LocalAppIcons
import com.kukilabu.ui.theme.LocalAppStyle
import com.kukilabu.ui.theme.LocalUiVariants
import com.kukilabu.ui.theme.baseStyleFor
import com.kukilabu.ui.theme.appIconSetFor
import com.kukilabu.ui.theme.applyGlassOrStyleSurface
import com.kukilabu.ui.theme.contrastRatio
import com.kukilabu.ui.theme.applyVariantOverrides
import com.kukilabu.ui.theme.shapes
import com.kukilabu.ui.theme.styleCardShape
import com.kukilabu.ui.theme.styleSpecFor
import com.kukilabu.ui.theme.optionTileBorder
import com.kukilabu.ui.theme.usesListPanel
import com.kukilabu.ui.theme.visibleBoundaryColor
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import com.kukilabu.ui.components.rememberAppHaptics
import com.kukilabu.ui.theme.Symbols
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException

/** The pager under the Customizer's tabs, for tests. */
internal const val CUSTOMIZER_PAGER_TEST_TAG = "customizer_pager"

private enum class CustomizerTab(val labelRes: Int) {
    SURFACE(R.string.customizer_tab_surface),
    SLIDERS(R.string.customizer_tab_sliders),
    ICONS(R.string.customizer_tab_icons),
    LYRICS(R.string.customizer_tab_lyrics),
}

/**
 * Use full-width choices when text is large or the window is very narrow.
 * The window's width can read 0 before the first layout; that counts as
 * wide, so the tiles do not start in one column and jump to two.
 */
@Composable
private fun customizerColumns(): Int {
    val density = LocalDensity.current
    val widthPx = LocalWindowInfo.current.containerSize.width
    val narrow = widthPx > 0 && with(density) { widthPx.toDp() } < 320.dp
    return if (density.fontScale >= 1.5f || narrow) 1 else 2
}

/** How long Apply waits for the saved settings to come back before it goes quiet anyway. */
private const val APPLY_SETTLE_MS = 1_000L

@Composable
fun StyleCustomizerScreen(
    container: AppContainer,
    settings: UserSettings,
    onBack: () -> Unit,
) {
    val style = LocalAppStyle.current
    val icons = LocalAppIcons.current
    val scope = rememberCoroutineScope()
    var activeTab by rememberSaveable { mutableStateOf(CustomizerTab.SURFACE) }
    // One draft for the whole visit, so every tile, Reset and Apply
    // always talk to the same one (D-163). [draftBase] is the saved look
    // it started from: when the saved look changes (Apply, a restore),
    // the draft takes it, unless it holds picks not yet applied, which
    // stay. A new draft per saved look left the tiles writing into the
    // old one after Apply.
    val overridesSaver = Saver<UiVariantOverrides, String>(
        save = { VariantCodec.serializeOverrides(it) },
        restore = { VariantCodec.parseOverrides(it) },
    )
    var draft by rememberSaveable(stateSaver = overridesSaver) { mutableStateOf(settings.variantOverrides) }
    var draftBase by rememberSaveable(stateSaver = overridesSaver) { mutableStateOf(settings.variantOverrides) }
    LaunchedEffect(settings.variantOverrides) {
        val saved = settings.variantOverrides
        if (saved != draftBase) {
            if (draft == draftBase) draft = saved
            draftBase = saved
        }
    }

    val basePresetSpec = baseStyleFor(settings.uiStyle, settings.theme)
    val previewSpec = remember(basePresetSpec, draft) { basePresetSpec.applyVariantOverrides(draft) }

    fun updateDraft(transform: (UiVariantOverrides) -> UiVariantOverrides) {
        draft = transform(draft)
    }

    // Apply saves and stays: the app behind is drawn in the new look at
    // once, and Apply goes quiet (Reset's look) until the next change.
    // [applying] holds from the tap until the saved settings come back,
    // so Apply never flashes blue in between and a second tap saves
    // nothing twice. Leaving with unapplied changes asks first.
    var applying by remember { mutableStateOf(false) }
    val savedOverrides by rememberUpdatedState(settings.variantOverrides)
    var confirmDiscard by remember { mutableStateOf(false) }
    val unapplied = !applying && draft != settings.variantOverrides
    fun leave() {
        if (applying) return
        if (unapplied) confirmDiscard = true else onBack()
    }
    BackHandler(enabled = unapplied || applying) { leave() }
    if (confirmDiscard) {
        AppDialog(
            title = stringResource(R.string.customizer_discard_title),
            body = stringResource(R.string.customizer_discard_body),
            dismissLabel = stringResource(R.string.customizer_keep_editing),
            confirmLabel = stringResource(R.string.customizer_discard_action),
            danger = true,
            onConfirm = {
                confirmDiscard = false
                onBack()
            },
            onDismiss = { confirmDiscard = false },
        )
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
                onClick = ::leave,
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.customizer_title),
                    style = AppType.title,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    text = stringResource(R.string.customizer_base, settings.uiStyle.label),
                    style = AppType.supporting,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (draft.hasThemeCustomizations()) {
                StyledValuePill(stringResource(R.string.settings_custom_badge))
            }
        }

        Spacer(Modifier.height(4.dp))

        // The tabs and their pages, drawn in the draft theme so the track,
        // every sample and every tile show what Apply will give — there is
        // no separate preview. A swipe moves between tabs, the selected
        // fill following the finger; each tab keeps its own scroll position.
        val tabs = CustomizerTab.entries
        val pagerState = rememberPagerState(initialPage = activeTab.ordinal) { tabs.size }
        val tabScrolls = tabs.map { rememberScrollState() }
        CompositionLocalProvider(
            LocalAppStyle provides previewSpec,
            LocalUiVariants provides draft,
            LocalAppIcons provides appIconSetFor(draft.iconPack),
        ) {
            MaterialTheme(colorScheme = previewSpec.colors, typography = MaterialTheme.typography) {
                StyledSegmentedTrack(
                    options = tabs,
                    selected = activeTab,
                    labelOf = { stringResource(it.labelRes) },
                    onSelect = { activeTab = it },
                    large = true,
                    position = { pagerState.currentPage + pagerState.currentPageOffsetFraction },
                    modifier = Modifier.padding(horizontal = 14.dp),
                )

                Spacer(Modifier.height(10.dp))

                CategoryPager(
                    categories = tabs,
                    selected = activeTab,
                    onSelect = { activeTab = it },
                    state = pagerState,
                    key = { it.name },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag(CUSTOMIZER_PAGER_TEST_TAG),
                ) { tab ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(tabScrolls[tab.ordinal])
                            .padding(horizontal = 14.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        when (tab) {
                            CustomizerTab.SURFACE -> SurfaceTabContent(
                                baseSpec = basePresetSpec,
                                overrides = draft,
                                onUpdate = ::updateDraft,
                            )
                            CustomizerTab.SLIDERS -> SlidersAndLayoutTabContent(
                                baseSpec = basePresetSpec,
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
                }
            }
        }

        // Reset + Apply. Apply is filled only while there is something to
        // apply; otherwise it wears Reset's quiet look and does nothing.
        val btnShape = style.shapes.actionButton()
        // The outline is what shows Reset (and a quiet Apply) is a button,
        // so it must read on the canvas and its own fill.
        val quietBorder = style.visibleBoundaryColor(
            preferred = style.cardBorder,
            fills = listOf(style.pillInactiveBg),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                shape = btnShape,
                color = style.pillInactiveBg,
                border = BorderStroke(1.2.dp, quietBorder),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(btnShape)
                    .clickable(role = Role.Button) {
                        // Reset the draft only; Apply is the only persistence point.
                        draft = draft.readerChoicesOnly()
                    },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(R.string.customizer_reset),
                        style = AppType.button,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
            Button(
                onClick = {
                    if (unapplied) {
                        applying = true
                        val toCommit = draft
                        val before = savedOverrides
                        scope.launch {
                            try {
                                container.settingsStore.setVariantOverrides(toCommit)
                                // The saved settings arrive a moment after the write.
                                withTimeoutOrNull(APPLY_SETTLE_MS) {
                                    snapshotFlow { savedOverrides }.first { it != before }
                                }
                            } catch (e: IOException) {
                                // Not saved: Apply turns blue again for another try.
                            } finally {
                                applying = false
                            }
                        }
                    }
                },
                enabled = unapplied,
                shape = btnShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = style.pillActiveBg,
                    contentColor = style.pillActiveText,
                    disabledContainerColor = style.pillInactiveBg,
                    disabledContentColor = MaterialTheme.colorScheme.onSurface,
                ),
                border = if (unapplied) null else BorderStroke(1.2.dp, quietBorder),
                modifier = Modifier
                    .weight(1.5f)
                    .heightIn(min = 48.dp),
            ) {
                Text(
                    text = stringResource(R.string.customizer_apply),
                    style = AppType.button,
                )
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
    // What these choices draw now; with a card on its preset default, the preset's own.
    val draftSpec = remember(baseSpec, overrides) { baseSpec.applyVariantOverrides(overrides) }

    // 1. Card Architecture (7 Dramatic Designs with Visual Mini-Samples)
    CustomizerCard(
        title = stringResource(R.string.customizer_card_architecture),
        presetChoice = PresetChoice(overrides.cardStyle == null, PresetDefaults.cardStyle(draftSpec)?.label) {
            onUpdate { it.copy(cardStyle = null) }
        },
    ) {
        CardStyleOverride.entries.chunked(customizerColumns()).forEach { pair ->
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
                            .selectable(selected = selected, role = Role.RadioButton) {
                                onUpdate { cur ->
                                    cur.copy(cardStyle = option)
                                }
                            },
                        shape = outerShape,
                        color = if (selected) style.chorusBg else style.cardBg,
                        border = BorderStroke(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else style.optionTileBorder(),
                        ),
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                // The theme's backdrop as this card style leaves it, then
                                // a hymn row drawn the way the app draws it, only smaller.
                                AmbientStyleBackdrop(sampleSpec, Modifier.matchParentSize())
                                if (option == CardStyleOverride.EDITORIAL_FLAT) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 7.dp),
                                        verticalArrangement = Arrangement.Center,
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(Modifier.width(12.dp).height(4.dp).clip(CircleShape).background(sampleSpec.colors.primary))
                                            Spacer(Modifier.width(6.dp))
                                            Box(Modifier.weight(1f).height(4.dp).clip(CircleShape).background(sampleSpec.colors.onSurface.copy(alpha = 0.65f)))
                                        }
                                        HorizontalDivider(
                                            modifier = Modifier.padding(vertical = 7.dp),
                                            thickness = sampleSpec.cardBorderWidth,
                                            color = sampleSpec.cardBorder,
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(Modifier.width(12.dp).height(4.dp).clip(CircleShape).background(sampleSpec.colors.primary.copy(alpha = 0.7f)))
                                            Spacer(Modifier.width(6.dp))
                                            Box(Modifier.fillMaxWidth(0.7f).height(4.dp).clip(CircleShape).background(sampleSpec.colors.onSurface.copy(alpha = 0.45f)))
                                        }
                                    }
                                } else {
                                    val rowHeight = 28.dp
                                    MiniCard(
                                        spec = sampleSpec,
                                        height = rowHeight,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 7.dp),
                                    ) {
                                        Spacer(Modifier.width(7.dp))
                                        Box(
                                            modifier = Modifier
                                                .size(12.dp)
                                                .clip(styleCardShape(sampleSpec, miniRadius(sampleSpec.badgeRadius, rowHeight)))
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
                            Spacer(Modifier.height(7.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = option.label,
                                    style = AppType.label,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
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
                if (pair.size == 1 && customizerColumns() == 2) Spacer(Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
        }
    }

    // 2. Corner Radius
    CustomizerCard(
        title = stringResource(R.string.customizer_corner_radius),
        presetChoice = PresetChoice(
            overrides.cornerRadius == null,
            PresetDefaults.cornerRadius(draftSpec)?.label
                ?: stringResource(R.string.customizer_size_value, PresetDefaults.formatDp(draftSpec.cardRadius)),
        ) { onUpdate { it.copy(cornerRadius = null) } },
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            maxItemsInEachRow = if (customizerColumns() == 1) 1 else 3,
        ) {
            CornerRadiusVariant.entries.forEach { corner ->
                val selected = overrides.cornerRadius == corner
                val outerShape = styleCardShape(style, 14.dp)
                val demoShape = RoundedCornerShape(corner.radiusDp.dp)
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(outerShape)
                        .selectable(selected = selected, role = Role.RadioButton) {
                            onUpdate { cur ->
                                cur.copy(cornerRadius = corner)
                            }
                        },
                    shape = outerShape,
                    color = if (selected) style.chorusBg else style.cardBg,
                    border = BorderStroke(
                        width = if (selected) 2.dp else 1.dp,
                        color = if (selected) MaterialTheme.colorScheme.primary else style.optionTileBorder(),
                    ),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 30.dp)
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
                                text = stringResource(R.string.customizer_corner_value, corner.radiusDp),
                                style = AppType.smallLabel,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = corner.label,
                            style = AppType.label,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }

    // 2b. Card Border Weight (Borderless | Hairline | Bold Frame)
    CustomizerCard(
        title = stringResource(R.string.customizer_card_border_weight),
        caption = stringResource(R.string.customizer_card_border_weight_scope),
        presetChoice = PresetChoice(
            overrides.cardBorderWeight == null,
            PresetDefaults.borderWeight(draftSpec)?.label
                ?: stringResource(R.string.customizer_size_value, PresetDefaults.formatDp(draftSpec.cardBorderWidth)),
        ) { onUpdate { it.copy(cardBorderWeight = null) } },
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            maxItemsInEachRow = if (customizerColumns() == 1) 1 else 3,
        ) {
            CardBorderWeight.entries.forEach { weight ->
                val selected = overrides.cardBorderWeight == weight
                val outerShape = styleCardShape(style, 14.dp)
                val demoShape = RoundedCornerShape(10.dp)
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(outerShape)
                        .selectable(selected = selected, role = Role.RadioButton) {
                            onUpdate { cur ->
                                cur.copy(cardBorderWeight = weight)
                            }
                        },
                    shape = outerShape,
                    color = if (selected) style.chorusBg else style.cardBg,
                    border = BorderStroke(
                        width = if (selected) 2.dp else 1.dp,
                        color = if (selected) MaterialTheme.colorScheme.primary else style.optionTileBorder(),
                    ),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 30.dp)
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
                                style = AppType.smallLabel,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = weight.label,
                            style = AppType.label,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }

    // 3. Glass Blur Intensity: only glass blurs, so the slider shows for glass cards or the Glass Pill dock.
    if (glassBlurShows(draftSpec, overrides)) CustomizerCard(
        title = stringResource(R.string.customizer_glass_blur_intensity),
        selectableGroup = false,
        presetChoice = PresetChoice(overrides.glassBlurDp == null) { onUpdate { it.copy(glassBlurDp = null) } },
    ) {
        // The preset's own blur, not the saved theme's: that already carries the saved choice.
        val currentBlur = overrides.glassBlurDp ?: baseSpec.glassBlurRadius.value.roundToInt().coerceIn(8, 32)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.customizer_backdrop_blur_radius),
                style = AppType.body,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            StyledValuePill(stringResource(R.string.customizer_blur_value, currentBlur))
        }
        Spacer(Modifier.height(4.dp))
        val blurDescription = stringResource(R.string.customizer_backdrop_blur_radius)
        val blurValue = stringResource(R.string.customizer_blur_value, currentBlur)
        StyledSlider(
            value = currentBlur.toFloat(),
            onValueChange = { v ->
                val snapped = (v / 2f).roundToInt() * 2
                onUpdate { it.copy(glassBlurDp = snapped.coerceIn(8, 32)) }
            },
            valueRange = 8f..32f,
            steps = 11,
            sliderStyle = overrides.sliderStyle,
            modifier = Modifier.semantics { contentDescription = blurDescription },
            valueLabel = { blurValue },
        )
    }

    // 4. Accent Color Override (9 Swatches)
    // A pale swatch needs a ring that reads on the card, or its edge disappears.
    val swatchRing = style.visibleBoundaryColor(preferred = MaterialTheme.colorScheme.outlineVariant)
    CustomizerCard(
        title = stringResource(R.string.customizer_accent_color),
        presetChoice = PresetChoice(overrides.accentColor == null, PresetDefaults.accent(draftSpec)?.label) {
            onUpdate { it.copy(accentColor = null) }
        },
    ) {
        AccentColorVariant.entries.chunked(if (customizerColumns() == 1) 1 else 3).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                row.forEach { swatch ->
                    val selected = overrides.accentColor == swatch
                    val color = Color(swatch.hexArgb)
                    val checkTint = if (contrastRatio(Color.Black, color) >= contrastRatio(Color.White, color)) Color.Black else Color.White
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .selectable(selected = selected, role = Role.RadioButton) {
                                onUpdate { cur ->
                                    cur.copy(accentColor = swatch)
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
                                    color = if (selected) MaterialTheme.colorScheme.onSurface else swatchRing,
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
                            style = AppType.label,
                            color = MaterialTheme.colorScheme.onSurface,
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
    baseSpec: AppStyleSpec,
    overrides: UiVariantOverrides,
    onUpdate: ((UiVariantOverrides) -> UiVariantOverrides) -> Unit,
) {
    val draftSpec = remember(baseSpec, overrides) { baseSpec.applyVariantOverrides(overrides) }
    val style = LocalAppStyle.current
    val icons = LocalAppIcons.current
    val haptics = rememberAppHaptics()

    // 1. Slider Bar Designs (5 Sleek Visual Options!)
    CustomizerCard(title = stringResource(R.string.customizer_slider_bar_style)) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SliderStyleVariant.entries.forEach { sliderVariant ->
                val selected = overrides.sliderStyle == sliderVariant
                val shape = styleCardShape(style, 14.dp)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .selectable(selected = selected, role = Role.RadioButton) { onUpdate { it.copy(sliderStyle = sliderVariant) } },
                    shape = shape,
                    color = if (selected) style.chorusBg else style.cardBg,
                    border = BorderStroke(
                        width = if (selected) 2.dp else 1.dp,
                        color = if (selected) MaterialTheme.colorScheme.primary else style.optionTileBorder(),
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
                                    style = AppType.label,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = sliderVariant.subtitle,
                                    style = AppType.supporting,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
    CustomizerCard(
        title = stringResource(R.string.customizer_list_density),
        caption = stringResource(R.string.customizer_hymn_lists_scope),
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            maxItemsInEachRow = if (customizerColumns() == 1) 1 else 3,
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
                        .selectable(selected = selected, role = Role.RadioButton) { onUpdate { it.copy(listDensity = density) } },
                    shape = shape,
                    color = if (selected) style.chorusBg else style.cardBg,
                    border = BorderStroke(
                        width = if (selected) 2.dp else 1.dp,
                        color = if (selected) MaterialTheme.colorScheme.primary else style.optionTileBorder(),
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
                            style = AppType.label,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }

    // Hymn list: one panel, or a card per hymn. Editorial themes have no
    // cards to separate, so the choice shows only where it changes the list.
    if (draftSpec.usesListPanel()) {
        CustomizerCard(
            title = stringResource(R.string.customizer_hymn_list),
            caption = stringResource(R.string.customizer_hymn_lists_scope),
        ) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                maxItemsInEachRow = if (customizerColumns() == 1) 1 else 2,
            ) {
                HymnListLayout.entries.forEach { layout ->
                    SketchOptionTile(
                        label = stringResource(hymnListLayoutLabel(layout)),
                        selected = overrides.hymnListLayout == layout,
                        onSelect = { onUpdate { it.copy(hymnListLayout = layout) } },
                        modifier = Modifier.weight(1f),
                    ) { selected -> HymnListSketch(layout, selected) }
                }
            }
        }
    }

    // Book bar: one track or a pill per book, 48 dp or a compact 40 dp.
    CustomizerCard(
        title = stringResource(R.string.customizer_book_bar_design),
        caption = stringResource(R.string.customizer_book_bar_scope),
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            maxItemsInEachRow = if (customizerColumns() == 1) 1 else 2,
        ) {
            BookBarStyle.entries.forEach { barStyle ->
                SketchOptionTile(
                    label = stringResource(bookBarStyleLabel(barStyle)),
                    selected = overrides.bookBarStyle == barStyle,
                    onSelect = { onUpdate { it.copy(bookBarStyle = barStyle) } },
                    modifier = Modifier.weight(1f),
                ) { selected -> BookBarSketch(barStyle, selected) }
            }
        }
    }

    CustomizerCard(title = stringResource(R.string.customizer_book_bar_height)) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            maxItemsInEachRow = if (customizerColumns() == 1) 1 else 2,
        ) {
            BookBarHeight.entries.forEach { barHeight ->
                SketchOptionTile(
                    label = stringResource(R.string.customizer_book_bar_height_value, barHeight.heightDp),
                    selected = overrides.bookBarHeight == barHeight,
                    onSelect = { onUpdate { it.copy(bookBarHeight = barHeight) } },
                    modifier = Modifier.weight(1f),
                ) { selected -> BookBarHeightSketch(barHeight, overrides.bookBarStyle, selected) }
            }
        }
    }

    // 3. Navigation Dock
    CustomizerCard(
        title = stringResource(R.string.customizer_navigation_dock),
        presetChoice = PresetChoice(overrides.dockStyle == null, PresetDefaults.dockStyle(draftSpec)?.label) {
            onUpdate { it.copy(dockStyle = null) }
        },
    ) {
        DockStyleOverride.entries.chunked(customizerColumns()).forEach { pair ->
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
                            .selectable(selected = selected, role = Role.RadioButton) {
                                onUpdate { cur ->
                                    cur.copy(dockStyle = dock)
                                }
                            },
                        shape = shape,
                        color = if (selected) style.chorusBg else style.cardBg,
                        border = BorderStroke(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else style.optionTileBorder(),
                        ),
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            // The dock as the app would draw it with this choice, over the theme's backdrop.
                            val dockSample = remember(baseSpec, overrides, dock) {
                                baseSpec.applyVariantOverrides(overrides.copy(dockStyle = dock))
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(36.dp)
                                    .clip(RoundedCornerShape(9.dp)),
                                contentAlignment = Alignment.BottomCenter,
                            ) {
                                AmbientStyleBackdrop(dockSample, Modifier.matchParentSize())
                                MiniDock(dockSample, dock)
                            }
                            Spacer(Modifier.height(7.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = dock.label,
                                    style = AppType.label,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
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
    CustomizerCard(
        title = stringResource(R.string.customizer_home_sections),
        selectableGroup = false,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .toggleable(
                    value = overrides.showHymnOfDay,
                    role = Role.Switch,
                    onValueChange = { on ->
                        haptics.toggle(on)
                        onUpdate { it.copy(showHymnOfDay = on) }
                    },
                )
                .heightIn(min = 48.dp)
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.customizer_show_hymn_of_day),
                style = AppType.rowTitle,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f).padding(end = 12.dp),
            )
            Switch(
                checked = overrides.showHymnOfDay,
                onCheckedChange = null,
            )
        }
        HorizontalDivider(
            modifier = Modifier.padding(vertical = 6.dp),
            thickness = 0.5.dp,
            color = MaterialTheme.colorScheme.outlineVariant,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .toggleable(
                    value = overrides.showContinueCard,
                    role = Role.Switch,
                    onValueChange = { on ->
                        haptics.toggle(on)
                        onUpdate { it.copy(showContinueCard = on) }
                    },
                )
                .heightIn(min = 48.dp)
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.customizer_show_continue_card),
                style = AppType.rowTitle,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f).padding(end = 12.dp),
            )
            Switch(
                checked = overrides.showContinueCard,
                onCheckedChange = null,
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

    CustomizerCard(title = stringResource(R.string.customizer_icon_pack)) {
        IconPackVariant.entries.chunked(customizerColumns()).forEach { pair ->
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
                            .selectable(selected = selected, role = Role.RadioButton) { onUpdate { it.copy(iconPack = pack) } },
                        shape = shape,
                        color = if (selected) style.chorusBg else style.cardBg,
                        border = BorderStroke(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else style.optionTileBorder(),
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
                                style = AppType.label,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = pack.subtitle,
                                style = AppType.supporting,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }

    CustomizerCard(
        title = stringResource(R.string.customizer_number_badge_style),
        caption = stringResource(R.string.customizer_hymn_lists_scope),
        // Without a chosen badge, hymn lists show the plain number.
        presetChoice = PresetChoice(overrides.badgeStyle == null, stringResource(R.string.customizer_badge_plain_number)) {
            onUpdate { it.copy(badgeStyle = null) }
        },
    ) {
        BadgeStyleOverride.entries.chunked(customizerColumns()).forEach { pair ->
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
                            .selectable(selected = selected, role = Role.RadioButton) {
                                onUpdate { cur ->
                                    cur.copy(badgeStyle = badge)
                                }
                            },
                        shape = shape,
                        color = if (selected) style.chorusBg else style.cardBg,
                        border = BorderStroke(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else style.optionTileBorder(),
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
                                    style = AppType.label,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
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
    val primary = MaterialTheme.colorScheme.primary

    // Where the number, book and sol-fa sit; the Aa sheet offers the same choice.
    CustomizerCard(title = stringResource(R.string.customizer_lyrics_header)) {
        LyricsHeaderPicker(selected = overrides.lyricsHeaderStyle, onSelect = { chosen ->
            onUpdate { it.copy(lyricsHeaderStyle = chosen) }
        })
    }

    // The verse and chorus styles change the default layout only; the Aa sheet offers the same choices.
    if (overrides.readerLayout == ReaderLayoutVariant.CARDED) {
        CustomizerCard(title = stringResource(R.string.customizer_lyrics_verse)) {
            LyricsVersePicker(selected = overrides.lyricsVerseStyle, onSelect = { chosen ->
                onUpdate { it.copy(lyricsVerseStyle = chosen) }
            })
        }
        CustomizerCard(title = stringResource(R.string.customizer_lyrics_chorus)) {
            LyricsChorusPicker(selected = overrides.lyricsChorusStyle, onSelect = { chosen ->
                onUpdate { it.copy(lyricsChorusStyle = chosen) }
            })
        }
    }

    // The number in the top bar: only the Card header leaves it there;
    // Compact and Classic show it in the header instead (D-164).
    if (overrides.lyricsHeaderStyle == LyricsHeaderStyle.COMFORTABLE) CustomizerCard(title = stringResource(R.string.customizer_top_bar_number)) {
        LyricsNumberStyle.entries.chunked(customizerColumns()).forEach { pair ->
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
                            TopBarNumber(
                                number = 1,
                                numberStyle = option,
                                sizeSp = 16f,
                                accentColor = primary,
                                textColor = MaterialTheme.colorScheme.onSurface,
                                backdrops = listOf(style.canvasBg),
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }

    // Player Dock Style (4 Unmistakably Distinct Designs)
    CustomizerCard(title = stringResource(R.string.customizer_player_dock_style)) {
        LyricsPlayerDockStyle.entries.chunked(customizerColumns()).forEach { pair ->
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
                                        Box(Modifier.width(42.dp).height(18.dp).clip(RoundedCornerShape(50)).background(style.navBg).border(1.dp, style.navBorder, RoundedCornerShape(50)), contentAlignment = Alignment.Center) {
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
                                        // No rule, just the thin progress line over the buttons.
                                        Box(Modifier.fillMaxWidth().padding(horizontal = 8.dp).height(2.dp).clip(RoundedCornerShape(50)).background(primary.copy(alpha = 0.3f)))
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

    // Next / Previous: how ⏮ and ⏭ (and − / + during a run) are drawn.
    CustomizerCard(title = stringResource(R.string.customizer_nav_buttons)) {
        val ink = MaterialTheme.colorScheme.onSurface
        NavButtonStyle.entries.chunked(customizerColumns()).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                pair.forEach { option ->
                    LyricsOptionTile(
                        label = option.label,
                        selected = overrides.navButtonStyle == option,
                        onClick = { onUpdate { it.copy(navButtonStyle = option) } },
                        modifier = Modifier.weight(1f),
                    ) {
                        val look = remember(style, option, primary, ink) {
                            sideButtonLook(style, listOf(style.canvasBg), option, primary, ink)
                        }
                        // ⏮ · ▶ · ⏭ as the dock shows them; Connected joins the three.
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(style.canvasBg),
                            horizontalArrangement = Arrangement.spacedBy(if (look.connected) 2.dp else 8.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            NavPreviewButton(Symbols.SkipPreviousFilled, look, NavSide.START)
                            NavPreviewPlay(primary, connected = look.connected)
                            NavPreviewButton(Symbols.SkipNextFilled, look, NavSide.END)
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }

    // Play / Pause / Stop: ▶ and ❚❚, and the smaller ■ beside them.
    CustomizerCard(title = stringResource(R.string.customizer_auto_scroll_play_button)) {
        PlayButtonStyle.entries.chunked(customizerColumns()).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                pair.forEach { option ->
                    LyricsOptionTile(
                        label = option.label,
                        selected = overrides.playButtonStyle == option,
                        onClick = { onUpdate { it.copy(playButtonStyle = option) } },
                        modifier = Modifier.weight(1f),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(style.canvasBg),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            PlayStylePreview(option, Symbols.PlayArrowFilled, 32.dp)
                            PlayStylePreview(option, Symbols.StopFilled, 26.dp)
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }

    // Auto-scroll buttons: − / + or the same two jobs as 10-second skip icons.
    CustomizerCard(title = stringResource(R.string.customizer_auto_scroll_buttons)) {
        AutoScrollButtons.entries.forEach { option ->
            LyricsOptionTile(
                label = option.label,
                selected = overrides.autoScrollButtons == option,
                onClick = { onUpdate { it.copy(autoScrollButtons = option) } },
                modifier = Modifier.fillMaxWidth(),
            ) {
                MiniAutoScrollDock(option)
            }
            Spacer(Modifier.height(8.dp))
        }
    }

    // 6. Full-Page Lyrics Layouts (10 Designs)
    CustomizerCard(title = stringResource(R.string.customizer_lyrics_page_layout)) {
        ReaderLayoutVariant.entries.chunked(customizerColumns()).forEach { pair ->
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
                            .selectable(selected = selected, role = Role.RadioButton) { onUpdate { it.copy(readerLayout = layout) } },
                        shape = shape,
                        color = if (selected) style.chorusBg else style.cardBg,
                        border = BorderStroke(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else style.optionTileBorder(),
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
                                    style = AppType.label,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Text(
                                text = layout.subtitle,
                                style = AppType.supporting,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                if (pair.size == 1 && customizerColumns() == 2) Spacer(Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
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
    selectableGroup: Boolean = true,
    presetChoice: PresetChoice? = null,
    caption: String? = null,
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
            Column(
                modifier = Modifier
                    .padding(14.dp)
                    .then(if (selectableGroup) Modifier.selectableGroup() else Modifier),
            ) {
                // A flow, not a row: with large text the preset note moves
                // under the title instead of squeezing it to a letter a line.
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = title.uppercase(),
                        style = AppType.caps,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(end = 12.dp)
                            .semantics { heading() },
                    )
                    if (presetChoice != null) PresetChoiceAction(presetChoice)
                }
                // Where the choice shows, when that is more than the cards.
                if (caption != null) {
                    Text(
                        text = caption,
                        style = AppType.supporting,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(10.dp))
                content()
            }
        }
    }
}


/**
 * A choice that falls back to the preset's own when nothing is picked
 * ([usingPreset]); [presetValue] names that choice when an option matches it.
 */
private class PresetChoice(val usingPreset: Boolean, val presetValue: String? = null, val usePreset: () -> Unit)

/**
 * The card's way back to the preset: a plain "Preset default · Soft"
 * (the preset's own choice, when an option matches it) while it is in
 * use, otherwise a "Use preset default" button.
 * The tiles below only select, like any radio group.
 */
@Composable
private fun PresetChoiceAction(choice: PresetChoice) {
    if (choice.usingPreset) {
        Text(
            text = choice.presetValue?.let { stringResource(R.string.customizer_preset_default_value, it) }
                ?: stringResource(R.string.customizer_preset_default),
            style = AppType.label,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    } else {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .clickable(role = Role.Button, onClick = choice.usePreset)
                .heightIn(min = 48.dp)
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.customizer_use_preset_default),
                style = AppType.label,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

/** A Play / Pause / Stop tile's button, [size] across, in [option]'s look with [icon]. */
@Composable
private fun PlayStylePreview(option: PlayButtonStyle, icon: ImageVector, size: Dp) {
    val style = LocalAppStyle.current
    val primary = MaterialTheme.colorScheme.primary
    val squircle = RoundedCornerShape(size * 9 / 32)
    val (shape, surface, tint) = when (option) {
        PlayButtonStyle.SPOTIFY_CIRCLE -> Triple(CircleShape, Modifier.background(style.pillActiveBg), style.pillActiveText)
        PlayButtonStyle.APPLE_GLASS_ORB -> Triple(
            CircleShape,
            Modifier
                .background(Brush.verticalGradient(listOf(primary.copy(alpha = 0.25f), primary.copy(alpha = 0.10f))))
                .border(1.25.dp, Color.White.copy(alpha = 0.9f), CircleShape),
            primary,
        )
        PlayButtonStyle.SQUIRCLE_STUDIO -> Triple(
            squircle,
            Modifier.background(Color(0xFF0F172A)).border(1.25.dp, primary.copy(alpha = 0.8f), squircle),
            Color.White,
        )
        PlayButtonStyle.NEON_VINYL -> Triple(
            CircleShape,
            Modifier
                .background(Color(0xFF090D16))
                .border(1.75.dp, Brush.sweepGradient(listOf(primary, Color(0xFF38BDF8), Color(0xFFA855F7), primary)), CircleShape),
            Color(0xFF38BDF8),
        )
    }
    Box(Modifier.size(size).clip(shape).then(surface), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(size * 5 / 8))
    }
}

/** A Next / Previous tile's ⏮ or ⏭ at preview size in [look], on [side] of ▶. */
@Composable
private fun NavPreviewButton(icon: ImageVector, look: SideLook, side: NavSide) {
    val shape = when {
        look.connected && side == NavSide.START -> RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp, topEnd = 4.dp, bottomEnd = 4.dp)
        look.connected -> RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp, topEnd = 12.dp, bottomEnd = 12.dp)
        else -> look.cornerDp?.let { RoundedCornerShape((it / 2).dp) } ?: CircleShape
    }
    val glyph = when {
        !look.glyph -> icon
        side == NavSide.START -> GlyphPrevious
        else -> GlyphNext
    }
    Box(
        modifier = Modifier
            .size(if (look.glyph) 22.dp else 26.dp)
            .clip(shape)
            .then(look.fill?.let { Modifier.background(it) } ?: Modifier)
            .then(look.edge?.let { Modifier.border(1.dp, it, shape) } ?: Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Icon(glyph, null, tint = look.ink, modifier = Modifier.size(if (look.glyph) 20.dp else 15.dp))
    }
}

/** The tile's small ▶ between ⏮ and ⏭: a disc, or a rounded square in a Connected group. */
@Composable
private fun NavPreviewPlay(accent: Color, connected: Boolean) {
    val shape = if (connected) RoundedCornerShape(6.dp) else CircleShape
    Box(
        modifier = Modifier
            .size(width = if (connected) 28.dp else 26.dp, height = 26.dp)
            .clip(shape)
            .background(accent),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Symbols.PlayArrowFilled, null, tint = Color.White, modifier = Modifier.size(15.dp))
    }
}

/** A running dock in miniature: the progress line on top, then the five buttons in [option]'s order. */
@Composable
private fun MiniAutoScrollDock(option: AutoScrollButtons) {
    val style = LocalAppStyle.current
    val primary = MaterialTheme.colorScheme.primary
    val ink = MaterialTheme.colorScheme.onSurface
    // null is ❚❚ in the middle.
    val icons = when (option) {
        AutoScrollButtons.PLUS_MINUS -> listOf(Symbols.Remove, Symbols.SkipPreviousFilled, null, Symbols.SkipNextFilled, Symbols.Add)
        AutoScrollButtons.SKIP -> listOf(Symbols.SkipPreviousFilled, Symbols.Replay10, null, Symbols.Forward10, Symbols.SkipNextFilled)
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(style.canvasBg)
            .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(50))
                .background(style.navBg)
                .border(1.dp, style.navBorder, RoundedCornerShape(50)),
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(start = 22.dp, end = 22.dp, top = 4.dp)
                    .fillMaxWidth()
                    .height(2.dp)
                    .clip(RoundedCornerShape(50))
                    .background(primary.copy(alpha = 0.18f)),
            ) {
                Box(Modifier.fillMaxWidth(0.4f).fillMaxHeight().background(primary))
            }
            Row(
                modifier = Modifier.fillMaxSize().padding(start = 12.dp, end = 12.dp, top = 5.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                icons.forEach { icon ->
                    if (icon == null) {
                        Box(
                            modifier = Modifier.size(28.dp).clip(CircleShape).background(primary),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Symbols.PauseFilled, contentDescription = null, tint = style.pillActiveText, modifier = Modifier.size(16.dp))
                        }
                    } else {
                        Icon(icon, contentDescription = null, tint = ink, modifier = Modifier.size(18.dp))
                    }
                }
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
    val shape = styleCardShape(style, 13.dp)
    Surface(
        modifier = modifier
            .clip(shape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        shape = shape,
        color = if (selected) style.chorusBg else style.cardBg,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else style.optionTileBorder(),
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
                    style = AppType.label,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
