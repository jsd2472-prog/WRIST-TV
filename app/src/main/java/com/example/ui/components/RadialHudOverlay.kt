package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.List
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.GestureFeedback
import com.example.model.LatencyMode
import com.example.model.LiveChannel
import com.example.model.PlaybackPhase
import com.example.model.PlayerTelemetry
import com.example.model.VideoScaleMode
import com.example.ui.theme.AmberSignal
import com.example.ui.theme.BroadcastCrimson
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldLive
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.OledBlack
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.wear.WearLayoutPolicy
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun RadialHudOverlay(
    activeChannel: LiveChannel,
    telemetry: PlayerTelemetry,
    latencyMode: LatencyMode,
    scaleMode: VideoScaleMode,
    isHudVisible: Boolean,
    isRoundViewport: Boolean,
    viewportSize: Dp,
    batteryPercent: Int = 100,
    isLowPowerActive: Boolean = false,
    burnInProtectionRequired: Boolean = false,
    isActiveFavorite: Boolean = false,
    gestureFeedback: GestureFeedback?,
    swipePreviewChannel: LiveChannel?,
    swipePreviewDirection: Int,
    onTogglePlayPause: () -> Unit,
    onPrevChannel: () -> Unit,
    onNextChannel: () -> Unit,
    onJumpToLive: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleScale: () -> Unit,
    onToggleActiveFavorite: () -> Unit = {},
    onOpenChannels: () -> Unit,
    onOpenSettings: () -> Unit,
    onVoiceSearch: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val metrics = WearLayoutPolicy.computeMetrics(
        viewportMinDp = viewportSize.value,
        isRoundViewport = isRoundViewport,
        burnInProtectionRequired = burnInProtectionRequired
    )
    val safeHorizontalPad = metrics.safeHorizontalPadDp.dp
    val safeVerticalPad = metrics.safeVerticalPadDp.dp

    var currentTimeLabel by remember { mutableStateOf(formatWatchClock()) }
    LaunchedEffect(Unit) {
        while (true) {
            currentTimeLabel = formatWatchClock()
            delay(15_000L)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Subtle vignette when HUD is visible so controls read effortlessly over bright broadcast video
        AnimatedVisibility(
            visible = isHudVisible,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.72f),
                                Color.Black.copy(alpha = 0.15f),
                                Color.Black.copy(alpha = 0.78f)
                            )
                        )
                    )
            )
        }

        // Always-available faint edge indicator when HUD is hidden, or full HUD when visible
        AnimatedVisibility(
            visible = isHudVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = safeHorizontalPad, vertical = safeVerticalPad),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // TOP TELEMETRY CLUSTER
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = currentTimeLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary.copy(alpha = 0.9f)
                        )
                        if (isLowPowerActive) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(AmberSignal.copy(alpha = 0.18f))
                                    .border(1.dp, AmberSignal.copy(alpha = 0.55f), CircleShape)
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                    .testTag("hud_eco_badge")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.BatterySaver,
                                    contentDescription = stringResource(R.string.label_power_saver),
                                    tint = AmberSignal,
                                    modifier = Modifier.size(10.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "${stringResource(R.string.label_eco_mode)} $batteryPercent%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AmberSignal
                                )
                            }
                        }
                    }
                    LiveTelemetryPill(
                        channel = activeChannel,
                        telemetry = telemetry,
                        latencyMode = latencyMode,
                        onJumpToLive = onJumpToLive
                    )
                }

                // CENTER TRANSPORT CLUSTER (hidden during OFFLINE/ERROR so standby & recovery actions stay unobstructed)
                if (telemetry.phase != PlaybackPhase.OFFLINE && telemetry.phase != PlaybackPhase.ERROR) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(metrics.transportSpacingDp.dp)
                    ) {
                        WatchCircleIconButton(
                            icon = Icons.Rounded.SkipPrevious,
                            contentDescription = stringResource(R.string.cd_prev_channel),
                            size = metrics.transportButtonSizeDp.dp,
                            containerColor = ObsidianSurface.copy(alpha = 0.85f),
                            tint = TextPrimary,
                            testTag = "hud_prev_channel_button",
                            onClick = onPrevChannel
                        )

                        WatchCircleIconButton(
                            icon = if (telemetry.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(R.string.cd_play_pause),
                            size = metrics.centerPlaySizeDp.dp,
                            containerColor = Color(activeChannel.accentHex),
                            tint = OledBlack,
                            testTag = "hud_play_pause_button",
                            onClick = onTogglePlayPause
                        )

                        WatchCircleIconButton(
                            icon = Icons.Rounded.SkipNext,
                            contentDescription = stringResource(R.string.cd_next_channel),
                            size = metrics.transportButtonSizeDp.dp,
                            containerColor = ObsidianSurface.copy(alpha = 0.85f),
                            tint = TextPrimary,
                            testTag = "hud_next_channel_button",
                            onClick = onNextChannel
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.height(1.dp))
                }

                // BOTTOM WATCH ACTION BAR
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = activeChannel.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (metrics.useTwoRowActions) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            WatchMiniActionPill(
                                icon = Icons.Rounded.List,
                                label = "CH",
                                contentDescription = stringResource(R.string.cd_channels),
                                testTag = "hud_channels_button",
                                onClick = onOpenChannels
                            )
                            WatchMiniActionPill(
                                icon = if (telemetry.isMuted) {
                                    Icons.AutoMirrored.Rounded.VolumeOff
                                } else {
                                    Icons.AutoMirrored.Rounded.VolumeUp
                                },
                                label = null,
                                contentDescription = stringResource(R.string.cd_mute),
                                activeHighlight = telemetry.isMuted,
                                testTag = "hud_mute_button",
                                onClick = onToggleMute
                            )
                            WatchMiniActionPill(
                                icon = Icons.Rounded.AspectRatio,
                                label = scaleMode.label,
                                contentDescription = stringResource(R.string.cd_aspect),
                                testTag = "hud_aspect_button",
                                onClick = onToggleScale
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            WatchMiniActionPill(
                                icon = if (isActiveFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                label = null,
                                contentDescription = stringResource(R.string.cd_bookmark_active),
                                activeHighlight = isActiveFavorite,
                                activeColor = AmberSignal,
                                testTag = "hud_favorite_button",
                                onClick = onToggleActiveFavorite
                            )
                            WatchMiniActionPill(
                                icon = Icons.Rounded.Mic,
                                label = null,
                                contentDescription = stringResource(R.string.cd_voice_search),
                                testTag = "hud_voice_button",
                                onClick = onVoiceSearch
                            )
                            WatchMiniActionPill(
                                icon = Icons.Rounded.Tune,
                                label = null,
                                contentDescription = stringResource(R.string.cd_settings),
                                testTag = "hud_settings_button",
                                onClick = onOpenSettings
                            )
                        }
                    } else {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            WatchMiniActionPill(
                                icon = Icons.Rounded.List,
                                label = "CH",
                                contentDescription = stringResource(R.string.cd_channels),
                                testTag = "hud_channels_button",
                                onClick = onOpenChannels
                            )
                            WatchMiniActionPill(
                                icon = if (telemetry.isMuted) {
                                    Icons.AutoMirrored.Rounded.VolumeOff
                                } else {
                                    Icons.AutoMirrored.Rounded.VolumeUp
                                },
                                label = null,
                                contentDescription = stringResource(R.string.cd_mute),
                                activeHighlight = telemetry.isMuted,
                                testTag = "hud_mute_button",
                                onClick = onToggleMute
                            )
                            WatchMiniActionPill(
                                icon = Icons.Rounded.AspectRatio,
                                label = scaleMode.label,
                                contentDescription = stringResource(R.string.cd_aspect),
                                testTag = "hud_aspect_button",
                                onClick = onToggleScale
                            )
                            WatchMiniActionPill(
                                icon = if (isActiveFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                label = null,
                                contentDescription = stringResource(R.string.cd_bookmark_active),
                                activeHighlight = isActiveFavorite,
                                activeColor = AmberSignal,
                                testTag = "hud_favorite_button",
                                onClick = onToggleActiveFavorite
                            )
                            WatchMiniActionPill(
                                icon = Icons.Rounded.Mic,
                                label = null,
                                contentDescription = stringResource(R.string.cd_voice_search),
                                testTag = "hud_voice_button",
                                onClick = onVoiceSearch
                            )
                            WatchMiniActionPill(
                                icon = Icons.Rounded.Tune,
                                label = null,
                                contentDescription = stringResource(R.string.cd_settings),
                                testTag = "hud_settings_button",
                                onClick = onOpenSettings
                            )
                        }
                    }
                }
            }
        }

        // Ultra-minimal floating LIVE dot when HUD is auto-hidden
        AnimatedVisibility(
            visible = !isHudVisible && telemetry.phase == PlaybackPhase.LIVE,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = if (isRoundViewport) 10.dp else 14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.52f))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.FiberManualRecord,
                    contentDescription = null,
                    tint = BroadcastCrimson,
                    modifier = Modifier.size(8.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "${activeChannel.callSign} • ${formatOffsetSeconds(telemetry.liveOffsetMs)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextPrimary.copy(alpha = 0.85f)
                )
            }
        }

        // Horizontal Swipe Channel Zap Preview Banner
        AnimatedVisibility(
            visible = swipePreviewChannel != null && swipePreviewDirection != 0,
            enter = fadeIn() + scaleIn(initialScale = 0.9f),
            exit = fadeOut() + scaleOut(targetScale = 0.9f),
            modifier = Modifier.align(Alignment.Center)
        ) {
            swipePreviewChannel?.let { preview ->
                Surface(
                    color = ObsidianSurface.copy(alpha = 0.94f),
                    shape = CircleShape,
                    border = androidx.compose.foundation.BorderStroke(
                        1.5.dp,
                        Color(preview.accentHex)
                    )
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = if (swipePreviewDirection < 0) "NEXT →" else "← PREV",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(preview.accentHex)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "CH ${preview.number.toString().padStart(2, '0')} ${preview.callSign}",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                    }
                }
            }
        }

        // Radial Bezel Arc + Center Toast for Active Gesture Feedback
        AnimatedVisibility(
            visible = gestureFeedback != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            gestureFeedback?.let { feedback ->
                RadialGestureFeedbackLayer(
                    feedback = feedback,
                    isRoundViewport = isRoundViewport
                )
            }
        }
    }
}

