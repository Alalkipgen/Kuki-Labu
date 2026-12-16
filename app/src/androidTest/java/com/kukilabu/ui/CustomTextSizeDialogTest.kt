package com.kukilabu.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kukilabu.data.prefs.ThemeChoice
import com.kukilabu.ui.settings.CustomTextSizeDialog
import com.kukilabu.ui.theme.KukiLabuTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Custom size opens with the current size selected, so the digits typed
 * replace it. With the cursor before "22", a first digit made three
 * digits and the field silently ignored it.
 */
@RunWith(AndroidJUnit4::class)
class CustomTextSizeDialogTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun typingReplacesTheCurrentSize() {
        var applied: Int? = null
        composeRule.setContent {
            KukiLabuTheme(choice = ThemeChoice.LIGHT, systemDark = false) {
                CustomTextSizeDialog(initial = 22, onApply = { applied = it }, onDismiss = {})
            }
        }
        val field = hasSetTextAction()
        composeRule.waitUntilExactlyOneExists(field, TIMEOUT_MS)
        composeRule.onNode(field).performTextInput("30")
        composeRule.waitUntilExactlyOneExists(field and hasText("30"), TIMEOUT_MS)

        composeRule.onNode(hasText(APPLY) and hasClickAction()).performClick()
        composeRule.waitUntil(TIMEOUT_MS) { applied != null }
        assertEquals(30, applied)
    }

    private companion object {
        const val TIMEOUT_MS = 15_000L
        const val APPLY = "Apply"
    }
}
