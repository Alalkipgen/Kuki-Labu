package com.kukilabu.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kukilabu.domain.SliderStyleVariant
import com.kukilabu.ui.theme.LocalAppStyle
import com.kukilabu.ui.theme.LocalUiVariants
import com.kukilabu.ui.theme.contrastRatio
import kotlin.math.roundToInt

/**
 * Custom sleek slider replacing the bulky Material 3 vertical-stick slider.
 * Adapts to all 5 user-selectable [SliderStyleVariant] designs and all 12 UI styles.
 */
@Composable
fun StyledSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
    steps: Int = 0,
    sliderStyle: SliderStyleVariant = LocalUiVariants.current.sliderStyle,
    /**
     * Called once when a tap or drag ends. Callers that persist a setting
     * keep the dragged value in local state and save it here, so a drag
     * writes the preferences file once instead of on every frame.
     */
    onValueChangeFinished: (() -> Unit)? = null,
    /**
     * Text for the value bubble shown above the thumb while the slider is
     * dragged (D-59), e.g. "22 sp" or "4:30". Null shows no bubble.
     */
    valueLabel: ((Float) -> String)? = null,
) {
    val style = LocalAppStyle.current
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val trackInactive = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (style.isDark) 0.28f else 0.18f)
    val thumbSurface = if (style.isDark) Color(0xFF0F172A) else Color.White

    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val currentOnFinished by rememberUpdatedState(onValueChangeFinished)
    val currentRange by rememberUpdatedState(valueRange)
    val currentSteps by rememberUpdatedState(steps)
    var widthPx by remember { mutableFloatStateOf(1f) }

    // A tick each time the value moves under the finger (D-56). Callers
    // snap to whole steps (1 sp, 10 s, 2 dp) and hand the value back, so
    // it only changes at a step.
    val haptics = rememberAppHaptics()
    val currentHaptics by rememberUpdatedState(haptics)
    var dragging by remember { mutableStateOf(false) }
    var tickedValue by remember { mutableFloatStateOf(value) }
    LaunchedEffect(value) {
        if (value != tickedValue) {
            if (dragging) currentHaptics.step()
            tickedValue = value
        }
    }

    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)

    // Same inset as drawStyledSlider, so a finger on the thumb maps to the
    // value under it and the bubble sits over the thumb.
    val padPx = with(LocalDensity.current) { SLIDER_PAD_X.toPx() }

    fun mapOffsetToValue(xPx: Float): Float {
        val usable = (widthPx - padPx * 2f).coerceAtLeast(1f)
        val rawFraction = ((xPx - padPx) / usable).coerceIn(0f, 1f)
        val range = currentRange
        val raw = range.start + rawFraction * (range.endInclusive - range.start)
        return if (currentSteps > 0) {
            val segments = currentSteps + 1
            val snappedFraction = (rawFraction * segments).roundToInt().toFloat() / segments
            (range.start + snappedFraction * (range.endInclusive - range.start))
                .coerceIn(range.start, range.endInclusive)
        } else {
            raw.coerceIn(range.start, range.endInclusive)
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(value.coerceIn(valueRange.start, valueRange.endInclusive), valueRange, steps)
                // A screen reader hears the value as the bubble shows it
                // ("22 sp", "4:30") rather than a bare percentage. A
                // stateDescription set by the caller's modifier wins.
                if (valueLabel != null) stateDescription = valueLabel(value)
                setProgress { requested ->
                    val range = currentRange
                    val bounded = requested.coerceIn(range.start, range.endInclusive)
                    val next = if (currentSteps > 0) {
                        val segments = currentSteps + 1
                        val fraction = (bounded - range.start) / (range.endInclusive - range.start).coerceAtLeast(0.0001f)
                        range.start + (fraction * segments).roundToInt().toFloat() / segments * (range.endInclusive - range.start)
                    } else bounded
                    currentOnValueChange(next)
                    currentOnFinished?.invoke()
                    true
                }
            }
            .onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    currentHaptics.step()
                    currentOnValueChange(mapOffsetToValue(offset.x))
                    currentOnFinished?.invoke()
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { dragging = true },
                    onDragEnd = {
                        dragging = false
                        currentOnFinished?.invoke()
                    },
                    onDragCancel = {
                        dragging = false
                        currentOnFinished?.invoke()
                    },
                ) { change, _ ->
                    change.consume()
                    currentOnValueChange(mapOffsetToValue(change.position.x))
                }
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawStyledSlider(
                fraction = fraction,
                variant = sliderStyle,
                primary = primary,
                secondary = secondary,
                inactive = trackInactive,
                onSurface = onSurface,
                thumbSurface = thumbSurface,
                steps = steps,
                isMini = false,
            )
        }
        if (dragging && valueLabel != null) {
            val bubbleGap = with(LocalDensity.current) { 6.dp.roundToPx() }
            Text(
                text = valueLabel(value),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onPrimary,
                maxLines = 1,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    // Placed outside the slider's own bounds, centred over
                    // the thumb and kept inside the track's width.
                    .layout { measurable, constraints ->
                        val placeable = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
                        layout(0, 0) {
                            val thumbX = padPx + (widthPx - padPx * 2f).coerceAtLeast(0f) * fraction
                            val maxX = (widthPx.toInt() - placeable.width).coerceAtLeast(0)
                            val x = (thumbX - placeable.width / 2f).roundToInt().coerceIn(0, maxX)
                            placeable.place(x, -placeable.height - bubbleGap)
                        }
                    }
                    // TalkBack already reads the value from the slider itself.
                    .clearAndSetSemantics { testTag = SLIDER_VALUE_BUBBLE_TEST_TAG }
                    .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(percent = 50))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
    }
}

