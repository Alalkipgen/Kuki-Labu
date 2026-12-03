package com.kukilabu

import android.content.Intent
import android.net.Uri
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.test.ext.junit.rules.ActivityScenarioRule
import org.junit.Rule
import org.junit.Test

/**
 * Launcher shortcuts (res/xml/shortcuts.xml): the kukilabu:// deep
 * links land on the linked tab. The app's startup import runs
 * first, so the assertions wait like the other UI tests do.
 */
class ShortcutDeepLinkTest {

    @get:Rule
    val rule = AndroidComposeTestRule<ActivityScenarioRule<MainActivity>, MainActivity>(
        ActivityScenarioRule(
            Intent(Intent.ACTION_VIEW, Uri.parse("kukilabu://search"))
                .setClassName("com.kukilabu.app", "com.kukilabu.MainActivity"),
        ),
    )

    @Test
    fun searchShortcutOpensTheSearchTab() {
        rule.waitUntilExactlyOneExists(hasText("Number, title, or any lyric line"), 15_000)
    }
}

class ShortcutFavouritesDeepLinkTest {

    @get:Rule
    val rule = AndroidComposeTestRule<ActivityScenarioRule<MainActivity>, MainActivity>(
        ActivityScenarioRule(
            Intent(Intent.ACTION_VIEW, Uri.parse("kukilabu://favourites"))
                .setClassName("com.kukilabu.app", "com.kukilabu.MainActivity"),
        ),
    )

    @Test
    fun favouritesShortcutOpensTheFavouritesTab() {
        rule.waitUntilExactlyOneExists(hasText("No favourites yet. Tap the heart on any hymn."), 15_000)
    }
}
