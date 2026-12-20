package com.kukilabu.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.util.lerp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext

/** How long a new App text size takes to fade in. */
internal const val APP_TEXT_SCALE_FADE_MS = 220

/**
 * Settings › App text size as the app draws it: the chosen size, reached
 * with a short cross-fade instead of in one frame. A new size moves every
 * label, row and button of the screen and of the open sheet at once (the
 * sheet grows or shrinks too), and in one frame that read as a flash, the
 * whole screen blinking as if it had reloaded. Now each window drawn
 * through [appTextScaleFade] first takes a picture of itself; the new
 * size is laid out under that picture, which fades out over
 * [APP_TEXT_SCALE_FADE_MS] while a sheet's height glides to its new one.
 * With Remove animations on, the size changes at once, as before.
 */
@Stable
class AppTextScaleFade internal constructor(initialPercent: Int) {

    /** The App text size, in percent, the app is drawn at now. */
    var percent by mutableIntStateOf(initialPercent)
        private set

    /** How far the new size has faded in: 0 under the old picture, 1 alone. */
    internal val progress = Animatable(1f)

    /** The windows that fade (the screen, an open sheet); only touched on the main thread. */
    internal val surfaces = mutableListOf<FadeSurface>()

    /** How many windows took a picture for the latest new size. */
    internal var lastPictures = 0
        private set

    /** True while a window's old picture is still fading out. */
    val fading: Boolean get() = surfaces.any { it.picture != null }

    internal suspend fun moveTo(target: Int) {
        if (target == percent) return
        val still = currentCoroutineContext()[MotionDurationScale]?.scaleFactor == 0f
        if (still) {
            clear()
            percent = target
            return
        }
        if (!fading) {
            // Every picture first, then all at once: a newer size arriving
            // half-way leaves no window covered and another not.
            val pictures = surfaces.toList().mapNotNull { surface ->
                val size = surface.layer.size
                if (size.width <= 0 || size.height <= 0) return@mapNotNull null
                val picture = try {
                    surface.layer.toImageBitmap()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    null
                }
                picture?.let { Triple(surface, it, size.height) }
            }
            lastPictures = pictures.size
            if (pictures.isEmpty()) {
                percent = target
                return
            }
            progress.snapTo(0f)
            pictures.forEach { (surface, picture, height) ->
                surface.fromHeight = height
                surface.picture = picture
            }
        }
        // A newer size while one fades keeps the old picture and fades
        // on to the newest layout.
        percent = target
        progress.animateTo(1f, tween(APP_TEXT_SCALE_FADE_MS, easing = FastOutSlowInEasing))
        clear()
    }

    private fun clear() {
        surfaces.forEach { it.picture = null }
    }
}

/** One window's content as [appTextScaleFade] draws it, and its picture while it fades. */
internal class FadeSurface(val layer: GraphicsLayer) {
    var picture by mutableStateOf<ImageBitmap?>(null)

    /** The content's height in px when the picture was taken. */
    var fromHeight = 0
}

/** The app's [AppTextScaleFade]; null (no fade) outside the app's root, as in tests and previews. */
val LocalAppTextScaleFade = staticCompositionLocalOf<AppTextScaleFade?> { null }

/**
 * The app's [AppTextScaleFade], following [targetPercent] (the saved App
 * text size). Give the app [AppTextScaleFade.percent], not the saved
 * size, so everything changes under the pictures together.
 */
@Composable
fun rememberAppTextScaleFade(targetPercent: Int): AppTextScaleFade {
    val fade = remember { AppTextScaleFade(targetPercent) }
    LaunchedEffect(fade, targetPercent) { fade.moveTo(targetPercent) }
    return fade
}

/**
 * Lets a window's content cross-fade to a new App text size (see
 * [AppTextScaleFade]): it is drawn through a layer that can be pictured,
 * with the old picture over it while it fades. With [glide], as on a
 * sheet, the content's height follows the fade from the old height to
 * the new one, so the sheet's top edge moves rather than jumps.
 */
@Composable
fun Modifier.appTextScaleFade(glide: Boolean = false): Modifier {
    val fade = LocalAppTextScaleFade.current ?: return this
    val layer = rememberGraphicsLayer()
    val surface = remember(layer) { FadeSurface(layer) }
    DisposableEffect(fade, surface) {
        fade.surfaces += surface
        onDispose {
            fade.surfaces -= surface
            surface.picture = null
        }
    }
    val glideHeight = if (glide) {
        Modifier.layout { measurable, constraints ->
            val placeable = measurable.measure(constraints)
            val from = surface.fromHeight
            val height = if (surface.picture != null && from > 0) {
                lerp(from, placeable.height, fade.progress.value)
                    .coerceIn(constraints.minHeight, constraints.maxHeight)
            } else {
                placeable.height
            }
            layout(placeable.width, height) { placeable.place(0, 0) }
        }
    } else {
        Modifier
    }
    return this
        .then(glideHeight)
        .drawWithContent {
            drawContent()
            surface.picture?.let { drawImage(it, alpha = 1f - fade.progress.value) }
        }
        // The content keeps a layer of its own, so the fading picture
        // does not draw the content again each frame.
        .graphicsLayer()
        .drawWithContent {
            layer.record { this@drawWithContent.drawContent() }
            drawLayer(layer)
        }
}
