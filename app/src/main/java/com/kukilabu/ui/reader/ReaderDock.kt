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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kukilabu.app.R
import com.kukilabu.domain.AutoScrollMath
import com.kukilabu.domain.LyricsPlayerDockStyle
import com.kukilabu.domain.PlayButtonStyle
import com.kukilabu.ui.theme.LocalAppIcons
import com.kukilabu.ui.theme.LocalAppStyle
import com.kukilabu.ui.theme.applyGlassOrStyleSurface

/** What the lyrics page dock shows: its everyday buttons, a running auto-scroll, or a paused one. */
internal enum class DockMode { IDLE, RUNNING, PAUSED }

/**
 * The lyrics page dock: ♥ · ‹ n · ▶ Auto-scroll · n › · ⛶. While
 * auto-scroll runs the dock itself turns into − · ❚❚ m:ss left · +
 * (− slower, + faster) with a progress line and "Auto-scroll · 2:30"
 * above it; paused, the play button reads "Resume · m:ss". The
 * container follows Customize › Lyrics › Player Dock Style and the
 * play button its Play Button style.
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
    onSlower: () -> Unit,
    onFaster: () -> Unit,
    onEnterFocus: () -> Unit,
) {
    val style = LocalAppStyle.current
    val icons = LocalAppIcons.current
    val onSurface = MaterialTheme.colorScheme.onSurface
    Column(
        modifier = Modifier.fillMaxWidth().navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AnimatedContent(
            targetState = mode == DockMode.RUNNING,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "readerDock",
        ) { running ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (running) {
                    Text(
                        text = stringResource(R.string.reader_autoscroll_caption, AutoScrollMath.formatDuration(durationSec)),
                        fontSize = 14.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                    DockRow(
                        dockStyle = dockStyle,
                        progress = progress,
                        start = {
                            DockCircleButton(
                                icon = Icons.Rounded.Remove,
                                description = stringResource(R.string.reader_autoscroll_slower),
                                tint = onSurface,
                                size = 56.dp,
                                filled = true,
                                onClick = onSlower,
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
                                onClick = onPause,
                                modifier = Modifier.weight(1f),
                            )
                        },
                        end = {
                            DockCircleButton(
                                icon = Icons.Rounded.Add,
                                description = stringResource(R.string.reader_autoscroll_faster),
                                tint = onSurface,
                                size = 56.dp,
                                filled = true,
                                onClick = onFaster,
                            )
                        },
                    )
                } else {
                    DockRow(
                        dockStyle = dockStyle,
                        progress = null,
                        start = {
                            DockCircleButton(
                                icon = if (isFavourite) icons.favourites else icons.favouriteBorder,
                                description = stringResource(if (isFavourite) R.string.reader_fav_remove else R.string.reader_fav_add),
                                tint = if (isFavourite) style.heartColor else onSurface,
                                size = 44.dp,
                                filled = false,
                                onClick = onToggleFavourite,
                            )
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
                                onClick = onPrev,
                            )
                            val paused = mode == DockMode.PAUSED
                            val label = if (paused) {
                                stringResource(R.string.reader_autoscroll_resume, AutoScrollMath.formatDuration(remainingSec))
                            } else {
                                stringResource(R.string.reader_autoscroll)
                            }
                            PlayPill(
                                playButtonStyle = playButtonStyle,
                                icon = Icons.Rounded.PlayArrow,
                                label = label,
                                description = if (paused) label else stringResource(R.string.reader_autoscroll_play),
                                state = null,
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
                                onClick = onNext,
                            )
                        },
                        end = if (mode == DockMode.PAUSED) {
                            null
                        } else {
                            {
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

/** The dock's container in the chosen Player Dock Style, with [start] · [center] · [end]. */
@Composable
private fun DockRow(
    dockStyle: LyricsPlayerDockStyle,
    progress: (() -> Float)?,
    start: @Composable () -> Unit,
    center: @Composable RowScope.() -> Unit,
    end: (@Composable () -> Unit)?,
) {
    val style = LocalAppStyle.current
    val accent = MaterialTheme.colorScheme.primary
    val content: @Composable RowScope.() -> Unit = {
        start()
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
                                Modifier.clip(shape).background(style.cardBg).border(2.dp, ink, shape)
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
                    Pod(CircleShape) { start() }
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

/** A round dock button (♥, ⛶, −, +); [filled] gives it the soft disc − and + have. */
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
            .then(if (filled) Modifier.background(neighbourFill()) else Modifier)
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

@Composable
private fun neighbourFill(): Color {
    val style = LocalAppStyle.current
    return if (style.isDark) Color.White.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.85f)
}

/** "‹ 1" and "3 ›": the neighbouring hymns' numbers, at least 54 dp. */
@Composable
private fun NeighbourButton(text: String, description: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .heightIn(min = 54.dp)
            .widthIn(min = 54.dp)
            .clip(RoundedCornerShape(27.dp))
            .background(neighbourFill())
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
            fontSize = 16.5.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
    }
}

/** The dock's main pill (▶ Auto-scroll, ▶ Resume · 1:38, ❚❚ 1:38 left) in the chosen play button style. */
@Composable
private fun PlayPill(
    playButtonStyle: PlayButtonStyle,
    icon: ImageVector,
    label: String,
    description: String,
    state: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = LocalAppStyle.current
    val primary = MaterialTheme.colorScheme.primary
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
                .background(Brush.verticalGradient(listOf(primary.copy(alpha = 0.24f), primary.copy(alpha = 0.10f))))
                .border(
                    width = 1.5.dp,
                    brush = Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = if (style.isDark) 0.55f else 0.95f), primary.copy(alpha = 0.45f)),
                    ),
                    shape = pill,
                ),
            primary,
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
            .padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            text = label,
            fontSize = 16.5.sp,
            fontWeight = FontWeight.Bold,
            color = content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
