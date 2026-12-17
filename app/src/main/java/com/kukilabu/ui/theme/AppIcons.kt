package com.kukilabu.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.vector.ImageVector
import com.kukilabu.domain.IconPackVariant
import com.kukilabu.domain.UiVariantOverrides

@Immutable
data class AppIconSet(
    val library: ImageVector,
    val search: ImageVector,
    val favourites: ImageVector,
    val favouriteBorder: ImageVector,
    /** The Saved tab (favourites, setlists, history). */
    val saved: ImageVector,
    val settings: ImageVector,
    val arrowBack: ImageVector,
    val arrowForward: ImageVector,
    val chevronRight: ImageVector,
    val sort: ImageVector,
    val jumpTag: ImageVector,
    val setlists: ImageVector,
    val playlistAdd: ImageVector,
    val history: ImageVector,
    val musicNote: ImageVector,
    val timer: ImageVector,
    val fullscreen: ImageVector,
    val fullscreenExit: ImageVector,
    val share: ImageVector,
    val check: ImageVector,
    val tune: ImageVector,
    /** The tab icons while their tab is selected: the filled twin. */
    val librarySelected: ImageVector = library,
    val searchSelected: ImageVector = search,
    val savedSelected: ImageVector = saved,
    val settingsSelected: ImageVector = settings,
)

/**
 * The six icon packs. Every pack draws Material Symbols Rounded, outlined
 * with a filled twin for the selected tab and a saved favourite; they
 * differ only in the four tab icons and the favourite, and share the
 * app's utility icons (arrows, sort, timer, share…).
 */
fun appIconSetFor(pack: IconPackVariant): AppIconSet = when (pack) {
    // Music Studio (default): open book, search, bookmark, gear; a heart.
    IconPackVariant.ROUNDED -> symbolsPack(
        library = Symbols.MenuBook to Symbols.MenuBookFilled,
        search = Symbols.Search to Symbols.SearchFilled,
        saved = Symbols.Bookmark to Symbols.BookmarkFilled,
        settings = Symbols.Settings to Symbols.SettingsFilled,
        favourite = Symbols.Favorite to Symbols.FavoriteFilled,
    )
    // Minimal Line: reading book, search with lines, heart bookmark, sliders.
    IconPackVariant.OUTLINED -> symbolsPack(
        library = Symbols.AutoStories to Symbols.AutoStoriesFilled,
        search = Symbols.ManageSearch to Symbols.ManageSearchFilled,
        saved = Symbols.BookmarkHeart to Symbols.BookmarkHeartFilled,
        settings = Symbols.Tune to Symbols.TuneFilled,
        favourite = Symbols.Favorite to Symbols.FavoriteFilled,
    )
    // Bold Compass: closed book, compass, two bookmarks, tiles.
    IconPackVariant.FILLED -> symbolsPack(
        library = Symbols.Book2 to Symbols.Book2Filled,
        search = Symbols.Explore to Symbols.ExploreFilled,
        saved = Symbols.Bookmarks to Symbols.BookmarksFilled,
        settings = Symbols.GridView to Symbols.GridViewFilled,
        favourite = Symbols.Favorite to Symbols.FavoriteFilled,
    )
    // Tech Grid: stacked pages, page search, checked bookmark, dashboard; a star.
    IconPackVariant.SHARP -> symbolsPack(
        library = Symbols.LibraryBooks to Symbols.LibraryBooksFilled,
        search = Symbols.FindInPage to Symbols.FindInPageFilled,
        saved = Symbols.BookmarkAdded to Symbols.BookmarkAddedFilled,
        settings = Symbols.Dashboard to Symbols.DashboardFilled,
        favourite = Symbols.Star to Symbols.StarFilled,
    )
    // Sacred Hymn: church, globe search, bookmarked books, heart gear; caring hands.
    IconPackVariant.WORSHIP_CLASSIC -> symbolsPack(
        library = Symbols.Church to Symbols.ChurchFilled,
        search = Symbols.TravelExplore to Symbols.TravelExploreFilled,
        saved = Symbols.CollectionsBookmark to Symbols.CollectionsBookmarkFilled,
        settings = Symbols.SettingsHeart to Symbols.SettingsHeartFilled,
        favourite = Symbols.VolunteerActivism to Symbols.VolunteerActivismFilled,
    )
    // Vinyl Pop: record, saved search, music library, palette; a sparkly star.
    IconPackVariant.PLAYFUL_POP -> symbolsPack(
        library = Symbols.Album to Symbols.AlbumFilled,
        search = Symbols.SavedSearch to Symbols.SavedSearchFilled,
        saved = Symbols.LibraryMusic to Symbols.LibraryMusicFilled,
        settings = Symbols.Palette to Symbols.PaletteFilled,
        favourite = Symbols.KidStar to Symbols.KidStarFilled,
    )
}

/** A pack from its four tabs and favourite, each (outlined, filled); the rest is shared. */
private fun symbolsPack(
    library: Pair<ImageVector, ImageVector>,
    search: Pair<ImageVector, ImageVector>,
    saved: Pair<ImageVector, ImageVector>,
    settings: Pair<ImageVector, ImageVector>,
    favourite: Pair<ImageVector, ImageVector>,
): AppIconSet = AppIconSet(
    library = library.first,
    search = search.first,
    favourites = favourite.second,
    favouriteBorder = favourite.first,
    saved = saved.first,
    settings = settings.first,
    arrowBack = Symbols.ArrowBack,
    arrowForward = Symbols.ArrowForward,
    chevronRight = Symbols.ChevronRight,
    sort = Symbols.SwapVert,
    jumpTag = Symbols.Tag,
    setlists = Symbols.QueueMusic,
    playlistAdd = Symbols.PlaylistAdd,
    history = Symbols.History,
    musicNote = Symbols.MusicNote,
    timer = Symbols.Timer,
    fullscreen = Symbols.Fullscreen,
    fullscreenExit = Symbols.FullscreenExit,
    share = Symbols.Share,
    check = Symbols.Check,
    tune = Symbols.Tune,
    librarySelected = library.second,
    searchSelected = search.second,
    savedSelected = saved.second,
    settingsSelected = settings.second,
)

val LocalAppIcons = compositionLocalOf { appIconSetFor(IconPackVariant.ROUNDED) }
val LocalUiVariants = compositionLocalOf { UiVariantOverrides() }
