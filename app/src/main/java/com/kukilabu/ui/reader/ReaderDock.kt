package com.kukilabu.ui.reader

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kukilabu.app.R
import com.kukilabu.domain.AutoScrollButtons
import com.kukilabu.domain.AutoScrollMath
import com.kukilabu.domain.LyricsPlayerDockStyle
import com.kukilabu.domain.NavButtonStyle
import com.kukilabu.domain.PlayButtonStyle
import com.kukilabu.ui.theme.AppStyleSpec
import com.kukilabu.ui.theme.AppType
import com.kukilabu.ui.theme.LocalAppIcons
import com.kukilabu.ui.theme.LocalAppStyle
import com.kukilabu.ui.theme.SurfaceKind
import com.kukilabu.ui.theme.Symbols
import com.kukilabu.ui.theme.applyGlassOrStyleSurface
import com.kukilabu.ui.theme.contrastRatio
import com.kukilabu.ui.theme.frostedGlassColors
import kotlinx.coroutines.delay

/** Test tag on the lyrics page dock, so UI tests can keep taps clear of it. */
const val READER_DOCK_TEST_TAG = "reader_dock"

/**
 * What the play button sits on in each dock style, as painted: the dock
 * (glass: its frosted tint and sheen, and its plain fill without blur),
 * Neo-Brutal's card, or the page under the frameless dock.
 */
internal fun readerDockBackdrops(style: AppStyleSpec, dockStyle: LyricsPlayerDockStyle): List<Color> {
    val page = style.canvasBg
    return when (dockStyle) {
        LyricsPlayerDockStyle.NEO_BRUTAL -> listOf(neoBrutalDockFill(style))
        LyricsPlayerDockStyle.FRAMELESS_MINIMAL -> listOf(page)
        else -> {
            val plain = style.navBg.compositeOver(page)
            if (style.surfaceKind == SurfaceKind.GLASS) style.frostedGlassColors() + plain else listOf(plain)
        }
    }
}

/**
 * The Neo-Brutal dock's fill: the card colour made solid over the page,
 * so the offset shadow under it does not show through a see-through card.
 */
internal fun neoBrutalDockFill(style: AppStyleSpec): Color = style.cardBg.compositeOver(style.canvasBg)

/** The soft fill of the dock's side buttons (⏮, ⏭, −, +). */
internal fun neighbourFill(style: AppStyleSpec): Color =
    if (style.isDark) Color.White.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.85f)

/**
 * The side buttons' edge on a light dock, where their white fill meets a
 * white dock and the button disappears: the dock's text colour at the
 * lowest strength that stands 3:1 from the dock and from the fill on
 * every colour the dock shows ([backdrops]). Dark docks show the fill
 * and get none.
 */
internal fun neighbourEdge(style: AppStyleSpec, backdrops: List<Color>): Color? {
    if (style.isDark) return null
    val ink = style.colors.onSurface
    val fill = neighbourFill(style)
    return (1..20).map { ink.copy(alpha = it / 20f) }.firstOrNull { edge ->
        backdrops.all { dock ->
            val inside = fill.compositeOver(dock)
            val painted = edge.compositeOver(inside)
            contrastRatio(painted, dock) >= 3f && contrastRatio(painted, inside) >= 3f
        }
    } ?: ink
}

/** Connected's side segments: the accent's tint, and a stronger one while pressed. */
internal const val NAV_TINT = 0.13f
internal const val NAV_TINT_PRESSED = 0.22f

/** A side button with nothing that way (no hymn before, the shortest run) shows at this strength. */
internal const val SIDE_DISABLED_ALPHA = 0.4f

/** Squircle's fill: the accent taken most of the way to a deep navy. */
private val SquircleNavy = Color(0xFF0F172A)

/** Connected's outer and inner corners, and its inner corner while pressed. */
internal const val CONNECTED_OUTER_DP = 24
internal const val CONNECTED_INNER_DP = 8
private const val CONNECTED_INNER_PRESSED_DP = 14

