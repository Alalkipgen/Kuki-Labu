package com.kukilabu.ui.reader

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kukilabu.app.R
import com.kukilabu.domain.AutoScrollMath
import com.kukilabu.domain.LyricsPlayerDockStyle
import com.kukilabu.domain.PlayButtonStyle
import com.kukilabu.ui.components.FitRow
import com.kukilabu.ui.theme.AppStyleSpec
import com.kukilabu.ui.theme.AppType
import com.kukilabu.ui.theme.LocalAppIcons
import com.kukilabu.ui.theme.LocalAppStyle
import com.kukilabu.ui.theme.SurfaceKind
import com.kukilabu.ui.theme.applyGlassOrStyleSurface
import com.kukilabu.ui.theme.contrastRatio
import com.kukilabu.ui.theme.frostedGlassColors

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

/** The soft fill of the dock's side buttons (‹ n, n ›, −10s, +10s). */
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

/** The Glass Orb's accent tint at its top; it fades to a weaker one below, so the label is measured on this. */
internal const val ORB_TINT_TOP = 0.24f

/** What the lyrics page dock shows: its everyday buttons, a running auto-scroll, or a paused one. */
internal enum class DockMode { IDLE, RUNNING, PAUSED }

/**
 * The lyrics page dock: ♥ · ‹ n · ▶ Auto · n › · ⛶. While auto-scroll
 * runs the dock itself turns into −10s · ❚❚ m:ss left · +10s (− a
 * shorter run, so faster; + a longer one, so slower) with a progress
 * line and "Auto-scroll · total 2:30" above it. Paused, it reads
 * ‹ · ▶ Resume · › · × (Stop) under "Paused · m:ss left", and ♥ steps
 * aside until the run ends. The container follows Customize › Lyrics ›
 * Player Dock Style and the play button its Play Button style.
 */
