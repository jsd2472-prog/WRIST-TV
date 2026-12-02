package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.VoiceSearchState
import com.example.ui.theme.AmberSignal
import com.example.ui.theme.BroadcastCrimson
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.OledBlack
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.wear.WearLayoutPolicy

@Composable
fun WatchVoiceOverlay(
    voiceState: VoiceSearchState,
    isRoundViewport: Boolean,
    viewportSize: Dp,
    onRetryVoice: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onClose)

    val metrics = WearLayoutPolicy.computeMetrics(
        viewportMinDp = viewportSize.value,
        isRoundViewport = isRoundViewport
    )
    val sidePad = metrics.safeHorizontalPadDp.dp
    val topPad = metrics.safeVerticalPadDp.dp

    val infiniteTransition = rememberInfiniteTransition(label = "voice_pulse")
    val idlePulse by infiniteTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    val rmsNormalized = when (voiceState) {
        is VoiceSearchState.Listening -> ((voiceState.rmsDb + 2f) / 12f).coerceIn(0f, 1f)
        else -> 0f
    }
    val reactiveScale by animateFloatAsState(
        targetValue = 1f + rmsNormalized * 0.35f,
        animationSpec = tween(120),
        label = "rms_scale"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF0E1728).copy(alpha = 0.96f),
                        OledBlack.copy(alpha = 0.97f)
                    )
                )
            )
            .padding(start = sidePad, end = sidePad, top = topPad, bottom = 14.dp)
            .testTag("voice_search_overlay")
    ) {
        IconButton(
            onClick = onClose,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(40.dp)
                .minimumInteractiveComponentSize()
                .testTag("close_voice_overlay_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Close voice search",
                tint = TextSecondary
            )
        }

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            when (voiceState) {
                is VoiceSearchState.Listening,
                is VoiceSearchState.Processing -> {
                    val isProcessing = voiceState is VoiceSearchState.Processing
                    val ringColor = if (isProcessing) AmberSignal else ElectricCyan
                    val pulseMultiplier = if (isProcessing) 1f else idlePulse * reactiveScale

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(if (metrics.isCompactWatch) 68.dp else 84.dp)
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val outerRadius = (size.minDimension / 2f) * (pulseMultiplier.coerceAtMost(1.22f))
                            drawCircle(
                                color = ringColor.copy(alpha = 0.22f),
                                radius = outerRadius.coerceAtMost(size.minDimension / 2f),
                                style = Stroke(width = 3.dp.toPx())
                            )
                            drawCircle(
                                color = ringColor.copy(alpha = 0.55f),
                                radius = (size.minDimension / 2f) * 0.72f,
                                style = Stroke(width = 2.dp.toPx())
                            )
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(if (metrics.isCompactWatch) 42.dp else 50.dp)
                                .clip(CircleShape)
                                .background(ringColor)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Mic,
                                contentDescription = stringResource(R.string.cd_voice_search),
                                tint = OledBlack,
                                modifier = Modifier.size(if (metrics.isCompactWatch) 22.dp else 26.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = if (isProcessing) "MATCHING..." else stringResource(R.string.label_voice_listening),
                        style = MaterialTheme.typography.labelSmall,
                        color = ringColor
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    val liveText = when (voiceState) {
                        is VoiceSearchState.Listening -> voiceState.partialTranscript
                        is VoiceSearchState.Processing -> voiceState.transcript
                        else -> ""
                    }
                    Text(
                        text = if (liveText.isNotBlank()) "\"$liveText\"" else stringResource(R.string.label_voice_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (liveText.isNotBlank()) TextPrimary else TextSecondary,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (liveText.isBlank() && !isProcessing) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Spacer(modifier = Modifier.weight(1f))
                            VoiceExampleChip("NASA")
                            VoiceExampleChip("CH 2")
                            VoiceExampleChip("Next")
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }

                is VoiceSearchState.Error -> {
                    Icon(
                        imageVector = Icons.Rounded.MicOff,
                        contentDescription = null,
                        tint = if (voiceState.isPermissionDenied) AmberSignal else BroadcastCrimson,
                        modifier = Modifier.size(30.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = voiceState.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = onRetryVoice,
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricCyan,
                            contentColor = OledBlack
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("retry_voice_button")
                    ) {
                        Icon(
                            imageVector = if (voiceState.isPermissionDenied) Icons.Rounded.Mic else Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (voiceState.isPermissionDenied) "Allow Mic" else "Try Again",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                VoiceSearchState.Idle -> Unit
            }
        }
    }
}

@Composable
private fun VoiceExampleChip(label: String) {
    Surface(
        color = CharcoalElevated,
        shape = CircleShape
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}
