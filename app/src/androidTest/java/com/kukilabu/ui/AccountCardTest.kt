package com.kukilabu.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kukilabu.data.prefs.ThemeChoice
import com.kukilabu.data.sync.SyncAccount
import com.kukilabu.ui.settings.AccountStatus
import com.kukilabu.ui.settings.AccountStatus.Line
import com.kukilabu.ui.settings.SwitchAccountDialog
import com.kukilabu.ui.settings.SyncRowContent
import com.kukilabu.ui.settings.SyncSheetContent
import com.kukilabu.ui.theme.KukiLabuTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Settings' Sync with Google row and sheet, from the status alone, and the switch-account question. */
@RunWith(AndroidJUnit4::class)
class AccountCardTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val account = SyncAccount("perm-1", "lal@example.com", "Lal Thang")
    private val tapped = mutableListOf<String>()

    private fun show(status: AccountStatus, now: Long = NOW) {
        composeRule.setContent {
            KukiLabuTheme(choice = ThemeChoice.LIGHT, systemDark = false) {
                SyncSheetContent(
                    status = status,
                    now = now,
                    busy = false,
                    onSignIn = { tapped += "sign in" },
                    onSyncNow = { tapped += "sync now" },
                    onSignOut = { tapped += "sign out" },
                    onDeleteCloud = { tapped += "delete" },
                )
            }
        }
    }

    @Test
    fun signedOutOffersSignInWithGoogle() {
        show(AccountStatus.SignedOut(deletedElsewhere = true))
        composeRule.onNodeWithText("Sync with Google Drive").assertExists()
        composeRule.onNodeWithText("deleted on another phone", substring = true).assertExists()
        composeRule.onNodeWithText("Sign in with Google").performClick()
        assertEquals(listOf("sign in"), tapped)
    }

    @Test
    fun withoutPlayServicesThereIsNoSignIn() {
        show(AccountStatus.NoPlayServices)
        composeRule.onNodeWithText("Google Play services", substring = true).assertExists()
        composeRule.onNodeWithText("Sign in with Google").assertDoesNotExist()
    }

    @Test
    fun signedInShowsTheAccountWhenItLastSyncedAndSyncNow() {
        show(AccountStatus.SignedIn(account, Line.SYNCED, lastSyncAt = NOW - 20_000))
        composeRule.onNodeWithText("Lal Thang").assertExists()
        composeRule.onNodeWithText("lal@example.com").assertExists()
        composeRule.onNodeWithText("Synced just now").assertExists()
        composeRule.onNodeWithText("Sync now").performClick()
        assertEquals(listOf("sync now"), tapped)
    }

    @Test
    fun signOutAndDeleteTheCloudBackupAreButtonsInTheSheet() {
        show(AccountStatus.SignedIn(account, Line.NOT_YET, lastSyncAt = null))
        composeRule.onNodeWithText("Not synced yet").assertExists()
        composeRule.onNodeWithText("Favourites · Setlists · Chords").assertExists()
        composeRule.onNodeWithText("Sign out").performClick()
        composeRule.onNodeWithText("Delete cloud backup").performClick()
        assertEquals(listOf("sign out", "delete"), tapped)
    }

    @Test
    fun theRowIsOneLineWithABadgeOnceSignedIn() {
        var status by mutableStateOf<AccountStatus>(AccountStatus.SignedOut(deletedElsewhere = false))
        composeRule.setContent {
            KukiLabuTheme(choice = ThemeChoice.LIGHT, systemDark = false) {
                SyncRowContent(status = status, now = NOW, onClick = { tapped += "open" })
            }
        }
        composeRule.onNodeWithText("Sync with Google").performClick()
        assertEquals(listOf("open"), tapped)
        composeRule.onNodeWithText("Sign in with Google").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Synced just now").assertDoesNotExist()

        status = AccountStatus.SignedIn(account, Line.SYNCED, lastSyncAt = NOW - 20_000)
        composeRule.onNodeWithText("Sync with Google").assertExists()
        composeRule.onNodeWithText("Lal Thang").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Synced just now", useUnmergedTree = true).assertExists()
    }

    @Test
    fun reconnectReplacesSyncNowAndSyncingDisablesIt() {
        var status by mutableStateOf<AccountStatus>(AccountStatus.SignedIn(account, Line.RECONNECT, NOW))
        composeRule.setContent {
            KukiLabuTheme(choice = ThemeChoice.LIGHT, systemDark = false) {
                SyncSheetContent(status, NOW, false, { tapped += "sign in" }, { tapped += "sync now" }, {}, {})
            }
        }
        composeRule.onNodeWithText("Reconnect Google to keep syncing").assertExists()
        composeRule.onNodeWithText("Sync now").assertDoesNotExist()
        composeRule.onNode(hasText("Reconnect") and hasClickAction()).performClick()
        assertEquals(listOf("sign in"), tapped)

        status = AccountStatus.SignedIn(account, Line.SYNCING, NOW)
        composeRule.onNodeWithText("Syncing…").assertExists()
        composeRule.onNode(hasText("Sync now") and hasClickAction()).assertIsNotEnabled()
    }

    @Test
    fun switchingAccountAsksMergeFirstOrReplace() {
        val chosen = mutableListOf<Boolean>()
        composeRule.setContent {
            KukiLabuTheme(choice = ThemeChoice.LIGHT, systemDark = false) {
                SwitchAccountDialog(email = "b@example.com", onChoose = { chosen += it }, onDismiss = {})
            }
        }
        composeRule.onNodeWithText("Use b@example.com on this phone?").assertExists()
        composeRule.onNodeWithText("Continue").performClick()
        composeRule.onNodeWithText("Replace").performClick()
        composeRule.onNodeWithText("Continue").performClick()
        assertEquals(listOf(false, true), chosen)
    }

    private companion object {
        const val NOW = 1_800_000_000_000L
    }
}
