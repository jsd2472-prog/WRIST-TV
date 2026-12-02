package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddLink
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.LatencyMode
import com.example.model.LowPowerPreference
import com.example.model.PlayerTelemetry
import com.example.model.VideoScaleMode
import com.example.ui.CrownControlMode
import com.example.ui.theme.AmberSignal
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldLive
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.OledBlack
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.wear.WearEdgeScrollIndicator
import com.example.wear.WearLayoutPolicy
import com.example.wear.wearRotaryScroll
import java.util.Locale

@Composable
fun WatchQuickSettingsSheet(
    latencyMode: LatencyMode,
    scaleMode: VideoScaleMode,
    telemetry: PlayerTelemetry,
    batteryPercent: Int,
    isCharging: Boolean,
    lowPowerPreference: LowPowerPreference,
    isLowPowerActive: Boolean,
    keepScreenOnWhilePlaying: Boolean = true,
    crownMode: CrownControlMode = CrownControlMode.CHANNEL,
    isRoundViewport: Boolean,
    viewportSize: Dp,
    onSelectLatencyMode: (LatencyMode) -> Unit,
    onSelectScaleMode: (VideoScaleMode) -> Unit,
    onSelectLowPowerPreference: (LowPowerPreference) -> Unit,
    onToggleKeepScreenOn: (Boolean) -> Unit = {},
    onToggleCrownMode: () -> Unit = {},
    onOpenAddChannel: () -> Unit = {},
    onJumpToLiveEdge: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onClose)

    val metrics = WearLayoutPolicy.computeMetrics(
        viewportMinDp = viewportSize.value,
        isRoundViewport = isRoundViewport
    )
    val scrollState = rememberScrollState()
    val scrollProgress by remember {
        derivedStateOf {
            val max = scrollState.maxValue
            if (max <= 0) {
                0f to 1f
            } else {
                val progress = (scrollState.value.toFloat() / max.toFloat()).coerceIn(0f, 1f)
                progress to 0.3f
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(OledBlack.copy(alpha = 0.95f))
            .testTag("settings_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = metrics.safeHorizontalPadDp.dp,
                    end = metrics.safeHorizontalPadDp.dp,
                    top = metrics.safeVerticalPadDp.dp,
                    bottom = 14.dp
                )
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Speed,
                        contentDescription = null,
                        tint = ElectricCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(
                        text = stringResource(R.string.label_latency_mode),
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .size(36.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("close_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close controls",
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(scrollState)
                    .wearRotaryScroll(scrollState),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
            // Real-time stream telemetry card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(ObsidianSurface)
                    .border(1.dp, HairlineBorder, RoundedCornerShape(16.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TelemetryStat(
                        label = "OFFSET",
                        value = formatOffsetSeconds(telemetry.liveOffsetMs),
                        highlight = EmeraldLive
                    )
                    TelemetryStat(
                        label = "BUFFER",
                        value = formatOffsetSeconds(telemetry.bufferedAheadMs),
                        highlight = ElectricCyan
                    )
                    TelemetryStat(
                        label = "SPEED",
                        value = String.format(Locale.US, "%.2fx", telemetry.playbackSpeed),
                        highlight = TextPrimary
                    )
                }

                if (telemetry.videoWidth > 0 && telemetry.videoHeight > 0) {
                    Text(
                        text = "FEED ${telemetry.videoWidth}x${telemetry.videoHeight} • HLS LIVE",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }

            // Latency profile selector
            Text(
                text = "BUFFER TARGET",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )

            LatencyMode.entries.forEach { mode ->
                val isSelected = mode == latencyMode
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isSelected) ElectricCyan.copy(alpha = 0.16f) else ObsidianSurface)
                        .border(
                            1.dp,
                            if (isSelected) ElectricCyan else HairlineBorder,
                            RoundedCornerShape(14.dp)
                        )
                        .clickable { onSelectLatencyMode(mode) }
                        .padding(horizontal = 12.dp, vertical = 9.dp)
                        .testTag("latency_option_${mode.name.lowercase()}"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = mode.label,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(
                        text = mode.shortLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) ElectricCyan else TextSecondary,
                        maxLines = 1
                    )
                }
            }

            // Video aspect scale
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VideoScaleMode.entries.forEach { mode ->
                    val selected = mode == scaleMode
                    Surface(
                        onClick = { onSelectScaleMode(mode) },
                        color = if (selected) ElectricCyan else CharcoalElevated,
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("scale_option_${mode.name.lowercase()}")
                    ) {
                        Text(
                            text = "View: ${mode.label}",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) OledBlack else TextPrimary,
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 10.dp)
                        )
                    }
                }
            }

            // Power Saver (<20% battery or manual override)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(ObsidianSurface)
                    .border(
                        1.dp,
                        if (isLowPowerActive) AmberSignal.copy(alpha = 0.6f) else HairlineBorder,
                        RoundedCornerShape(16.dp)
                    )
                    .padding(10.dp)
                    .testTag("power_saver_card"),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.BatterySaver,
                            contentDescription = null,
                            tint = if (isLowPowerActive) AmberSignal else ElectricCyan,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.size(5.dp))
                        Text(
                            text = stringResource(R.string.label_power_saver),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isLowPowerActive) AmberSignal else TextPrimary
                        )
                    }
                    Text(
                        text = buildString {
                            append("$batteryPercent%")
                            if (isCharging) append(" CHG")
                            if (isLowPowerActive) append(" • 30FPS/DIM")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isLowPowerActive) AmberSignal else TextSecondary
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LowPowerPreference.entries.forEach { pref ->
                        val selected = pref == lowPowerPreference
                        Surface(
                            onClick = { onSelectLowPowerPreference(pref) },
                            color = if (selected) {
                                if (isLowPowerActive) AmberSignal else ElectricCyan
                            } else {
                                CharcoalElevated
                            },
                            shape = CircleShape,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("low_power_option_${pref.name.lowercase()}")
                        ) {
                            Text(
                                text = pref.shortLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) OledBlack else TextPrimary,
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 8.dp)
                            )
                        }
                    }
                }
            }

            // Stay Awake while playing toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(ObsidianSurface)
                    .border(
                        1.dp,
                        if (keepScreenOnWhilePlaying) ElectricCyan.copy(alpha = 0.5f) else HairlineBorder,
                        RoundedCornerShape(16.dp)
                    )
                    .clickable { onToggleKeepScreenOn(!keepScreenOnWhilePlaying) }
                    .padding(horizontal = 10.dp, vertical = 8.dp)
                    .testTag("stay_awake_card"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BrightnessHigh,
                        contentDescription = stringResource(R.string.cd_stay_awake),
                        tint = if (keepScreenOnWhilePlaying) ElectricCyan else TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.label_stay_awake),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "While playing",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.size(6.dp))
                Surface(
                    onClick = { onToggleKeepScreenOn(!keepScreenOnWhilePlaying) },
                    color = if (keepScreenOnWhilePlaying) ElectricCyan else CharcoalElevated,
                    shape = CircleShape,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("stay_awake_toggle")
                ) {
                    Text(
                        text = if (keepScreenOnWhilePlaying) "ON" else "OFF",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (keepScreenOnWhilePlaying) OledBlack else TextPrimary,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                    )
                }
            }

            // Rotary Crown Mode toggle (CH zap vs VOL adjust)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(ObsidianSurface)
                    .border(1.dp, HairlineBorder, RoundedCornerShape(16.dp))
                    .clickable { onToggleCrownMode() }
                    .padding(horizontal = 10.dp, vertical = 8.dp)
                    .testTag("crown_mode_card"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Watch,
                        contentDescription = null,
                        tint = ElectricCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Column {
                        Text(
                            text = "CROWN ACTION",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (crownMode == CrownControlMode.CHANNEL) "Zap channels" else "Adjust volume",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.size(6.dp))
                Surface(
                    onClick = onToggleCrownMode,
                    color = ElectricCyan,
                    shape = CircleShape,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("settings_crown_mode_toggle")
                ) {
                    Text(
                        text = crownMode.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = OledBlack,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                    )
                }
            }

            Surface(
                onClick = onOpenAddChannel,
                color = CharcoalElevated,
                shape = CircleShape,
                border = androidx.compose.foundation.BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("settings_add_stream_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(vertical = 9.dp, horizontal = 14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddLink,
                        contentDescription = null,
                        tint = ElectricCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(
                        text = stringResource(R.string.label_add_stream_url),
                        style = MaterialTheme.typography.labelMedium,
                        color = ElectricCyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Surface(
                onClick = {
                    onJumpToLiveEdge()
                    onClose()
                },
                color = CharcoalElevated,
                shape = CircleShape,
                border = androidx.compose.foundation.BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sync_live_edge_button")
            ) {
                Text(
                    text = "Snap to Live Edge",
                    style = MaterialTheme.typography.labelMedium,
                    color = ElectricCyan,
                    modifier = Modifier.padding(vertical = 9.dp, horizontal = 14.dp)
                )
            }

            // Gesture Reference Map
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(ObsidianSurface)
                    .border(1.dp, HairlineBorder, RoundedCornerShape(16.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.TouchApp,
                        contentDescription = null,
                        tint = ElectricCyan,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.size(5.dp))
                    Text(
                        text = stringResource(R.string.label_gestures),
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan
                    )
                }
                GestureHintLine("Swipe Left / Right", "Zap Next / Prev Channel")
                GestureHintLine("Rotate Crown / Bezel", "Zap / Volume / Scroll")
                GestureHintLine("Drag Right Half", "Volume Up / Down")
                GestureHintLine("Drag Left Half", "Brightness Up / Down")
                GestureHintLine("Double Tap L / C / R", "-10s / Play-Pause / +10s")
                GestureHintLine("Swipe Up / Down Edge", "Channels / Controls")
                GestureHintLine("Pinch In / Out", "Fit / Fill Watch Screen")
            }

            Spacer(modifier = Modifier.height(if (isRoundViewport) 22.dp else 8.dp))
        }
        }

        if (scrollState.maxValue > 0) {
            WearEdgeScrollIndicator(
                progressFraction = scrollProgress.first,
                thumbFraction = scrollProgress.second,
                isVisible = scrollState.isScrollInProgress,
                isRoundViewport = isRoundViewport
            )
        }
    }
}

@Composable
private fun TelemetryStat(
    label: String,
    value: String,
    highlight: androidx.compose.ui.graphics.Color
) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            color = highlight
        )
    }
}

@Composable
private fun GestureHintLine(gesture: String, action: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = gesture,
            style = MaterialTheme.typography.labelSmall,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(0.48f)
        )
        Text(
            text = action,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(0.52f)
        )
    }
}