@Composable
private fun LiveTelemetryPill(
    channel: LiveChannel,
    telemetry: PlayerTelemetry,
    latencyMode: LatencyMode,
    onJumpToLive: () -> Unit
) {
    val isAtLiveEdge = !telemetry.isBehindLiveEdge && telemetry.phase == PlaybackPhase.LIVE
    val statusColor = when {
        telemetry.phase == PlaybackPhase.ERROR -> BroadcastCrimson
        telemetry.phase == PlaybackPhase.OFFLINE -> AmberSignal
        telemetry.phase == PlaybackPhase.PAUSED || telemetry.isBehindLiveEdge -> AmberSignal
        else -> BroadcastCrimson
    }

    Surface(
        onClick = { if (telemetry.isBehindLiveEdge || telemetry.phase == PlaybackPhase.PAUSED) onJumpToLive() },
        color = ObsidianSurface.copy(alpha = 0.88f),
        shape = CircleShape,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            when {
                telemetry.phase == PlaybackPhase.OFFLINE -> AmberSignal.copy(alpha = 0.7f)
                telemetry.isBehindLiveEdge -> AmberSignal
                else -> Color.White.copy(alpha = 0.14f)
            }
        ),
        modifier = Modifier.testTag("live_telemetry_pill")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.FiberManualRecord,
                contentDescription = null,
                tint = statusColor,
                modifier = Modifier.size(8.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = when {
                    telemetry.phase == PlaybackPhase.OFFLINE -> stringResource(R.string.label_offline)
                    telemetry.phase == PlaybackPhase.ERROR -> "ERR"
                    telemetry.isBehindLiveEdge -> stringResource(R.string.label_go_live)
                    telemetry.phase == PlaybackPhase.PAUSED -> "PAUSED"
                    else -> stringResource(R.string.label_live)
                },
                style = MaterialTheme.typography.labelSmall,
                color = when {
                    telemetry.phase == PlaybackPhase.OFFLINE || telemetry.isBehindLiveEdge -> AmberSignal
                    telemetry.phase == PlaybackPhase.ERROR -> BroadcastCrimson
                    else -> TextPrimary
                }
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "CH${channel.number.toString().padStart(2, '0')}",
                style = MaterialTheme.typography.labelSmall,
                color = Color(channel.accentHex)
            )
            if (isAtLiveEdge && telemetry.liveOffsetMs > 0L) {
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = formatOffsetSeconds(telemetry.liveOffsetMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldLive
                )
            } else {
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = latencyMode.shortLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
        }
    }
}

