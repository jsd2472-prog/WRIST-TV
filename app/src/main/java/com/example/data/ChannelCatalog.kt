package com.example.data

import com.example.model.ChannelCategory
import com.example.model.LiveChannel

object ChannelCatalog {
    val defaultChannels: List<LiveChannel> = listOf(
        LiveChannel(
            id = "dw_en",
            number = 1,
            name = "DW English",
            callSign = "DW",
            category = ChannelCategory.NEWS,
            streamUrl = "https://dwamdstream102.akamaized.net/hls/live/2015525/dwstream102/index.m3u8",
            accentHex = 0xFF22D3EE,
            programTitle = "International Live News"
        ),
        LiveChannel(
            id = "nhk_world",
            number = 2,
            name = "NHK World",
            callSign = "NHK",
            category = ChannelCategory.WORLD,
            streamUrl = "https://nhkwlive-xjp.akamaized.net/hls/live/2003458/nhkwlive-xjp-en/index_1M.m3u8",
            accentHex = 0xFFFF3B5C,
            programTitle = "Tokyo Global Broadcast"
        ),
        LiveChannel(
            id = "france24_en",
            number = 3,
            name = "France 24",
            callSign = "F24",
            category = ChannelCategory.NEWS,
            streamUrl = "https://f24hls-i.akamaihd.net/hls/live/221147/F24_EN_HI_HLS/master.m3u8",
            accentHex = 0xFF38BDF8,
            programTitle = "World Affairs Desk"
        ),
        LiveChannel(
            id = "nasa_uhd",
            number = 4,
            name = "NASA UHD",
            callSign = "NASA",
            category = ChannelCategory.SCIENCE,
            streamUrl = "https://endpnt.com/hls/nasa4k60/playlist.m3u8",
            accentHex = 0xFF8B5CF6,
            programTitle = "Earth & Orbit Live Feed"
        ),
        LiveChannel(
            id = "hls_lab",
            number = 5,
            name = "HLS Lab 60",
            callSign = "LAB",
            category = ChannelCategory.SCIENCE,
            streamUrl = "https://devstreaming-cdn.apple.com/videos/streaming/examples/img_bipbop_adv_example_fmp4/master.m3u8",
            accentHex = 0xFF10B981,
            programTitle = "fMP4 Low-Latency Test"
        )
    )
}
