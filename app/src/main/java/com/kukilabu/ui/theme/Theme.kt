package com.kukilabu.ui.theme

import android.os.Build
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.kukilabu.app.R
import com.kukilabu.data.prefs.FontPreset
import com.kukilabu.data.prefs.ThemeChoice

// Design tokens (see docs/DESIGN.md & docs/PLAN.md §5.2).
// Default themes (Light, Dark, Sepia) keep WCAG AAA >= 7:1 contrast;
// Youth themes keep high-contrast readable body text while offering
// modern curated palettes.

private val NotoSansFontFamily = FontFamily(
    Font(R.font.noto_sans_regular, FontWeight.Normal),
    Font(R.font.noto_sans_bold, FontWeight.Bold),
)

private fun fontFamilyFor(preset: FontPreset): FontFamily = when (preset) {
    FontPreset.SANS -> NotoSansFontFamily
    FontPreset.SERIF -> FontFamily.Serif
    FontPreset.SYSTEM_SANS -> FontFamily.SansSerif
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

// ---- Default Elder-Ready Themes (WCAG AAA >= 7:1) ----

private val LightColors = lightColorScheme(
    primary = Color(0xFF315C2B),
    background = Color(0xFFFCFCF7),
    surface = Color(0xFFF3F2EA),
    onBackground = Color(0xFF1A1A1A),
    onSurface = Color(0xFF1A1A1A),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF9CC184),
    background = Color(0xFF000000), // true black for AMOLED
    surface = Color(0xFF121212),
    onBackground = Color(0xFFF2F2EC),
    onSurface = Color(0xFFF2F2EC),
)

private val SepiaColors = lightColorScheme(
    primary = Color(0xFF7A4A21),
    background = Color(0xFFF4ECD8),
    surface = Color(0xFFEBDFC6),
    onBackground = Color(0xFF3B2F2F),
    onSurface = Color(0xFF3B2F2F),
)

// ---- Youth Theme Studio Presets ----

private val MidnightIndigoColors = darkColorScheme(
    primary = Color(0xFF818CF8),
    secondary = Color(0xFFA5B4FC),
    background = Color(0xFF0F172A),
    surface = Color(0xFF1E293B),
    surfaceVariant = Color(0xFF334155),
    onBackground = Color(0xFFF1F5F9),
    onSurface = Color(0xFFF1F5F9),
    onSurfaceVariant = Color(0xFFCBD5E1),
)

private val ForestSageColors = darkColorScheme(
    primary = Color(0xFF6EE7B7),
    secondary = Color(0xFFA7F3D0),
    background = Color(0xFF111C18),
    surface = Color(0xFF1A2A24),
    surfaceVariant = Color(0xFF263B33),
    onBackground = Color(0xFFECFDF5),
    onSurface = Color(0xFFECFDF5),
    onSurfaceVariant = Color(0xFFA7F3D0),
)

private val WarmSunsetColors = lightColorScheme(
    primary = Color(0xFFC2410C),
    secondary = Color(0xFFEA580C),
    background = Color(0xFFFFF7ED),
    surface = Color(0xFFFFEDD5),
    surfaceVariant = Color(0xFFFED7AA),
    onBackground = Color(0xFF291810),
    onSurface = Color(0xFF291810),
    onSurfaceVariant = Color(0xFF6B3E26),
)

private val LofiLavenderColors = darkColorScheme(
    primary = Color(0xFFC4B5FD),
    secondary = Color(0xFFDDD6FE),
    background = Color(0xFF181622),
    surface = Color(0xFF242133),
    surfaceVariant = Color(0xFF332F47),
    onBackground = Color(0xFFF5F3FF),
    onSurface = Color(0xFFF5F3FF),
    onSurfaceVariant = Color(0xFFD8D0F5),
)

/** Preview swatch colours (background, primary) for the Settings Theme Studio. */
fun themePreviewColors(choice: ThemeChoice, systemDark: Boolean): Pair<Color, Color> = when (choice) {
    ThemeChoice.LIGHT -> LightColors.background to LightColors.primary
    ThemeChoice.DARK -> DarkColors.background to DarkColors.primary
    ThemeChoice.SEPIA -> SepiaColors.background to SepiaColors.primary
    ThemeChoice.MIDNIGHT_INDIGO -> MidnightIndigoColors.background to MidnightIndigoColors.primary
    ThemeChoice.FOREST_SAGE -> ForestSageColors.background to ForestSageColors.primary
    ThemeChoice.WARM_SUNSET -> WarmSunsetColors.background to WarmSunsetColors.primary
    ThemeChoice.LOFI_LAVENDER -> LofiLavenderColors.background to LofiLavenderColors.primary
    ThemeChoice.SYSTEM, ThemeChoice.DYNAMIC ->
        if (systemDark) DarkColors.background to DarkColors.primary else LightColors.background to LightColors.primary
}

@Composable
fun KukiLabuTheme(
    choice: ThemeChoice,
    systemDark: Boolean,
    fontPreset: FontPreset = FontPreset.SANS,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val colors: ColorScheme = when (choice) {
        ThemeChoice.LIGHT -> LightColors
        ThemeChoice.DARK -> DarkColors
        ThemeChoice.SEPIA -> SepiaColors
        ThemeChoice.MIDNIGHT_INDIGO -> MidnightIndigoColors
        ThemeChoice.FOREST_SAGE -> ForestSageColors
        ThemeChoice.WARM_SUNSET -> WarmSunsetColors
        ThemeChoice.LOFI_LAVENDER -> LofiLavenderColors
        ThemeChoice.DYNAMIC -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (systemDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        } else {
            if (systemDark) DarkColors else LightColors
        }
        ThemeChoice.SYSTEM -> if (systemDark) DarkColors else LightColors
    }
    val typography = remember(fontPreset) { typographyFor(fontFamilyFor(fontPreset)) }
    MaterialTheme(colorScheme = colors, typography = typography, content = content)
}

/** Reader text sizes in sp, index = settings step 0..5 (see docs/DESIGN.md). */
val ReaderTextSizes = listOf(16f, 19f, 22f, 26f, 30f, 34f)

/** Reader line-height multipliers, index = settings step 0..2 (see docs/DESIGN.md). */
val ReaderLineHeights = listOf(1.3f, 1.5f, 1.8f)
