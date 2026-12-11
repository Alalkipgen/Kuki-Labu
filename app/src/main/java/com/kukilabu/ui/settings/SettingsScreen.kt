package com.kukilabu.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kukilabu.app.R
import com.kukilabu.data.prefs.FontPreset
import com.kukilabu.data.prefs.ThemeChoice
import com.kukilabu.data.prefs.UserSettings
import com.kukilabu.di.AppContainer
import com.kukilabu.domain.AutoScrollMath
import com.kukilabu.ui.theme.ReaderTextSizes
import com.kukilabu.ui.theme.themePreviewColors
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val DefaultThemes = listOf(
    ThemeChoice.SYSTEM,
    ThemeChoice.LIGHT,
    ThemeChoice.DARK,
    ThemeChoice.SEPIA,
)

private val YouthThemes = listOf(
    ThemeChoice.MIDNIGHT_INDIGO,
    ThemeChoice.FOREST_SAGE,
    ThemeChoice.WARM_SUNSET,
    ThemeChoice.LOFI_LAVENDER,
    ThemeChoice.DYNAMIC,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(container: AppContainer, settings: UserSettings) {
    val scope = rememberCoroutineScope()
    val systemDark = isSystemInDarkTheme()
    val books by container.repository.books().collectAsStateWithLifecycle(initialValue = emptyList())
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Text(stringResource(R.string.settings_theme), style = MaterialTheme.typography.titleMedium)
        DefaultThemes.forEach { choice ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                RadioButton(
                    selected = settings.theme == choice,
                    onClick = { scope.launch { container.settingsStore.setTheme(choice) } },
                )
                Text(themeLabel(choice))
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(stringResource(R.string.settings_youth_themes), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            YouthThemes.forEach { choice ->
                val (bg, accent) = themePreviewColors(choice, systemDark)
                FilterChip(
                    selected = settings.theme == choice,
                    onClick = { scope.launch { container.settingsStore.setTheme(choice) } },
                    leadingIcon = {
                        Box(
                            Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(bg)
                                .border(2.dp, accent, CircleShape),
                        )
                    },
                    label = { Text(themeLabel(choice)) },
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.settings_font), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FontPreset.entries.forEach { preset ->
                FilterChip(
                    selected = settings.fontPreset == preset,
                    onClick = { scope.launch { container.settingsStore.setFontPreset(preset) } },
                    label = {
                        Text(
                            stringResource(
                                when (preset) {
                                    FontPreset.SANS -> R.string.font_sans
                                    FontPreset.SERIF -> R.string.font_serif
                                    FontPreset.SYSTEM_SANS -> R.string.font_system
                                }
                            )
                        )
                    },
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.settings_text_size, ReaderTextSizes[settings.readerTextStep].toInt()), style = MaterialTheme.typography.titleMedium)
        Slider(
            value = settings.readerTextStep.toFloat(),
            onValueChange = { scope.launch { container.settingsStore.setTextStep(it.roundToInt()) } },
            valueRange = 0f..5f,
            steps = 4,
        )
        Text(
            stringResource(R.string.settings_sample_line),
            fontSize = ReaderTextSizes[settings.readerTextStep].sp,
            lineHeight = (ReaderTextSizes[settings.readerTextStep] *
                com.kukilabu.ui.theme.ReaderLineHeights[settings.readerLineHeightStep]).sp,
        )
        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.settings_line_spacing, com.kukilabu.ui.theme.ReaderLineHeights[settings.readerLineHeightStep].toString()), style = MaterialTheme.typography.titleMedium)
        Slider(
            value = settings.readerLineHeightStep.toFloat(),
            onValueChange = { scope.launch { container.settingsStore.setLineHeightStep(it.roundToInt()) } },
            valueRange = 0f..2f,
            steps = 1,
        )
        Spacer(Modifier.height(16.dp))
        Text(
            stringResource(R.string.settings_autoscroll_duration, AutoScrollMath.formatDuration(settings.autoScrollDurationSec)),
            style = MaterialTheme.typography.titleMedium,
        )
        Slider(
            value = settings.autoScrollDurationSec.coerceIn(60, 360).toFloat(),
            onValueChange = { raw ->
                val snapped = (raw / 10f).roundToInt() * 10
                scope.launch { container.settingsStore.setAutoScrollDurationSec(snapped) }
            },
            valueRange = 60f..360f,
            steps = 29,
        )
        Text(stringResource(R.string.settings_autoscroll_delay), style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(4.dp))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AutoScrollMath.DELAY_OPTIONS_SEC.forEach { sec ->
                FilterChip(
                    selected = settings.autoScrollDelaySec == sec,
                    onClick = { scope.launch { container.settingsStore.setAutoScrollDelaySec(sec) } },
                    label = {
                        Text(
                            if (sec == 0) stringResource(R.string.settings_delay_none)
                            else stringResource(R.string.settings_delay_seconds, sec),
                        )
                    },
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.settings_keep_screen_on), Modifier.weight(1f))
            Switch(
                checked = settings.keepScreenOn,
                onCheckedChange = { scope.launch { container.settingsStore.setKeepScreenOn(it) } },
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.settings_show_solfa), Modifier.weight(1f))
            Switch(
                checked = settings.showSolfa,
                onCheckedChange = { scope.launch { container.settingsStore.setShowSolfa(it) } },
            )
        }
        Spacer(Modifier.height(24.dp))
        Text(stringResource(R.string.settings_about), style = MaterialTheme.typography.titleMedium)
        val context = LocalContext.current
        val versionName = remember {
            runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }
                .getOrNull() ?: "?"
        }
        Text(stringResource(R.string.settings_version, versionName, settings.importedDataVersion))
        container.importError?.let {
            Text(stringResource(R.string.settings_import_failed, it), color = MaterialTheme.colorScheme.error)
        }
        Text(stringResource(R.string.settings_rights_note))
        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.settings_credits), style = MaterialTheme.typography.titleMedium)
        books.forEach { book ->
            Spacer(Modifier.height(8.dp))
            Text(book.title, style = MaterialTheme.typography.bodyLarge)
            val rightsLabel = stringResource(
                when (book.rightsStatus) {
                    "public-domain" -> R.string.rights_public_domain
                    "permission" -> R.string.rights_permission
                    else -> R.string.rights_other
                }
            )
            Text(
                stringResource(R.string.credits_rights, rightsLabel),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            book.edition?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(
            stringResource(R.string.settings_font_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun themeLabel(choice: ThemeChoice): String = stringResource(
    when (choice) {
        ThemeChoice.SYSTEM -> R.string.theme_system
        ThemeChoice.LIGHT -> R.string.theme_light
        ThemeChoice.DARK -> R.string.theme_dark
        ThemeChoice.SEPIA -> R.string.theme_sepia
        ThemeChoice.MIDNIGHT_INDIGO -> R.string.theme_midnight_indigo
        ThemeChoice.FOREST_SAGE -> R.string.theme_forest_sage
        ThemeChoice.WARM_SUNSET -> R.string.theme_warm_sunset
        ThemeChoice.LOFI_LAVENDER -> R.string.theme_lofi_lavender
        ThemeChoice.DYNAMIC -> R.string.theme_dynamic
    }
)
