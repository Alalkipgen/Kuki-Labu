package com.kukilabu.data.prefs

import com.kukilabu.domain.UiVariantOverrides

/** The saved theme preset: Liquid Glass when none, or one this version does not know, is saved. */
internal fun parseUiStyle(raw: String?): UiStyle =
    runCatching { UiStyle.valueOf(raw ?: UiStyle.LIQUID_GLASS.name) }.getOrDefault(UiStyle.LIQUID_GLASS)

/**
 * The customizations left after picking [chosen] while [current] is in
 * use, or null to leave everything as it is: picking the theme already in
 * use (again in the theme grid, or from the lyrics page) changes nothing;
 * another theme keeps the reading choices made on the lyrics page and the
 * list density, and resets the theme's looks.
 */
internal fun overridesAfterPresetPick(current: UiStyle, chosen: UiStyle, saved: UiVariantOverrides): UiVariantOverrides? =
    if (chosen == current) null else saved.keptAcrossPresets()

/**
 * What a preset pick replaced — the theme and the customizations exactly
 * as they were stored — so "Customizations reset · Undo" can put them back.
 */
class PresetUndo internal constructor(
    internal val uiStyle: String?,
    internal val variantOverrides: String?,
)
