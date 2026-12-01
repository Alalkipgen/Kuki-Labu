package com.kukilabu.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
    Column(Modifier.fillMaxSize().padding(16.dp)) {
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
        Text(stringResource(R.string.settings_sample_line), fontSize = ReaderTextSizes[settings.readerTextStep].sp)
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.settings_keep_screen_on), Modifier.weight(1f))
            Switch(
                checked = settings.keepScreenOn,
                onCheckedChange = { scope.launch { container.settingsStore.setKeepScreenOn(it) } },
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
    }
}
