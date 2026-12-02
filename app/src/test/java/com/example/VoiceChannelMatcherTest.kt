package com.example

import com.example.data.ChannelCatalog
import com.example.player.VoiceAction
import com.example.player.VoiceChannelMatcher
import com.example.player.VoiceMatchResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceChannelMatcherTest {

    private val channels = ChannelCatalog.defaultChannels

    @Test
    fun `matches channels by name call sign and spoken number`() {
        val nasa = VoiceChannelMatcher.matchSingle("Switch to NASA", channels)
        assertTrue(nasa is VoiceMatchResult.ChannelMatch)
        assertEquals("nasa_uhd", (nasa as VoiceMatchResult.ChannelMatch).channel.id)

        val dw = VoiceChannelMatcher.matchSingle("DW", channels)
        assertTrue(dw is VoiceMatchResult.ChannelMatch)
        assertEquals("dw_en", (dw as VoiceMatchResult.ChannelMatch).channel.id)

        val byWordNumber = VoiceChannelMatcher.matchSingle("tune to channel two", channels)
        assertTrue(byWordNumber is VoiceMatchResult.ChannelMatch)
        assertEquals("nhk_world", (byWordNumber as VoiceMatchResult.ChannelMatch).channel.id)

        val byDigitNumber = VoiceChannelMatcher.matchSingle("channel 3", channels)
        assertTrue(byDigitNumber is VoiceMatchResult.ChannelMatch)
        assertEquals("france24_en", (byDigitNumber as VoiceMatchResult.ChannelMatch).channel.id)
    }

    @Test
    fun `matches playback and channel navigation voice commands`() {
        assertEquals(
            VoiceMatchResult.ActionMatch(VoiceAction.NEXT_CHANNEL),
            VoiceChannelMatcher.matchSingle("next channel", channels)
        )
        assertEquals(
            VoiceMatchResult.ActionMatch(VoiceAction.PREV_CHANNEL),
            VoiceChannelMatcher.matchSingle("previous channel", channels)
        )
        assertEquals(
            VoiceMatchResult.ActionMatch(VoiceAction.PAUSE),
            VoiceChannelMatcher.matchSingle("pause", channels)
        )
        assertEquals(
            VoiceMatchResult.ActionMatch(VoiceAction.MUTE),
            VoiceChannelMatcher.matchSingle("mute audio", channels)
        )
        assertEquals(
            VoiceMatchResult.ActionMatch(VoiceAction.UNMUTE),
            VoiceChannelMatcher.matchSingle("unmute", channels)
        )
    }

    @Test
    fun `uses secondary recognition candidates when first is noisy`() {
        val result = VoiceChannelMatcher.matchCandidates(
            candidates = listOf("mhk", "NHK World"),
            channels = channels
        )
        assertTrue(result is VoiceMatchResult.ChannelMatch)
        assertEquals("nhk_world", (result as VoiceMatchResult.ChannelMatch).channel.id)
    }

    @Test
    fun `returns NoMatch for unrelated phrases`() {
        val result = VoiceChannelMatcher.matchSingle("check tomorrow weather", channels)
        assertTrue(result is VoiceMatchResult.NoMatch)
    }
}
