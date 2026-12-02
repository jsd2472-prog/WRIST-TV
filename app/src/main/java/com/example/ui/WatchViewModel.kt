package com.example.ui

import android.app.Application
import android.content.Context
import android.media.AudioManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.exoplayer.ExoPlayer
import com.example.data.ChannelCatalog
import com.example.data.WatchPreferences
import com.example.data.WatchPreferencesRepository
import com.example.model.ChannelCategory
import com.example.model.GestureFeedback
import com.example.model.LatencyMode
import com.example.model.LiveChannel
import com.example.model.LowPowerPreference
import com.example.model.PlaybackPhase
import com.example.model.PlayerTelemetry
import com.example.model.VideoScaleMode
import com.example.model.VoiceSearchState
import com.example.player.AndroidBatteryMonitor
import com.example.player.LowLatencyPlayerManager
import com.example.player.LowPowerPolicy
import com.example.player.VoiceAction
import com.example.player.VoiceChannelMatcher
import com.example.player.VoiceMatchResult
import com.example.player.VoiceSearchController
import com.example.wear.WearAmbientState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class CrownControlMode(val label: String) {
    CHANNEL("CH"),
    VOLUME("VOL")
}

data class WatchUiState(
    val channels: List<LiveChannel> = ChannelCatalog.defaultChannels,
    val activeChannel: LiveChannel = ChannelCatalog.defaultChannels.first(),
    val favoriteChannelIds: Set<String> = emptySet(),
    val selectedCategory: ChannelCategory = ChannelCategory.ALL,
    val latencyMode: LatencyMode = LatencyMode.ULTRA_LOW,
    val videoScaleMode: VideoScaleMode = VideoScaleMode.FILL,
    val crownMode: CrownControlMode = CrownControlMode.CHANNEL,
    val telemetry: PlayerTelemetry = PlayerTelemetry(),
    val volumeFraction: Float = 0.7f,
    val brightnessFraction: Float = 0.85f,
    val effectiveBrightnessFraction: Float = 0.85f,
    val batteryPercent: Int = 100,
    val isCharging: Boolean = false,
    val lowPowerPreference: LowPowerPreference = LowPowerPreference.AUTO,
    val isLowPowerActive: Boolean = false,
    val keepScreenOnWhilePlaying: Boolean = true,
    val isHudVisible: Boolean = true,
    val isChannelDrawerOpen: Boolean = false,
    val isSettingsSheetOpen: Boolean = false,
    val isAddChannelDialogOpen: Boolean = false,
    val voiceSearchState: VoiceSearchState = VoiceSearchState.Idle,
    val gestureFeedback: GestureFeedback? = null,
    val swipePreviewChannel: LiveChannel? = null,
    val swipePreviewDirection: Int = 0,
    val ambientState: WearAmbientState = WearAmbientState()
)

class WatchViewModel(application: Application) : AndroidViewModel(application) {

    private val audioManager =
        application.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val preferencesRepository = WatchPreferencesRepository(application)
    private val batteryMonitor = AndroidBatteryMonitor(application)
    private val playerManager = LowLatencyPlayerManager(
        context = application,
        scope = viewModelScope,
        onSkipToNextChannel = ::zapNextChannel,
        onSkipToPreviousChannel = ::zapPreviousChannel
    )
    private val voiceController = VoiceSearchController(
        context = application,
        onTranscriptCandidates = ::handleVoiceCandidates,
        onListeningEnded = { playerManager.setVoiceDucking(false) }
    )

    val playerFlow: StateFlow<ExoPlayer?> = playerManager.playerState

