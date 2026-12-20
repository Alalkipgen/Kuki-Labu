package com.kukilabu.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.kukilabu.domain.AutoScrollMath
import com.kukilabu.domain.Backup
import com.kukilabu.domain.CollectionsCodec
import com.kukilabu.domain.RecentSearches
import com.kukilabu.domain.SavedCustomTheme
import com.kukilabu.domain.SongCollection
import com.kukilabu.domain.SyncFile
import com.kukilabu.domain.SyncMerge
import com.kukilabu.domain.UiVariantOverrides
import com.kukilabu.domain.VariantCodec
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

enum class UiStyle(val label: String, val subtitle: String) {
    LIQUID_GLASS("Liquid Glass", "Ice-blue frosted glass"),
    M3_EXPRESSIVE("Material 3 Expressive", "Android 16 ocean teal"),
    LINEAR_DARK("Linear Dark", "Obsidian + indigo"),
    NOTHING_SWISS("Nothing Swiss", "Mono + signal red"),
    BENTO_VIBRANT("Bento Vibrant", "Coral-violet gradient"),
    SPATIAL_GLASS("Spatial Dark Glass", "Cosmic navy + cyan"),
    SOFT_CLAY("Soft Tactile", "Cloud pillowy 3D"),
    NEO_BRUTAL("Neo-Brutal Pop", "Bold borders + pop"),
    NORDIC_ZEN("Nordic Zen", "Warm sand + terracotta"),
    AMOLED_MINT("AMOLED Cyber-Mint", "Pure black + mint"),
    MINIMAL_MONO("Minimalist Monochrome", "Crisp white + obsidian"),
    SPOTIFY_TEAL("Spotify Pro Teal", "Graphite + ocean teal"),
    IOS_AURA_PASTEL("iOS Aura Pastel", "Lavender-peach soft pills"),
    SAKURA_BLUSH("Sakura Blush Glass", "Cherry-blossom rose glass"),
    FOREST_BOTANICAL("Forest Botanical", "Deep pine + cream gold"),
    ROYAL_GOLD_VELVET("Royal Gold Velvet", "Plum velvet + champagne gold"),
    SUNSET_EMBER("Sunset Ember Dark", "Espresso + amber aurora"),
    KINDLE_EINK("Kindle E-Ink Paper", "Matte sepia book paper"),
    CYBERPUNK_SYNTH("Cyberpunk Synthwave", "Ultraviolet + neon rim"),
    RETRO_Y2K("Retro Arcade Y2K", "Chrome bevel + cobalt lime"),
}

enum class ThemeChoice {
    SYSTEM,
    LIGHT,
    DARK,
    SEPIA,
    MIDNIGHT_INDIGO,
    FOREST_SAGE,
    WARM_SUNSET,
    LOFI_LAVENDER,
    DYNAMIC,
}

enum class FontPreset(val label: String, val subtitle: String) {
    INTER("Inter", "Clean UI default"),
    PLUS_JAKARTA_SANS("Plus Jakarta Sans", "Modern geometric"),
    DM_SANS("DM Sans", "Crisp & minimal"),
    ROBOTO("Roboto", "Android classic"),
    POPPINS("Poppins", "Friendly rounded"),
    LORA("Lora", "Warm lyric serif"),
    MERRIWEATHER("Merriweather", "Classic hymnbook"),
    PLAYFAIR_DISPLAY("Playfair Display", "Editorial serif"),
    LEXEND("Lexend", "Easy fast reading"),
    JETBRAINS_MONO("JetBrains Mono", "Crisp monospace"),
    MANROPE("Manrope", "Modern geometric sans"),
    SPACE_GROTESK("Space Grotesk", "Tech-modern sans"),
    OUTFIT("Outfit", "Sleek clean geometric"),
    NUNITO("Nunito", "Warm rounded friendly"),
    MONTSERRAT("Montserrat", "Bold classic display"),
    OPEN_SANS("Open Sans", "Ultra-readable neutral"),
    SOURCE_SERIF_4("Source Serif 4", "Crisp book serif"),
    LIBRE_BASKERVILLE("Libre Baskerville", "Timeless hymnbook"),
    FRAUNCES("Fraunces", "Soft expressive serif"),
    IBM_PLEX_SANS("IBM Plex Sans", "Precision editorial");

