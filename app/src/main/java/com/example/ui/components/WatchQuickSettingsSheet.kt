package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.LatencyMode
import com.example.model.LowPowerPreference
import com.example.model.PlayerTelemetry
import com.example.model.VideoScaleMode
import com.example.ui.theme.AmberSignal
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldLive
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.OledBlack
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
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
    isRoundViewport: Boolean,
    viewportSize: Dp,
    onSelectLatencyMode: (LatencyMode) -> Unit,
    onSelectScaleMode: (VideoScaleMode) -> Unit,
    onSelectLowPowerPreference: (LowPowerPreference) -> Unit,
    onJumpToLiveEdge: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onClose)

    val sidePad = if (isRoundViewport) viewportSize * 0.13f else 14.dp
    val topPad = if (isRoundViewport) viewportSize * 0.08f else 14.dp

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(OledBlack.copy(alpha = 0.95f))
            .padding(start = sidePad, end = sidePad, top = topPad, bottom = 14.dp)
            .testTag("settings_sheet")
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
                    color = TextPrimary
                )
            }

            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .size(40.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("close_settings_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close controls",
                    tint = TextSecondary
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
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
                        color = TextPrimary
                    )
                    Text(
                        text = mode.shortLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) ElectricCyan else TextSecondary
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
                GestureHintLine("Drag Right Half", "Volume Up / Down")
                GestureHintLine("Drag Left Half", "Brightness Up / Down")
                GestureHintLine("Double Tap L / C / R", "-10s / Play-Pause / +10s")
                GestureHintLine("Swipe Up / Down Edge", "Channels / Controls")
                GestureHintLine("Pinch In / Out", "Fit / Fill Watch Screen")
            }

            Spacer(modifier = Modifier.height(if (isRoundViewport) 22.dp else 8.dp))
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
            color = TextPrimary
        )
        Text(
            text = action,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )
    }
}
