package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.LiveChannel
import com.example.model.PlaybackPhase
import com.example.ui.theme.OledBlack
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.wear.WearAmbientState
import com.example.wear.WearLayoutPolicy
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun WatchAmbientOverlay(
    activeChannel: LiveChannel,
    phase: PlaybackPhase,
    ambientState: WearAmbientState,
    isRoundViewport: Boolean,
    viewportSize: Dp,
    onTapWake: () -> Unit,
    modifier: Modifier = Modifier
) {
    val metrics = WearLayoutPolicy.computeMetrics(
        viewportMinDp = viewportSize.value,
        isRoundViewport = isRoundViewport,
        burnInProtectionRequired = ambientState.burnInProtectionRequired
    )

    // Clock recomputes whenever Wear OS 6 triggers AmbientLifecycleCallback.onUpdateAmbient()
    val timeText = remember(ambientState.ambientTickCount) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
    }

    val statusText = when (phase) {
        PlaybackPhase.OFFLINE -> stringResource(R.string.label_offline)
        PlaybackPhase.ERROR -> "SIGNAL LOST"
        PlaybackPhase.PAUSED -> "PAUSED"
        else -> stringResource(R.string.label_ambient_standby)
    }

    // Pure OLED #000000 background (>85% black pixels), outlined pills only, zero animations
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .background(OledBlack)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onTapWake
            )
            .padding(
                horizontal = metrics.safeHorizontalPadDp.dp,
                vertical = metrics.safeVerticalPadDp.dp
            )
            .testTag("wear_ambient_overlay")
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = timeText,
                style = if (metrics.isCompactWatch) {
                    MaterialTheme.typography.titleLarge
                } else {
                    MaterialTheme.typography.displaySmall
                },
                color = TextPrimary.copy(alpha = 0.88f)
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tv,
                    contentDescription = null,
                    tint = Color(activeChannel.accentHex).copy(
                        alpha = if (ambientState.isLowBitAmbient) 0.9f else 0.72f
                    ),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "CH ${activeChannel.number.toString().padStart(2, '0')} ${activeChannel.callSign}",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary.copy(alpha = 0.78f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Surface(
                color = Color.Transparent,
                shape = CircleShape,
                border = BorderStroke(1.dp, TextSecondary.copy(alpha = 0.45f))
            ) {
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary.copy(alpha = 0.85f),
                    maxLines = 1,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}