    companion object {
        fun fromStored(raw: String?): FontPreset = when (raw) {
            null, "SANS" -> INTER
            "SERIF" -> LORA
            "SYSTEM_SANS" -> ROBOTO
            else -> runCatching { valueOf(raw) }.getOrDefault(INTER)
        }
    }
}

data class UserSettings(
    val uiStyle: UiStyle = UiStyle.LIQUID_GLASS,
    val theme: ThemeChoice = ThemeChoice.SYSTEM,
    val fontPreset: FontPreset = FontPreset.INTER,
    /** Index into the reader text scale, 0..5 (see docs/DESIGN.md, reader scale); 16 sp until chosen. */
    val readerTextStep: Int = DEFAULT_READER_TEXT_STEP,
    /** Optional exact reader text size in sp (10..40) overriding [readerTextStep]. */
    val customTextSizeSp: Int? = null,
    val keepScreenOn: Boolean = true,
    /** Settings › Haptic feedback: taps, switches and steps vibrate (D-56). */
    val hapticsEnabled: Boolean = true,
    /** Index into the reader line-height steps, 0..2 (see docs/DESIGN.md, reader scale). */
    val readerLineHeightStep: Int = 1,
    val importedDataVersion: Int = 0,
    /** HymnRepository.importKey of the last committed import (see docs/DECISIONS.md); null before the first. */
    val importedPackKey: String? = null,
    /** Show the hymn's sol-fa line in the reader (the `tunes` display half). */
    val showSolfa: Boolean = true,
    /** The lyrics page background: 0 follows the theme, 1..5 a fixed colour (see the reader's Aa sheet). */
    val readerBackground: Int = 0,
    /** Every repeat of the chorus in full, instead of folded after the first. On by default. */
    val repeatChorusFull: Boolean = true,
    /** Recent search queries, most recent first (domain/RecentSearches). */
    val recentSearches: List<String> = emptyList(),
    /** Default total duration (seconds) for Reader custom-time auto-scroll. */
    val autoScrollDurationSec: Int = AutoScrollMath.DEFAULT_DURATION_SEC,
    /** Intro countdown delay (seconds) before auto-scroll starts moving. */
    val autoScrollDelaySec: Int = 0,
    /** Per-song saved auto-scroll durations keyed by `bookId:number`. */
    val perSongAutoScrollSec: Map<String, Int> = emptyMap(),
    /**
     * Playing a setlist: when auto-scroll reaches the end of a hymn, count
     * down (one more screen at the same pace) and open the next one, with
     * auto-scroll running (D-62). Opt-in.
     */
    val setlistAutoAdvance: Boolean = false,
    /** Draw chord names above the lyrics of hymns that have chords (D-64). On by default. */
    val showChords: Boolean = true,
    /** User-created collections / mood tags. */
    val collections: List<SongCollection> = emptyList(),
    /** Layer 2: User-customized UI variant overrides layered on top of [uiStyle]. */
    val variantOverrides: UiVariantOverrides = UiVariantOverrides(),
    /** Saved custom themes combining a base [UiStyle] with [UiVariantOverrides]. */
    val savedCustomThemes: List<SavedCustomTheme> = emptyList(),
    /** The lyric card colour last shared (a LyricCardStyle name; null = Ocean, D-48). */
    val lyricCardStyle: String? = null,
    /** The lyric card size last shared (a LyricCardAspect name; null = 4:5 Post, D-48). */
    val lyricCardAspect: String? = null,
    /** The Saved › Favourites tip card was closed; it stays closed, even after Reset (D-52). */
    val favouritesTipDismissed: Boolean = false,
    /**
     * Settings › App text size in percent, one of [APP_TEXT_SCALES]: the
     * menus, lists, buttons and titles on top of the phone's font size.
     * The lyrics keep their Text & spacing size.
     */
    val appTextScalePercent: Int = DEFAULT_APP_TEXT_SCALE,
) {
    /** Effective reader text size in sp: uses [customTextSizeSp] (10..40) if set, else step table. */
    fun effectiveReaderTextSizeSp(stepSizes: List<Float>): Float =
        customTextSizeSp?.coerceIn(MIN_TEXT_SIZE_SP, MAX_TEXT_SIZE_SP)?.toFloat()
            ?: stepSizes[readerTextStep.coerceIn(0, stepSizes.lastIndex)]

    companion object {
        const val MIN_TEXT_SIZE_SP = 10
        const val MAX_TEXT_SIZE_SP = 40
        const val DEFAULT_APP_TEXT_SCALE = 100

        /** The reader text step until one is chosen: 16 sp, the first of the six-step scale. */
        const val DEFAULT_READER_TEXT_STEP = 0

        /** The App text size steps, in percent. */
        val APP_TEXT_SCALES = listOf(80, 90, 100, 115, 130)

        /** A stored App text size, or 100 % for none or a value that is not a step. */
        fun appTextScaleFromStored(stored: Int?): Int =
            stored?.takeIf { it in APP_TEXT_SCALES } ?: DEFAULT_APP_TEXT_SCALE
    }
}

