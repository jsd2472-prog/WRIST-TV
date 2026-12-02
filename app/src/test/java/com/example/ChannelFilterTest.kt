package com.example

import com.example.data.ChannelCatalog
import com.example.model.ChannelCategory
import com.example.model.ChannelFilter
import com.example.model.LiveChannel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChannelFilterTest {

    private val customChannel = LiveChannel(
        id = "custom_1",
        number = 6,
        name = "Custom Stream",
        callSign = "CSTM",
        category = ChannelCategory.CUSTOM,
        streamUrl = "https://example.com/live.m3u8",
        accentHex = 0xFFF59E0B,
        programTitle = "Saved Live Stream",
        isCustom = true
    )

    private val allChannels = ChannelCatalog.defaultChannels + customChannel

    @Test
    fun favoritesTab_returnsOnlyBookmarkedChannelsIncludingCustom() {
        val favorites = setOf("nasa_uhd", "custom_1")
        val filtered = ChannelFilter.filterChannels(
            channels = allChannels,
            selectedCategory = ChannelCategory.FAVORITES,
            favoriteChannelIds = favorites
        )

        assertEquals(listOf("nasa_uhd", "custom_1"), filtered.map { it.id })
    }

    @Test
    fun favoritesTab_returnsEmptyWhenNoFavoritesBookmarked() {
        val filtered = ChannelFilter.filterChannels(
            channels = allChannels,
            selectedCategory = ChannelCategory.FAVORITES,
            favoriteChannelIds = emptySet()
        )

        assertTrue(filtered.isEmpty())
    }

    @Test
    fun allTab_prioritizesBookmarkedChannelsAtTop() {
        val favorites = setOf("custom_1", "france24_en")
        val filtered = ChannelFilter.filterChannels(
            channels = allChannels,
            selectedCategory = ChannelCategory.ALL,
            favoriteChannelIds = favorites
        )

        assertEquals(allChannels.size, filtered.size)
        assertEquals(setOf("france24_en", "custom_1"), filtered.take(2).map { it.id }.toSet())
    }

    @Test
    fun categoryTab_filtersByCategoryAndSortsFavoritesFirst() {
        val filtered = ChannelFilter.filterChannels(
            channels = allChannels,
            selectedCategory = ChannelCategory.SCIENCE,
            favoriteChannelIds = setOf("hls_lab")
        )

        assertEquals(listOf("hls_lab", "nasa_uhd"), filtered.map { it.id })
    }
}
