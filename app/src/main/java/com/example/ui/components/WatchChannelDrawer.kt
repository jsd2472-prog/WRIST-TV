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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddLink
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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import com.example.model.ChannelFilter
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
import com.example.wear.WearEdgeScrollIndicator
import com.example.wear.WearLayoutPolicy
import com.example.wear.wearRotaryLazyScroll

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

    val filtered = remember(channels, selectedCategory, favoriteChannelIds) {
        ChannelFilter.filterChannels(
            channels = channels,
            selectedCategory = selectedCategory,
            favoriteChannelIds = favoriteChannelIds
        )
    }
    val favoriteCount = remember(channels, favoriteChannelIds) {
        channels.count { it.id in favoriteChannelIds }
    }

    val metrics = WearLayoutPolicy.computeMetrics(
        viewportMinDp = viewportSize.value,
        isRoundViewport = isRoundViewport
    )
    val listState = rememberLazyListState()
    val scrollProgress by remember(filtered.size) {
        derivedStateOf {
            val total = filtered.size.coerceAtLeast(1)
            val firstVisible = listState.firstVisibleItemIndex
            val visibleCount = listState.layoutInfo.visibleItemsInfo.size.coerceAtLeast(1)
            val maxFirst = (total - visibleCount).coerceAtLeast(1)
            val progress = (firstVisible.toFloat() / maxFirst.toFloat()).coerceIn(0f, 1f)
            val thumb = (visibleCount.toFloat() / total.toFloat()).coerceIn(0.2f, 0.7f)
            progress to thumb
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(OledBlack.copy(alpha = 0.94f))
            .testTag("channel_drawer")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = metrics.safeHorizontalPadDp.dp,
                    end = metrics.safeHorizontalPadDp.dp,
                    top = metrics.safeVerticalPadDp.dp,
                    bottom = 10.dp
                )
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
                            .size(36.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("add_channel_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.cd_add_channel),
                            tint = ElectricCyan,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    IconButton(
                        onClick = onVoiceSearch,
                        modifier = Modifier
                            .size(36.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("drawer_voice_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = stringResource(R.string.cd_voice_search),
                            tint = ElectricCyan,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Text(
                    text = if (metrics.isCompactWatch) "CH" else stringResource(R.string.label_channels),
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .size(36.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("close_channels_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close channels",
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp)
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
                    val isFavoritesTab = category == ChannelCategory.FAVORITES
                    val containerColor = when {
                        isSelected && isFavoritesTab -> AmberSignal
                        isSelected -> ElectricCyan
                        else -> CharcoalElevated
                    }
                    val contentColor = if (isSelected) OledBlack else TextPrimary
                    Surface(
                        onClick = { onSelectCategory(category) },
                        color = containerColor,
                        shape = CircleShape,
                        border = if (!isSelected && isFavoritesTab && favoriteCount > 0) {
                            androidx.compose.foundation.BorderStroke(
                                1.dp,
                                AmberSignal.copy(alpha = 0.45f)
                            )
                        } else {
                            null
                        },
                        modifier = Modifier.testTag("category_chip_${category.name.lowercase()}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            if (isFavoritesTab) {
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = null,
                                    tint = if (isSelected) OledBlack else AmberSignal,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                            Text(
                                text = if (isFavoritesTab && favoriteCount > 0) {
                                    "${category.label} ($favoriteCount)"
                                } else {
                                    category.label
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = contentColor
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .wearRotaryLazyScroll(listState),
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
                        modifier = Modifier
                            .size(36.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("favorite_toggle_${channel.id}")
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

            if (filtered.isEmpty()) {
                item(key = "empty_channel_tab") {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(ObsidianSurface)
                            .border(1.dp, HairlineBorder, RoundedCornerShape(18.dp))
                            .padding(horizontal = 12.dp, vertical = 14.dp)
                            .testTag(
                                if (selectedCategory == ChannelCategory.FAVORITES) {
                                    "empty_favorites_state"
                                } else {
                                    "empty_category_state"
                                }
                            )
                    ) {
                        Icon(
                            imageVector = if (selectedCategory == ChannelCategory.FAVORITES) {
                                Icons.Rounded.StarBorder
                            } else {
                                Icons.Rounded.AddLink
                            },
                            contentDescription = null,
                            tint = if (selectedCategory == ChannelCategory.FAVORITES) {
                                AmberSignal
                            } else {
                                ElectricCyan
                            },
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = if (selectedCategory == ChannelCategory.FAVORITES) {
                                stringResource(R.string.label_no_favorites)
                            } else {
                                stringResource(R.string.label_no_custom_streams)
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        if (selectedCategory == ChannelCategory.FAVORITES) {
                            Surface(
                                onClick = { onSelectCategory(ChannelCategory.ALL) },
                                color = CharcoalElevated,
                                shape = CircleShape,
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    AmberSignal.copy(alpha = 0.55f)
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("browse_all_channels_button")
                            ) {
                                Text(
                                    text = stringResource(R.string.label_browse_channels),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AmberSignal,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }

            item(key = "add_stream_footer") {
                Surface(
                    onClick = onOpenAddChannel,
                    color = CharcoalElevated,
                    shape = CircleShape,
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        ElectricCyan.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("drawer_add_stream_footer_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AddLink,
                            contentDescription = null,
                            tint = ElectricCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.label_add_stream_url),
                            style = MaterialTheme.typography.labelMedium,
                            color = ElectricCyan,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
        }

        if (filtered.size > 2) {
            WearEdgeScrollIndicator(
                progressFraction = scrollProgress.first,
                thumbFraction = scrollProgress.second,
                isVisible = listState.isScrollInProgress,
                isRoundViewport = isRoundViewport
            )
        }
    }
}