/**
 * A settings file that cannot be parsed (a torn write, a bad restore) is
 * replaced by empty settings — the defaults — instead of failing every
 * read, which would crash the app at each launch.
 */
internal fun settingsCorruptionHandler(): ReplaceFileCorruptionHandler<Preferences> =
    ReplaceFileCorruptionHandler { emptyPreferences() }

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
    name = "settings",
    corruptionHandler = settingsCorruptionHandler(),
)

/** The settings Reset to default took away, so its Undo can put them back (D-52). */
class SettingsSnapshot internal constructor(internal val values: Map<Preferences.Key<*>, Any>)

/** The highest lyrics page background index (Auto, then five colours). */
const val MAX_READER_BACKGROUND = 5

class SettingsStore(private val context: Context) {
    private object Keys {
        val uiStyle = stringPreferencesKey("ui_style")
        val theme = stringPreferencesKey("theme")
        val fontPreset = stringPreferencesKey("font_preset")
        val textStep = intPreferencesKey("reader_text_step")
        val customTextSizeSp = intPreferencesKey("reader_custom_text_size_sp")
        val keepOn = booleanPreferencesKey("keep_screen_on")
        val haptics = booleanPreferencesKey("haptics_enabled")
        val lineHeightStep = intPreferencesKey("reader_line_height_step")
        val dataVersion = intPreferencesKey("imported_data_version")
        val packKey = stringPreferencesKey("imported_pack_key")
        val showSolfa = booleanPreferencesKey("show_solfa")
        val showChords = booleanPreferencesKey("show_chords")
        val readerBackground = intPreferencesKey("reader_background")
        val repeatChorusFull = booleanPreferencesKey("repeat_chorus_full")
        val recentSearches = stringPreferencesKey("recent_searches")
        val autoScrollDurationSec = intPreferencesKey("auto_scroll_duration_sec")
        val autoScrollDelaySec = intPreferencesKey("auto_scroll_delay_sec")
        val perSongAutoScroll = stringPreferencesKey("per_song_auto_scroll")
        val setlistAutoAdvance = booleanPreferencesKey("setlist_auto_advance")
        val collections = stringPreferencesKey("collections")
        val collectionsMoved = booleanPreferencesKey("collections_moved_to_setlists")
        val variantOverrides = stringPreferencesKey("ui_variant_overrides")
        val savedCustomThemes = stringPreferencesKey("saved_custom_themes")
        val lyricCardStyle = stringPreferencesKey("lyric_card_style")
        val lyricCardAspect = stringPreferencesKey("lyric_card_aspect")
        val favouritesTipDismissed = booleanPreferencesKey("favourites_tip_dismissed")
        val appTextScale = intPreferencesKey("app_text_scale_percent")