@Composable
private fun RadialGestureFeedbackLayer(
    feedback: GestureFeedback,
    isRoundViewport: Boolean
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.fillMaxSize()
    ) {
        when (feedback) {
            is GestureFeedback.Volume -> {
                if (isRoundViewport) {
                    BezelArcIndicator(
                        fraction = feedback.fraction,
                        isRightSide = true,
                        color = ElectricCyan
                    )
                }
                GestureCenterBadge(
                    icon = if (feedback.percent == 0) {
                        Icons.AutoMirrored.Rounded.VolumeOff
                    } else {
                        Icons.AutoMirrored.Rounded.VolumeUp
                    },
                    primaryText = "VOL ${feedback.percent}%",
                    accent = ElectricCyan
                )
            }
            is GestureFeedback.Brightness -> {
                if (isRoundViewport) {
                    BezelArcIndicator(
                        fraction = feedback.fraction,
                        isRightSide = false,
                        color = AmberSignal
                    )
                }
                GestureCenterBadge(
                    icon = Icons.Rounded.BrightnessHigh,
                    primaryText = "BRT ${feedback.percent}%",
                    accent = AmberSignal
                )
            }
            is GestureFeedback.Seek -> {
                GestureCenterBadge(
                    icon = if (feedback.deltaSeconds < 0) {
                        Icons.Rounded.FastRewind
                    } else {
                        Icons.Rounded.FastForward
                    },
                    primaryText = if (feedback.deltaSeconds > 0) {
                        "+${feedback.deltaSeconds}s"
                    } else {
                        "${feedback.deltaSeconds}s"
                    },
                    accent = ElectricCyan
                )
            }
            is GestureFeedback.ChannelZap -> {
                GestureCenterBadge(
                    icon = Icons.Rounded.Bolt,
                    primaryText = "CH ${feedback.channel.number.toString().padStart(2, '0')} ${feedback.channel.callSign}",
                    accent = Color(feedback.channel.accentHex)
                )
            }
            is GestureFeedback.ScaleChanged -> {
                GestureCenterBadge(
                    icon = Icons.Rounded.AspectRatio,
                    primaryText = "VIEW: ${feedback.scaleMode.label.uppercase()}",
                    accent = ElectricCyan
                )
            }
            is GestureFeedback.PlayPause -> {
                GestureCenterBadge(
                    icon = if (feedback.isPlaying) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                    primaryText = if (feedback.isPlaying) "PLAY" else "PAUSE",
                    accent = TextPrimary
                )
            }
            is GestureFeedback.LowPowerChanged -> {
                GestureCenterBadge(
                    icon = Icons.Rounded.BatterySaver,
                    primaryText = if (feedback.enabled) {
                        "ECO ON (${feedback.batteryPercent}%)"
                    } else {
                        "ECO OFF"
                    },
                    accent = if (feedback.enabled) AmberSignal else EmeraldLive
                )
            }
            is GestureFeedback.KeepScreenOnChanged -> {
                GestureCenterBadge(
                    icon = Icons.Rounded.BrightnessHigh,
                    primaryText = if (feedback.enabled) "AWAKE ON" else "AWAKE OFF",
                    accent = if (feedback.enabled) ElectricCyan else AmberSignal
                )
            }
            is GestureFeedback.StreamSaved -> {
                GestureCenterBadge(
                    icon = Icons.Rounded.Bolt,
                    primaryText = "SAVED ${feedback.callSign}",
                    accent = Color(feedback.accentHex)
                )
            }
            is GestureFeedback.FavoriteChanged -> {
                GestureCenterBadge(
                    icon = if (feedback.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                    primaryText = if (feedback.isFavorite) {
                        "FAVORITED ${feedback.callSign}"
                    } else {
                        "REMOVED ${feedback.callSign}"
                    },
                    accent = if (feedback.isFavorite) AmberSignal else TextSecondary
                )
            }
            is GestureFeedback.VoiceCommand -> {
                GestureCenterBadge(
                    icon = Icons.Rounded.Mic,
                    primaryText = feedback.label,
                    accent = feedback.accentHex?.let { Color(it) } ?: ElectricCyan
                )
            }
            is GestureFeedback.CrownModeChanged -> {
                GestureCenterBadge(
                    icon = Icons.Rounded.Watch,
                    primaryText = "CROWN: ${feedback.modeLabel}",
                    accent = ElectricCyan
                )
            }
            GestureFeedback.SnappedToLive -> {
                GestureCenterBadge(
                    icon = Icons.Rounded.FiberManualRecord,
                    primaryText = "AT LIVE EDGE",
                    accent = BroadcastCrimson
                )
            }
        }
    }
}