/** How much wider a pressed Connected side grows (into the room beside the group). */
private const val CONNECTED_PRESS_GROW_DP = 8

/** The gap between Connected's three parts. */
internal const val CONNECTED_GAP_DP = 4

/**
 * How a side button (⏮, ⏭, −, +) is drawn in a Next / Previous style:
 * its [fill] and [edge] (none where null), corner radius ([cornerDp];
 * null is a circle), icon colour and size. [glyph] draws ⏮ ⏭ as bare
 * double triangles; [connected] joins ⏮ ▶ ⏭ into one group.
 */
internal data class SideLook(
    val fill: Color?,
    val edge: Color?,
    val edgeDp: Float,
    val cornerDp: Int?,
    val ink: Color,
    val iconDp: Int,
    val glyph: Boolean = false,
    val connected: Boolean = false,
)

/**
 * The side buttons' look on a dock showing [backdrops]. Soft Disc is the
 * white disc with its edge on a light dock; Glyph the bare double
 * triangles, larger, in [ink]; Squircle a solid deep-navy squircle of the
 * accent with a white icon;
 * Connected the accent's tint in segments joined to ▶, the accent on it
 * where that reads, else [ink].
 */
internal fun sideButtonLook(
    style: AppStyleSpec,
    backdrops: List<Color>,
    nav: NavButtonStyle,
    accent: Color,
    ink: Color,
): SideLook = when (nav) {
    NavButtonStyle.SOFT_DISC -> SideLook(neighbourFill(style), neighbourEdge(style, backdrops), 1f, null, ink, 24)
    NavButtonStyle.GHOST -> SideLook(null, null, 0f, null, ink, 34, glyph = true)
    NavButtonStyle.TONAL_SQUIRCLE -> SideLook(squircleFill(accent), null, 0f, 16, Color.White, 24)
    NavButtonStyle.ACCENT_RING ->
        SideLook(accent.copy(alpha = NAV_TINT), null, 0f, CONNECTED_OUTER_DP, accentOnOwnTint(accent, NAV_TINT, backdrops, ink).second, 26, connected = true)
}

/** Squircle's solid fill for [accent]: half way to navy, or further until its white icon reads 4.5:1. */
internal fun squircleFill(accent: Color): Color {
    val base = accent.copy(alpha = 1f)
    return (5..10).map { lerp(base, SquircleNavy, it / 10f) }.first { contrastRatio(Color.White, it) >= 4.5f }
}

/** Glyph's ⏮ and ⏭: two rounded triangles each, no bar (as Apple Music draws them). */
internal val GlyphPrevious: ImageVector by lazy { glyphIcon("GlyphPrevious", "M19 2 2 13l17 11zM38 2 21 13l17 11z") }
internal val GlyphNext: ImageVector by lazy { glyphIcon("GlyphNext", "M2 2l17 11L2 24zM21 2l17 11-17 11z") }

private fun glyphIcon(name: String, path: String): ImageVector =
    ImageVector.Builder(name = name, defaultWidth = 34.dp, defaultHeight = 22.dp, viewportWidth = 40f, viewportHeight = 26f)
        .addPath(
            addPathNodes(path),
            fill = SolidColor(Color.Black),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2.6f,
            strokeLineJoin = StrokeJoin.Round,
        )
        .build()

/** Which side of ▶ a Connected segment is on (its outer corners are round). */
internal enum class NavSide { START, END }

/** Every Split 3-Pod pod is this tall, the side ones as wide: a circle beside the middle pill. */
internal const val POD_DP = 64

/** On a narrow screen the pods shrink together, but never below this: a 48 dp button and its rim. */
internal const val POD_MIN_DP = 52

/** The space between two pods. */
private const val POD_GAP_DP = 8