        /** What Reset to default clears: looks and reading, never the user's content or import state. */
        val resettable: List<Preferences.Key<*>> = listOf(
            uiStyle,
            theme,
            fontPreset,
            textStep,
            customTextSizeSp,
            keepOn,
            haptics,
            lineHeightStep,
            showSolfa,
            showChords,
            readerBackground,
            repeatChorusFull,
            autoScrollDurationSec,
            autoScrollDelaySec,
            perSongAutoScroll,
            setlistAutoAdvance,
            variantOverrides,
            lyricCardStyle,
            lyricCardAspect,
            appTextScale,
        )

        // What a backup carries, by type, so a restored value can only go
        // under a key of its own type: looks and reading, plus the saved
        // themes, recent searches and the tip — never import state.
        val backedUpBooleans = listOf(
            keepOn, haptics, showSolfa, showChords, repeatChorusFull, setlistAutoAdvance, favouritesTipDismissed,
        )
        val backedUpInts = listOf(
            textStep, customTextSizeSp, lineHeightStep, readerBackground, autoScrollDurationSec,
            autoScrollDelaySec, appTextScale,
        )
        val backedUpStrings = listOf(
            uiStyle, theme, fontPreset, perSongAutoScroll, variantOverrides, lyricCardStyle, lyricCardAspect,
            savedCustomThemes, recentSearches,
        )
        val backedUp: List<Preferences.Key<*>> = backedUpBooleans + backedUpInts + backedUpStrings

        // Backed-up text settings that a restore merges with the phone's instead of replacing.
        val merged = listOf(perSongAutoScroll, savedCustomThemes, recentSearches)
    }

    // A read that fails with an I/O error gives the defaults instead of
    // crashing whoever collects the settings.
    private val prefs: Flow<Preferences> = context.dataStore.data.catch { e ->
        if (e is IOException) emit(emptyPreferences()) else throw e
    }

    val settings: Flow<UserSettings> = prefs.map { p ->
        UserSettings(
            uiStyle = parseUiStyle(p[Keys.uiStyle]),
            theme = runCatching { ThemeChoice.valueOf(p[Keys.theme] ?: "SYSTEM") }.getOrDefault(ThemeChoice.SYSTEM),
            fontPreset = FontPreset.fromStored(p[Keys.fontPreset]),
            readerTextStep = (p[Keys.textStep] ?: UserSettings.DEFAULT_READER_TEXT_STEP).coerceIn(0, 5),
            customTextSizeSp = p[Keys.customTextSizeSp]?.coerceIn(UserSettings.MIN_TEXT_SIZE_SP, UserSettings.MAX_TEXT_SIZE_SP),
            keepScreenOn = p[Keys.keepOn] ?: true,
            hapticsEnabled = p[Keys.haptics] ?: true,
            readerLineHeightStep = (p[Keys.lineHeightStep] ?: 1).coerceIn(0, 2),
            importedDataVersion = p[Keys.dataVersion] ?: 0,
            importedPackKey = p[Keys.packKey],
            showSolfa = p[Keys.showSolfa] ?: true,
            readerBackground = (p[Keys.readerBackground] ?: 0).coerceIn(0, MAX_READER_BACKGROUND),
            repeatChorusFull = p[Keys.repeatChorusFull] ?: true,
            recentSearches = p[Keys.recentSearches]
                ?.split('\n')
                ?.filter { it.isNotBlank() }
                ?.take(com.kukilabu.domain.RecentSearches.MAX)
                ?: emptyList(),
            autoScrollDurationSec = AutoScrollMath.clampDurationSec(
                p[Keys.autoScrollDurationSec] ?: AutoScrollMath.DEFAULT_DURATION_SEC,
            ),
            autoScrollDelaySec = AutoScrollMath.clampDelaySec(p[Keys.autoScrollDelaySec] ?: 0),
            perSongAutoScrollSec = AutoScrollMath.parsePerSongDurations(p[Keys.perSongAutoScroll]),
            setlistAutoAdvance = p[Keys.setlistAutoAdvance] ?: false,
            showChords = p[Keys.showChords] ?: true,
            collections = CollectionsCodec.parse(p[Keys.collections]),
            variantOverrides = VariantCodec.parseOverrides(p[Keys.variantOverrides]),
            savedCustomThemes = VariantCodec.parseSavedThemes(p[Keys.savedCustomThemes]),
            lyricCardStyle = p[Keys.lyricCardStyle],
            lyricCardAspect = p[Keys.lyricCardAspect],
            favouritesTipDismissed = p[Keys.favouritesTipDismissed] ?: false,
            appTextScalePercent = UserSettings.appTextScaleFromStored(p[Keys.appTextScale]),
        )
    }

