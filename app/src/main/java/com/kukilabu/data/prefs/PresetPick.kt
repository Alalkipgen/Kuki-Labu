package com.kukilabu.data.prefs

import com.kukilabu.domain.UiVariantOverrides

/** The saved theme preset: Liquid Glass when none, or one this version does not know, is saved. */
internal fun parseUiStyle(raw: String?): UiStyle =
    runCatching { UiStyle.valueOf(raw ?: UiStyle.LIQUID_GLASS.name) }.getOrDefault(UiStyle.LIQUID_GLASS)

/**
 * The customizations left after picking [chosen] while [current] is in
 * use, or null to leave everything as it is: picking the theme already in
 * use (again in the theme grid, or from the lyrics page) changes nothing;
 * another theme keeps only the reading choices made on the lyrics page.
 */
internal fun overridesAfterPresetPick(current: UiStyle, chosen: UiStyle, saved: UiVariantOverrides): UiVariantOverrides? =
    if (chosen == current) null else saved.readerChoicesOnly()