/** The middle pod's least width: ⏮ 48 + ▶ 56 + ⏭ 48 dp and its 4 dp inner margins. */
private const val POD_MIDDLE_MIN_DP = 48 + 56 + 48 + 4 * 2

/**
 * The one height of Split 3-Pod's pods across [widthDp] (the dock inside
 * its margins) with [sidePods] round pods beside the middle one: [POD_DP],
 * or less on a narrow screen (320 dp, Android's narrowest phone width), so
 * the middle pod still holds ⏮ ▶ ⏭ at full size instead of squeezing ⏭.
 */
internal fun splitPodDp(widthDp: Float, sidePods: Int): Float {
    if (sidePods <= 0) return POD_DP.toFloat()
    val fit = (widthDp - sidePods * POD_GAP_DP - POD_MIDDLE_MIN_DP) / sidePods
    return fit.coerceIn(POD_MIN_DP.toFloat(), POD_DP.toFloat())
}

/** Test tag on each Split 3-Pod pod. */
const val DOCK_POD_TEST_TAG = "reader_dock_pod"

/** How far Neo-Brutal's hard shadow sits right and down. */
internal const val BRUTAL_SHADOW_DP = 4f

/** The Glass Orb's accent tint at its top; it fades to a weaker one below, so the icon is measured on this. */
internal const val ORB_TINT_TOP = 0.24f

/** What the lyrics page dock shows: its everyday buttons, a running auto-scroll, or a paused one. */
internal enum class DockMode { IDLE, RUNNING, PAUSED }

/** How long the run's new total shows above the dock after − or +. */
internal const val TOTAL_FLASH_MS = 1_500L

/**
 * The lyrics page dock: ♥ · ⏮ · ▶ · ⏭ · ⛶. While auto-scroll runs it
 * turns into − · ⏮ · ❚❚ · ⏭ · + (− a shorter run, so faster; + a longer
 * one, so slower) with a progress line along its top; with Customize ›
 * Lyrics › Auto-scroll buttons on Skip icons it reads ⏮ · replay 10 · ❚❚ ·
 * forward 10 · ⏭ instead (the same − and + jobs). Paused, it reads ♥ · ⏮ · ▶ · ⏭ · ■
 * (Stop). ⏮ and ⏭ open the neighbouring hymn; while a run is going it
 * starts again there after the countdown. There is no caption: the
 * countdown, and for a moment after − or + the run's new total, show just
 * above the dock; the time left is spoken on the ❚❚ button. The container
 * follows Customize › Lyrics › Player Dock Style, the side buttons the
 * Next / Previous style, and ▶ / ❚❚ and ■ the Play / Pause / Stop style.
 */