@Composable
internal fun ReaderDock(
    mode: DockMode,
    dockStyle: LyricsPlayerDockStyle,
    playButtonStyle: PlayButtonStyle,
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
    val sideEdge = remember(style, playBackdrops) { neighbourEdge(style, playBackdrops) }
    val step = AutoScrollMath.DURATION_STEP_SEC
    Column(
        modifier = modifier.fillMaxWidth().testTag(READER_DOCK_TEST_TAG).navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AnimatedContent(
            targetState = mode,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "readerDock",
        ) { shown ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                when (shown) {
                    DockMode.RUNNING -> {
                        DockCaption(R.string.reader_autoscroll_caption, AutoScrollMath.formatDuration(durationSec))
                        DockRow(
                            dockStyle = dockStyle,
                            progress = progress,
                            start = {
                                StepButton(
                                    value = stringResource(R.string.reader_autoscroll_step_less, step),
                                    hint = stringResource(R.string.reader_autoscroll_faster_short),
                                    description = stringResource(R.string.reader_autoscroll_faster, step),
                                    enabled = durationSec > AutoScrollMath.MIN_DURATION_SEC,
                                    edge = sideEdge,
                                    onClick = onFaster,
                                )
                            },
                            center = {
                                val label = if (countdownSec > 0) {
                                    stringResource(R.string.reader_autoscroll_starting, countdownSec)
                                } else {
                                    stringResource(R.string.reader_autoscroll_left, AutoScrollMath.formatDuration(remainingSec))
                                }
                                PlayPill(
                                    playButtonStyle = playButtonStyle,
                                    icon = Icons.Rounded.Pause,
                                    label = label,
                                    description = stringResource(R.string.reader_autoscroll_pause),
                                    state = label,
                                    backdrops = playBackdrops,
                                    onClick = onPause,
                                    modifier = Modifier.weight(1f),
                                )
                            },
                            end = {
                                StepButton(
                                    value = stringResource(R.string.reader_autoscroll_step_more, step),
                                    hint = stringResource(R.string.reader_autoscroll_slower_short),
                                    description = stringResource(R.string.reader_autoscroll_slower, step),
                                    enabled = durationSec < AutoScrollMath.MAX_DURATION_SEC,
                                    edge = sideEdge,
                                    onClick = onSlower,
                                )
                            },
                        )
                    }
                    DockMode.PAUSED, DockMode.IDLE -> {
                        val paused = shown == DockMode.PAUSED
                        if (paused) {
                            DockCaption(R.string.reader_autoscroll_paused, AutoScrollMath.formatDuration(remainingSec))
                        }
                        DockRow(
                            dockStyle = dockStyle,
                            progress = if (paused) progress else null,
                            // Paused, ♥ makes room for Stop; it is back when the run ends.
                            start = if (paused) {
                                null
                            } else {
                                {
                                    DockCircleButton(
                                        icon = if (isFavourite) icons.favourites else icons.favouriteBorder,
                                        description = stringResource(
                                            if (isFavourite) R.string.reader_fav_remove else R.string.reader_fav_add,
                                        ),
                                        tint = if (isFavourite) style.heartColor else onSurface,
                                        size = 44.dp,
                                        filled = false,
                                        onClick = onToggleFavourite,
                                    )
                                }
                            },
                            center = {
                                NeighbourButton(
                                    text = if (prevNumber != null) "‹ $prevNumber" else "‹",
                                    description = if (prevNumber != null) {
                                        stringResource(R.string.reader_prev_number, prevNumber)
                                    } else {
                                        stringResource(R.string.reader_prev)
                                    },
                                    enabled = prevNumber != null,
                                    edge = sideEdge,
                                    onClick = onPrev,
                                )
                                PlayPill(
                                    playButtonStyle = playButtonStyle,
                                    icon = Icons.Rounded.PlayArrow,
                                    label = stringResource(
                                        if (paused) R.string.reader_autoscroll_resume else R.string.reader_autoscroll_short,
                                    ),
                                    description = stringResource(
                                        if (paused) R.string.reader_autoscroll_resume_play else R.string.reader_autoscroll_play,
                                    ),
                                    state = null,
                                    backdrops = playBackdrops,
                                    onClick = onPlay,
                                    modifier = Modifier.weight(1f),
                                )
                                NeighbourButton(
                                    text = if (nextNumber != null) "$nextNumber ›" else "›",
                                    description = if (nextNumber != null) {
                                        stringResource(R.string.reader_next_number, nextNumber)
                                    } else {
                                        stringResource(R.string.reader_next)
                                    },
                                    enabled = nextNumber != null,
                                    edge = sideEdge,
                                    onClick = onNext,
                                )
                            },
                            end = {
                                if (paused) {
                                    DockCircleButton(
                                        icon = Icons.Rounded.Close,
                                        description = stringResource(R.string.reader_autoscroll_stop),
                                        tint = onSurface,
                                        size = 44.dp,
                                        filled = false,
                                        onClick = onStop,
                                    )
                                } else {
                                    DockCircleButton(
                                        icon = icons.fullscreen,
                                        description = stringResource(R.string.reader_focus_enter),
                                        tint = onSurface,
                                        size = 44.dp,
                                        filled = false,
                                        onClick = onEnterFocus,
                                    )
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

/** "Auto-scroll · total 2:30" or "Paused · 0:19 left" above the dock, the time in bold. */
@Composable
private fun DockCaption(template: Int, value: String) {
    val text = stringResource(template, value)
    val strong = MaterialTheme.colorScheme.onSurface
    val annotated = remember(text, value, strong) {
        buildAnnotatedString {
            append(text)
            val at = text.lastIndexOf(value)
            if (at >= 0) addStyle(SpanStyle(color = strong, fontWeight = FontWeight.SemiBold), at, at + value.length)
        }
    }
    Text(
        text = annotated,
        style = AppType.supporting,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(top = 4.dp, start = 16.dp, end = 16.dp),
    )
}

/** The dock's container in the chosen Player Dock Style, with [start] · [center] · [end]. */
@Composable
private fun DockRow(
    dockStyle: LyricsPlayerDockStyle,
    progress: (() -> Float)?,
    start: (@Composable () -> Unit)?,
    center: @Composable RowScope.() -> Unit,
    end: (@Composable () -> Unit)?,
) {
    val style = LocalAppStyle.current
    val accent = MaterialTheme.colorScheme.primary
    val content: @Composable RowScope.() -> Unit = {
        start?.invoke()
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = center,
        )
        end?.invoke()
    }
    when (dockStyle) {
        LyricsPlayerDockStyle.FLOATING_GLASS, LyricsPlayerDockStyle.NEO_BRUTAL -> {
            val brutal = dockStyle == LyricsPlayerDockStyle.NEO_BRUTAL
            val shape: Shape = if (brutal) RoundedCornerShape(10.dp) else RoundedCornerShape(36.dp)
            val ink = if (style.isDark) Color(0xFFF8FAFC) else Color(0xFF0F172A)
            Box(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp)) {
                if (brutal) {
                    Box(
                        Modifier
                            .matchParentSize()
                            .offset(x = 3.5.dp, y = 3.5.dp)
                            .clip(shape)
                            .background(ink),
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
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
                    Row(
                        modifier = Modifier.fillMaxWidth().height(72.dp).padding(horizontal = 9.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        content = content,
                    )
                    if (progress != null) {
                        ProgressLine(
                            progress = progress,
                            color = accent,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(horizontal = 30.dp, vertical = 3.dp)
                                .fillMaxWidth()
                                .height(3.dp),
                        )
                    }
                }
            }
        }
        LyricsPlayerDockStyle.SPLIT_THREE_POD -> {
            // Three pods: the side buttons in their own circles, the middle in a pill.
            Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    start?.let { Pod(CircleShape) { it() } }
                    Pod(RoundedCornerShape(34.dp), Modifier.weight(1f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(6.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            content = center,
                        )
                    }
                    end?.let { Pod(CircleShape) { it() } }
                }
                if (progress != null) {
                    ProgressLine(
                        progress = progress,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 30.dp, vertical = 6.dp).fillMaxWidth().height(3.dp),
                    )
                }
            }
        }
        LyricsPlayerDockStyle.FRAMELESS_MINIMAL -> {
            Column(Modifier.fillMaxWidth()) {
                HorizontalDivider(
                    thickness = 0.75.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                )
                if (progress != null) {
                    ProgressLine(progress = progress, color = accent, modifier = Modifier.fillMaxWidth().height(3.dp))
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

@Composable
private fun Pod(shape: Shape, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val style = LocalAppStyle.current
    Box(
        modifier = modifier.applyGlassOrStyleSurface(
            style = style,
            shape = shape,
            fillColor = style.navBg,
            borderWidth = 1.dp,
            borderColor = style.navBorder,
            cornerRadiusForClay = 30.dp,
        ),
        contentAlignment = Alignment.Center,
    ) { content() }
}

/** A round dock button (♥, ⛶, ×); [filled] gives it a soft disc. */
@Composable
private fun DockCircleButton(
    icon: ImageVector,
    description: String,
    tint: Color,
    size: Dp,
    filled: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .then(if (filled) Modifier.background(neighbourFill(LocalAppStyle.current)) else Modifier)
            .clickable(role = Role.Button, onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = description
                role = Role.Button
                onClick { onClick(); true }
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(if (filled) 26.dp else 24.dp))
    }
}

/**
 * −10s / +10s while auto-scroll runs: the change on top, what it does
 * ("faster", "slower") below; dimmed at the shortest or longest run.
 */
@Composable
private fun StepButton(value: String, hint: String, description: String, enabled: Boolean, edge: Color?, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .heightIn(min = 56.dp)
            .widthIn(min = 58.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(neighbourFill(LocalAppStyle.current))
            .sideEdge(edge, RoundedCornerShape(28.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = description
                role = Role.Button
                if (enabled) onClick { onClick(); true } else disabled()
            }
            .alpha(if (enabled) 1f else 0.38f)
            .padding(horizontal = 7.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = value,
            fontSize = 15.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
        Text(
            text = hint,
            fontSize = 11.sp,
            lineHeight = 12.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

/** A side button's [edge] where it has one, see [neighbourEdge]. */
private fun Modifier.sideEdge(edge: Color?, shape: Shape): Modifier =
    if (edge != null) border(1.dp, edge, shape) else this

/** "‹ 1" and "3 ›": the neighbouring hymns' numbers, at least 54 dp. */
@Composable
private fun NeighbourButton(text: String, description: String, enabled: Boolean, edge: Color?, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .heightIn(min = 54.dp)
            .widthIn(min = 54.dp)
            .clip(RoundedCornerShape(27.dp))
            .background(neighbourFill(LocalAppStyle.current))
            .sideEdge(edge, RoundedCornerShape(27.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = description
                role = Role.Button
                if (enabled) onClick { onClick(); true } else disabled()
            }
            .alpha(if (enabled) 1f else 0.4f)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = AppType.button,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
    }
}

/** The dock's main pill (▶ Auto, ▶ Resume, ❚❚ 1:38 left) in the chosen play button style. */
@Composable
private fun PlayPill(
    playButtonStyle: PlayButtonStyle,
    icon: ImageVector,
    label: String,
    description: String,
    state: String?,
    backdrops: List<Color>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = LocalAppStyle.current
    val primary = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val pill = RoundedCornerShape(27.dp)
    val (shape, surface, content) = when (playButtonStyle) {
        PlayButtonStyle.SPOTIFY_CIRCLE -> Triple(
            pill,
            Modifier.background(
                Brush.verticalGradient(listOf(lerp(primary, Color.White, 0.12f), lerp(primary, Color.Black, 0.10f))),
            ),
            style.pillActiveText,
        )
        PlayButtonStyle.APPLE_GLASS_ORB -> Triple(
            pill,
            Modifier
                .background(Brush.verticalGradient(listOf(primary.copy(alpha = ORB_TINT_TOP), primary.copy(alpha = 0.10f))))
                .border(
                    width = 1.5.dp,
                    brush = Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = if (style.isDark) 0.55f else 0.95f), primary.copy(alpha = 0.45f)),
                    ),
                    shape = pill,
                ),
            // The accent where it reads on its own tint, else the dock's text colour.
            remember(primary, onSurface, backdrops) { accentOnOwnTint(primary, ORB_TINT_TOP, backdrops, onSurface).second },
        )
        PlayButtonStyle.SQUIRCLE_STUDIO -> {
            val squircle = RoundedCornerShape(14.dp)
            Triple(
                squircle,
                Modifier
                    .background(if (style.isDark) Color(0xFF1E293B) else Color(0xFF0F172A))
                    .border(1.5.dp, primary.copy(alpha = 0.75f), squircle),
                Color.White,
            )
        }
        PlayButtonStyle.NEON_VINYL -> Triple(
            pill,
            Modifier
                .background(Color(0xFF090D16))
                .border(
                    width = 2.dp,
                    brush = Brush.sweepGradient(listOf(primary, Color(0xFF38BDF8), Color(0xFFA855F7), primary)),
                    shape = pill,
                ),
            Color(0xFF38BDF8),
        )
    }
    Row(
        modifier = modifier
            .heightIn(min = 54.dp)
            .clip(shape)
            .then(surface)
            .clickable(role = Role.Button, onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = description
                if (state != null) stateDescription = state
                role = Role.Button
                onClick { onClick(); true }
            }
            .padding(horizontal = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // At large text the label steps aside rather than showing "▶ A…".
        FitRow(dropOrder = listOf(1)) {
            Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(24.dp))
            Text(text = label, style = AppType.button, color = content, maxLines = 1, softWrap = false)
        }
    }
}
