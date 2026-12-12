package com.kukilabu.ui.theme

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.FullscreenExit
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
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
import androidx.compose.material.icons.sharp.Favorite
import androidx.compose.material.icons.sharp.FavoriteBorder
import androidx.compose.material.icons.sharp.Fullscreen
import androidx.compose.material.icons.sharp.FullscreenExit
import androidx.compose.material.icons.sharp.History
import androidx.compose.material.icons.sharp.LibraryMusic
import androidx.compose.material.icons.sharp.MusicNote
import androidx.compose.material.icons.sharp.Search
import androidx.compose.material.icons.sharp.Settings
import androidx.compose.material.icons.sharp.Share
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

fun appIconSetFor(pack: IconPackVariant): AppIconSet = when (pack) {
    IconPackVariant.ROUNDED -> AppIconSet(
        library = Icons.Rounded.LibraryMusic,
        search = Icons.Rounded.Search,
        favourites = Icons.Rounded.Favorite,
        favouriteBorder = Icons.Rounded.FavoriteBorder,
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

    IconPackVariant.OUTLINED -> AppIconSet(
        library = Icons.Outlined.LibraryMusic,
        search = Icons.Outlined.Search,
        favourites = Icons.Outlined.Favorite,
        favouriteBorder = Icons.Outlined.FavoriteBorder,
        settings = Icons.Outlined.Settings,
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

    IconPackVariant.FILLED -> AppIconSet(
        library = Icons.Filled.LibraryMusic,
        search = Icons.Filled.Search,
        favourites = Icons.Filled.Favorite,
        favouriteBorder = Icons.Filled.FavoriteBorder,
        settings = Icons.Filled.Settings,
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

    IconPackVariant.SHARP -> AppIconSet(
        library = Icons.Sharp.LibraryMusic,
        search = Icons.Sharp.Search,
        favourites = Icons.Sharp.Favorite,
        favouriteBorder = Icons.Sharp.FavoriteBorder,
        settings = Icons.Sharp.Settings,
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
}

val LocalAppIcons = compositionLocalOf { appIconSetFor(IconPackVariant.ROUNDED) }
val LocalUiVariants = compositionLocalOf { UiVariantOverrides() }
