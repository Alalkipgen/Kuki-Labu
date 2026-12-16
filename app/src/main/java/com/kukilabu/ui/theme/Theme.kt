package com.kukilabu.ui.theme

import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.kukilabu.app.R
import com.kukilabu.data.prefs.FontPreset
import com.kukilabu.data.prefs.ThemeChoice
import com.kukilabu.data.prefs.UiStyle
import com.kukilabu.domain.UiVariantOverrides

private val InterFontFamily = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
)

private val PlusJakartaSansFontFamily = FontFamily(
    Font(R.font.plus_jakarta_sans_regular, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans_medium, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans_semibold, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans_bold, FontWeight.Bold),
)

private val DmSansFontFamily = FontFamily(
    Font(R.font.dm_sans_regular, FontWeight.Normal),
    Font(R.font.dm_sans_medium, FontWeight.Medium),
    Font(R.font.dm_sans_semibold, FontWeight.SemiBold),
    Font(R.font.dm_sans_bold, FontWeight.Bold),
)

private val RobotoFontFamily = FontFamily(
    Font(R.font.roboto_regular, FontWeight.Normal),
    Font(R.font.roboto_medium, FontWeight.Medium),
    Font(R.font.roboto_semibold, FontWeight.SemiBold),
    Font(R.font.roboto_bold, FontWeight.Bold),
)

private val PoppinsFontFamily = FontFamily(
    Font(R.font.poppins_regular, FontWeight.Normal),
    Font(R.font.poppins_medium, FontWeight.Medium),
    Font(R.font.poppins_semibold, FontWeight.SemiBold),
    Font(R.font.poppins_bold, FontWeight.Bold),
)

private val LoraFontFamily = FontFamily(
    Font(R.font.lora_regular, FontWeight.Normal),
    Font(R.font.lora_medium, FontWeight.Medium),
    Font(R.font.lora_semibold, FontWeight.SemiBold),
    Font(R.font.lora_bold, FontWeight.Bold),
)

private val MerriweatherFontFamily = FontFamily(
    Font(R.font.merriweather_regular, FontWeight.Normal),
    Font(R.font.merriweather_medium, FontWeight.Medium),
    Font(R.font.merriweather_semibold, FontWeight.SemiBold),
    Font(R.font.merriweather_bold, FontWeight.Bold),
)

private val PlayfairDisplayFontFamily = FontFamily(
    Font(R.font.playfair_display_regular, FontWeight.Normal),
    Font(R.font.playfair_display_medium, FontWeight.Medium),
    Font(R.font.playfair_display_semibold, FontWeight.SemiBold),
    Font(R.font.playfair_display_bold, FontWeight.Bold),
)

private val LexendFontFamily = FontFamily(
    Font(R.font.lexend_regular, FontWeight.Normal),
    Font(R.font.lexend_medium, FontWeight.Medium),
    Font(R.font.lexend_semibold, FontWeight.SemiBold),
    Font(R.font.lexend_bold, FontWeight.Bold),
)

private val JetBrainsMonoFontFamily = FontFamily(
    Font(R.font.jetbrains_mono_regular, FontWeight.Normal),
    Font(R.font.jetbrains_mono_medium, FontWeight.Medium),
    Font(R.font.jetbrains_mono_semibold, FontWeight.SemiBold),
    Font(R.font.jetbrains_mono_bold, FontWeight.Bold),
)

private val ManropeFontFamily = FontFamily(
    Font(R.font.manrope_regular, FontWeight.Normal),
    Font(R.font.manrope_medium, FontWeight.Medium),
    Font(R.font.manrope_semibold, FontWeight.SemiBold),
    Font(R.font.manrope_bold, FontWeight.Bold),
)

private val SpaceGroteskFontFamily = FontFamily(
    Font(R.font.space_grotesk_regular, FontWeight.Normal),
    Font(R.font.space_grotesk_medium, FontWeight.Medium),
    Font(R.font.space_grotesk_semibold, FontWeight.SemiBold),
    Font(R.font.space_grotesk_bold, FontWeight.Bold),
)

private val OutfitFontFamily = FontFamily(
    Font(R.font.outfit_regular, FontWeight.Normal),
    Font(R.font.outfit_medium, FontWeight.Medium),
    Font(R.font.outfit_semibold, FontWeight.SemiBold),
    Font(R.font.outfit_bold, FontWeight.Bold),
)

private val NunitoFontFamily = FontFamily(
    Font(R.font.nunito_regular, FontWeight.Normal),
    Font(R.font.nunito_medium, FontWeight.Medium),
    Font(R.font.nunito_semibold, FontWeight.SemiBold),
    Font(R.font.nunito_bold, FontWeight.Bold),
)

