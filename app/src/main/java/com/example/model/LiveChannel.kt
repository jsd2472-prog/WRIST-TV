package com.example.model

enum class ChannelCategory(val label: String) {
    ALL("All"),
    FAVORITES("Favorites"),
    NEWS("News"),
    WORLD("World"),
    SCIENCE("Science"),
    CUSTOM("Custom")
}

object ChannelFilter {
    fun filterChannels(
        channels: List<LiveChannel>,
        selectedCategory: ChannelCategory,
        favoriteChannelIds: Set<String>
    ): List<LiveChannel> {
        return when (selectedCategory) {
            ChannelCategory.ALL -> channels.sortedByDescending { it.id in favoriteChannelIds }
            ChannelCategory.FAVORITES -> channels.filter { it.id in favoriteChannelIds }
            else -> channels
                .filter { it.category == selectedCategory }
                .sortedByDescending { it.id in favoriteChannelIds }
        }
    }
}

data class LiveChannel(
    val id: String,
    val number: Int,
    val name: String,
    val callSign: String,
    val category: ChannelCategory,
    val streamUrl: String,
    val accentHex: Long,
    val programTitle: String,
    val isCustom: Boolean = false
)

enum class LatencyMode(
    val label: String,
    val shortLabel: String,
    val targetOffsetMs: Long,
    val minOffsetMs: Long,
    val maxOffsetMs: Long,
    val minBufferMs: Int,
    val maxBufferMs: Int,
    val bufferForPlaybackMs: Int,
    val bufferAfterRebufferMs: Int,
    val minSpeed: Float,
    val maxSpeed: Float
) {
    ULTRA_LOW(
        label = "Ultra-Low (~1s)",
        shortLabel = "LL-HLS",
        targetOffsetMs = 1000L,
        minOffsetMs = 450L,
        maxOffsetMs = 2500L,
        minBufferMs = 1200,
        maxBufferMs = 3500,
        bufferForPlaybackMs = 450,
        bufferAfterRebufferMs = 900,
        minSpeed = 0.95f,
        maxSpeed = 1.06f
    ),
    BALANCED(
        label = "Balanced (~3s)",
        shortLabel = "BALANCED",
        targetOffsetMs = 3000L,
        minOffsetMs = 1200L,
        maxOffsetMs = 6000L,
        minBufferMs = 2500,
        maxBufferMs = 8000,
        bufferForPlaybackMs = 900,
        bufferAfterRebufferMs = 1500,
        minSpeed = 0.98f,
        maxSpeed = 1.03f
    ),
    STABLE(
        label = "Stable (~5s)",
        shortLabel = "STABLE",
        targetOffsetMs = 5000L,
        minOffsetMs = 2500L,
        maxOffsetMs = 10000L,
        minBufferMs = 4500,
        maxBufferMs = 15000,
        bufferForPlaybackMs = 1500,
        bufferAfterRebufferMs = 2500,
        minSpeed = 0.99f,
        maxSpeed = 1.02f
    )
}

enum class VideoScaleMode(val label: String) {
    FILL("Fill"),
    FIT("Fit")
}

enum class LowPowerPreference(val label: String, val shortLabel: String) {
    AUTO("Auto (<20%)", "AUTO"),
    ON("Always On", "ON"),
    OFF("Off", "OFF")
}

data class BatteryStatus(
    val levelPercent: Int = 100,
    val isCharging: Boolean = false
)

enum class PlaybackPhase {
    CONNECTING,
    LIVE,
    BUFFERING,
    PAUSED,
    OFFLINE,
    ERROR
}

data class PlayerTelemetry(
    val phase: PlaybackPhase = PlaybackPhase.CONNECTING,
    val isPlaying: Boolean = false,
    val isMuted: Boolean = false,
    val isOnline: Boolean = true,
    val isLowPowerActive: Boolean = false,
    val liveOffsetMs: Long = 0L,
    val bufferedAheadMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val videoWidth: Int = 0,
    val videoHeight: Int = 0,
    val isLiveStream: Boolean = true,
    val isBehindLiveEdge: Boolean = false,
    val errorMessage: String? = null
)

sealed interface GestureFeedback {
    data class Volume(val fraction: Float, val percent: Int) : GestureFeedback
    data class Brightness(val fraction: Float, val percent: Int) : GestureFeedback
    data class Seek(val deltaSeconds: Int) : GestureFeedback
    data class ChannelZap(val channel: LiveChannel, val directionLabel: String) : GestureFeedback
    data class ScaleChanged(val scaleMode: VideoScaleMode) : GestureFeedback
    data class PlayPause(val isPlaying: Boolean) : GestureFeedback
    data class LowPowerChanged(val enabled: Boolean, val batteryPercent: Int) : GestureFeedback
    data class KeepScreenOnChanged(val enabled: Boolean) : GestureFeedback
    data class CrownModeChanged(val modeLabel: String) : GestureFeedback
    data class StreamSaved(val callSign: String, val accentHex: Long) : GestureFeedback
    data class FavoriteChanged(
        val callSign: String,
        val isFavorite: Boolean,
        val accentHex: Long
    ) : GestureFeedback
    data class VoiceCommand(val label: String, val accentHex: Long? = null) : GestureFeedback
    data object SnappedToLive : GestureFeedback
}

sealed interface VoiceSearchState {
    data object Idle : VoiceSearchState
    data class Listening(
        val partialTranscript: String = "",
        val rmsDb: Float = 0f
    ) : VoiceSearchState
    data class Processing(val transcript: String) : VoiceSearchState
    data class Error(
        val message: String,
        val isPermissionDenied: Boolean = false
    ) : VoiceSearchState
}
