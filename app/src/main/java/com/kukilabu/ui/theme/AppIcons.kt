package com.kukilabu.ui.theme

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.sharp.Bookmark
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.ManageSearch
import androidx.compose.material.icons.automirrored.outlined.PlaylistAdd
import androidx.compose.material.icons.automirrored.outlined.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.sharp.ArrowBack
import androidx.compose.material.icons.automirrored.sharp.ArrowForward
import androidx.compose.material.icons.automirrored.sharp.PlaylistAdd
import androidx.compose.material.icons.automirrored.sharp.QueueMusic
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DisplaySettings
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FindInPage
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.SavedSearch
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.FullscreenExit
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.sharp.Check
import androidx.compose.material.icons.sharp.ChevronRight
import androidx.compose.material.icons.sharp.Fullscreen
import androidx.compose.material.icons.sharp.FullscreenExit
import androidx.compose.material.icons.sharp.History
import androidx.compose.material.icons.sharp.MusicNote
import androidx.compose.material.icons.sharp.Share
import androidx.compose.material.icons.sharp.Star
import androidx.compose.material.icons.sharp.StarBorder
import androidx.compose.material.icons.sharp.SwapVert
import androidx.compose.material.icons.sharp.Tag
import androidx.compose.material.icons.sharp.Timer
import androidx.compose.material.icons.sharp.Tune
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
    /** The Saved tab (favourites, setlists, collections, history). */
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
)

/**
 * 6 visibly distinct icon packs with unique silhouettes & metaphors so choosing
 * a pack immediately transforms navigation, cards, and action bars across all 20 UI styles.
 */
