package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.WatchShape
import com.example.ui.CrownControlMode
import com.example.ui.theme.BezelHighlight
import com.example.ui.theme.BezelTitanium
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.OledBlack
import com.example.ui.theme.StudioBackdrop
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun WatchViewportShell(
    isActualWatchScreen: Boolean,
    isFullScreenHandheld: Boolean,
    watchShape: WatchShape,
    crownMode: CrownControlMode,
    channelAccentHex: Long,
    onCrownStep: (Int) -> Unit,
    onToggleCrownMode: () -> Unit,
    onSideButtonClick: () -> Unit,
    onToggleShape: () -> Unit,
    onToggleFullScreen: () -> Unit,
    onOpenChannels: () -> Unit,
    onOpenSettings: () -> Unit,
    onVoiceSearch: () -> Unit = {},
    modifier: Modifier = Modifier,
    content: @Composable (isRoundViewport: Boolean, viewportSize: Dp) -> Unit
) {
    val accentColor by animateColorAsState(
        targetValue = Color(channelAccentHex),
        animationSpec = tween(450),
        label = "channel_accent"
    )

    if (isActualWatchScreen || isFullScreenHandheld) {
        BoxWithConstraints(
            modifier = modifier
                .fillMaxSize()
                .background(OledBlack)
        ) {
            val isRound = isActualWatchScreen && watchShape == WatchShape.ROUND
            val minDim = if (maxWidth < maxHeight) maxWidth else maxHeight
            content(isRound, minDim)

            if (!isActualWatchScreen && isFullScreenHandheld) {
                Surface(
                    onClick = onToggleFullScreen,
                    color = ObsidianSurface.copy(alpha = 0.82f),
                    shape = CircleShape,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(14.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("exit_fullscreen_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FullscreenExit,
                            contentDescription = stringResource(R.string.cd_viewport_toggle),
                            tint = TextPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Watch",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary
                        )
                    }
                }
            }
        }
        return
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        accentColor.copy(alpha = 0.14f),
                        StudioBackdrop,
                        OledBlack
                    ),
                    radius = 1200f
                )
            )
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        val isCompactHeight = maxHeight < 560.dp
        val maxAvailable = minOf(maxWidth - 64.dp, maxHeight - if (isCompactHeight) 110.dp else 180.dp)
        val dialSize = maxAvailable.coerceIn(220.dp, 340.dp)
        val isRound = watchShape == WatchShape.ROUND
        val screenShape: Shape = if (isRound) CircleShape else RoundedCornerShape(dialSize * 0.24f)
        val caseShape: Shape = if (isRound) CircleShape else RoundedCornerShape(dialSize * 0.27f)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            HandheldTopBar(
                watchShape = watchShape,
                onToggleShape = onToggleShape,
                onToggleFullScreen = onToggleFullScreen
            )

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.weight(1f)
            ) {
                WatchBandSilhouette(
                    dialSize = dialSize,
                    accentColor = accentColor
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Spacer(modifier = Modifier.width(18.dp))

                    // Precision Titanium Watch Case
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(dialSize + 24.dp)
                            .shadow(28.dp, caseShape, ambientColor = accentColor.copy(alpha = 0.35f))
                            .clip(caseShape)
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        BezelHighlight,
                                        BezelTitanium,
                                        Color(0xFF141923)
                                    )
                                )
                            )
                            .border(1.5.dp, Color.White.copy(alpha = 0.14f), caseShape)
                            .padding(12.dp)
                    ) {
                        // Active OLED Watch Screen
                        Box(
                            modifier = Modifier
                                .size(dialSize)
                                .clip(screenShape)
                                .background(OledBlack)
                                .border(1.dp, Color.Black, screenShape)
                        ) {
                            content(isRound, dialSize)
                        }
                    }

                    // Physical Digital Crown + Action Side Button
                    Column(
                        horizontalAlignment = Alignment.Start,
                        verticalArrangement = Arrangement.spacedBy(24.dp),
                        modifier = Modifier.offset(x = (-3).dp)
                    ) {
                        RotatingDigitalCrown(
                            crownMode = crownMode,
                            accentColor = accentColor,
                            onCrownStep = onCrownStep,
                            onToggleCrownMode = onToggleCrownMode
                        )

                        SideActionButton(
                            onClick = onSideButtonClick,
                            onLongClick = onVoiceSearch
                        )
                    }
                }
            }

            HandheldBottomDock(
                crownMode = crownMode,
                onToggleCrownMode = onToggleCrownMode,
                onOpenChannels = onOpenChannels,
                onOpenSettings = onOpenSettings,
                onVoiceSearch = onVoiceSearch
            )
        }
    }
}

