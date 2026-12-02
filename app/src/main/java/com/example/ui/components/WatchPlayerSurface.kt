package com.example.ui.components

import androidx.annotation.OptIn
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SignalWifiOff
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.compose.ContentFrame
import androidx.media3.ui.compose.SURFACE_TYPE_TEXTURE_VIEW
import com.example.R
import com.example.model.LiveChannel
import com.example.model.PlaybackPhase
import com.example.model.PlayerTelemetry
import com.example.model.VideoScaleMode
import com.example.ui.theme.AmberSignal
import com.example.ui.theme.BroadcastCrimson
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.OledBlack
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.wear.WearLayoutPolicy
import kotlin.math.abs

@OptIn(UnstableApi::class)
@Composable
fun WatchPlayerSurface(
    player: ExoPlayer?,
    activeChannel: LiveChannel,
    telemetry: PlayerTelemetry,
    scaleMode: VideoScaleMode,
    brightnessFraction: Float,
    isLowPowerActive: Boolean = false,
    isActualWatchScreen: Boolean = false,
    isRoundViewport: Boolean = true,
    viewportSize: Dp = 227.dp,
    onSingleTap: () -> Unit,
    onDoubleTapCenter: () -> Unit,
    onDoubleTapLeft: () -> Unit,
    onDoubleTapRight: () -> Unit,
    onSwipeNextChannel: () -> Unit,
    onSwipePrevChannel: () -> Unit,
    onHorizontalSwipePreview: (Int) -> Unit,
    onSwipeUpFromBottom: () -> Unit,
    onSwipeDownFromTop: () -> Unit,
    onVerticalVolumeDrag: (Float) -> Unit,
    onVerticalBrightnessDrag: (Float) -> Unit,
    onPinchScaleChange: (VideoScaleMode) -> Unit,
    onRetry: () -> Unit,
    onNextChannel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val contentScale = if (scaleMode == VideoScaleMode.FILL) {
        ContentScale.Crop
    } else {
        ContentScale.Fit
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(OledBlack)
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { onSingleTap() },
                    onDoubleTap = { offset ->
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        val third = size.width / 3f
                        when {
                            offset.x < third -> onDoubleTapLeft()
                            offset.x > third * 2f -> onDoubleTapRight()
                            else -> onDoubleTapCenter()
                        }
                    }
                )
            }
            .pointerInput(scaleMode, isActualWatchScreen) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val startPos = down.position
                    val isWearSystemBackEdge = isActualWatchScreen && startPos.x < 18.dp.toPx()
                    var totalDx = 0f
                    var totalDy = 0f
                    var gestureAxis = 0 // 0 = undecided, 1 = horizontal, 2 = vertical
                    var isPinch = false
                    var cumulativeZoom = 1f
                    var hasTriggeredVerticalEdge = false
                    val touchSlop = 22f

                    while (true) {
                        val event = awaitPointerEvent()
                        val pressedPointers = event.changes.count { it.pressed }
                        if (pressedPointers == 0) {
                            if (gestureAxis == 1 && !isWearSystemBackEdge) {
                                val zapThreshold = size.width * 0.22f
                                if (totalDx <= -zapThreshold) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onSwipeNextChannel()
                                } else if (totalDx >= zapThreshold) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onSwipePrevChannel()
                                } else {
                                    onHorizontalSwipePreview(0)
                                }
                            }
                            break
                        }

                        if (pressedPointers >= 2) {
                            isPinch = true
                            val zoom = event.calculateZoom()
                            cumulativeZoom *= zoom
                            event.changes.forEach { it.consume() }
                            if (cumulativeZoom > 1.16f && scaleMode != VideoScaleMode.FILL) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onPinchScaleChange(VideoScaleMode.FILL)
                                cumulativeZoom = 1f
                            } else if (cumulativeZoom < 0.86f && scaleMode != VideoScaleMode.FIT) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onPinchScaleChange(VideoScaleMode.FIT)
                                cumulativeZoom = 1f
                            }
                            continue
                        }

                        if (isPinch) continue

                        val change = event.changes.firstOrNull() ?: continue
                        val delta = change.positionChange()
                        totalDx += delta.x
                        totalDy += delta.y

                        if (gestureAxis == 0) {
                            if (abs(totalDx) > touchSlop || abs(totalDy) > touchSlop) {
                                gestureAxis = if (abs(totalDx) > abs(totalDy) * 1.15f) 1 else 2
                            }
                        }

                        if (gestureAxis == 1) {
                            if (isWearSystemBackEdge) {
                                continue
                            }
                            change.consume()
                            val previewDir = when {
                                totalDx <= -size.width * 0.14f -> -1
                                totalDx >= size.width * 0.14f -> 1
                                else -> 0
                            }
                            onHorizontalSwipePreview(previewDir)
                        } else if (gestureAxis == 2 && !hasTriggeredVerticalEdge) {
                            change.consume()
                            val fromBottomEdge = startPos.y > size.height * 0.78f
                            val fromTopEdge = startPos.y < size.height * 0.22f
                            if (fromBottomEdge && totalDy < -48f) {
                                hasTriggeredVerticalEdge = true
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onSwipeUpFromBottom()
                            } else if (fromTopEdge && totalDy > 48f) {
                                hasTriggeredVerticalEdge = true
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onSwipeDownFromTop()
                            } else if (!fromBottomEdge && !fromTopEdge) {
                                val normalizedDelta = -delta.y / (size.height * 0.75f).coerceAtLeast(1f)
                                if (startPos.x >= size.width * 0.5f) {
                                    onVerticalVolumeDrag(normalizedDelta)
                                } else {
                                    onVerticalBrightnessDrag(normalizedDelta)
                                }
                            }
                        }
                    }
                }
            }
            .testTag("watch_player_surface")
    ) {
        // TextureView guarantees clean circular clipping inside round watch screens
        ContentFrame(
            player = player,
            modifier = Modifier.fillMaxSize(),
            surfaceType = SURFACE_TYPE_TEXTURE_VIEW,
            contentScale = contentScale,
            keepContentOnReset = false,
            shutter = {
                BroadcastStandbyShutter(
                    channel = activeChannel,
                    phase = if (telemetry.phase == PlaybackPhase.OFFLINE) {
                        PlaybackPhase.OFFLINE
                    } else {
                        PlaybackPhase.CONNECTING
                    },
                    errorMessage = null,
                    isLowPowerActive = isLowPowerActive,
                    isRoundViewport = isRoundViewport,
                    viewportSize = viewportSize,
                    onRetry = onRetry,
                    onNextChannel = onNextChannel
                )
            }
        )

        // Show signal standby / offline / error state cleanly over shutter
        if (telemetry.phase == PlaybackPhase.CONNECTING ||
            telemetry.phase == PlaybackPhase.BUFFERING ||
            telemetry.phase == PlaybackPhase.OFFLINE ||
            telemetry.phase == PlaybackPhase.ERROR
        ) {
            BroadcastStandbyShutter(
                channel = activeChannel,
                phase = telemetry.phase,
                errorMessage = telemetry.errorMessage,
                isLowPowerActive = isLowPowerActive,
                isRoundViewport = isRoundViewport,
                viewportSize = viewportSize,
                onRetry = onRetry,
                onNextChannel = onNextChannel,
                translucentForBuffering = telemetry.phase == PlaybackPhase.BUFFERING
            )
        }

        // Software brightness dimmer overlay matching left-side brightness gesture
        val dimAlpha = ((1f - brightnessFraction) * 0.65f).coerceIn(0f, 0.65f)
        if (dimAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = dimAlpha))
            )
        }
    }
}