    private val maxMusicVolume: Int =
        audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)

    private data class EphemeralUiState(
        val activeChannelId: String = ChannelCatalog.defaultChannels.first().id,
        val selectedCategory: ChannelCategory = ChannelCategory.ALL,
        val crownMode: CrownControlMode = CrownControlMode.CHANNEL,
        val volumeFraction: Float = 0.7f,
        val brightnessFraction: Float = 0.85f,
        val isHudVisible: Boolean = true,
        val isChannelDrawerOpen: Boolean = false,
        val isSettingsSheetOpen: Boolean = false,
        val isAddChannelDialogOpen: Boolean = false,
        val gestureFeedback: GestureFeedback? = null,
        val swipePreviewChannel: LiveChannel? = null,
        val swipePreviewDirection: Int = 0,
        val ambientState: WearAmbientState = WearAmbientState()
    )

    private fun readCurrentVolumeFraction(): Float {
        val current = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        return (current.toFloat() / maxMusicVolume.toFloat()).coerceIn(0f, 1f)
    }

    private val ephemeralState = MutableStateFlow(
        EphemeralUiState(volumeFraction = readCurrentVolumeFraction())
    )
    private var hudHideJob: Job? = null
    private var feedbackClearJob: Job? = null
    private var initialized = false
    private var wasPlayingBeforeAmbient = false

    val uiState: StateFlow<WatchUiState> = combine(
        preferencesRepository.preferencesFlow,
        playerManager.telemetry,
        ephemeralState,
        batteryMonitor.batteryStatus,
        voiceController.state
    ) { prefs, telemetry, ephemeral, battery, voiceState ->

        val allChannels = ChannelCatalog.defaultChannels + prefs.customChannels
        val active = allChannels.firstOrNull { it.id == ephemeral.activeChannelId }
            ?: allChannels.firstOrNull { it.id == prefs.lastChannelId }
            ?: allChannels.first()
        val lowPowerActive = LowPowerPolicy.shouldActivateLowPower(
            preference = prefs.lowPowerPreference,
            batteryPercent = battery.levelPercent,
            isCharging = battery.isCharging
        )
        val effectiveBrightness = LowPowerPolicy.effectiveBrightness(
            userBrightness = ephemeral.brightnessFraction,
            isLowPowerActive = lowPowerActive
        )

        WatchUiState(
            channels = allChannels,
            activeChannel = active,
            favoriteChannelIds = prefs.favoriteChannelIds,
            selectedCategory = ephemeral.selectedCategory,
            latencyMode = prefs.latencyMode,
            videoScaleMode = prefs.videoScaleMode,
            crownMode = ephemeral.crownMode,
            telemetry = telemetry,
            volumeFraction = ephemeral.volumeFraction,
            brightnessFraction = ephemeral.brightnessFraction,
            effectiveBrightnessFraction = effectiveBrightness,
            batteryPercent = battery.levelPercent,
            isCharging = battery.isCharging,
            lowPowerPreference = prefs.lowPowerPreference,
            isLowPowerActive = lowPowerActive,
            keepScreenOnWhilePlaying = prefs.keepScreenOnWhilePlaying,
            isHudVisible = ephemeral.isHudVisible,
            isChannelDrawerOpen = ephemeral.isChannelDrawerOpen,
            isSettingsSheetOpen = ephemeral.isSettingsSheetOpen,
            isAddChannelDialogOpen = ephemeral.isAddChannelDialogOpen,
            voiceSearchState = voiceState,
            gestureFeedback = ephemeral.gestureFeedback,
            swipePreviewChannel = ephemeral.swipePreviewChannel,
            swipePreviewDirection = ephemeral.swipePreviewDirection,
            ambientState = ephemeral.ambientState
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = WatchUiState()
    )

    init {
        viewModelScope.launch {
            val initialPrefs = preferencesRepository.preferencesFlow.first()
            val initialBattery = batteryMonitor.batteryStatus.value
            val initialLowPower = LowPowerPolicy.shouldActivateLowPower(
                preference = initialPrefs.lowPowerPreference,
                batteryPercent = initialBattery.levelPercent,
                isCharging = initialBattery.isCharging
            )
            playerManager.setLowPowerMode(initialLowPower)
            val allChannels = ChannelCatalog.defaultChannels + initialPrefs.customChannels
            val initialChannel = allChannels.firstOrNull { it.id == initialPrefs.lastChannelId }
                ?: allChannels.first()
            ephemeralState.update { it.copy(activeChannelId = initialChannel.id) }
            playerManager.initialize(initialPrefs.latencyMode)
            playerManager.tuneChannel(initialChannel)
            initialized = true
            scheduleHudAutoHide()
        }

        viewModelScope.launch(Dispatchers.Main.immediate) {
            var lastActive: Boolean? = null
            combine(
                preferencesRepository.preferencesFlow.map { it.lowPowerPreference }.distinctUntilChanged(),
                batteryMonitor.batteryStatus
            ) { pref, battery ->
                LowPowerPolicy.shouldActivateLowPower(
                    preference = pref,
                    batteryPercent = battery.levelPercent,
                    isCharging = battery.isCharging
                ) to battery.levelPercent
            }
                .distinctUntilChanged()
                .collect { (active, percent) ->
                    playerManager.setLowPowerMode(active)
                    if (lastActive != null && lastActive != active && initialized) {
                        showGestureFeedback(GestureFeedback.LowPowerChanged(active, percent))
                    }
                    lastActive = active
                }
        }
    }

    fun onForeground() {
        if (!initialized) return
        val currentVol = readCurrentVolumeFraction()
        ephemeralState.update {
            it.copy(
                volumeFraction = currentVol,
                ambientState = it.ambientState.copy(isAmbient = false)
            )
        }
        val phase = uiState.value.telemetry.phase
        if (phase == PlaybackPhase.PAUSED) {
            playerManager.resume()
        } else {
            playerManager.refreshConnectivityAndRecover()
        }
    }

    fun onBackground() {
        if (!initialized) return
        playerManager.pause()
    }

    fun onAmbientChanged(
        isAmbient: Boolean,
        isLowBitAmbient: Boolean = false,
        burnInProtectionRequired: Boolean = false
    ) {
        if (isAmbient) {
            val phase = uiState.value.telemetry.phase
            wasPlayingBeforeAmbient = uiState.value.telemetry.isPlaying ||
                phase == PlaybackPhase.LIVE ||
                phase == PlaybackPhase.BUFFERING ||
                phase == PlaybackPhase.CONNECTING
            if (wasPlayingBeforeAmbient) {
                playerManager.pause()
            }
            hudHideJob?.cancel()
            ephemeralState.update {
                it.copy(
                    isSettingsSheetOpen = false,
                    isChannelDrawerOpen = false,
                    ambientState = it.ambientState.copy(
                        isAmbient = true,
                        isLowBitAmbient = isLowBitAmbient,
                        burnInProtectionRequired = burnInProtectionRequired
                    )
                )
            }
        } else {
            ephemeralState.update {
                it.copy(
                    ambientState = it.ambientState.copy(isAmbient = false)
                )
            }
            if (initialized && wasPlayingBeforeAmbient) {
                wasPlayingBeforeAmbient = false
                playerManager.resume()
            }
            scheduleHudAutoHide()
        }
    }

    fun onAmbientTick() {
        ephemeralState.update {
            it.copy(
                ambientState = it.ambientState.copy(
                    ambientTickCount = it.ambientState.ambientTickCount + 1
                )
            )
        }
    }

    fun selectChannel(channelId: String) {
        val state = uiState.value
        val target = state.channels.firstOrNull { it.id == channelId } ?: return
        ephemeralState.update {
            it.copy(
                activeChannelId = target.id,
                isChannelDrawerOpen = false,
                isHudVisible = true,
                swipePreviewChannel = null,
                swipePreviewDirection = 0
            )
        }
        viewModelScope.launch {
            preferencesRepository.setLastChannelId(target.id)
        }
        playerManager.tuneChannel(target)
        scheduleHudAutoHide()
    }

    fun zapNextChannel() {
        val state = uiState.value
        val list = state.channels
        if (list.isEmpty()) return
        val idx = list.indexOfFirst { it.id == state.activeChannel.id }.coerceAtLeast(0)
        val next = list[(idx + 1) % list.size]
        ephemeralState.update {
            it.copy(
                activeChannelId = next.id,
                swipePreviewChannel = null,
                swipePreviewDirection = 0
            )
        }
        viewModelScope.launch {
            preferencesRepository.setLastChannelId(next.id)
        }
        playerManager.tuneChannel(next)
        showGestureFeedback(GestureFeedback.ChannelZap(next, "NEXT"))
    }

    fun zapPreviousChannel() {
        val state = uiState.value
        val list = state.channels
        if (list.isEmpty()) return
        val idx = list.indexOfFirst { it.id == state.activeChannel.id }.coerceAtLeast(0)
        val prev = list[(idx - 1 + list.size) % list.size]
        ephemeralState.update {
            it.copy(
                activeChannelId = prev.id,
                swipePreviewChannel = null,
                swipePreviewDirection = 0
            )
        }
        viewModelScope.launch {
            preferencesRepository.setLastChannelId(prev.id)
        }
        playerManager.tuneChannel(prev)
        showGestureFeedback(GestureFeedback.ChannelZap(prev, "PREV"))
    }

    fun updateHorizontalSwipePreview(direction: Int) {
        if (direction == 0) {
            ephemeralState.update {
                it.copy(swipePreviewChannel = null, swipePreviewDirection = 0)
            }
            return
        }
        val state = uiState.value
        val list = state.channels
        if (list.isEmpty()) return
        val idx = list.indexOfFirst { it.id == state.activeChannel.id }.coerceAtLeast(0)
        val preview = if (direction < 0) {
            list[(idx + 1) % list.size]
        } else {
            list[(idx - 1 + list.size) % list.size]
        }
        ephemeralState.update {
            it.copy(swipePreviewChannel = preview, swipePreviewDirection = direction)
        }
    }

    fun toggleCrownMode() {
        val next = if (ephemeralState.value.crownMode == CrownControlMode.CHANNEL) {
            CrownControlMode.VOLUME
        } else {
            CrownControlMode.CHANNEL
        }
        ephemeralState.update {
            it.copy(crownMode = next, isHudVisible = true)
        }
        showGestureFeedback(GestureFeedback.CrownModeChanged(next.label))
        scheduleHudAutoHide()
    }

    fun onCrownStep(direction: Int) {
        if (direction == 0) return
        when (ephemeralState.value.crownMode) {
            CrownControlMode.CHANNEL -> {
                if (direction > 0) zapNextChannel() else zapPreviousChannel()
            }
            CrownControlMode.VOLUME -> {
                adjustVolumeByDelta(direction * 0.08f)
            }
        }
    }

    fun adjustVolumeByDelta(deltaFraction: Float) {
        val next = (ephemeralState.value.volumeFraction + deltaFraction).coerceIn(0f, 1f)
        val targetIndex = (next * maxMusicVolume).toInt().coerceIn(0, maxMusicVolume)
        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, targetIndex, 0)
        val snappedFraction = targetIndex.toFloat() / maxMusicVolume.toFloat()
        ephemeralState.update { it.copy(volumeFraction = snappedFraction) }
        showGestureFeedback(
            GestureFeedback.Volume(
                fraction = snappedFraction,
                percent = (snappedFraction * 100).toInt()
            )
        )
    }

    fun adjustBrightnessByDelta(deltaFraction: Float) {
        val next = (ephemeralState.value.brightnessFraction + deltaFraction).coerceIn(0.1f, 1f)
        ephemeralState.update { it.copy(brightnessFraction = next) }
        showGestureFeedback(
            GestureFeedback.Brightness(
                fraction = next,
                percent = (next * 100).toInt()
            )
        )
    }

    fun togglePlayPause() {
        val nowPlaying = playerManager.togglePlayPause()
        ephemeralState.update { it.copy(isHudVisible = true) }
        showGestureFeedback(GestureFeedback.PlayPause(nowPlaying))
        scheduleHudAutoHide()
    }

    fun seekRelative(deltaSeconds: Int) {
        playerManager.seekRelative(deltaSeconds)
        showGestureFeedback(GestureFeedback.Seek(deltaSeconds))
        scheduleHudAutoHide()
    }

    fun jumpToLiveEdge() {
        playerManager.jumpToLiveEdge()
        showGestureFeedback(GestureFeedback.SnappedToLive)
        scheduleHudAutoHide()
    }

    fun toggleMute() {
        playerManager.toggleMute()
        scheduleHudAutoHide()
    }

    fun retryStream() {
        playerManager.retry()
        scheduleHudAutoHide()
    }

    fun setLatencyMode(mode: LatencyMode) {
        viewModelScope.launch {
            preferencesRepository.setLatencyMode(mode)
        }
        playerManager.updateLatencyMode(mode)
        scheduleHudAutoHide()
    }

    fun setLowPowerPreference(preference: LowPowerPreference) {
        viewModelScope.launch {
            preferencesRepository.setLowPowerPreference(preference)
        }
        scheduleHudAutoHide()
    }

    fun setKeepScreenOnWhilePlaying(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setKeepScreenOnWhilePlaying(enabled)
        }
        showGestureFeedback(GestureFeedback.KeepScreenOnChanged(enabled))
        scheduleHudAutoHide()
    }

    fun toggleVideoScaleMode() {
        val next = if (uiState.value.videoScaleMode == VideoScaleMode.FILL) {
            VideoScaleMode.FIT
        } else {
            VideoScaleMode.FILL
        }
        setVideoScaleMode(next)
    }

    fun setVideoScaleMode(mode: VideoScaleMode) {
        viewModelScope.launch {
            preferencesRepository.setVideoScaleMode(mode)
        }
        showGestureFeedback(GestureFeedback.ScaleChanged(mode))
        scheduleHudAutoHide()
    }

    fun selectCategory(category: ChannelCategory) {
        ephemeralState.update { it.copy(selectedCategory = category) }
    }

    fun toggleFavorite(channelId: String) {
        viewModelScope.launch {
            preferencesRepository.toggleFavorite(channelId)
        }
    }

    fun toggleActiveChannelFavorite() {
        val state = uiState.value
        val active = state.activeChannel
        val willBeFavorite = active.id !in state.favoriteChannelIds
        viewModelScope.launch {
            preferencesRepository.toggleFavorite(active.id)
        }
        showGestureFeedback(
            GestureFeedback.FavoriteChanged(
                callSign = active.callSign,
                isFavorite = willBeFavorite,
                accentHex = active.accentHex
            )
        )
        scheduleHudAutoHide()
    }

    fun openFavoriteChannels() {
        hudHideJob?.cancel()
        ephemeralState.update {
            it.copy(
                selectedCategory = ChannelCategory.FAVORITES,
                isChannelDrawerOpen = true,
                isSettingsSheetOpen = false,
                isHudVisible = true
            )
        }
    }

    fun openChannelDrawer() {
        hudHideJob?.cancel()
        ephemeralState.update {
            it.copy(
                isChannelDrawerOpen = true,
                isSettingsSheetOpen = false,
                isHudVisible = true
            )
        }
    }

    fun closeChannelDrawer() {
        ephemeralState.update { it.copy(isChannelDrawerOpen = false) }
        scheduleHudAutoHide()
    }

    fun openSettingsSheet() {
        hudHideJob?.cancel()
        ephemeralState.update {
            it.copy(
                isSettingsSheetOpen = true,
                isChannelDrawerOpen = false,
                isHudVisible = true
            )
        }
    }

    fun closeSettingsSheet() {
        ephemeralState.update { it.copy(isSettingsSheetOpen = false) }
        scheduleHudAutoHide()
    }

    fun openAddChannelDialog() {
        ephemeralState.update {
            it.copy(
                isAddChannelDialogOpen = true,
                isSettingsSheetOpen = false
            )
        }
    }

    fun closeAddChannelDialog() {
        ephemeralState.update { it.copy(isAddChannelDialogOpen = false) }
    }

    fun addCustomChannel(
        name: String,
        callSign: String,
        url: String,
        playImmediately: Boolean = true
    ) {
        viewModelScope.launch {
            val saved = preferencesRepository.addCustomChannel(
                name = name,
                callSign = callSign,
                streamUrl = url,
                selectAsCurrent = playImmediately
            )
            if (playImmediately) {
                ephemeralState.update {
                    it.copy(
                        isAddChannelDialogOpen = false,
                        isChannelDrawerOpen = false,
                        activeChannelId = saved.id
                    )
                }
                playerManager.tuneChannel(saved)
            } else {
                ephemeralState.update {
                    it.copy(
                        isAddChannelDialogOpen = false,
                        selectedCategory = ChannelCategory.CUSTOM
                    )
                }
            }
            showGestureFeedback(GestureFeedback.StreamSaved(saved.callSign, saved.accentHex))
            scheduleHudAutoHide()
        }
    }

    fun removeCustomChannel(channelId: String) {
        viewModelScope.launch {
            val wasActive = uiState.value.activeChannel.id == channelId
            preferencesRepository.removeCustomChannel(channelId)
            if (wasActive) {
                val fallback = ChannelCatalog.defaultChannels.first()
                preferencesRepository.setLastChannelId(fallback.id)
                ephemeralState.update { it.copy(activeChannelId = fallback.id) }
                playerManager.tuneChannel(fallback)
            }
        }
    }

    fun toggleHudVisibility() {
        val next = !ephemeralState.value.isHudVisible
        ephemeralState.update { it.copy(isHudVisible = next) }
        if (next) {
            scheduleHudAutoHide()
        } else {
            hudHideJob?.cancel()
        }
    }

    fun keepHudAlive() {
        ephemeralState.update { it.copy(isHudVisible = true) }
        scheduleHudAutoHide()
    }

    fun isDirectVoiceRecognizerAvailable(): Boolean {
        return voiceController.isDirectRecognizerAvailable()
    }

    fun buildVoiceRecognizerIntent() = voiceController.buildRecognizerIntent()

    fun startVoiceListening() {
        hudHideJob?.cancel()
        ephemeralState.update {
            it.copy(
                isChannelDrawerOpen = false,
                isSettingsSheetOpen = false,
                isHudVisible = true
            )
        }
        playerManager.setVoiceDucking(true)
        voiceController.startListening()
    }

    fun cancelVoiceSearch() {
        voiceController.cancel()
        scheduleHudAutoHide()
    }

    fun onVoicePermissionDenied() {
        voiceController.showPermissionDenied()
    }

    fun onFallbackVoiceResults(candidates: List<String>) {
        playerManager.setVoiceDucking(false)
        handleVoiceCandidates(candidates)
    }

    fun onFallbackVoiceError(message: String?) {
        playerManager.setVoiceDucking(false)
        if (message != null) {
            voiceController.showError(message)
        } else {
            voiceController.cancel()
        }
    }

    private fun handleVoiceCandidates(candidates: List<String>) {
        val channels = uiState.value.channels
        when (val result = VoiceChannelMatcher.matchCandidates(candidates, channels)) {
            is VoiceMatchResult.ChannelMatch -> {
                voiceController.cancel()
                selectChannel(result.channel.id)
                showGestureFeedback(
                    GestureFeedback.VoiceCommand(
                        label = "CH ${result.channel.number.toString().padStart(2, '0')} ${result.channel.callSign}",
                        accentHex = result.channel.accentHex
                    )
                )
            }
            is VoiceMatchResult.ActionMatch -> {
                voiceController.cancel()
                when (result.action) {
                    VoiceAction.NEXT_CHANNEL -> zapNextChannel()
                    VoiceAction.PREV_CHANNEL -> zapPreviousChannel()
                    VoiceAction.PAUSE -> {
                        playerManager.pause()
                        showGestureFeedback(GestureFeedback.VoiceCommand("PAUSED"))
                    }
                    VoiceAction.PLAY -> {
                        playerManager.resume()
                        showGestureFeedback(GestureFeedback.VoiceCommand("PLAYING"))
                    }
                    VoiceAction.MUTE -> {
                        playerManager.setMuted(true)
                        showGestureFeedback(GestureFeedback.VoiceCommand("MUTED"))
                    }
                    VoiceAction.UNMUTE -> {
                        playerManager.setMuted(false)
                        showGestureFeedback(GestureFeedback.VoiceCommand("SOUND ON"))
                    }
                    VoiceAction.GO_LIVE -> jumpToLiveEdge()
                }
            }
            is VoiceMatchResult.NoMatch -> {
                val spoken = result.transcript.ifBlank { "speech" }
                voiceController.showError("No channel found for \"$spoken\"")
            }
        }
    }

    private fun scheduleHudAutoHide() {
        hudHideJob?.cancel()
        hudHideJob = viewModelScope.launch {
            delay(3800L)
            val s = ephemeralState.value
            val phase = playerManager.telemetry.value.phase
            if (!s.isChannelDrawerOpen && !s.isSettingsSheetOpen && !s.isAddChannelDialogOpen &&
                voiceController.state.value is VoiceSearchState.Idle &&
                phase == PlaybackPhase.LIVE
            ) {
                ephemeralState.update { it.copy(isHudVisible = false) }
            }
        }
    }

    private fun showGestureFeedback(feedback: GestureFeedback) {
        feedbackClearJob?.cancel()
        ephemeralState.update { it.copy(gestureFeedback = feedback) }
        feedbackClearJob = viewModelScope.launch {
            delay(950L)
            ephemeralState.update { it.copy(gestureFeedback = null) }
        }
    }

    override fun onCleared() {
        super.onCleared()
        voiceController.release()
        batteryMonitor.release()
        playerManager.release()
    }
}
