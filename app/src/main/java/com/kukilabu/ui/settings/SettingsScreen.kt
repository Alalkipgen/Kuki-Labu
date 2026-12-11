package com.kukilabu.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.kukilabu.app.R
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kukilabu.data.prefs.ThemeChoice
import com.kukilabu.data.prefs.UserSettings
import com.kukilabu.di.AppContainer
import com.kukilabu.ui.theme.ReaderTextSizes
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(container: AppContainer, settings: UserSettings) {
    val scope = rememberCoroutineScope()
    val books by container.repository.books().collectAsStateWithLifecycle(initialValue = emptyList())
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Text(stringResource(R.string.settings_theme), style = MaterialTheme.typography.titleMedium)
        ThemeChoice.entries.forEach { choice ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                RadioButton(
                    selected = settings.theme == choice,
                    onClick = { scope.launch { container.settingsStore.setTheme(choice) } },
                )
                Text(
                    stringResource(
                        when (choice) {
                            ThemeChoice.SYSTEM -> R.string.theme_system
                            ThemeChoice.LIGHT -> R.string.theme_light
                            ThemeChoice.DARK -> R.string.theme_dark
                            ThemeChoice.SEPIA -> R.string.theme_sepia
                        }
                    )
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
        // Per-book credits come from the book data itself (title,
        // rights status, edition/source note) — never hardcoded here,
        // so a new book credits itself correctly.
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