    suspend fun setUiStyle(style: UiStyle) =
        context.dataStore.edit { it[Keys.uiStyle] = style.name }

    /**
     * A theme picked in the lyrics page's Aa sheet (Light · Dark · Sepia ·
     * Aura): only the preset changes, and every customization stays
     * (D-177). Like the theme grid, it turns the old Dynamic colour off,
     * which would otherwise keep the phone's colours and light or dark,
     * so the page would not change.
     */
    suspend fun selectReaderTheme(style: UiStyle) =
        context.dataStore.edit { p ->
            p[Keys.uiStyle] = style.name
            if (p[Keys.theme] == ThemeChoice.DYNAMIC.name) p[Keys.theme] = ThemeChoice.SYSTEM.name
        }

    /**
     * Select one of the curated presets in Settings' theme grid. Another
     * preset resets the theme customizations but keeps the choices made
     * from the lyrics page (its header) and the list density; picking the
     * preset already in use keeps everything. Returns what to restore for
     * Undo when customizations were reset, or null when nothing was lost.
     */
    suspend fun selectPresetStyle(style: UiStyle): PresetUndo? {
        var undo: PresetUndo? = null
        context.dataStore.edit { p ->
            undo = null
            val saved = VariantCodec.parseOverrides(p[Keys.variantOverrides])
            val kept = overridesAfterPresetPick(parseUiStyle(p[Keys.uiStyle]), style, saved) ?: return@edit
            if (kept != saved) undo = PresetUndo(p[Keys.uiStyle], p[Keys.variantOverrides])
            p[Keys.uiStyle] = style.name
            if (kept.hasCustomizations()) {
                p[Keys.variantOverrides] = VariantCodec.serializeOverrides(kept)
            } else {
                p.remove(Keys.variantOverrides)
            }
        }
        return undo
    }

    /** Undo for [selectPresetStyle]: the previous theme and its customizations come back as they were. */
    suspend fun undoPresetPick(undo: PresetUndo) {
        context.dataStore.edit { p ->
            undo.uiStyle?.let { p[Keys.uiStyle] = it } ?: p.remove(Keys.uiStyle)
            undo.variantOverrides?.let { p[Keys.variantOverrides] = it } ?: p.remove(Keys.variantOverrides)
        }
    }

    suspend fun setVariantOverrides(overrides: UiVariantOverrides) =
        context.dataStore.edit { p ->
            if (!overrides.hasCustomizations()) {
                p.remove(Keys.variantOverrides)
            } else {
                p[Keys.variantOverrides] = VariantCodec.serializeOverrides(overrides)
            }
        }

    suspend fun updateVariantOverrides(transform: (UiVariantOverrides) -> UiVariantOverrides) =
        context.dataStore.edit { p ->
            val current = VariantCodec.parseOverrides(p[Keys.variantOverrides])
            p[Keys.variantOverrides] = VariantCodec.serializeOverrides(transform(current))
        }

    suspend fun resetVariantOverrides() =
        context.dataStore.edit { it.remove(Keys.variantOverrides) }

    /**
     * Reset appearance, typography, reader, auto-scroll, and customizer
     * settings to factory defaults. Returns what was cleared, for Undo.
     */
    suspend fun resetAllToDefaults(): SettingsSnapshot {
        var snapshot = SettingsSnapshot(emptyMap())
        context.dataStore.edit { p ->
            val stored = p.asMap()
            snapshot = SettingsSnapshot(Keys.resettable.mapNotNull { k -> stored[k]?.let { k to it } }.toMap())
            Keys.resettable.forEach { p.remove(it) }
        }
        return snapshot
    }