/** The track's inset from each end; taps and drags map through the same inset. */
internal val SLIDER_PAD_X = 12.dp

/** Test tag of the value bubble shown while a slider is dragged. */
const val SLIDER_VALUE_BUBBLE_TEST_TAG = "slider_value_bubble"

/** Compact non-interactive visual sample of a [SliderStyleVariant] for Style Customizer cards. */
@Composable
fun MiniSliderPreview(
    variant: SliderStyleVariant,
    modifier: Modifier = Modifier,
    fraction: Float = 0.62f,
) {
    val style = LocalAppStyle.current
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val trackInactive = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (style.isDark) 0.30f else 0.22f)
    val thumbSurface = if (style.isDark) Color(0xFF0F172A) else Color.White

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(26.dp),
    ) {
        drawStyledSlider(
            fraction = fraction,
            variant = variant,
            primary = primary,
            secondary = secondary,
            inactive = trackInactive,
            onSurface = onSurface,
            thumbSurface = thumbSurface,
            steps = 4,
            isMini = true,
        )
    }
}

private fun DrawScope.drawStyledSlider(
    fraction: Float,
    variant: SliderStyleVariant,
    primary: Color,
    secondary: Color,
    inactive: Color,
    onSurface: Color,
    thumbSurface: Color,
    steps: Int,
    isMini: Boolean,
) {
    val padX = if (isMini) 8.dp.toPx() else SLIDER_PAD_X.toPx()
    val startX = padX
    val endX = (size.width - padX).coerceAtLeast(startX + 1f)
    val trackW = endX - startX
    val centerY = size.height / 2f
    val thumbX = startX + trackW * fraction

    when (variant) {
        SliderStyleVariant.SLIM_MINIMAL -> {
            val trackH = if (isMini) 3.dp.toPx() else 4.dp.toPx()
            drawLine(
                color = inactive,
                start = Offset(startX, centerY),
                end = Offset(endX, centerY),
                strokeWidth = trackH,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = primary,
                start = Offset(startX, centerY),
                end = Offset(thumbX, centerY),
                strokeWidth = trackH,
                cap = StrokeCap.Round,
            )
            val r = if (isMini) 6.dp.toPx() else 8.5.dp.toPx()
            drawCircle(color = primary.copy(alpha = 0.20f), radius = r + 3.dp.toPx(), center = Offset(thumbX, centerY))
            drawCircle(color = thumbSurface, radius = r, center = Offset(thumbX, centerY))
            drawCircle(color = primary, radius = r, center = Offset(thumbX, centerY), style = Stroke(width = 2.2.dp.toPx()))
            drawCircle(color = primary, radius = r * 0.42f, center = Offset(thumbX, centerY))
        }

        SliderStyleVariant.CAPSULE_FILL -> {
            val h = if (isMini) 10.dp.toPx() else 13.dp.toPx()
            val top = centerY - h / 2f
            val corner = CornerRadius(h / 2f, h / 2f)
            drawRoundRect(
                color = inactive,
                topLeft = Offset(startX, top),
                size = Size(trackW, h),
                cornerRadius = corner,
            )
            val fillW = (thumbX - startX).coerceAtLeast(h)
            drawRoundRect(
                brush = Brush.horizontalGradient(listOf(primary, secondary), startX = startX, endX = endX),
                topLeft = Offset(startX, top),
                size = Size(fillW.coerceAtMost(trackW), h),
                cornerRadius = corner,
            )
            val dotR = h * 0.28f
            val dotX = (startX + fillW - h / 2f).coerceIn(startX + h / 2f, endX - h / 2f)
            val fillAtDot = lerp(primary, secondary, ((dotX - startX) / (endX - startX)).coerceIn(0f, 1f))
            drawCircle(color = sliderDotColor(fillAtDot), radius = dotR, center = Offset(dotX, centerY))
        }

        SliderStyleVariant.STEPPED_TICKS -> {
            val trackH = if (isMini) 2.5.dp.toPx() else 3.5.dp.toPx()
            drawLine(
                color = inactive,
                start = Offset(startX, centerY),
                end = Offset(endX, centerY),
                strokeWidth = trackH,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = primary,
                start = Offset(startX, centerY),
                end = Offset(thumbX, centerY),
                strokeWidth = trackH,
                cap = StrokeCap.Round,
            )
            val tickCount = if (steps in 2..12) steps + 1 else 6
            val tickHalfH = if (isMini) 4.5.dp.toPx() else 6.dp.toPx()
            for (i in 0..tickCount) {
                val tx = startX + (trackW * i / tickCount.toFloat())
                val passed = tx <= thumbX + 1f
                drawLine(
                    color = if (passed) primary else inactive.copy(alpha = 0.7f),
                    start = Offset(tx, centerY - tickHalfH),
                    end = Offset(tx, centerY + tickHalfH),
                    strokeWidth = if (passed) 2.dp.toPx() else 1.5.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
            val pillW = if (isMini) 8.dp.toPx() else 11.dp.toPx()
            val pillH = if (isMini) 14.dp.toPx() else 19.dp.toPx()
            drawRoundRect(
                color = primary,
                topLeft = Offset(thumbX - pillW / 2f, centerY - pillH / 2f),
                size = Size(pillW, pillH),
                cornerRadius = CornerRadius(pillW / 2f, pillW / 2f),
            )
            drawCircle(color = sliderDotColor(primary), radius = 2.dp.toPx(), center = Offset(thumbX, centerY))
        }

        SliderStyleVariant.NEON_GLOW -> {
            val trackH = if (isMini) 3.5.dp.toPx() else 5.dp.toPx()
            drawLine(
                color = inactive,
                start = Offset(startX, centerY),
                end = Offset(endX, centerY),
                strokeWidth = trackH,
                cap = StrokeCap.Round,
            )
            val neonBrush = Brush.horizontalGradient(
                listOf(primary, Color(0xFF38BDF8), Color(0xFFA855F7)),
                startX = startX,
                endX = endX,
            )
            drawLine(
                brush = neonBrush,
                start = Offset(startX, centerY),
                end = Offset(thumbX, centerY),
                strokeWidth = trackH + 6.dp.toPx(),
                cap = StrokeCap.Round,
                alpha = 0.25f,
            )
            drawLine(
                brush = neonBrush,
                start = Offset(startX, centerY),
                end = Offset(thumbX, centerY),
                strokeWidth = trackH,
                cap = StrokeCap.Round,
            )
            val r = if (isMini) 6.dp.toPx() else 8.dp.toPx()
            drawCircle(color = Color(0xFF38BDF8).copy(alpha = 0.32f), radius = r + 4.dp.toPx(), center = Offset(thumbX, centerY))
            drawCircle(color = primary, radius = r, center = Offset(thumbX, centerY))
            drawCircle(color = sliderDotColor(primary), radius = r * 0.48f, center = Offset(thumbX, centerY))
        }

        SliderStyleVariant.CHUNKY_RETRO -> {
            val h = if (isMini) 9.dp.toPx() else 12.dp.toPx()
            val top = centerY - h / 2f
            val corner = CornerRadius(3.dp.toPx(), 3.dp.toPx())
            drawRoundRect(
                color = inactive,
                topLeft = Offset(startX, top),
                size = Size(trackW, h),
                cornerRadius = corner,
            )
            drawRoundRect(
                color = primary,
                topLeft = Offset(startX, top),
                size = Size((thumbX - startX).coerceAtLeast(2f), h),
                cornerRadius = corner,
            )
            drawRoundRect(
                color = onSurface.copy(alpha = 0.7f),
                topLeft = Offset(startX, top),
                size = Size(trackW, h),
                cornerRadius = corner,
                style = Stroke(width = 1.5.dp.toPx()),
            )
            val boxSize = if (isMini) 12.dp.toPx() else 17.dp.toPx()
            val boxTop = centerY - boxSize / 2f
            drawRoundRect(
                color = thumbSurface,
                topLeft = Offset(thumbX - boxSize / 2f, boxTop),
                size = Size(boxSize, boxSize),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
            )
            drawRoundRect(
                color = onSurface,
                topLeft = Offset(thumbX - boxSize / 2f, boxTop),
                size = Size(boxSize, boxSize),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                style = Stroke(width = 2.dp.toPx()),
            )
            drawCircle(color = primary, radius = boxSize * 0.22f, center = Offset(thumbX, centerY))
        }
    }
}

/**
 * The dot drawn on an accent-filled thumb or fill: white, unless a pale
 * accent would hide it (below the 3:1 non-text floor), then black.
 */
internal fun sliderDotColor(fill: Color): Color =
    if (contrastRatio(Color.White, fill) >= 3f) Color.White else Color.Black
