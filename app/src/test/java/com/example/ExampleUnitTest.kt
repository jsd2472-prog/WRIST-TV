package com.example

import com.example.data.ChannelCatalog
import com.example.model.LatencyMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun defaultLiveChannelsUseHttpsAndUniqueNumbers() {
        val channels = ChannelCatalog.defaultChannels
        assertTrue(channels.isNotEmpty())
        assertTrue(channels.all { it.streamUrl.startsWith("https://") })
        assertEquals(channels.size, channels.map { it.number }.distinct().size)
    }

    @Test
    fun ultraLowLatencyProfileHasTightestBounds() {
        assertTrue(LatencyMode.ULTRA_LOW.targetOffsetMs < LatencyMode.BALANCED.targetOffsetMs)
        assertTrue(LatencyMode.BALANCED.targetOffsetMs < LatencyMode.STABLE.targetOffsetMs)
        assertTrue(LatencyMode.ULTRA_LOW.bufferForPlaybackMs <= 500)
        assertTrue(LatencyMode.ULTRA_LOW.maxSpeed > 1.0f)
    }
}