    /** Undo for [resetAllToDefaults]: the reset settings go back to exactly what they were. */
    suspend fun restoreSettings(snapshot: SettingsSnapshot) {
        context.dataStore.edit { p ->
            Keys.resettable.forEach { p.remove(it) }
            snapshot.values.forEach { (key, value) ->
                @Suppress("UNCHECKED_CAST")
                p[key as Preferences.Key<Any>] = value
            }
        }
    }

    /** The settings a backup carries, by stored name: true/false, whole numbers and text. */
    suspend fun backupValues(): Map<String, Any> {
        val stored = prefs.first().asMap()
        return Keys.backedUp.mapNotNull { key -> stored[key]?.let { key.name to it } }.toMap()
    }

    /**
     * A backup's settings. A backup that holds none this app knows, by
     * name and type (one from a newer app, or edited by hand), changes
     * nothing. One that does: looks and reading become the backup's (one
     * it does not hold goes back to its default), while the hymns' own auto-scroll
     * times, saved themes and recent searches are merged, the phone's kept
     * and the backup's added (see domain/Backup). A value of the wrong
     * type for its key is skipped. Returns how many settings it held that
     * were used.
     */
    suspend fun restoreBackupValues(values: Map<String, Any>): Int {
        val known = Keys.backedUpBooleans.any { values[it.name] is Boolean } ||
            Keys.backedUpInts.any { values[it.name] is Int } ||
            Keys.backedUpStrings.any { values[it.name] is String }
        if (!known) return 0
        var count = 0
        context.dataStore.edit { p ->
            count = 0
            val phonePerSong = AutoScrollMath.parsePerSongDurations(p[Keys.perSongAutoScroll])
            val phoneThemes = VariantCodec.parseSavedThemes(p[Keys.savedCustomThemes])
            val phoneSearches = p[Keys.recentSearches]?.split('\n').orEmpty()
            (Keys.resettable - Keys.perSongAutoScroll).forEach { p.remove(it) }
            Keys.backedUpBooleans.forEach { key -> (values[key.name] as? Boolean)?.let { p[key] = it; count++ } }
            Keys.backedUpInts.forEach { key -> (values[key.name] as? Int)?.let { p[key] = it; count++ } }
            (Keys.backedUpStrings - Keys.merged.toSet()).forEach { key ->
                (values[key.name] as? String)?.let { p[key] = it; count++ }
            }
            (values[Keys.perSongAutoScroll.name] as? String)?.let { raw ->
                val merged = Backup.mergedPerSong(phonePerSong, AutoScrollMath.parsePerSongDurations(raw))
                p[Keys.perSongAutoScroll] = AutoScrollMath.serializePerSongDurations(merged)
                count++
            }
            (values[Keys.savedCustomThemes.name] as? String)?.let { raw ->
                val merged = Backup.mergedThemes(phoneThemes, VariantCodec.parseSavedThemes(raw), VariantCodec.MAX_SAVED_THEMES)
                p[Keys.savedCustomThemes] = VariantCodec.serializeSavedThemes(merged)
                count++
            }
            (values[Keys.recentSearches.name] as? String)?.let { raw ->
                val merged = Backup.mergedSearches(phoneSearches, raw.split('\n'), RecentSearches.MAX)
                p[Keys.recentSearches] = merged.joinToString("\n")
                count++
            }
        }
        return count
    }

    /** Closes the Saved › Favourites tip for good. */
    suspend fun setFavouritesTipDismissed(dismissed: Boolean = true) =
        context.dataStore.edit { it[Keys.favouritesTipDismissed] = dismissed }

    suspend fun saveCustomTheme(name: String, baseStyle: UiStyle, overrides: UiVariantOverrides) =
        context.dataStore.edit { p ->
            val current = VariantCodec.parseSavedThemes(p[Keys.savedCustomThemes])
            val nextId = "theme_${System.currentTimeMillis()}"
            val updated = VariantCodec.addTheme(current, name, baseStyle.name, overrides, nextId)
            p[Keys.savedCustomThemes] = VariantCodec.serializeSavedThemes(updated)
        }

