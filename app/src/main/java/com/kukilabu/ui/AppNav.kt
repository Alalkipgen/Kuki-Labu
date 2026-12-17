package com.kukilabu.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.ui.unit.em
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.kukilabu.ui.components.LocalDockInset
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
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
import com.kukilabu.domain.DockStyleOverride
import com.kukilabu.ui.favourites.FavouritesScreen
import com.kukilabu.ui.library.LibraryScreen
import com.kukilabu.ui.reader.ReaderScreen
import com.kukilabu.ui.search.SearchScreen
import com.kukilabu.ui.settings.SettingsScreen
import com.kukilabu.ui.settings.StyleCustomizerScreen
import com.kukilabu.ui.settings.UiStyleStudioScreen
import com.kukilabu.ui.theme.AmbientStyleBackdrop
import com.kukilabu.ui.theme.AppStyleSpec
import com.kukilabu.ui.theme.AppType
import com.kukilabu.ui.theme.DockKind
import com.kukilabu.ui.theme.LocalAppIcons
import com.kukilabu.ui.theme.LocalAppStyle
import com.kukilabu.ui.theme.LocalHazeState
import com.kukilabu.ui.theme.LocalUiVariants
import com.kukilabu.ui.theme.StyleMetrics
import com.kukilabu.ui.theme.SurfaceKind
import com.kukilabu.ui.theme.bentoActiveTab
import com.kukilabu.ui.theme.applyGlassOrStyleSurface
import com.kukilabu.ui.theme.glassPillDock
import com.kukilabu.ui.theme.shapes
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.navigation.NavBackStackEntry
import com.kukilabu.ui.components.rememberReduceMotion

object Routes {
    const val LIBRARY = "library"
    const val SEARCH = "search"
    const val FAVOURITES = "favourites"
    const val SETTINGS = "settings"
    const val UI_STYLE_STUDIO = "settings/ui-style-studio"
    const val STYLE_CUSTOMIZER = "settings/style-customizer"
    const val READER = "reader/{bookId}/{number}?setlistId={setlistId}"
    fun reader(bookId: String, number: Int, setlistId: Long? = null) =
        if (setlistId != null) "reader/$bookId/$number?setlistId=$setlistId" else "reader/$bookId/$number"
}

