package com.example.player

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLivePlaybackSpeedControl
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import com.example.model.LatencyMode
import com.example.model.LiveChannel
import com.example.model.PlaybackPhase
import com.example.model.PlayerTelemetry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

@OptIn(UnstableApi::class)
class LowLatencyPlayerManager(
    private val context: Context,
    private val scope: CoroutineScope,
    private val networkMonitor: NetworkConnectivityMonitor = AndroidNetworkMonitor(context)
) {
    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .connectionPool(ConnectionPool(6, 30, TimeUnit.SECONDS))
        .retryOnConnectionFailure(true)
        .build()

    private val dataSourceFactory = OkHttpDataSource.Factory(okHttpClient)
        .setUserAgent("WristTV/1.0 (Android; LowLatencyHLS)")

    private val _playerState = MutableStateFlow<ExoPlayer?>(null)
    val playerState: StateFlow<ExoPlayer?> = _playerState.asStateFlow()

    private val _telemetry = MutableStateFlow(
        PlayerTelemetry(isOnline = networkMonitor.isOnline.value)
    )
    val telemetry: StateFlow<PlayerTelemetry> = _telemetry.asStateFlow()

    private var currentLatencyMode: LatencyMode = LatencyMode.ULTRA_LOW
    private var activeChannel: LiveChannel? = null
    private var trackSelector: DefaultTrackSelector? = null
    private var telemetryPollJob: Job? = null
    private var networkObserveJob: Job? = null
    private var isMutedState: Boolean = false
    private var isVoiceDucked: Boolean = false
    private var pendingReconnect: Boolean = false
    private var isForegroundActive: Boolean = true
    private var isLowPowerMode: Boolean = false

    private val playerListener = object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
            refreshTelemetry()
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            refreshTelemetry()
        }

        override fun onVideoSizeChanged(videoSize: VideoSize) {
            _telemetry.update {
                it.copy(videoWidth = videoSize.width, videoHeight = videoSize.height)
            }
        }

        override fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) {
            _telemetry.update {
                it.copy(playbackSpeed = playbackParameters.speed)
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            val player = _playerState.value
            val online = networkMonitor.refresh()

            if (!online && NetworkErrorClassifier.isNetworkRelatedError(error.errorCode, error)) {
                enterOfflineState()
                return
            }

            if (error.errorCode == PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW && player != null && online) {
                player.seekToDefaultPosition()
                player.prepare()
                player.play()
                return
            }

            if (!online) {
                enterOfflineState()
                return
            }

            val friendlyMessage = NetworkErrorClassifier.friendlyErrorMessage(
                errorCode = error.errorCode,
                errorCodeName = error.errorCodeName,
                throwable = error,
                localizedMessage = error.localizedMessage
            )
            pendingReconnect = false
            _telemetry.update {
                it.copy(
                    phase = PlaybackPhase.ERROR,
                    isPlaying = false,
                    isOnline = true,
                    errorMessage = friendlyMessage
                )
            }
        }
    }

    init {
        observeNetworkConnectivity()
    }

    private fun observeNetworkConnectivity() {
        networkObserveJob?.cancel()
        networkObserveJob = scope.launch(Dispatchers.Main.immediate) {
            networkMonitor.isOnline
                .collect { online ->
                    _telemetry.update { it.copy(isOnline = online) }
                    if (!online) {
                        val phase = _telemetry.value.phase
                        if (phase == PlaybackPhase.CONNECTING || phase == PlaybackPhase.ERROR) {
                            enterOfflineState()
                        }
                    } else if (isForegroundActive &&
                        (pendingReconnect || _telemetry.value.phase == PlaybackPhase.OFFLINE)
                    ) {
                        activeChannel?.let { tuneChannel(it) }
                    }
                }
        }
    }

    fun initialize(latencyMode: LatencyMode) {
        if (_playerState.value != null && currentLatencyMode == latencyMode) return
        currentLatencyMode = latencyMode
        rebuildPlayer(latencyMode)
    }

    fun updateLatencyMode(latencyMode: LatencyMode) {
        if (currentLatencyMode == latencyMode && _playerState.value != null) return
        currentLatencyMode = latencyMode
        rebuildPlayer(latencyMode)
        activeChannel?.let { tuneChannel(it) }
    }

    fun setLowPowerMode(enabled: Boolean) {
        if (isLowPowerMode == enabled) return
        isLowPowerMode = enabled
        _telemetry.update { it.copy(isLowPowerActive = enabled) }
        trackSelector?.let { applyTrackConstraints(it, enabled) }
    }

    private fun applyTrackConstraints(selector: DefaultTrackSelector, lowPower: Boolean) {
        val builder = selector.buildUponParameters()
        if (lowPower) {
            builder
                .setMaxVideoFrameRate(LowPowerPolicy.LOW_POWER_MAX_VIDEO_FPS)
                .setMaxVideoSize(
                    LowPowerPolicy.LOW_POWER_MAX_VIDEO_WIDTH,
                    LowPowerPolicy.LOW_POWER_MAX_VIDEO_HEIGHT
                )
        } else {
            builder
                .clearVideoSizeConstraints()
                .setMaxVideoFrameRate(Int.MAX_VALUE)
        }
        selector.setParameters(builder.build())
    }

    private fun rebuildPlayer(mode: LatencyMode) {
        telemetryPollJob?.cancel()
        _playerState.value?.let { oldPlayer ->
            oldPlayer.removeListener(playerListener)
            oldPlayer.release()
        }

        val selector = DefaultTrackSelector(context).also {
            applyTrackConstraints(it, isLowPowerMode)
        }
        trackSelector = selector

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                mode.minBufferMs,
                mode.maxBufferMs,
                mode.bufferForPlaybackMs,
                mode.bufferAfterRebufferMs
            )
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()

        val livePlaybackSpeedControl = DefaultLivePlaybackSpeedControl.Builder()
            .setFallbackMinPlaybackSpeed(mode.minSpeed)
            .setFallbackMaxPlaybackSpeed(mode.maxSpeed)
            .setMinUpdateIntervalMs(800L)
            .setProportionalControlFactor(0.15f)
            .setTargetLiveOffsetIncrementOnRebufferMs(400L)
            .build()

        val mediaSourceFactory = DefaultMediaSourceFactory(dataSourceFactory)
            .setLiveTargetOffsetMs(mode.targetOffsetMs)
            .setLiveMinOffsetMs(mode.minOffsetMs)
            .setLiveMaxOffsetMs(mode.maxOffsetMs)
            .setLiveMinSpeed(mode.minSpeed)
            .setLiveMaxSpeed(mode.maxSpeed)

        val exoPlayer = ExoPlayer.Builder(context)
            .setTrackSelector(selector)
            .setLoadControl(loadControl)
            .setLivePlaybackSpeedControl(livePlaybackSpeedControl)
            .setMediaSourceFactory(mediaSourceFactory)
            .setHandleAudioBecomingNoisy(true)
            .build()
            .apply {
                volume = computePlayerVolume()
                addListener(playerListener)
            }

        _playerState.value = exoPlayer
        startTelemetryPolling()
    }

    fun tuneChannel(channel: LiveChannel) {
        activeChannel = channel
        val player = _playerState.value ?: run {
            rebuildPlayer(currentLatencyMode)
            _playerState.value!!
        }

        if (!networkMonitor.refresh()) {
            enterOfflineState()
            return
        }

        pendingReconnect = false
        _telemetry.update {
            PlayerTelemetry(
                phase = PlaybackPhase.CONNECTING,
                isMuted = isMutedState,
                isOnline = true,
                isLowPowerActive = isLowPowerMode
            )
        }

        val liveConfig = MediaItem.LiveConfiguration.Builder()
            .setTargetOffsetMs(currentLatencyMode.targetOffsetMs)
            .setMinOffsetMs(currentLatencyMode.minOffsetMs)
            .setMaxOffsetMs(currentLatencyMode.maxOffsetMs)
            .setMinPlaybackSpeed(currentLatencyMode.minSpeed)
            .setMaxPlaybackSpeed(currentLatencyMode.maxSpeed)
            .build()

        val mediaItemBuilder = MediaItem.Builder()
            .setUri(Uri.parse(channel.streamUrl))
            .setLiveConfiguration(liveConfig)

        if (channel.streamUrl.contains(".m3u8", ignoreCase = true)) {
            mediaItemBuilder.setMimeType(MimeTypes.APPLICATION_M3U8)
        }

        val mediaItem = mediaItemBuilder.build()

        if (channel.streamUrl.contains(".m3u8", ignoreCase = true)) {
            val hlsSource = HlsMediaSource.Factory(dataSourceFactory)
                .setAllowChunklessPreparation(true)
                .createMediaSource(mediaItem)
            player.setMediaSource(hlsSource)
        } else {
            player.setMediaItem(mediaItem)
        }

        player.prepare()
        player.playWhenReady = isForegroundActive
    }

    fun togglePlayPause(): Boolean {
        val player = _playerState.value ?: return false
        if (_telemetry.value.phase == PlaybackPhase.OFFLINE) {
            if (networkMonitor.refresh()) {
                activeChannel?.let { tuneChannel(it) }
                return true
            }
            return false
        }
        return if (player.isPlaying) {
            player.pause()
            false
        } else {
            if (player.playbackState == Player.STATE_IDLE || player.playerError != null) {
                if (!networkMonitor.refresh()) {
                    enterOfflineState()
                    return false
                }
                _telemetry.update { it.copy(phase = PlaybackPhase.CONNECTING, errorMessage = null) }
                player.seekToDefaultPosition()
                player.prepare()
            }
            player.play()
            true
        }
    }

    fun pause() {
        isForegroundActive = false
        _playerState.value?.pause()
    }

    fun resume() {
        isForegroundActive = true
        val player = _playerState.value ?: return
        val online = networkMonitor.refresh()
        val phase = _telemetry.value.phase
        if ((phase == PlaybackPhase.OFFLINE || phase == PlaybackPhase.ERROR) && online) {
            activeChannel?.let { tuneChannel(it) }
            return
        }
        if (phase == PlaybackPhase.OFFLINE && !online) {
            return
        }
        if (player.playbackState == Player.STATE_IDLE) {
            if (!online) {
                enterOfflineState()
                return
            }
            player.prepare()
        }
        player.play()
    }

    fun refreshConnectivityAndRecover() {
        isForegroundActive = true
        val online = networkMonitor.refresh()
        _telemetry.update { it.copy(isOnline = online) }
        val phase = _telemetry.value.phase
        if (online && (phase == PlaybackPhase.OFFLINE || phase == PlaybackPhase.ERROR || pendingReconnect)) {
            activeChannel?.let { tuneChannel(it) }
        } else if (!online && (phase == PlaybackPhase.CONNECTING || phase == PlaybackPhase.ERROR)) {
            enterOfflineState()
        }
    }

    fun seekRelative(deltaSeconds: Int) {
        val player = _playerState.value ?: return
        if (!player.isCurrentMediaItemSeekable) return
        val target = (player.currentPosition + deltaSeconds * 1000L).coerceAtLeast(0L)
        val duration = player.duration
        val bounded = if (duration != C.TIME_UNSET) target.coerceAtMost(duration) else target
        player.seekTo(bounded)
    }

    fun jumpToLiveEdge() {
        val player = _playerState.value ?: return
        if (!networkMonitor.refresh()) {
            enterOfflineState()
            return
        }
        player.seekToDefaultPosition()
        if (player.playbackState == Player.STATE_IDLE || player.playerError != null) {
            _telemetry.update { it.copy(phase = PlaybackPhase.CONNECTING, errorMessage = null) }
            player.prepare()
        }
        player.play()
        refreshTelemetry()
    }

    fun toggleMute(): Boolean {
        setMuted(!isMutedState)
        return isMutedState
    }

    fun setMuted(muted: Boolean) {
        isMutedState = muted
        _playerState.value?.volume = computePlayerVolume()
        _telemetry.update { it.copy(isMuted = isMutedState) }
    }

    fun setVoiceDucking(ducked: Boolean) {
        if (isVoiceDucked == ducked) return
        isVoiceDucked = ducked
        _playerState.value?.volume = computePlayerVolume()
    }

    private fun computePlayerVolume(): Float {
        return when {
            isMutedState -> 0f
            isVoiceDucked -> 0.12f
            else -> 1f
        }
    }

    fun retry() {
        activeChannel?.let { tuneChannel(it) }
    }

    private fun enterOfflineState() {
        pendingReconnect = true
        _playerState.value?.apply {
            playWhenReady = false
            stop()
        }
        _telemetry.update { prev ->
            prev.copy(
                phase = PlaybackPhase.OFFLINE,
                isPlaying = false,
                isOnline = false,
                errorMessage = null
            )
        }
    }

    private fun startTelemetryPolling() {
        telemetryPollJob?.cancel()
        telemetryPollJob = scope.launch(Dispatchers.Main.immediate) {
            while (isActive) {
                refreshTelemetry()
                delay(LowPowerPolicy.telemetryPollIntervalMs(isLowPowerMode))
            }
        }
    }

    private fun refreshTelemetry() {
        val player = _playerState.value ?: return
        val currentPhase = _telemetry.value.phase
        if (player.playerError != null || currentPhase == PlaybackPhase.ERROR || currentPhase == PlaybackPhase.OFFLINE) {
            return
        }

        val phase = when (player.playbackState) {
            Player.STATE_IDLE -> PlaybackPhase.CONNECTING
            Player.STATE_BUFFERING -> {
                if (currentPhase == PlaybackPhase.CONNECTING) {
                    PlaybackPhase.CONNECTING
                } else {
                    PlaybackPhase.BUFFERING
                }
            }
            Player.STATE_READY -> if (player.playWhenReady) PlaybackPhase.LIVE else PlaybackPhase.PAUSED
            Player.STATE_ENDED -> PlaybackPhase.PAUSED
            else -> PlaybackPhase.CONNECTING
        }

        val liveOffset = player.currentLiveOffset.takeIf { it != C.TIME_UNSET && it >= 0L } ?: 0L
        val bufferedAhead = (player.bufferedPosition - player.currentPosition).coerceAtLeast(0L)
        val isLive = player.isCurrentMediaItemLive
        val isBehind = isLive && liveOffset > (currentLatencyMode.maxOffsetMs + 3500L)

        _telemetry.update { prev ->
            prev.copy(
                phase = phase,
                isPlaying = player.isPlaying,
                isMuted = isMutedState,
                isOnline = networkMonitor.isOnline.value,
                isLowPowerActive = isLowPowerMode,
                liveOffsetMs = liveOffset,
                bufferedAheadMs = bufferedAhead,
                playbackSpeed = player.playbackParameters.speed,
                isLiveStream = isLive,
                isBehindLiveEdge = isBehind,
                errorMessage = null
            )
        }
    }

    fun release() {
        networkObserveJob?.cancel()
        telemetryPollJob?.cancel()
        networkMonitor.release()
        _playerState.value?.let { player ->
            player.removeListener(playerListener)
            player.release()
        }
        _playerState.value = null
    }
}