fun appIconSetFor(pack: IconPackVariant): AppIconSet = when (pack) {
    // 1. Music Studio (Default classic rounded music icons)
    IconPackVariant.ROUNDED -> AppIconSet(
        library = Icons.Rounded.LibraryMusic,
        search = Icons.Rounded.Search,
        favourites = Icons.Rounded.Favorite,
        favouriteBorder = Icons.Rounded.FavoriteBorder,
        saved = Icons.Rounded.Bookmark,
        settings = Icons.Rounded.Settings,
        arrowBack = Icons.AutoMirrored.Rounded.ArrowBack,
        arrowForward = Icons.AutoMirrored.Rounded.ArrowForward,
        chevronRight = Icons.Rounded.ChevronRight,
        sort = Icons.Rounded.SwapVert,
        jumpTag = Icons.Rounded.Tag,
        setlists = Icons.AutoMirrored.Rounded.QueueMusic,
        playlistAdd = Icons.AutoMirrored.Rounded.PlaylistAdd,
        history = Icons.Rounded.History,
        musicNote = Icons.Rounded.MusicNote,
        timer = Icons.Rounded.Timer,
        fullscreen = Icons.Rounded.Fullscreen,
        fullscreenExit = Icons.Rounded.FullscreenExit,
        share = Icons.Rounded.Share,
        check = Icons.Rounded.Check,
        tune = Icons.Rounded.Tune,
    )

    // 2. Minimal Line (Open book, lined search, hollow heart, clean sliders)
    IconPackVariant.OUTLINED -> AppIconSet(
        library = Icons.Outlined.AutoStories,
        search = Icons.AutoMirrored.Outlined.ManageSearch,
        favourites = Icons.Outlined.FavoriteBorder,
        favouriteBorder = Icons.Outlined.FavoriteBorder,
        saved = Icons.Outlined.BookmarkBorder,
        settings = Icons.Outlined.Tune,
        arrowBack = Icons.AutoMirrored.Outlined.ArrowBack,
        arrowForward = Icons.AutoMirrored.Outlined.ArrowForward,
        chevronRight = Icons.Outlined.ChevronRight,
        sort = Icons.Outlined.SwapVert,
        jumpTag = Icons.Outlined.Tag,
        setlists = Icons.AutoMirrored.Outlined.QueueMusic,
        playlistAdd = Icons.AutoMirrored.Outlined.PlaylistAdd,
        history = Icons.Outlined.History,
        musicNote = Icons.Outlined.MusicNote,
        timer = Icons.Outlined.Timer,
        fullscreen = Icons.Outlined.Fullscreen,
        fullscreenExit = Icons.Outlined.FullscreenExit,
        share = Icons.Outlined.Share,
        check = Icons.Outlined.Check,
        tune = Icons.Outlined.Tune,
    )

    // 3. Bold Compass (Solid book, compass explore, bookmark ribbon, 4-tile grid)
    IconPackVariant.FILLED -> AppIconSet(
        library = Icons.Filled.Book,
        search = Icons.Filled.Explore,
        favourites = Icons.Filled.Bookmark,
        favouriteBorder = Icons.Filled.BookmarkBorder,
        saved = Icons.Filled.Bookmarks,
        settings = Icons.Filled.GridView,
        arrowBack = Icons.AutoMirrored.Filled.ArrowBack,
        arrowForward = Icons.AutoMirrored.Filled.ArrowForward,
        chevronRight = Icons.Filled.ChevronRight,
        sort = Icons.Filled.SwapVert,
        jumpTag = Icons.Filled.Tag,
        setlists = Icons.AutoMirrored.Filled.QueueMusic,
        playlistAdd = Icons.AutoMirrored.Filled.PlaylistAdd,
        history = Icons.Filled.History,
        musicNote = Icons.Filled.MusicNote,
        timer = Icons.Filled.Timer,
        fullscreen = Icons.Filled.Fullscreen,
        fullscreenExit = Icons.Filled.FullscreenExit,
        share = Icons.Filled.Share,
        check = Icons.Filled.Check,
        tune = Icons.Filled.Tune,
    )

    // 4. Tech Grid (Stacked library books, page finder, sharp star, display settings)
    IconPackVariant.SHARP -> AppIconSet(
        library = Icons.AutoMirrored.Filled.LibraryBooks,
        search = Icons.Filled.FindInPage,
        favourites = Icons.Sharp.Star,
        favouriteBorder = Icons.Sharp.StarBorder,
        saved = Icons.Sharp.Bookmark,
        settings = Icons.Filled.DisplaySettings,
        arrowBack = Icons.AutoMirrored.Sharp.ArrowBack,
        arrowForward = Icons.AutoMirrored.Sharp.ArrowForward,
        chevronRight = Icons.Sharp.ChevronRight,
        sort = Icons.Sharp.SwapVert,
        jumpTag = Icons.Sharp.Tag,
        setlists = Icons.AutoMirrored.Sharp.QueueMusic,
        playlistAdd = Icons.AutoMirrored.Sharp.PlaylistAdd,
        history = Icons.Sharp.History,
        musicNote = Icons.Sharp.MusicNote,
        timer = Icons.Sharp.Timer,
        fullscreen = Icons.Sharp.Fullscreen,
        fullscreenExit = Icons.Sharp.FullscreenExit,
        share = Icons.Sharp.Share,
        check = Icons.Sharp.Check,
        tune = Icons.Sharp.Tune,
    )

    // 5. Sacred Hymn (Open hymnbook, globe explore, hand+heart, sparkles)
    IconPackVariant.WORSHIP_CLASSIC -> AppIconSet(
        library = Icons.AutoMirrored.Filled.MenuBook,
        search = Icons.Filled.TravelExplore,
        favourites = Icons.Filled.VolunteerActivism,
        favouriteBorder = Icons.Filled.FavoriteBorder,
        saved = Icons.Filled.CollectionsBookmark,
        settings = Icons.Filled.AutoAwesome,
        arrowBack = Icons.AutoMirrored.Rounded.ArrowBack,
        arrowForward = Icons.AutoMirrored.Rounded.ArrowForward,
        chevronRight = Icons.Rounded.ChevronRight,
        sort = Icons.Rounded.SwapVert,
        jumpTag = Icons.Rounded.Tag,
        setlists = Icons.AutoMirrored.Rounded.QueueMusic,
        playlistAdd = Icons.AutoMirrored.Rounded.PlaylistAdd,
        history = Icons.Rounded.History,
        musicNote = Icons.Rounded.MusicNote,
        timer = Icons.Rounded.Timer,
        fullscreen = Icons.Rounded.Fullscreen,
        fullscreenExit = Icons.Rounded.FullscreenExit,
        share = Icons.Rounded.Share,
        check = Icons.Rounded.Check,
        tune = Icons.Filled.AutoAwesome,
    )

    // 6. Vinyl Pop (Vinyl album disc, star-search, circle-star, artist palette)
    IconPackVariant.PLAYFUL_POP -> AppIconSet(
        library = Icons.Filled.Album,
        search = Icons.Filled.SavedSearch,
        favourites = Icons.Filled.Stars,
        favouriteBorder = Icons.Filled.StarBorder,
        saved = Icons.Filled.Bookmarks,
        settings = Icons.Filled.Palette,
        arrowBack = Icons.AutoMirrored.Rounded.ArrowBack,
        arrowForward = Icons.AutoMirrored.Rounded.ArrowForward,
        chevronRight = Icons.Rounded.ChevronRight,
        sort = Icons.Rounded.SwapVert,
        jumpTag = Icons.Rounded.Tag,
        setlists = Icons.AutoMirrored.Rounded.QueueMusic,
        playlistAdd = Icons.AutoMirrored.Rounded.PlaylistAdd,
        history = Icons.Rounded.History,
        musicNote = Icons.Rounded.MusicNote,
        timer = Icons.Rounded.Timer,
        fullscreen = Icons.Rounded.Fullscreen,
        fullscreenExit = Icons.Rounded.FullscreenExit,
        share = Icons.Rounded.Share,
        check = Icons.Rounded.Check,
        tune = Icons.Filled.Palette,
    )
}

val LocalAppIcons = compositionLocalOf { appIconSetFor(IconPackVariant.ROUNDED) }
val LocalUiVariants = compositionLocalOf { UiVariantOverrides() }
