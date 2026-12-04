package com.kukilabu

import android.content.Intent
import android.net.Uri
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Launcher shortcuts (res/xml/shortcuts.xml): the kukilabu:// deep
 * links land on the linked tab. Each test launches MainActivity
 * with the shortcut intent itself — the cold-start path a
 * shortcut tap takes when the app is not running — and the empty
 * compose rule only observes; the scenario owns the activity.
 * (Delivering the intent to an already-running activity instead
 * replaces its launch intent, after which ActivityScenario no
 * longer recognises the activity and teardown cannot destroy
 * it.) The app's startup import runs first, so the assertions
 * wait like the other UI tests do.
 */
@RunWith(AndroidJUnit4::class)
class ShortcutDeepLinkTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    @Test
    fun searchShortcutOpensTheSearchTab() {
        ActivityScenario.launch<MainActivity>(shortcutIntent("kukilabu://search")).use {
            composeRule.waitUntilExactlyOneExists(hasText("Number, title, or any lyric line"), 15_000)
        }
    }
}

@RunWith(AndroidJUnit4::class)
class ShortcutFavouritesDeepLinkTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    @Test
    fun favouritesShortcutOpensTheFavouritesTab() {
        ActivityScenario.launch<MainActivity>(shortcutIntent("kukilabu://favourites")).use {
            composeRule.waitUntilExactlyOneExists(hasText("No favourites yet. Tap the heart on any hymn."), 15_000)
        }
    }
}

/** The intent a launcher shortcut fires for [uri]. */
private fun shortcutIntent(uri: String): Intent =
    Intent(Intent.ACTION_VIEW, Uri.parse(uri))
        .setClassName("com.kukilabu.app", "com.kukilabu.MainActivity")
