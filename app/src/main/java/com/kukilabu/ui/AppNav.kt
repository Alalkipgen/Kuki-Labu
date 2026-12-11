package com.kukilabu.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.kukilabu.app.R
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.navDeepLink
import com.kukilabu.data.prefs.UserSettings
import com.kukilabu.di.AppContainer
import com.kukilabu.ui.favourites.FavouritesScreen
import com.kukilabu.ui.library.LibraryScreen
import com.kukilabu.ui.reader.ReaderScreen
import com.kukilabu.ui.search.SearchScreen
import com.kukilabu.ui.setlists.SetlistDetailScreen
import com.kukilabu.ui.setlists.SetlistsScreen
import com.kukilabu.ui.settings.SettingsScreen

object Routes {
    const val LIBRARY = "library"
    const val SEARCH = "search"
    const val FAVOURITES = "favourites"
    const val SETTINGS = "settings"
    const val SETLISTS = "setlists"
    const val SETLIST = "setlist/{setlistId}"
    fun setlist(setlistId: Long) = "setlist/$setlistId"
    const val READER = "reader/{bookId}/{number}?setlistId={setlistId}"
    fun reader(bookId: String, number: Int, setlistId: Long? = null) =
        if (setlistId != null) "reader/$bookId/$number?setlistId=$setlistId" else "reader/$bookId/$number"
}

private data class Tab(val route: String, @StringRes val label: Int, val icon: androidx.compose.ui.graphics.vector.ImageVector)

@Composable
fun AppNav(
    container: AppContainer,
    settings: UserSettings,
    deepLinkIntent: android.content.Intent? = null,
    onDeepLinkConsumed: () -> Unit = {},
) {
    val nav = rememberNavController()
    // Launcher-shortcut deep links: MainActivity hands them over
    // as state — from onNewIntent while the app runs (singleTop),
    // or from the cold-start intent, which it clears so the
    // NavHost cannot route it twice. Consumed once, here.
    androidx.compose.runtime.LaunchedEffect(deepLinkIntent) {
        val link = deepLinkIntent ?: return@LaunchedEffect
        if (nav.handleDeepLink(link)) onDeepLinkConsumed()
    }
    val tabs = listOf(
        Tab(Routes.LIBRARY, R.string.tab_library, Icons.Filled.LibraryMusic),
        Tab(Routes.SEARCH, R.string.tab_search, Icons.Filled.Search),
        Tab(Routes.FAVOURITES, R.string.tab_favourites, Icons.Filled.Favorite),
        Tab(Routes.SETTINGS, R.string.tab_settings, Icons.Filled.Settings),
    )
    val entry by nav.currentBackStackEntryAsState()
    val currentRoute = entry?.destination?.route
    val showTabs = currentRoute in tabs.map { it.route }

    Scaffold(
        bottomBar = {
            if (showTabs) {
                NavigationBar {
                    tabs.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = {
                                nav.navigate(tab.route) {
                                    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = stringResource(tab.label)) },
                            label = { Text(stringResource(tab.label)) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(navController = nav, startDestination = Routes.LIBRARY, modifier = Modifier.padding(padding)) {
            composable(Routes.LIBRARY) {
                LibraryScreen(
                    container,
                    onOpenHymn = { b, n -> nav.navigate(Routes.reader(b, n)) },
                    onOpenSetlists = { nav.navigate(Routes.SETLISTS) },
                )
            }
            composable(Routes.SETLISTS) {
                SetlistsScreen(
                    container,
                    onBack = { nav.popBackStack() },
                    onOpenSetlist = { id -> nav.navigate(Routes.setlist(id)) },
                )
            }
            composable(
                Routes.SETLIST,
                arguments = listOf(navArgument("setlistId") { type = NavType.LongType }),
            ) { backStack ->
                val setlistId = backStack.arguments?.getLong("setlistId") ?: return@composable
                SetlistDetailScreen(
                    container,
                    setlistId,
                    onBack = { nav.popBackStack() },
                    onPlayEntry = { b, n -> nav.navigate(Routes.reader(b, n, setlistId)) },
                )
            }
            composable(
                Routes.SEARCH,
                deepLinks = listOf(navDeepLink { uriPattern = "kukilabu://search" }),
            ) {
                SearchScreen(container, onOpenHymn = { b, n -> nav.navigate(Routes.reader(b, n)) })
            }
            composable(
                Routes.FAVOURITES,
                deepLinks = listOf(navDeepLink { uriPattern = "kukilabu://favourites" }),
            ) {
                FavouritesScreen(container, onOpenHymn = { b, n -> nav.navigate(Routes.reader(b, n)) })
            }
            composable(Routes.SETTINGS) {
                SettingsScreen(container, settings)
            }
            composable(
                Routes.READER,
                arguments = listOf(
                    navArgument("bookId") { type = NavType.StringType },
                    navArgument("number") { type = NavType.IntType },
                    navArgument("setlistId") { type = NavType.LongType; defaultValue = -1L },
                ),
            ) { backStack ->
                val bookId = backStack.arguments?.getString("bookId") ?: return@composable
                val number = backStack.arguments?.getInt("number") ?: return@composable
                val setlistId = backStack.arguments?.getLong("setlistId") ?: -1L
                ReaderScreen(
                    container,
                    settings,
                    bookId,
                    number,
                    setlistId = setlistId,
                    onBack = { nav.popBackStack() },
                    onOpenHymn = { b, n ->
                        nav.navigate(Routes.reader(b, n, setlistId.takeIf { it > 0 })) {
                            popUpTo(Routes.READER) { inclusive = true }
                        }
                    },
                )
            }
        }
    }
}
