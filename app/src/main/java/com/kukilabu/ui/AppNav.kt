package com.kukilabu.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.navDeepLink
import com.kukilabu.app.R
import com.kukilabu.data.prefs.UserSettings
import com.kukilabu.di.AppContainer
import com.kukilabu.ui.favourites.FavouritesScreen
import com.kukilabu.ui.library.LibraryScreen
import com.kukilabu.ui.reader.ReaderScreen
import com.kukilabu.ui.search.SearchScreen
import com.kukilabu.ui.setlists.SetlistDetailScreen
import com.kukilabu.ui.setlists.SetlistsScreen
import com.kukilabu.ui.settings.SettingsScreen
import com.kukilabu.ui.theme.LocalAppStyle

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

private data class Tab(val route: String, @StringRes val label: Int, val icon: ImageVector)

@Composable
fun AppNav(
    container: AppContainer,
    settings: UserSettings,
    deepLinkIntent: android.content.Intent? = null,
    onDeepLinkConsumed: () -> Unit = {},
) {
    val nav = rememberNavController()
    LaunchedEffect(deepLinkIntent) {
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
    val style = LocalAppStyle.current

    Scaffold(
        containerColor = style.canvasBg,
        bottomBar = {
            if (showTabs) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(26.dp),
                        color = style.navBg,
                        border = BorderStroke(style.cardBorderWidth, style.navBorder),
                        shadowElevation = 6.dp,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            tabs.forEach { tab ->
                                val selected = currentRoute == tab.route
                                val labelText = stringResource(tab.label)
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(if (selected) style.navActiveBg else androidx.compose.ui.graphics.Color.Transparent)
                                        .clickable(role = Role.Tab) {
                                            nav.navigate(tab.route) {
                                                popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        }
                                        .padding(vertical = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Box(contentAlignment = Alignment.TopEnd) {
                                        Icon(
                                            imageVector = tab.icon,
                                            contentDescription = labelText,
                                            tint = if (selected) style.navActiveTint else style.navInactiveTint,
                                            modifier = Modifier.size(20.dp),
                                        )
                                        if (selected && style.accentDot != null) {
                                            Box(
                                                modifier = Modifier
                                                    .size(5.dp)
                                                    .clip(CircleShape)
                                                    .background(style.accentDot),
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = labelText,
                                        fontSize = 11.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (selected) style.navActiveTint else style.navInactiveTint,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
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
