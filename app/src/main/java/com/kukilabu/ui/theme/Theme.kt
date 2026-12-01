package com.kukilabu.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.kukilabu.R
import com.kukilabu.data.prefs.ThemeChoice

// Design tokens (see docs/DESIGN.md). Reader body contrast >= 7:1 in
// every theme; the reader uses onBackground on background directly.

// Bundled font (see docs/DECISIONS.md): the same letterforms on every
// device instead of each vendor's system font. Noto Sans, OFL-licensed.
private val AppFontFamily = FontFamily(
    Font(R.font.noto_sans_regular, FontWeight.Normal),
    Font(R.font.noto_sans_bold, FontWeight.Bold),
)

private val AppTypography = Typography(defaultFontFamily = AppFontFamily)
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

@Composable
fun KukiLabuTheme(choice: ThemeChoice, systemDark: Boolean, content: @Composable () -> Unit) {
    val colors = when (choice) {
        ThemeChoice.LIGHT -> LightColors
        ThemeChoice.DARK -> DarkColors
        ThemeChoice.SEPIA -> SepiaColors
        ThemeChoice.SYSTEM -> if (systemDark) DarkColors else LightColors
    }
    MaterialTheme(colorScheme = colors, typography = AppTypography, content = content)
}

/** Reader text sizes in sp, index = settings step 0..5 (see docs/DESIGN.md). */
val ReaderTextSizes = listOf(16f, 19f, 22f, 26f, 30f, 34f)