@Composable
private fun BroadcastStandbyShutter(
    channel: LiveChannel,
    phase: PlaybackPhase,
    errorMessage: String?,
    isLowPowerActive: Boolean,
    isRoundViewport: Boolean,
    viewportSize: Dp,
    onRetry: () -> Unit,
    onNextChannel: () -> Unit,
    translucentForBuffering: Boolean = false
) {
    val metrics = WearLayoutPolicy.computeMetrics(
        viewportMinDp = viewportSize.value,
        isRoundViewport = isRoundViewport
    )
    val infiniteTransition = rememberInfiniteTransition(label = "signal_sweep")
    val sweepAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isLowPowerActive) 2400 else 1150, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sweep_angle"
    )
    val accent = Color(channel.accentHex)

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.fillMaxSize()
    ) {
        if (!translucentForBuffering) {
            Image(
                painter = painterResource(id = R.drawable.img_signal_backdrop),
                contentDescription = stringResource(R.string.cd_signal_backdrop),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.45f),
                                Color.Black.copy(alpha = 0.85f)
                            )
                        )
                    )
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.42f))
            )
        }

        when (phase) {
            PlaybackPhase.OFFLINE -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .padding(horizontal = metrics.safeHorizontalPadDp.dp)
                        .testTag("offline_standby_overlay")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(if (metrics.isCompactWatch) 52.dp else 62.dp)
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawCircle(
                                color = AmberSignal.copy(alpha = 0.2f),
                                style = Stroke(width = 3.dp.toPx())
                            )
                            drawArc(
                                color = AmberSignal,
                                startAngle = sweepAngle,
                                sweepAngle = 80f,
                                useCenter = false,
                                style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.SignalWifiOff,
                            contentDescription = null,
                            tint = AmberSignal,
                            modifier = Modifier.size(if (metrics.isCompactWatch) 20.dp else 24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.label_waiting_network),
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberSignal,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = stringResource(R.string.label_auto_reconnect),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            PlaybackPhase.ERROR -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .padding(horizontal = metrics.safeHorizontalPadDp.dp)
                        .testTag("error_recovery_overlay")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SignalWifiOff,
                        contentDescription = null,
                        tint = BroadcastCrimson,
                        modifier = Modifier.size(if (metrics.isCompactWatch) 22.dp else 28.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = channel.callSign,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = errorMessage ?: "Signal interrupted",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(
                            if (metrics.isCompactWatch) 6.dp else 8.dp,
                            Alignment.CenterHorizontally
                        ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = onRetry,
                            shape = CircleShape,
                            contentPadding = PaddingValues(
                                horizontal = if (metrics.isCompactWatch) 10.dp else 12.dp,
                                vertical = 6.dp
                            ),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ElectricCyan,
                                contentColor = OledBlack
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("retry_stream_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = stringResource(R.string.cd_retry),
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "Retry",
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                softWrap = false
                            )
                        }

                        OutlinedButton(
                            onClick = onNextChannel,
                            shape = CircleShape,
                            contentPadding = PaddingValues(
                                horizontal = if (metrics.isCompactWatch) 10.dp else 12.dp,
                                vertical = 6.dp
                            ),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = CharcoalElevated,
                                contentColor = TextPrimary
                            ),
                            border = androidx.compose.foundation.BorderStroke(1.dp, HairlineBorder),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("error_next_channel_button")
                        ) {
                            Text(
                                text = stringResource(R.string.label_next_short),
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                softWrap = false
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Icon(
                                imageVector = Icons.Rounded.SkipNext,
                                contentDescription = stringResource(R.string.cd_error_next_channel),
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }

            else -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(64.dp)
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawCircle(
                                color = Color.White.copy(alpha = 0.14f),
                                style = Stroke(width = 3.dp.toPx())
                            )
                            drawArc(
                                color = accent,
                                startAngle = sweepAngle,
                                sweepAngle = 105f,
                                useCenter = false,
                                style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                        Text(
                            text = channel.callSign,
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (phase == PlaybackPhase.CONNECTING) "TUNING LL-HLS" else "RE-SYNCING",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan
                    )
                }
            }
        }
    }
}