    suspend fun applyCustomTheme(theme: SavedCustomTheme) =
        context.dataStore.edit { p ->
            val resolvedStyle = runCatching { UiStyle.valueOf(theme.baseStyleName) }
                .getOrDefault(UiStyle.LIQUID_GLASS)
            p[Keys.uiStyle] = resolvedStyle.name
            p[Keys.variantOverrides] = VariantCodec.serializeOverrides(theme.overrides)
            if (p[Keys.theme] == ThemeChoice.DYNAMIC.name) {
                p[Keys.theme] = ThemeChoice.SYSTEM.name
            }
        }

    suspend fun deleteCustomTheme(id: String) =
        context.dataStore.edit { p ->
            val current = VariantCodec.parseSavedThemes(p[Keys.savedCustomThemes])
            p[Keys.savedCustomThemes] = VariantCodec.serializeSavedThemes(VariantCodec.deleteTheme(current, id))
        }

    suspend fun setTheme(theme: ThemeChoice) =
        context.dataStore.edit { it[Keys.theme] = theme.name }

    suspend fun setFontPreset(preset: FontPreset) =
        context.dataStore.edit { it[Keys.fontPreset] = preset.name }

    suspend fun setTextStep(step: Int) =
        context.dataStore.edit {
            it[Keys.textStep] = step.coerceIn(0, 5)
            it.remove(Keys.customTextSizeSp)
        }

    suspend fun setCustomTextSizeSp(sp: Int?) =
        context.dataStore.edit {
            if (sp == null) {
                it.remove(Keys.customTextSizeSp)
            } else {
                it[Keys.customTextSizeSp] = sp.coerceIn(UserSettings.MIN_TEXT_SIZE_SP, UserSettings.MAX_TEXT_SIZE_SP)
            }
        }

    suspend fun setKeepScreenOn(on: Boolean) =
        context.dataStore.edit { it[Keys.keepOn] = on }

    suspend fun setHapticsEnabled(on: Boolean) =
        context.dataStore.edit { it[Keys.haptics] = on }

    /** Settings › App text size; 100 % (or a value that is not a step) clears it. */
    suspend fun setAppTextScalePercent(percent: Int) =
        context.dataStore.edit { p ->
            if (percent == UserSettings.DEFAULT_APP_TEXT_SCALE || percent !in UserSettings.APP_TEXT_SCALES) {
                p.remove(Keys.appTextScale)
            } else {
                p[Keys.appTextScale] = percent
            }
        }

    suspend fun setSetlistAutoAdvance(on: Boolean) =
        context.dataStore.edit { it[Keys.setlistAutoAdvance] = on }

    suspend fun setLineHeightStep(step: Int) =
        context.dataStore.edit { it[Keys.lineHeightStep] = step.coerceIn(0, 2) }

    /** Records a committed import: its key and the pack's dataVersion (shown in Settings). */
    suspend fun setImportedPack(key: String, dataVersion: Int) =
        context.dataStore.edit {
            it[Keys.packKey] = key
            it[Keys.dataVersion] = dataVersion
        }

    suspend fun setShowSolfa(on: Boolean) =
        context.dataStore.edit { it[Keys.showSolfa] = on }

    suspend fun setShowChords(on: Boolean) =
        context.dataStore.edit { it[Keys.showChords] = on }

    suspend fun setReaderBackground(index: Int) =
        context.dataStore.edit { it[Keys.readerBackground] = index.coerceIn(0, MAX_READER_BACKGROUND) }

    /** Remembers the colour and size of a lyric card that was shared (names of the UI enums, D-48). */
    suspend fun setLyricCardChoice(style: String, aspect: String) =
        context.dataStore.edit {
            it[Keys.lyricCardStyle] = style
            it[Keys.lyricCardAspect] = aspect
        }

    suspend fun setRepeatChorusFull(on: Boolean) =
        context.dataStore.edit { it[Keys.repeatChorusFull] = on }

    suspend fun setAutoScrollDurationSec(seconds: Int) =
        context.dataStore.edit { it[Keys.autoScrollDurationSec] = AutoScrollMath.clampDurationSec(seconds) }

    suspend fun setAutoScrollDelaySec(seconds: Int) =
        context.dataStore.edit { it[Keys.autoScrollDelaySec] = AutoScrollMath.clampDelaySec(seconds) }