@Composable
internal fun ReaderDock(
    mode: DockMode,
    dockStyle: LyricsPlayerDockStyle,
    playButtonStyle: PlayButtonStyle,
    navButtonStyle: NavButtonStyle,
    autoScrollButtons: AutoScrollButtons,
    isFavourite: Boolean,
    prevNumber: Int?,
    nextNumber: Int?,
    durationSec: Int,
    remainingSec: Int,
    countdownSec: Int,
    progress: () -> Float,
    onToggleFavourite: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onPlay: () -> Unit,
    onPause: () -> Unit,
    onStop: () -> Unit,
    onFaster: () -> Unit,
    onSlower: () -> Unit,
    onEnterFocus: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = LocalAppStyle.current
    val icons = LocalAppIcons.current
    val onSurface = MaterialTheme.colorScheme.onSurface
    val playBackdrops = remember(style, dockStyle) { readerDockBackdrops(style, dockStyle) }
    val primary = MaterialTheme.colorScheme.primary
    val side = remember(style, playBackdrops, navButtonStyle, primary, onSurface) {
        sideButtonLook(style, playBackdrops, navButtonStyle, primary, onSurface)
    }
    val step = AutoScrollMath.DURATION_STEP_SEC
    // − and + show the new total for a moment; another tap keeps it up.
    var flashTotal by remember { mutableStateOf<Int?>(null) }
    var lastTotal by remember { mutableIntStateOf(durationSec) }
    LaunchedEffect(durationSec) {
        if (durationSec == lastTotal) return@LaunchedEffect
        lastTotal = durationSec
        if (mode == DockMode.IDLE) return@LaunchedEffect
        flashTotal = durationSec
        delay(TOTAL_FLASH_MS)
        flashTotal = null
    }
    Box(modifier.fillMaxWidth().testTag(READER_DOCK_TEST_TAG).navigationBarsPadding()) {
        AnimatedContent(
            targetState = mode,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "readerDock",
        ) { shown ->
            val running = shown == DockMode.RUNNING
            // Skip icons: the same − and + jobs as replay 10 / forward 10
            // beside ❚❚, with ⏮ and ⏭ at the ends (music player order).
            val skip = running && autoScrollButtons == AutoScrollButtons.SKIP
            val prevButton: @Composable (NavSide?) -> Unit = { navSide ->
                SideButton(
                    icon = Symbols.SkipPreviousFilled,
                    description = prevNumber?.let { stringResource(R.string.reader_prev_number, it) }
                        ?: stringResource(R.string.reader_prev),
                    enabled = prevNumber != null,
                    look = side,
                    onClick = onPrev,
                    side = navSide,
                )
            }
            val nextButton: @Composable (NavSide?) -> Unit = { navSide ->
                SideButton(
                    icon = Symbols.SkipNextFilled,
                    description = nextNumber?.let { stringResource(R.string.reader_next_number, it) }
                        ?: stringResource(R.string.reader_next),
                    enabled = nextNumber != null,
                    look = side,
                    onClick = onNext,
                    side = navSide,
                )
            }
            val fasterButton: @Composable (NavSide?) -> Unit = { navSide ->
                SideButton(
                    icon = if (skip) Symbols.Replay10 else Symbols.Remove,
                    description = stringResource(R.string.reader_autoscroll_faster, step),
                    enabled = durationSec > AutoScrollMath.MIN_DURATION_SEC,
                    look = side,
                    onClick = onFaster,
                    side = navSide,
                )
            }
            val slowerButton: @Composable (NavSide?) -> Unit = { navSide ->
                SideButton(
                    icon = if (skip) Symbols.Forward10 else Symbols.Add,
                    description = stringResource(R.string.reader_autoscroll_slower, step),
                    enabled = durationSec < AutoScrollMath.MAX_DURATION_SEC,
                    look = side,
                    onClick = onSlower,
                    side = navSide,
                )
            }
            DockRow(
                dockStyle = dockStyle,
                grouped = side.connected,
                progress = if (shown == DockMode.IDLE) null else progress,
                start = {
                    when {
                        skip -> prevButton(null)
                        running -> fasterButton(null)
                        else -> DockCircleButton(
                            icon = if (isFavourite) icons.favourites else icons.favouriteBorder,
                            description = stringResource(
                                if (isFavourite) R.string.reader_fav_remove else R.string.reader_fav_add,
                            ),
                            tint = if (isFavourite) style.heartColor else onSurface,
                            onClick = onToggleFavourite,
                        )
                    }
                },
                center = {
                    if (skip) fasterButton(NavSide.START) else prevButton(NavSide.START)
                    PlayButton(
                        playButtonStyle = playButtonStyle,
                        icon = if (running) Symbols.PauseFilled else Symbols.PlayArrowFilled,
                        description = stringResource(
                            when (shown) {
                                DockMode.RUNNING -> R.string.reader_autoscroll_pause
                                DockMode.PAUSED -> R.string.reader_autoscroll_resume_play
                                DockMode.IDLE -> R.string.reader_autoscroll_play
                            },
                        ),
                        state = when {
                            shown == DockMode.IDLE -> null
                            running && countdownSec > 0 -> stringResource(R.string.reader_autoscroll_starting, countdownSec)
                            else -> stringResource(R.string.reader_autoscroll_left, AutoScrollMath.formatDuration(remainingSec))
                        },
                        backdrops = playBackdrops,
                        onClick = if (running) onPause else onPlay,
                    )
                    if (skip) slowerButton(NavSide.END) else nextButton(NavSide.END)
                },
                end = {
                    when {
                        skip -> nextButton(null)
                        running -> slowerButton(null)
                        shown == DockMode.PAUSED -> PlayButton(
                            playButtonStyle = playButtonStyle,
                            icon = Symbols.StopFilled,
                            description = stringResource(R.string.reader_autoscroll_stop),
                            state = null,
                            backdrops = playBackdrops,
                            onClick = onStop,
                            size = 48.dp,
                        )
                        else -> DockCircleButton(
                            icon = icons.fullscreen,
                            description = stringResource(R.string.reader_focus_enter),
                            tint = onSurface,
                            onClick = onEnterFocus,
                        )
                    }
                },
            )
        }
        val note = when {
            mode == DockMode.RUNNING && countdownSec > 0 -> DockNote(null, countdownSec.toString())
            flashTotal != null -> DockNote(Symbols.Timer, AutoScrollMath.formatDuration(flashTotal!!))
            else -> null
        }
        DockNoteChip(note, Modifier.align(Alignment.TopCenter).aboveParent())
    }
}

