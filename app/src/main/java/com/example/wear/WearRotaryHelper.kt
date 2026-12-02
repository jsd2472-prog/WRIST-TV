package com.example.wear

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.rotary.onRotaryScrollEvent
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ElectricCyan
import kotlinx.coroutines.launch
import kotlin.math.abs

class RotaryStepAccumulator(
    private val stepThresholdPx: Float = 48f
) {
    private var accumulatedPx: Float = 0f

    fun accumulate(deltaPixels: Float): Int {
        if (deltaPixels == 0f || stepThresholdPx <= 0f) return 0
        if ((accumulatedPx > 0f && deltaPixels < 0f) || (accumulatedPx < 0f && deltaPixels > 0f)) {
            accumulatedPx = 0f
        }
        accumulatedPx += deltaPixels
        var steps = 0
        while (accumulatedPx >= stepThresholdPx) {
            accumulatedPx -= stepThresholdPx
            steps += 1
        }
        while (accumulatedPx <= -stepThresholdPx) {
            accumulatedPx += stepThresholdPx
            steps -= 1
        }
        return steps
    }

    fun reset() {
        accumulatedPx = 0f
    }
}

@Composable
fun Modifier.wearRotaryAction(
    active: Boolean,
    stepThresholdPx: Float = 48f,
    onStep: (Int) -> Unit
): Modifier {
    val focusRequester = remember { FocusRequester() }
    val accumulator = remember(stepThresholdPx) { RotaryStepAccumulator(stepThresholdPx) }
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(active) {
        if (active) {
            accumulator.reset()
            runCatching { focusRequester.requestFocus() }
        }
    }

    return this
        .onRotaryScrollEvent { event ->
            if (!active) return@onRotaryScrollEvent false
            val steps = accumulator.accumulate(event.verticalScrollPixels)
            if (steps != 0) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                val direction = if (steps > 0) 1 else -1
                val count = abs(steps).coerceAtMost(3)
                repeat(count) { onStep(direction) }
            }
            true
        }
        .focusRequester(focusRequester)
        .focusable()
}

@Composable
fun Modifier.wearRotaryScroll(
    scrollState: ScrollState,
    active: Boolean = true
): Modifier {
    val focusRequester = remember { FocusRequester() }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(active) {
        if (active) {
            runCatching { focusRequester.requestFocus() }
        }
    }

    return this
        .onRotaryScrollEvent { event ->
            if (!active) return@onRotaryScrollEvent false
            coroutineScope.launch {
                scrollState.scrollBy(event.verticalScrollPixels)
            }
            true
        }
        .focusRequester(focusRequester)
        .focusable()
}

@Composable
fun Modifier.wearRotaryLazyScroll(
    lazyListState: LazyListState,
    active: Boolean = true
): Modifier {
    val focusRequester = remember { FocusRequester() }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(active) {
        if (active) {
            runCatching { focusRequester.requestFocus() }
        }
    }

    return this
        .onRotaryScrollEvent { event ->
            if (!active) return@onRotaryScrollEvent false
            coroutineScope.launch {
                lazyListState.scrollBy(event.verticalScrollPixels)
            }
            true
        }
        .focusRequester(focusRequester)
        .focusable()
}

@Composable
fun WearEdgeScrollIndicator(
    progressFraction: Float,
    thumbFraction: Float,
    isVisible: Boolean,
    isRoundViewport: Boolean,
    modifier: Modifier = Modifier
) {
    val alpha by animateFloatAsState(
        targetValue = if (isVisible) 0.9f else 0.3f,
        animationSpec = tween(220),
        label = "wear_scroll_alpha"
    )
    val clampedProgress = progressFraction.coerceIn(0f, 1f)
    val clampedThumb = thumbFraction.coerceIn(0.15f, 0.75f)

    Canvas(modifier = modifier.fillMaxSize()) {
        val strokePx = 3.dp.toPx()
        if (isRoundViewport) {
            val inset = 6.dp.toPx()
            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
            val topLeft = Offset(inset, inset)
            val trackSweep = 64f
            val startAngle = -32f
            drawArc(
                color = Color.White.copy(alpha = 0.14f * alpha),
                startAngle = startAngle,
                sweepAngle = trackSweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            val thumbSweep = trackSweep * clampedThumb
            val thumbStart = startAngle + (trackSweep - thumbSweep) * clampedProgress
            drawArc(
                color = ElectricCyan.copy(alpha = alpha),
                startAngle = thumbStart,
                sweepAngle = thumbSweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        } else {
            val x = size.width - 5.dp.toPx()
            val top = size.height * 0.22f
            val bottom = size.height * 0.78f
            val trackHeight = (bottom - top).coerceAtLeast(1f)
            drawLine(
                color = Color.White.copy(alpha = 0.14f * alpha),
                start = Offset(x, top),
                end = Offset(x, bottom),
                strokeWidth = strokePx,
                cap = StrokeCap.Round
            )
            val thumbHeight = trackHeight * clampedThumb
            val thumbTop = top + (trackHeight - thumbHeight) * clampedProgress
            drawLine(
                color = ElectricCyan.copy(alpha = alpha),
                start = Offset(x, thumbTop),
                end = Offset(x, thumbTop + thumbHeight),
                strokeWidth = strokePx,
                cap = StrokeCap.Round
            )
        }
    }
}
