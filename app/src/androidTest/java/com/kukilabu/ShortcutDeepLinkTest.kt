package com.kukilabu

import android.content.Intent
import android.net.Uri
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Launcher shortcuts (res/xml/shortcuts.xml): the kukilabu:// deep
 * links land on the linked tab. The tests start MainActivity
 * normally, then deliver the shortcut intent to it — the warm
 * path a shortcut tap takes while the app is running (MainActivity
 * is singleTop, so it arrives in onNewIntent and AppNav routes
 * it). The app's startup import runs first, so the assertions
 * wait like the other UI tests do.
 *
 * Teardown needs one repair: delivering the intent replaces the
 * activity's launch intent, and ActivityScenario tracks its
 * activity by that intent — with it replaced, the scenario stops
 * recognising the activity and its close() can never see it
 * destroyed. Each test therefore hands the launch intent back
 * once the assertion has run.
 */
@RunWith(AndroidJUnit4::class)
class ShortcutDeepLinkTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun searchShortcutOpensTheSearchTab() {
        val launchIntent = rule.activity.intent
        rule.activity.startActivity(shortcutIntent("kukilabu://search"))
        try {
            rule.waitUntilExactlyOneExists(hasText("Number, title or lyric line"), 15_000)
        } finally {
            rule.activity.setIntent(launchIntent)
        }
    }
}

@RunWith(AndroidJUnit4::class)
class ShortcutFavouritesDeepLinkTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun favouritesShortcutOpensTheFavouritesTab() {
        val launchIntent = rule.activity.intent
        rule.activity.startActivity(shortcutIntent("kukilabu://favourites"))
        try {
            // The Saved tab opens on Favourites (a fresh install has none).
            rule.waitUntilExactlyOneExists(hasText("No favourites yet"), 15_000)
        } finally {
            rule.activity.setIntent(launchIntent)
        }
    }
}

/** The intent a launcher shortcut fires for [uri]. */
private fun shortcutIntent(uri: String): Intent =
    Intent(Intent.ACTION_VIEW, Uri.parse(uri))
        // The package differs per build type (debug has the .dev suffix).
        .setClassName(
            InstrumentationRegistry.getInstrumentation().targetContext.packageName,
            "com.kukilabu.MainActivity",
        )