/** What shows above the dock: the countdown (3 · 2 · 1) or the run's new total with a timer. */
private data class DockNote(val icon: ImageVector?, val text: String)

/** The countdown or the new total, in a small chip over the page; spoken as it changes. */
@Composable
private fun DockNoteChip(note: DockNote?, modifier: Modifier) {
    AnimatedContent(
        targetState = note,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "dockNote",
        modifier = modifier,
    ) { shown ->
        if (shown == null) return@AnimatedContent
        val spoken = if (shown.icon == null) {
            stringResource(R.string.reader_autoscroll_starting, shown.text.toInt())
        } else {
            stringResource(R.string.reader_autoscroll_total, shown.text)
        }
        Row(
            modifier = Modifier
                .padding(bottom = 6.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.94f))
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                .clearAndSetSemantics {
                    contentDescription = spoken
                    liveRegion = LiveRegionMode.Polite
                }
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            shown.icon?.let {
                Icon(it, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
            }
            Text(
                text = shown.text,
                style = AppType.button,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
    }
}

/** Places this just above its parent's top edge, taking no room in it. */
private fun Modifier.aboveParent(): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
    layout(placeable.width, 0) { placeable.place(0, -placeable.height) }
}

/** The dock's container in the chosen Player Dock Style, with [start] · [center] · [end]. */
@Composable
private fun DockRow(
    dockStyle: LyricsPlayerDockStyle,
    progress: (() -> Float)?,
    start: (@Composable () -> Unit)?,
    center: @Composable RowScope.() -> Unit,
    end: (@Composable () -> Unit)?,
    /** Connected: ⏮ ▶ ⏭ sit together as one group instead of spread out. */
    grouped: Boolean = false,
) {
    val centerArrangement = if (grouped) {
        Arrangement.spacedBy(CONNECTED_GAP_DP.dp, Alignment.CenterHorizontally)
    } else {
        Arrangement.SpaceEvenly
    }
    val style = LocalAppStyle.current
    val accent = MaterialTheme.colorScheme.primary
    val content: @Composable RowScope.() -> Unit = {
        start?.invoke()
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = centerArrangement,
            verticalAlignment = Alignment.CenterVertically,
            content = center,
        )
        end?.invoke()
    }
    when (dockStyle) {
        LyricsPlayerDockStyle.FLOATING_GLASS, LyricsPlayerDockStyle.NEO_BRUTAL -> {
            val brutal = dockStyle == LyricsPlayerDockStyle.NEO_BRUTAL
            val shape: Shape = if (brutal) RoundedCornerShape(10.dp) else RoundedCornerShape(36.dp)
            // Clay draws its own two shadows and light edge.
            val floats = !brutal && style.surfaceKind != SurfaceKind.CLAY
            val ink = if (style.isDark) Color(0xFFF8FAFC) else Color(0xFF0F172A)
            Box(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp)) {
                if (brutal) {
                    Box(
                        Modifier
                            .matchParentSize()
                            .offset(x = BRUTAL_SHADOW_DP.dp, y = BRUTAL_SHADOW_DP.dp)
                            .clip(shape)
                            .background(ink),
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (floats) Modifier.softDockShadow(36.dp, style.isDark) else Modifier)
                        .then(
                            if (brutal) {
                                Modifier.clip(shape).background(neoBrutalDockFill(style)).border(2.dp, ink, shape)
                            } else {
                                Modifier.applyGlassOrStyleSurface(
                                    style = style,
                                    shape = shape,
                                    fillColor = style.navBg,
                                    borderWidth = style.cardBorderWidth.coerceAtLeast(1.dp),
                                    borderColor = style.navBorder,
                                    cornerRadiusForClay = 36.dp,
                                ).clip(shape)
                            },
                        ),
                ) {
                    // The buttons sit a little low, under the progress line on top.
                    Row(
                        modifier = Modifier.fillMaxWidth().height(72.dp).padding(start = 9.dp, end = 9.dp, top = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        content = content,
                    )
                    if (floats) TopHighlight(style.isDark, Modifier.align(Alignment.TopCenter))
                    if (progress != null && brutal) {
                        // A bold bar along the top edge, over the frame.
                        ProgressLine(
                            progress = progress,
                            color = accent,
                            modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth().height(5.dp),
                        )
                    } else if (progress != null) {
                        ProgressLine(
                            progress = progress,
                            color = accent,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(start = 30.dp, end = 30.dp, top = 7.dp)
                                .fillMaxWidth()
                                .height(3.dp),
                        )
                    }
                }
            }
        }
        LyricsPlayerDockStyle.SPLIT_THREE_POD -> {
            // Three pods of one height: the side buttons in circles, the
            // middle in a pill with the progress line along its top.
            BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp)) {
                val pod = if (constraints.hasBoundedWidth) {
                    splitPodDp(maxWidth.value, listOfNotNull(start, end).size).dp
                } else {
                    POD_DP.dp
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(POD_GAP_DP.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    start?.let { Pod(CircleShape, Modifier.size(pod)) { it() } }
                    Pod(RoundedCornerShape(pod / 2), Modifier.weight(1f).height(pod)) {
                        if (progress != null) {
                            ProgressLine(
                                progress = progress,
                                color = accent,
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(horizontal = 26.dp, vertical = 3.dp)
                                    .fillMaxWidth()
                                    .height(3.dp),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                            horizontalArrangement = centerArrangement,
                            verticalAlignment = Alignment.CenterVertically,
                            content = center,
                        )
                    }
                    end?.let { Pod(CircleShape, Modifier.size(pod)) { it() } }
                }
            }
        }
        LyricsPlayerDockStyle.FRAMELESS_MINIMAL -> {
            // No box and no rule: the lyrics fade out under the buttons.
            Column(Modifier.fillMaxWidth()) {
                if (progress != null) {
                    ProgressLine(
                        progress = progress,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 14.dp).fillMaxWidth().height(3.dp),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth().height(70.dp).padding(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    content = content,
                )
            }
        }
    }
}

/**
 * Floating Glass's soft shadow: rings of shade a few dp around the dock
 * ([radius] its corner), drawn only outside it, so what shows through
 * the glass is unchanged.
 */
private fun Modifier.softDockShadow(radius: Dp, dark: Boolean): Modifier = drawBehind {
    val r = radius.toPx()
    val outline = Path().apply { addRoundRect(RoundRect(0f, 0f, size.width, size.height, CornerRadius(r))) }
    val spread = 7.dp.toPx()
    val drop = 1.dp.toPx()
    val steps = 7
    clipPath(outline, ClipOp.Difference) {
        for (i in 1..steps) {
            val grow = spread * i / steps
            drawRoundRect(
                color = Color.Black.copy(alpha = if (dark) 0.06f else 0.03f),
                topLeft = Offset(-grow, -grow + drop),
                size = Size(size.width + grow * 2, size.height + grow * 2),
                cornerRadius = CornerRadius(r + grow),
            )
        }
    }
}

/** A 1 dp light along the dock's top edge, fading at the ends, as if lit from above. */
@Composable
private fun TopHighlight(dark: Boolean, modifier: Modifier) {
    val light = Color.White.copy(alpha = if (dark) 0.22f else 0.9f)
    Box(
        modifier
            .padding(horizontal = 28.dp)
            .padding(top = 1.dp)
            .fillMaxWidth()
            .height(1.dp)
            .background(Brush.horizontalGradient(listOf(Color.Transparent, light, Color.Transparent))),
    )
}

@Composable
private fun Pod(shape: Shape, modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val style = LocalAppStyle.current
    Box(
        modifier = modifier.applyGlassOrStyleSurface(
            style = style,
            shape = shape,
            fillColor = style.navBg,
            borderWidth = 1.dp,
            borderColor = style.navBorder,
            cornerRadiusForClay = 30.dp,
        ).testTag(DOCK_POD_TEST_TAG),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

/** A plain round dock button (♥, ⛶), 48 dp. */
@Composable
private fun DockCircleButton(
    icon: ImageVector,
    description: String,
    tint: Color,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = description
                role = Role.Button
                onClick { onClick(); true }
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
    }
}

/**
 * ⏮ and ⏭ (the neighbouring hymns; TalkBack names their numbers) and
 * − / + while auto-scroll runs: 48 dp in the Next / Previous style
 * ([look]), dimmed when there is no hymn that way or the run is at its
 * shortest or longest.
 */
@Composable
private fun SideButton(
    icon: ImageVector,
    description: String,
    enabled: Boolean,
    look: SideLook,
    onClick: () -> Unit,
    side: NavSide? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    // Connected: the segment beside ▶ has round outer corners and small inner
    // ones; pressed, it widens outward and its inner corners round a little.
    val joined = look.connected && side != null
    val pressed by interaction.collectIsPressedAsState()
    val grow by animateDpAsState(if (joined && pressed) CONNECTED_PRESS_GROW_DP.dp else 0.dp, label = "navGrow")
    val inner by animateDpAsState(
        (if (joined && pressed) CONNECTED_INNER_PRESSED_DP else CONNECTED_INNER_DP).dp,
        label = "navInner",
    )
    val outer = CONNECTED_OUTER_DP.dp
    val shape: Shape = when {
        joined && side == NavSide.START -> RoundedCornerShape(topStart = outer, bottomStart = outer, topEnd = inner, bottomEnd = inner)
        joined -> RoundedCornerShape(topStart = inner, bottomStart = inner, topEnd = outer, bottomEnd = outer)
        else -> look.cornerDp?.let { RoundedCornerShape(it.dp) } ?: CircleShape
    }
    val fill = if (joined && pressed) look.fill?.copy(alpha = NAV_TINT_PRESSED) else look.fill
    val glyph = when {
        !look.glyph -> icon
        icon == Symbols.SkipPreviousFilled -> GlyphPrevious
        icon == Symbols.SkipNextFilled -> GlyphNext
        else -> icon
    }
    Box(
        modifier = Modifier
            .size(48.dp)
            // The press grows the drawn segment away from ▶, never the 48 dp target.
            .layout { measurable, constraints ->
                val extra = grow.roundToPx()
                val placeable = measurable.measure(constraints.copy(minWidth = constraints.minWidth + extra, maxWidth = constraints.maxWidth + extra))
                layout(constraints.maxWidth, placeable.height) { placeable.placeRelative(if (side == NavSide.START) -extra else 0, 0) }
            }
            .clip(shape)
            .then(if (fill != null) Modifier.background(fill) else Modifier)
            .then(if (look.edge != null) Modifier.border(look.edgeDp.dp, look.edge, shape) else Modifier)
            .clickable(interactionSource = interaction, indication = LocalIndication.current, enabled = enabled, role = Role.Button, onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = description
                role = Role.Button
                if (enabled) onClick { onClick(); true } else disabled()
            }
            // Always the same layer, only its alpha changing: `alpha()` adds a
            // layer when dimmed and none at full strength, and dropping it as
            // ⏭ turned on (once the next hymn was known) left its disc undrawn.
            .graphicsLayer { alpha = if (enabled) 1f else SIDE_DISABLED_ALPHA },
        contentAlignment = Alignment.Center,
    ) {
        Icon(glyph, contentDescription = null, tint = look.ink, modifier = Modifier.size(look.iconDp.dp))
    }
}

/**
 * The dock's play button (▶, ❚❚; 56 dp) and, at 48 dp, ■ Stop, in the
 * chosen Play / Pause / Stop style: a circle, or Squircle Studio's squircle.
 */
@Composable
private fun PlayButton(
    playButtonStyle: PlayButtonStyle,
    icon: ImageVector,
    description: String,
    state: String?,
    backdrops: List<Color>,
    onClick: () -> Unit,
    size: Dp = 56.dp,
) {
    val style = LocalAppStyle.current
    val primary = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val (shape, surface, content) = when (playButtonStyle) {
        PlayButtonStyle.SPOTIFY_CIRCLE -> Triple(
            CircleShape,
            Modifier.background(
                Brush.verticalGradient(listOf(lerp(primary, Color.White, 0.12f), lerp(primary, Color.Black, 0.10f))),
            ),
            style.pillActiveText,
        )
        PlayButtonStyle.APPLE_GLASS_ORB -> Triple(
            CircleShape,
            Modifier
                .background(Brush.verticalGradient(listOf(primary.copy(alpha = ORB_TINT_TOP), primary.copy(alpha = 0.10f))))
                .border(
                    width = 1.5.dp,
                    brush = Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = if (style.isDark) 0.55f else 0.95f), primary.copy(alpha = 0.45f)),
                    ),
                    shape = CircleShape,
                ),
            // The accent where it reads on its own tint, else the dock's text colour.
            remember(primary, onSurface, backdrops) { accentOnOwnTint(primary, ORB_TINT_TOP, backdrops, onSurface).second },
        )
        PlayButtonStyle.SQUIRCLE_STUDIO -> {
            val squircle = RoundedCornerShape(size * 2 / 7)
            Triple(
                squircle,
                Modifier
                    .background(if (style.isDark) Color(0xFF1E293B) else Color(0xFF0F172A))
                    .border(1.5.dp, primary.copy(alpha = 0.75f), squircle),
                Color.White,
            )
        }
        PlayButtonStyle.NEON_VINYL -> Triple(
            CircleShape,
            Modifier
                .background(Color(0xFF090D16))
                .border(
                    width = 2.dp,
                    brush = Brush.sweepGradient(listOf(primary, Color(0xFF38BDF8), Color(0xFFA855F7), primary)),
                    shape = CircleShape,
                ),
            Color(0xFF38BDF8),
        )
    }
    Box(
        modifier = Modifier
            .size(size)
            .clip(shape)
            .then(surface)
            .clickable(role = Role.Button, onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = description
                if (state != null) stateDescription = state
                role = Role.Button
                onClick { onClick(); true }
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(size * 15 / 28))
    }
}