/** A bottom tab; [selectedIcon] (filled, in packs that have one) shows while it is the current tab. */
internal data class Tab(
    val route: String,
    @StringRes val label: Int,
    val icon: ImageVector,
    val selectedIcon: ImageVector = icon,
)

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
    val icons = LocalAppIcons.current
    val tabs = listOf(
        Tab(Routes.LIBRARY, R.string.tab_library, icons.library, icons.librarySelected),
        Tab(Routes.SEARCH, R.string.tab_search, icons.search, icons.searchSelected),
        Tab(Routes.FAVOURITES, R.string.tab_saved, icons.saved, icons.savedSelected),
        Tab(Routes.SETTINGS, R.string.tab_settings, icons.settings, icons.settingsSelected),
    )
    val entry by nav.currentBackStackEntryAsState()
    val currentRoute = entry?.destination?.route
    val showTabs = currentRoute in tabs.map { it.route }
    // Switching tabs keeps each tab's own state (scroll, segment) for when it comes back.
    val lastTabTap = remember { LastTabTap() }
    val selectTab: (String) -> Unit = { route ->
        lastTabTap.fromTo = currentRoute to route
        nav.navigate(route) {
            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }
    // About › See book: the Library tab opens on that book.
    var requestedBook by remember { mutableStateOf<String?>(null) }
    val style = LocalAppStyle.current
    val backdropHazeState = rememberHazeState()

    Box(modifier = Modifier.fillMaxSize()) {
        // Full-screen per-style ambient backdrop (mesh orbs, aurora, gradient wash, dot-matrix)
        AmbientStyleBackdrop(
            style = style,
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(backdropHazeState),
        )

        CompositionLocalProvider(LocalHazeState provides backdropHazeState) {
            Scaffold(
                containerColor = Color.Transparent,
                bottomBar = {
                    if (showTabs) {
                        StyledBottomDock(
                            style = style,
                            hazeState = backdropHazeState,
                            tabs = tabs,
                            currentRoute = currentRoute,
                            onSelectTab = selectTab,
                        )
                    }
                },
            ) { padding ->
                // Tab screens run under the floating dock (D-52): their lists
                // end with LocalDockInset of room and fade out beneath it.
                val layoutDirection = LocalLayoutDirection.current
                val dockInset = if (showTabs) padding.calculateBottomPadding() else 0.dp
                // Each screen keeps clear of the status bar itself, so the
                // lyrics page can run under it (and under the navigation bar)
                // without the other screens moving as it opens or closes.
                val statusBar = padding.calculateTopPadding()
                val navBar = padding.calculateBottomPadding()
                CompositionLocalProvider(LocalDockInset provides dockInset) {
                    val motion = rememberNavTransitions()
                    val moveOf: (NavBackStackEntry, NavBackStackEntry, Boolean) -> NavMove = { from, to, pop ->
                        NavMotion.move(from.destination.route, to.destination.route, pop, lastTabTap.fromTo)
                    }
                    NavHost(
                        navController = nav,
                        startDestination = Routes.LIBRARY,
                        modifier = Modifier.padding(
                            start = padding.calculateStartPadding(layoutDirection),
                            end = padding.calculateEndPadding(layoutDirection),
                        ),
                        enterTransition = { motion.enter(moveOf(initialState, targetState, false)) },
                        exitTransition = { motion.exit(moveOf(initialState, targetState, false)) },
                        popEnterTransition = { motion.enter(moveOf(initialState, targetState, true)) },
                        popExitTransition = { motion.exit(moveOf(initialState, targetState, true)) },
                        // The Back gesture drags the same slide along with the finger.
                        predictivePopEnterTransition = { motion.enter(NavMove.BACK) },
                        predictivePopExitTransition = { motion.exit(NavMove.BACK) },
                    ) {
                        composable(Routes.LIBRARY) {
                            val whenResumed = rememberWhenResumed()
                            ClearOfBars(top = statusBar) {
                                LibraryScreen(
                                    container,
                                    onOpenHymn = { b, n -> whenResumed { nav.navigate(Routes.reader(b, n)) } },
                                    requestedBookId = requestedBook,
                                    onBookRequestHandled = { requestedBook = null },
                                )
                            }
                        }
                        composable(
                            Routes.SEARCH,
                            deepLinks = listOf(navDeepLink { uriPattern = "kukilabu://search" }),
                        ) {
                            val whenResumed = rememberWhenResumed()
                            ClearOfBars(top = statusBar) {
                                SearchScreen(container, onOpenHymn = { b, n -> whenResumed { nav.navigate(Routes.reader(b, n)) } })
                            }
                        }
                        composable(
                            Routes.FAVOURITES,
                            deepLinks = listOf(navDeepLink { uriPattern = "kukilabu://favourites" }),
                        ) {
                            // The Saved tab: Favourites · Setlists · History; an open
                            // setlist shows inside it (see docs/DECISIONS.md).
                            val whenResumed = rememberWhenResumed()
                            ClearOfBars(top = statusBar) {
                                FavouritesScreen(
                                    container,
                                    onOpenHymn = { b, n -> whenResumed { nav.navigate(Routes.reader(b, n)) } },
                                    onPlaySetlist = { b, n, id -> whenResumed { nav.navigate(Routes.reader(b, n, id)) } },
                                    onBrowseLibrary = { selectTab(Routes.LIBRARY) },
                                )
                            }
                        }
                        composable(Routes.SETTINGS) {
                            ClearOfBars(top = statusBar) {
                                SettingsScreen(
                                    container = container,
                                    settings = settings,
                                    onOpenTheme = { nav.navigate(Routes.UI_STYLE_STUDIO) },
                                    onOpenBook = { bookId ->
                                        requestedBook = bookId
                                        selectTab(Routes.LIBRARY)
                                    },
                                    onOpenCustomizer = { nav.navigate(Routes.STYLE_CUSTOMIZER) },
                                )
                            }
                        }
                        composable(Routes.UI_STYLE_STUDIO) {
                            val whenResumed = rememberWhenResumed()
                            // Theme: the style grid alone; Customize is a Settings row (see docs/DECISIONS.md).
                            ClearOfBars(top = statusBar, bottom = navBar) {
                                UiStyleStudioScreen(
                                    container = container,
                                    settings = settings,
                                    onBack = { whenResumed { nav.popBackStack() } },
                                )
                            }
                        }
                        composable(Routes.STYLE_CUSTOMIZER) {
                            val whenResumed = rememberWhenResumed()
                            ClearOfBars(top = statusBar, bottom = navBar) {
                                StyleCustomizerScreen(
                                    container = container,
                                    settings = settings,
                                    onBack = { whenResumed { nav.popBackStack() } },
                                )
                            }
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
                            val whenResumed = rememberWhenResumed()
                            // Edge to edge: the lyrics page pads its own bars.
                            ReaderScreen(
                                container,
                                settings,
                                bookId,
                                number,
                                setlistId = setlistId,
                                onBack = { whenResumed { nav.popBackStack() } },
                                onOpenHymn = { b, n ->
                                    nav.navigate(Routes.reader(b, n, setlistId.takeIf { it > 0 })) {
                                        popUpTo(Routes.READER) { inclusive = true }
                                    }
                                },
                                onJumpToHymn = { b, n ->
                                    nav.navigate(Routes.reader(b, n)) {
                                        popUpTo(Routes.READER) { inclusive = true }
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Runs a navigation only while this destination is resumed. During the
 * slide to another screen it no longer is, so a second tap is dropped: a
 * quick double tap on a hymn opened it twice, and a double tap on ← popped
 * the start screen too and left a blank window.
 */
@Composable
private fun rememberWhenResumed(): (() -> Unit) -> Unit {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    return remember(lifecycle) {
        { action -> if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) action() }
    }
}

/** The floating tab dock; UI tests lift rows clear of it (D-52). */
const val TAB_DOCK_TEST_TAG = "tab_dock"

/** Each tab's icon in the dock; UI tests check chosen and other icons sit level. */
const val DOCK_ICON_TEST_TAG = "dock_icon"

@Composable
internal fun StyledBottomDock(
    style: AppStyleSpec,
    hazeState: HazeState,
    tabs: List<Tab>,
    currentRoute: String?,
    onSelectTab: (String) -> Unit,
) {
    if (style.dockKind == DockKind.FLAT_EDITORIAL) {
        // Full-width editorial bar with a top hairline; its tabs sit where
        // the floating dock puts them, at the same height above the bar.
        Column(
            modifier = Modifier
                .testTag(TAB_DOCK_TEST_TAG)
                .fillMaxWidth()
                .background(style.navBg)
                .navigationBarsPadding(),
        ) {
            HorizontalDivider(thickness = StyleMetrics.flatDockHairline, color = style.navBorder)
            DockTabRow(
                style,
                tabs,
                currentRoute,
                onSelectTab,
                Modifier.padding(
                    start = StyleMetrics.flatDockHorizontal,
                    end = StyleMetrics.flatDockHorizontal,
                    top = StyleMetrics.flatDockTop,
                    bottom = StyleMetrics.flatDockBottom,
                ),
            )
        }
        return
    }

    val dockOverride = LocalUiVariants.current.dockStyle
    // Dock material is independent of the card architecture.
    val dockSurface = when (dockOverride) {
        DockStyleOverride.GLASS_PILL -> style.glassPillDock()
        DockStyleOverride.STANDARD_PILL -> style.copy(surfaceKind = SurfaceKind.STANDARD)
        else -> style
    }
    val dockShadow = if (dockOverride == null || dockOverride == DockStyleOverride.ICON_ONLY) style.brutalShadow else null

    val dockShape = style.shapes.dock()
    val dockRadius = style.shapes.dockRadius()

    Box(
        modifier = Modifier
            .testTag(TAB_DOCK_TEST_TAG)
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = StyleMetrics.dockSideMargin, vertical = StyleMetrics.dockVerticalMargin),
    ) {
        if (dockShadow != null) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = 3.5.dp, y = 3.5.dp)
                    .clip(dockShape)
                    .background(dockShadow),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .applyGlassOrStyleSurface(
                    style = dockSurface,
                    shape = dockShape,
                    hazeState = hazeState,
                    fillColor = style.navBg,
                    borderWidth = style.cardBorderWidth,
                    borderColor = style.navBorder,
                    cornerRadiusForClay = dockRadius,
                ),
        ) {
            DockTabRow(
                style,
                tabs,
                currentRoute,
                onSelectTab,
                Modifier.padding(horizontal = StyleMetrics.dockInnerHorizontal, vertical = StyleMetrics.dockInnerVertical),
            )
        }
    }
}

@Composable
private fun DockTabRow(
    style: AppStyleSpec,
    tabs: List<Tab>,
    currentRoute: String?,
    onSelectTab: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val variants = LocalUiVariants.current
    val iconOnly = variants.dockStyle == DockStyleOverride.ICON_ONLY
    val customAccent = variants.accentColor != null
    val activeItemShape = style.shapes.dockItem()

    Row(
        modifier = modifier
            .fillMaxWidth()
            .selectableGroup(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        tabs.forEach { tab ->
            val selected = currentRoute == tab.route
            val labelText = stringResource(tab.label)
            val activeBgMod = when {
                !selected -> Modifier
                // Starts from the deeper navActiveTint, not heroStart, so the
                // white label keeps 4.5:1 across the gradient (D-57). With a
                // custom accent, or an accent a card style had to shade, the
                // gradient stays inside that accent.
                style.surfaceKind == SurfaceKind.BENTO -> Modifier.background(
                    Brush.horizontalGradient(bentoActiveTab(style, customAccent).first),
                )
                style.dockKind == DockKind.BRUTAL_BOX -> Modifier
                    .background(style.navActiveBg)
                    .border(1.5.dp, style.cardBorder, activeItemShape)
                else -> Modifier.background(style.navActiveBg)
            }
            val activeTint = when {
                selected && style.surfaceKind == SurfaceKind.BENTO -> bentoActiveTab(style, customAccent).second
                selected -> style.navActiveTint
                else -> style.navInactiveTint
            }

            // The slim indicator and the underline are drawn over the item's
            // padding: they take no room, so a chosen tab's icon and label
            // stay level with the others.
            val markMod = when {
                !selected -> Modifier
                style.dockKind == DockKind.LINEAR_SLIM -> Modifier.drawBehind {
                    val w = StyleMetrics.dockIndicatorWidth.toPx()
                    val h = StyleMetrics.dockMarkThickness.toPx()
                    drawRoundRect(
                        color = style.navActiveTint,
                        topLeft = Offset((size.width - w) / 2f, StyleMetrics.dockIndicatorTop.toPx()),
                        size = Size(w, h),
                        cornerRadius = CornerRadius(h / 2f),
                    )
                }
                style.dockKind == DockKind.CYBER_CHAMFER -> Modifier.drawBehind {
                    val w = StyleMetrics.dockUnderlineWidth.toPx()
                    val h = StyleMetrics.dockMarkThickness.toPx()
                    drawRect(
                        color = style.navActiveTint,
                        topLeft = Offset((size.width - w) / 2f, size.height - StyleMetrics.dockUnderlineBottom.toPx() - h),
                        size = Size(w, h),
                    )
                }
                else -> Modifier
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(activeItemShape)
                    .then(activeBgMod)
                    .then(markMod)
                    .selectable(selected = selected, role = Role.Tab) { onSelectTab(tab.route) }
                    // A full 48 dp target, labelled or icon-only.
                    .heightIn(min = StyleMetrics.dockItemMinHeight)
                    .padding(vertical = if (iconOnly) StyleMetrics.dockItemVerticalIconOnly else StyleMetrics.dockItemVertical),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Box(contentAlignment = Alignment.TopEnd) {
                    Icon(
                        imageVector = if (selected) tab.selectedIcon else tab.icon,
                        // The label below names the tab; the icon names it only when alone.
                        contentDescription = if (iconOnly) labelText else null,
                        tint = activeTint,
                        modifier = Modifier
                            .testTag(DOCK_ICON_TEST_TAG)
                            .size(if (iconOnly) StyleMetrics.dockIconIconOnly else StyleMetrics.dockIcon),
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
                if (!iconOnly) {
                    Spacer(Modifier.height(StyleMetrics.dockIconLabelGap))
                    Text(
                        text = labelText,
                        style = navLabelStyle(),
                        color = activeTint,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/** The bottom bar's labels grow with the font size only until their letters are this tall, so they still fit at 200 %. */
internal val NavLabelMaxSize = 20.dp

/**
 * A bottom bar label: the small label role, Medium whether chosen or
 * not so nothing shifts, at most [NavLabelMaxSize] at a large font size.
 */
@Composable
internal fun navLabelStyle(): TextStyle {
    val role = AppType.smallLabel
    val size = with(LocalDensity.current) {
        if (role.fontSize.toDp() <= NavLabelMaxSize) role.fontSize else NavLabelMaxSize.toSp()
    }
    return role.copy(fontSize = size, lineHeight = (role.lineHeight.value / role.fontSize.value).em)
}

/** A screen kept clear of the status bar and, when [bottom] is set, the navigation bar. */
@Composable
private fun ClearOfBars(top: Dp, bottom: Dp = 0.dp, content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().padding(top = top, bottom = bottom)) { content() }
}

/** The last tap on a bottom bar tab: the route it left and the one it chose. */
private class LastTabTap {
    var fromTo: Pair<String?, String?>? = null
}

/** The enter and exit animations for each [NavMove] (see [NavMotion]). */
private class NavTransitions(private val reduceMotion: Boolean, private val rtl: Boolean) {
    private val slide = tween<IntOffset>(NavMotion.SLIDE_MS, easing = FastOutSlowInEasing)

    /** The end edge's side: +1 is the right, or the left in a right-to-left language. */
    private val end: Int get() = if (rtl) -1 else 1

    fun enter(move: NavMove): EnterTransition = when {
        reduceMotion -> EnterTransition.None
        move == NavMove.OPEN -> slideInHorizontally(slide) { width -> end * width }
        move == NavMove.BACK -> slideInHorizontally(slide) { width -> -end * width }
        move == NavMove.TAB -> fadeIn(tween(NavMotion.TAB_FADE_MS))
        else -> fadeIn(tween(NavMotion.HYMN_FADE_MS))
    }

    fun exit(move: NavMove): ExitTransition = when {
        reduceMotion -> ExitTransition.None
        move == NavMove.OPEN -> slideOutHorizontally(slide) { width -> -end * width }
        move == NavMove.BACK -> slideOutHorizontally(slide) { width -> end * width }
        move == NavMove.TAB -> fadeOut(tween(NavMotion.TAB_FADE_MS))
        else -> fadeOut(tween(NavMotion.HYMN_FADE_MS))
    }
}

/** No movement with Remove animations on; the slides mirror in a right-to-left language. */
@Composable
private fun rememberNavTransitions(): NavTransitions {
    val reduceMotion = rememberReduceMotion()
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    return remember(reduceMotion, rtl) { NavTransitions(reduceMotion, rtl) }
}
