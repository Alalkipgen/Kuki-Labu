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
        Text("Theme", style = MaterialTheme.typography.titleMedium)
        ThemeChoice.entries.forEach { choice ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                RadioButton(
                    selected = settings.theme == choice,
                    onClick = { scope.launch { container.settingsStore.setTheme(choice) } },
                )
                Text(choice.name.lowercase().replaceFirstChar { it.uppercase() })
            }
        }
        Spacer(Modifier.height(16.dp))
        Text("Reader text size: ${ReaderTextSizes[settings.readerTextStep].toInt()}sp", style = MaterialTheme.typography.titleMedium)
        Slider(
            value = settings.readerTextStep.toFloat(),
            onValueChange = { scope.launch { container.settingsStore.setTextStep(it.roundToInt()) } },
            valueRange = 0f..5f,
            steps = 4,
        )
        Text("Sample line at this size", fontSize = ReaderTextSizes[settings.readerTextStep].sp)
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Keep screen on while reading", Modifier.weight(1f))
            Switch(
                checked = settings.keepScreenOn,
                onCheckedChange = { scope.launch { container.settingsStore.setKeepScreenOn(it) } },
            )
        }
        Spacer(Modifier.height(24.dp))
        Text("About", style = MaterialTheme.typography.titleMedium)
        val context = LocalContext.current
        val versionName = remember {
            runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }
                .getOrNull() ?: "?"
        }
        Text("Kuki-Labu $versionName · Data version ${settings.importedDataVersion}")
        container.importError?.let {
            Text("Data import failed: $it", color = MaterialTheme.colorScheme.error)
        }
        Text("Free and offline. Hymn texts: see each book's rights status in the Library.")
    }
}