@Composable
private fun HandheldTopBar(
    watchShape: WatchShape,
    onToggleShape: () -> Unit,
    onToggleFullScreen: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(CharcoalElevated)
                    .border(1.dp, HairlineBorder, CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Watch,
                    contentDescription = null,
                    tint = ElectricCyan,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = "WristTV",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Text(
                    text = "LOW-LATENCY WATCH BROADCAST",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(
                onClick = onToggleShape,
                color = ObsidianSurface,
                shape = CircleShape,
                border = androidx.compose.foundation.BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("watch_shape_toggle")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                ) {
                    Icon(
                        imageVector = if (watchShape == WatchShape.ROUND) {
                            Icons.Rounded.RadioButtonUnchecked
                        } else {
                            Icons.Rounded.CropSquare
                        },
                        contentDescription = null,
                        tint = ElectricCyan,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = watchShape.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary
                    )
                }
            }

            Surface(
                onClick = onToggleFullScreen,
                color = ObsidianSurface,
                shape = CircleShape,
                border = androidx.compose.foundation.BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("fullscreen_toggle_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Fullscreen,
                        contentDescription = stringResource(R.string.cd_viewport_toggle),
                        tint = TextPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Theater",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun WatchBandSilhouette(
    dialSize: Dp,
    accentColor: Color
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.height(dialSize + 104.dp)
    ) {
        Box(
            modifier = Modifier
                .width(dialSize * 0.48f)
                .weight(1f)
                .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF0B0E14),
                            Color(0xFF161D2A)
                        )
                    )
                )
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        listOf(Color.Transparent, accentColor.copy(alpha = 0.25f))
                    ),
                    shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
                )
        )
        Spacer(modifier = Modifier.height(dialSize * 0.72f))
        Box(
            modifier = Modifier
                .width(dialSize * 0.48f)
                .weight(1f)
                .clip(RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF161D2A),
                            Color(0xFF0B0E14)
                        )
                    )
                )
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        listOf(accentColor.copy(alpha = 0.25f), Color.Transparent)
                    ),
                    shape = RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp)
                )
        )
    }
}

@Composable
private fun RotatingDigitalCrown(
    crownMode: CrownControlMode,
    accentColor: Color,
    onCrownStep: (Int) -> Unit,
    onToggleCrownMode: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var accumulatedDrag by remember { mutableFloatStateOf(0f) }
    var knurlPhase by remember { mutableFloatStateOf(0f) }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .width(22.dp)
                .height(62.dp)
                .clip(RoundedCornerShape(topEnd = 10.dp, bottomEnd = 10.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            BezelHighlight,
                            BezelTitanium,
                            Color(0xFF171D29)
                        )
                    )
                )
                .border(
                    1.dp,
                    accentColor.copy(alpha = 0.55f),
                    RoundedCornerShape(topEnd = 10.dp, bottomEnd = 10.dp)
                )
                .clickable(onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToggleCrownMode()
                })
                .pointerInput(crownMode) {
                    detectVerticalDragGestures(
                        onDragEnd = { accumulatedDrag = 0f },
                        onDragCancel = { accumulatedDrag = 0f }
                    ) { _, dragAmount ->
                        knurlPhase = (knurlPhase + dragAmount * 0.35f) % 12f
                        accumulatedDrag += dragAmount
                        val stepThreshold = 34f
                        while (accumulatedDrag <= -stepThreshold) {
                            accumulatedDrag += stepThreshold
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onCrownStep(1)
                        }
                        while (accumulatedDrag >= stepThreshold) {
                            accumulatedDrag -= stepThreshold
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onCrownStep(-1)
                        }
                    }
                }
                .testTag("digital_crown")
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val grooveSpacing = 7.dp.toPx()
                val offset = ((knurlPhase % 7f) + 7f) % 7f
                var y = offset
                while (y < size.height) {
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.25f),
                        topLeft = Offset(3.dp.toPx(), y),
                        size = Size(size.width - 6.dp.toPx(), 2.dp.toPx()),
                        cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
                    )
                    y += grooveSpacing
                }
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = crownMode.label,
            style = MaterialTheme.typography.labelSmall,
            color = accentColor
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SideActionButton(
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    Box(
        modifier = Modifier
            .width(12.dp)
            .height(36.dp)
            .clip(RoundedCornerShape(topEnd = 6.dp, bottomEnd = 6.dp))
            .background(BezelTitanium)
            .border(
                1.dp,
                Color.White.copy(alpha = 0.18f),
                RoundedCornerShape(topEnd = 6.dp, bottomEnd = 6.dp)
            )
            .combinedClickable(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onClick()
                },
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongClick()
                }
            )
            .testTag("watch_side_button")
    )
}

@Composable
private fun HandheldBottomDock(
    crownMode: CrownControlMode,
    onToggleCrownMode: () -> Unit,
    onOpenChannels: () -> Unit,
    onOpenSettings: () -> Unit,
    onVoiceSearch: () -> Unit
) {
    Surface(
        color = ObsidianSurface.copy(alpha = 0.92f),
        shape = CircleShape,
        border = androidx.compose.foundation.BorderStroke(1.dp, HairlineBorder)
    ) {
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DockActionChip(
                icon = Icons.Rounded.Tv,
                label = "Channels",
                testTag = "dock_channels_button",
                onClick = onOpenChannels
            )
            DockActionChip(
                icon = Icons.Rounded.Mic,
                label = "Voice",
                testTag = "dock_voice_button",
                onClick = onVoiceSearch
            )
            DockActionChip(
                icon = Icons.Rounded.Watch,
                label = "Crown: ${crownMode.label}",
                testTag = "dock_crown_mode_button",
                onClick = onToggleCrownMode
            )
            DockActionChip(
                icon = Icons.Rounded.Tune,
                label = "Controls",
                testTag = "dock_settings_button",
                onClick = onOpenSettings
            )
        }
    }
}

@Composable
private fun DockActionChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = CharcoalElevated,
        shape = CircleShape,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = ElectricCyan,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = TextPrimary
            )
        }
    }
}
