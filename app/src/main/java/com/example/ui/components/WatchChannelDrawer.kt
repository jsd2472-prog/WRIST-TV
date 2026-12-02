package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ChannelCategory
import com.example.model.LiveChannel
import com.example.ui.theme.AmberSignal
import com.example.ui.theme.BroadcastCrimson
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.OledBlack
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun WatchChannelDrawer(
    channels: List<LiveChannel>,
    activeChannelId: String,
    favoriteChannelIds: Set<String>,
    selectedCategory: ChannelCategory,
    isRoundViewport: Boolean,
    viewportSize: Dp,
    onSelectCategory: (ChannelCategory) -> Unit,
    onSelectChannel: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onRemoveCustomChannel: (String) -> Unit,
    onOpenAddChannel: () -> Unit,
    onVoiceSearch: () -> Unit = {},
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onClose)

    val filtered = channels
        .filter { selectedCategory == ChannelCategory.ALL || it.category == selectedCategory }
        .sortedByDescending { it.id in favoriteChannelIds }

    val sidePad = if (isRoundViewport) viewportSize * 0.12f else 14.dp
    val topPad = if (isRoundViewport) viewportSize * 0.08f else 14.dp

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(OledBlack.copy(alpha = 0.94f))
            .padding(start = sidePad, end = sidePad, top = topPad, bottom = 10.dp)
            .testTag("channel_drawer")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onOpenAddChannel,
                    modifier = Modifier
                        .size(40.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("add_channel_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.cd_add_channel),
                        tint = ElectricCyan
                    )
                }

                IconButton(
                    onClick = onVoiceSearch,
                    modifier = Modifier
                        .size(40.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("drawer_voice_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Mic,
                        contentDescription = stringResource(R.string.cd_voice_search),
                        tint = ElectricCyan
                    )
                }
            }

            Text(
                text = stringResource(R.string.label_channels),
                style = MaterialTheme.typography.labelLarge,
                color = TextPrimary
            )

            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .size(40.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("close_channels_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close channels",
                    tint = TextSecondary
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ChannelCategory.entries.forEach { category ->
                val isSelected = category == selectedCategory
                Surface(
                    onClick = { onSelectCategory(category) },
                    color = if (isSelected) ElectricCyan else CharcoalElevated,
                    shape = CircleShape,
                    modifier = Modifier.testTag("category_chip_${category.name.lowercase()}")
                ) {
                    Text(
                        text = category.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) OledBlack else TextPrimary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(bottom = if (isRoundViewport) 26.dp else 12.dp)
        ) {
            items(filtered, key = { it.id }) { channel ->
                val isActive = channel.id == activeChannelId
                val isFavorite = channel.id in favoriteChannelIds
                val accent = Color(channel.accentHex)

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            if (isActive) accent.copy(alpha = 0.16f) else ObsidianSurface
                        )
                        .border(
                            width = 1.dp,
                            color = if (isActive) accent else HairlineBorder,
                            shape = RoundedCornerShape(18.dp)
                        )
                        .clickable { onSelectChannel(channel.id) }
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                        .testTag("channel_row_${channel.id}")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.2f))
                    ) {
                        Text(
                            text = channel.number.toString().padStart(2, '0'),
                            style = MaterialTheme.typography.labelMedium,
                            color = accent
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (isActive) {
                                Icon(
                                    imageVector = Icons.Rounded.FiberManualRecord,
                                    contentDescription = null,
                                    tint = BroadcastCrimson,
                                    modifier = Modifier.size(8.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                            }
                            Text(
                                text = channel.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = channel.programTitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    IconButton(
                        onClick = { onToggleFavorite(channel.id) },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                            contentDescription = stringResource(R.string.cd_favorite_toggle),
                            tint = if (isFavorite) AmberSignal else TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    if (channel.isCustom) {
                        IconButton(
                            onClick = { onRemoveCustomChannel(channel.id) },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = stringResource(R.string.cd_delete_channel),
                                tint = BroadcastCrimson,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