@Composable
private fun BezelArcIndicator(
    fraction: Float,
    isRightSide: Boolean,
    color: Color
) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val strokeWidth = 6.dp.toPx()
        val inset = 8.dp.toPx()
        val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
        val topLeft = Offset(inset, inset)
        val maxSweep = 100f

        if (isRightSide) {
            drawArc(
                color = Color.White.copy(alpha = 0.16f),
                startAngle = -50f,
                sweepAngle = maxSweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
            drawArc(
                color = color,
                startAngle = 50f - (maxSweep * fraction),
                sweepAngle = maxSweep * fraction,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        } else {
            drawArc(
                color = Color.White.copy(alpha = 0.16f),
                startAngle = 130f,
                sweepAngle = maxSweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
            drawArc(
                color = color,
                startAngle = 130f,
                sweepAngle = maxSweep * fraction,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }
    }
}

@Composable
private fun GestureCenterBadge(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    primaryText: String,
    accent: Color
) {
    Surface(
        color = OledBlack.copy(alpha = 0.88f),
        shape = CircleShape,
        border = androidx.compose.foundation.BorderStroke(1.dp, accent.copy(alpha = 0.65f))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(7.dp))
            Text(
                text = primaryText,
                style = MaterialTheme.typography.labelLarge,
                color = TextPrimary
            )
        }
    }
}

@Composable
private fun WatchCircleIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    size: Dp,
    containerColor: Color,
    tint: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = containerColor,
        shape = CircleShape,
        modifier = Modifier
            .size(size.coerceAtLeast(44.dp))
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(size * 0.54f)
            )
        }
    }
}

@Composable
private fun WatchMiniActionPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String?,
    contentDescription: String,
    activeHighlight: Boolean = false,
    activeColor: Color = BroadcastCrimson,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = if (activeHighlight) activeColor.copy(alpha = 0.25f) else CharcoalElevated.copy(alpha = 0.88f),
        shape = CircleShape,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (activeHighlight) activeColor else Color.White.copy(alpha = 0.14f)
        ),
        modifier = Modifier
            .height(34.dp)
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = if (label != null) 9.dp else 8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (activeHighlight) activeColor else TextPrimary,
                modifier = Modifier.size(15.dp)
            )
            if (label != null) {
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextPrimary
                )
            }
        }
    }
}

private fun formatWatchClock(): String {
    return SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
}

fun formatOffsetSeconds(offsetMs: Long): String {
    if (offsetMs <= 0L) return "0.0s"
    val secs = offsetMs / 1000.0
    return String.format(Locale.US, "%.1fs", secs)
}