    /** Per-hymn auto-scroll times as the Drive sync file holds them. */
    suspend fun syncAutoScroll(): List<SyncFile.AutoScroll> =
        SyncFile.autoScrollRows(AutoScrollMath.parsePerSongDurations(prefs.first()[Keys.perSongAutoScroll]))

    /**
     * Writes a sync's per-hymn time [changes] (domain/SyncMerge.perSongAfter),
     * unless the times are no longer what [read] held: then nothing is
     * written, and false says to sync again.
     */
    suspend fun applySyncAutoScroll(read: List<SyncFile.AutoScroll>, changes: SyncMerge.PhoneChanges): Boolean {
        var applied = false
        context.dataStore.edit { p ->
            val phone = AutoScrollMath.parsePerSongDurations(p[Keys.perSongAutoScroll])
            val was = SyncFile.clean(SyncFile.of(autoScroll = read)).autoScroll
            if (SyncFile.clean(SyncFile.of(autoScroll = SyncFile.autoScrollRows(phone))).autoScroll != was) return@edit
            p[Keys.perSongAutoScroll] = AutoScrollMath.serializePerSongDurations(SyncMerge.perSongAfter(phone, changes))
            applied = true
        }
        return applied
    }

    suspend fun setSongAutoScrollSec(bookId: String, number: Int, seconds: Int) =
        context.dataStore.edit { p ->
            val current = AutoScrollMath.parsePerSongDurations(p[Keys.perSongAutoScroll]).toMutableMap()
            val key = AutoScrollMath.songKey(bookId, number)
            current.remove(key)
            current[key] = AutoScrollMath.clampDurationSec(seconds)
            p[Keys.perSongAutoScroll] = AutoScrollMath.serializePerSongDurations(current)
        }

    /** Forgets this hymn's own auto-scroll time, so it follows the default again (Aa › Reset to default). */
    suspend fun clearSongAutoScrollSec(bookId: String, number: Int) =
        context.dataStore.edit { p ->
            val current = AutoScrollMath.parsePerSongDurations(p[Keys.perSongAutoScroll])
            val rest = AutoScrollMath.withoutSong(current, AutoScrollMath.songKey(bookId, number))
            if (rest.isEmpty()) {
                p.remove(Keys.perSongAutoScroll)
            } else {
                p[Keys.perSongAutoScroll] = AutoScrollMath.serializePerSongDurations(rest)
            }
        }

    /**
     * The stored collections still waiting to be folded into setlists
     * (see docs/DECISIONS.md), or empty once the move is done. The stored
     * collections themselves are never deleted.
     */
    suspend fun collectionsToMove(): List<SongCollection> {
        val p = prefs.first()
        return if (p[Keys.collectionsMoved] == true) emptyList() else CollectionsCodec.parse(p[Keys.collections])
    }

    suspend fun markCollectionsMoved() =
        context.dataStore.edit { it[Keys.collectionsMoved] = true }

    suspend fun recordRecentSearch(query: String) =
        context.dataStore.edit { p ->
            val current = p[Keys.recentSearches]?.split('\n')?.filter { it.isNotBlank() } ?: emptyList()
            p[Keys.recentSearches] =
                com.kukilabu.domain.RecentSearches.record(current, query).joinToString("\n")
        }

    suspend fun removeRecentSearch(query: String) =
        context.dataStore.edit { p ->
            val current = p[Keys.recentSearches]?.split('\n')?.filter { it.isNotBlank() } ?: emptyList()
            p[Keys.recentSearches] =
                com.kukilabu.domain.RecentSearches.remove(current, query).joinToString("\n")
        }

    suspend fun clearRecentSearches() =
        context.dataStore.edit { it.remove(Keys.recentSearches) }

    /** Puts back a list taken before Clear (the Undo in Search, D-42); any query recorded since stays on top. */
    suspend fun restoreRecentSearches(previous: List<String>) =
        context.dataStore.edit { p ->
            val current = p[Keys.recentSearches]?.split('\n')?.filter { it.isNotBlank() } ?: emptyList()
            p[Keys.recentSearches] =
                com.kukilabu.domain.RecentSearches.restore(current, previous).joinToString("\n")
        }
}
