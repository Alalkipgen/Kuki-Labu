package com.kukilabu.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kukilabu.ui.theme.AmbientStyleBackdrop
import com.kukilabu.ui.theme.LocalAppStyle
import com.kukilabu.ui.theme.LocalHazeState
import com.kukilabu.ui.theme.OpenWindowAtPhoneDensity
import com.kukilabu.ui.theme.ProvideAppTextScale
import com.kukilabu.ui.theme.appTextScaleFade

/**
 * Every bottom sheet of the app: the style's own page — its canvas and
 * backdrop, as behind the screens — with the drag handle drawn on it, so
 * the theme's cards, chips and pills look the same on a sheet as on a
 * screen. The sheet is a window of its own: nothing of the screen shows
 * through, so glass inside it takes its frosted fill instead of a blur,
 * and App text size applies again inside it. The window is opened at the
 * phone's density, so changing App text size keeps it, and a new size
 * fades in with the sheet's height gliding to its new one (see
 * [appTextScaleFade]).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StyledBottomSheet(
    onDismissRequest: () -> Unit,
    sheetState: SheetState,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val style = LocalAppStyle.current
    // The same window whatever App text size is chosen: no flash as it changes.
    OpenWindowAtPhoneDensity {
        ModalBottomSheet(
            onDismissRequest = onDismissRequest,
            sheetState = sheetState,
            modifier = modifier,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = styleSheetColor(style),
            contentColor = MaterialTheme.colorScheme.onSurface,
            dragHandle = null,
        ) {
            Box(Modifier.appTextScaleFade(glide = true)) {
                AmbientStyleBackdrop(style, Modifier.matchParentSize())
                Column {
                    BottomSheetDefaults.DragHandle(Modifier.align(Alignment.CenterHorizontally))
                    CompositionLocalProvider(LocalHazeState provides null) {
                        ProvideAppTextScale {
                            Column(content = content)
                        }
                    }
                }
            }
        }
    }
}