private val MontserratFontFamily = FontFamily(
    Font(R.font.montserrat_regular, FontWeight.Normal),
    Font(R.font.montserrat_medium, FontWeight.Medium),
    Font(R.font.montserrat_semibold, FontWeight.SemiBold),
    Font(R.font.montserrat_bold, FontWeight.Bold),
)

private val OpenSansFontFamily = FontFamily(
    Font(R.font.open_sans_regular, FontWeight.Normal),
    Font(R.font.open_sans_medium, FontWeight.Medium),
    Font(R.font.open_sans_semibold, FontWeight.SemiBold),
    Font(R.font.open_sans_bold, FontWeight.Bold),
)

private val SourceSerif4FontFamily = FontFamily(
    Font(R.font.source_serif_4_regular, FontWeight.Normal),
    Font(R.font.source_serif_4_medium, FontWeight.Medium),
    Font(R.font.source_serif_4_semibold, FontWeight.SemiBold),
    Font(R.font.source_serif_4_bold, FontWeight.Bold),
)

private val LibreBaskervilleFontFamily = FontFamily(
    Font(R.font.libre_baskerville_regular, FontWeight.Normal),
    Font(R.font.libre_baskerville_medium, FontWeight.Medium),
    Font(R.font.libre_baskerville_semibold, FontWeight.SemiBold),
    Font(R.font.libre_baskerville_bold, FontWeight.Bold),
)

private val FrauncesFontFamily = FontFamily(
    Font(R.font.fraunces_regular, FontWeight.Normal),
    Font(R.font.fraunces_medium, FontWeight.Medium),
    Font(R.font.fraunces_semibold, FontWeight.SemiBold),
    Font(R.font.fraunces_bold, FontWeight.Bold),
)

private val IbmPlexSansFontFamily = FontFamily(
    Font(R.font.ibm_plex_sans_regular, FontWeight.Normal),
    Font(R.font.ibm_plex_sans_medium, FontWeight.Medium),
    Font(R.font.ibm_plex_sans_semibold, FontWeight.SemiBold),
    Font(R.font.ibm_plex_sans_bold, FontWeight.Bold),
)

internal fun fontFamilyFor(preset: FontPreset): FontFamily = when (preset) {
    FontPreset.INTER -> InterFontFamily
    FontPreset.PLUS_JAKARTA_SANS -> PlusJakartaSansFontFamily
    FontPreset.DM_SANS -> DmSansFontFamily
    FontPreset.ROBOTO -> RobotoFontFamily
    FontPreset.POPPINS -> PoppinsFontFamily
    FontPreset.LORA -> LoraFontFamily
    FontPreset.MERRIWEATHER -> MerriweatherFontFamily
    FontPreset.PLAYFAIR_DISPLAY -> PlayfairDisplayFontFamily
    FontPreset.LEXEND -> LexendFontFamily
    FontPreset.JETBRAINS_MONO -> JetBrainsMonoFontFamily
    FontPreset.MANROPE -> ManropeFontFamily
    FontPreset.SPACE_GROTESK -> SpaceGroteskFontFamily
    FontPreset.OUTFIT -> OutfitFontFamily
    FontPreset.NUNITO -> NunitoFontFamily
    FontPreset.MONTSERRAT -> MontserratFontFamily
    FontPreset.OPEN_SANS -> OpenSansFontFamily
    FontPreset.SOURCE_SERIF_4 -> SourceSerif4FontFamily
    FontPreset.LIBRE_BASKERVILLE -> LibreBaskervilleFontFamily
    FontPreset.FRAUNCES -> FrauncesFontFamily
    FontPreset.IBM_PLEX_SANS -> IbmPlexSansFontFamily
}

