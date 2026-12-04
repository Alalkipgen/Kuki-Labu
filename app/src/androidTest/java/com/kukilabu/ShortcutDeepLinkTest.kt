package com.kukilabu

import android.content.Intent
import android.net.Uri
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.rules.ActivityScenarioRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Launcher shortcuts (res/xml/shortcuts.xml): the kukilabu:// deep
 * links land on the linked tab. MainActivity is singleTop and
 * routes a deep link that arrives while it is running through
 * onNewIntent — the shortcut-tapped-with-the-app-open path — so
 * the tests launch the activity the usual way and then have the
 * activity itself open the shortcut intent, which singleTop
 * delivers straight back to it. The app's startup import runs
 * first, so the assertions wait like the other UI tests do.
 */
@RunWith(AndroidJUnit4::class)
class ShortcutDeepLinkTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun searchShortcutOpensTheSearchTab() {
        rule.deliverShortcut("kukilabu://search")
        rule.waitUntilExactlyOneExists(hasText("Number, title, or any lyric line"), 15_000)
    }
}

@RunWith(AndroidJUnit4::class)
class ShortcutFavouritesDeepLinkTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun favouritesShortcutOpensTheFavouritesTab() {
        rule.deliverShortcut("kukilabu://favourites")
        rule.waitUntilExactlyOneExists(hasText("No favourites yet. Tap the heart on any hymn."), 15_000)
    }
}

/**
 * Fire a launcher-shortcut intent from the running activity
 * itself: no new task, so the scenario still owns the only
 * instance and teardown can destroy it.
 */
private fun AndroidComposeTestRule<ActivityScenarioRule<MainActivity>, MainActivity>.deliverShortcut(uri: String) {
    activity.startActivity(
        Intent(Intent.ACTION_VIEW, Uri.parse(uri))
            .setClassName("com.kukilabu.app", "com.kukilabu.MainActivity"),
    )
}