private fun typographyFor(family: FontFamily): Typography = Typography().let { base ->
    base.copy(
        displayLarge = base.displayLarge.copy(fontFamily = family),
        displayMedium = base.displayMedium.copy(fontFamily = family),
        displaySmall = base.displaySmall.copy(fontFamily = family),
        headlineLarge = base.headlineLarge.copy(fontFamily = family),
        headlineMedium = base.headlineMedium.copy(fontFamily = family),
        headlineSmall = base.headlineSmall.copy(fontFamily = family),
        titleLarge = base.titleLarge.copy(fontFamily = family),
        titleMedium = base.titleMedium.copy(fontFamily = family),
        titleSmall = base.titleSmall.copy(fontFamily = family),
        bodyLarge = base.bodyLarge.copy(fontFamily = family),
        bodyMedium = base.bodyMedium.copy(fontFamily = family),
        bodySmall = base.bodySmall.copy(fontFamily = family),
        labelLarge = base.labelLarge.copy(fontFamily = family),
        labelMedium = base.labelMedium.copy(fontFamily = family),
        labelSmall = base.labelSmall.copy(fontFamily = family),
        displayLargeEmphasized = base.displayLargeEmphasized.copy(fontFamily = family),
        displayMediumEmphasized = base.displayMediumEmphasized.copy(fontFamily = family),
        displaySmallEmphasized = base.displaySmallEmphasized.copy(fontFamily = family),
        headlineLargeEmphasized = base.headlineLargeEmphasized.copy(fontFamily = family),
        headlineMediumEmphasized = base.headlineMediumEmphasized.copy(fontFamily = family),
        headlineSmallEmphasized = base.headlineSmallEmphasized.copy(fontFamily = family),
        titleLargeEmphasized = base.titleLargeEmphasized.copy(fontFamily = family),
        titleMediumEmphasized = base.titleMediumEmphasized.copy(fontFamily = family),
        titleSmallEmphasized = base.titleSmallEmphasized.copy(fontFamily = family),
        bodyLargeEmphasized = base.bodyLargeEmphasized.copy(fontFamily = family),
        bodyMediumEmphasized = base.bodyMediumEmphasized.copy(fontFamily = family),
        bodySmallEmphasized = base.bodySmallEmphasized.copy(fontFamily = family),
        labelLargeEmphasized = base.labelLargeEmphasized.copy(fontFamily = family),
        labelMediumEmphasized = base.labelMediumEmphasized.copy(fontFamily = family),
        labelSmallEmphasized = base.labelSmallEmphasized.copy(fontFamily = family),
    )
}

/** Whether the active UI style renders a dark background (for status bar icons). */
fun isDarkStyle(uiStyle: UiStyle, choice: ThemeChoice, systemDark: Boolean): Boolean =
    if (choice == ThemeChoice.DYNAMIC) systemDark else styleSpecFor(uiStyle).isDark

@Composable
fun KukiLabuTheme(
    uiStyle: UiStyle = UiStyle.LIQUID_GLASS,
    choice: ThemeChoice = ThemeChoice.SYSTEM,
    systemDark: Boolean = false,
    fontPreset: FontPreset = FontPreset.INTER,
    variantOverrides: UiVariantOverrides = UiVariantOverrides(),
    appTextScale: Float = 1f,
    content: @Composable () -> Unit,
) {
    val withDynamic = baseStyleFor(uiStyle, choice, systemDark)
    val resolvedSpec = remember(withDynamic, variantOverrides) {
        withDynamic.applyVariantOverrides(variantOverrides)
    }
    val iconSet = remember(variantOverrides.iconPack) { appIconSetFor(variantOverrides.iconPack) }
    val typography = remember(fontPreset) { typographyFor(fontFamilyFor(fontPreset)) }
    CompositionLocalProvider(
        LocalAppStyle provides resolvedSpec,
        LocalAppIcons provides iconSet,
        LocalUiVariants provides variantOverrides,
        LocalAppTextScale provides appTextScale,
    ) {
        ProvideAppTextScale {
            MaterialTheme(colorScheme = resolvedSpec.colors, typography = typography, content = content)
        }
    }
}

/** The unmodified active base, also used by the customizer preview. */
@Composable
fun baseStyleFor(uiStyle: UiStyle, choice: ThemeChoice, systemDark: Boolean = androidx.compose.foundation.isSystemInDarkTheme()): AppStyleSpec {
    val context = LocalContext.current
    val baseSpec = remember(uiStyle) { styleSpecFor(uiStyle) }
    return if (choice == ThemeChoice.DYNAMIC && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val dynColors = if (systemDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        baseSpec.copy(
            isDark = systemDark,
            // Dynamic colour replaces the palette, so decorations use the standard set for the system mode.
            decor = DecorColors.standard(systemDark),
            colors = dynColors,
            canvasBg = dynColors.background,
            cardBg = dynColors.surfaceContainerLowest,
            cardBorder = dynColors.outlineVariant,
        )
    } else {
        baseSpec
    }
}

/** Reader text sizes in sp, index = settings step 0..5 (see docs/DESIGN.md). */
val ReaderTextSizes = listOf(16f, 19f, 22f, 26f, 30f, 34f)

/** Reader line-height multipliers, index = settings step 0..2 (see docs/DESIGN.md). */
val ReaderLineHeights = listOf(1.3f, 1.5f, 1.8f)
