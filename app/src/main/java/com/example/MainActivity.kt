package com.example

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognizerIntent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.wear.ambient.AmbientLifecycleObserver
import com.example.model.VoiceSearchState
import com.example.ui.WatchViewModel
import com.example.ui.components.AddCustomChannelDialog
import com.example.ui.components.RadialHudOverlay
import com.example.ui.components.WatchAmbientOverlay
import com.example.ui.components.WatchChannelDrawer
import com.example.ui.components.WatchPlayerSurface
import com.example.ui.components.WatchQuickSettingsSheet
import com.example.ui.components.WatchVoiceOverlay
import com.example.ui.theme.OledBlack
import com.example.ui.theme.WristTvTheme
import com.example.wear.WearAmbientPolicy
import com.example.wear.wearRotaryAction

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            WristTvTheme {
                WristTvRootScreen(activity = this)
            }
        }
    }
}

@Composable
private fun WristTvRootScreen(
    activity: ComponentActivity,
    viewModel: WatchViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val player by viewModel.playerFlow.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    val configuration = LocalConfiguration.current
    val context = LocalContext.current
    val hostView = LocalView.current

    val isWatchHardware = context.packageManager.hasSystemFeature(PackageManager.FEATURE_WATCH)

    DisposableEffect(lifecycleOwner, isWatchHardware) {
        val lifecycleObserver = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> viewModel.onForeground()
                Lifecycle.Event.ON_STOP -> viewModel.onBackground()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)

        val ambientObserver = if (isWatchHardware) {
            runCatching {
                AmbientLifecycleObserver(
                    activity,
                    object : AmbientLifecycleObserver.AmbientLifecycleCallback {
                        override fun onEnterAmbient(ambientDetails: AmbientLifecycleObserver.AmbientDetails) {
                            viewModel.onAmbientChanged(
                                isAmbient = true,
                                isLowBitAmbient = ambientDetails.deviceHasLowBitAmbient,
                                burnInProtectionRequired = ambientDetails.burnInProtectionRequired
                            )
                        }

                        override fun onUpdateAmbient() {
                            viewModel.onAmbientTick()
                        }

                        override fun onExitAmbient() {
                            viewModel.onAmbientChanged(isAmbient = false)
                        }
                    }
                ).also { observer ->
                    lifecycleOwner.lifecycle.addObserver(observer)
                }
            }.getOrNull()
        } else {
            null
        }

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
            ambientObserver?.let { lifecycleOwner.lifecycle.removeObserver(it) }
        }
    }

    LaunchedEffect(uiState.effectiveBrightnessFraction) {
        val lp = activity.window.attributes
        lp.screenBrightness = uiState.effectiveBrightnessFraction.coerceIn(0.1f, 1f)
        activity.window.attributes = lp
    }

    val keepScreenAwake = WearAmbientPolicy.shouldKeepScreenOn(
        phase = uiState.telemetry.phase,
        isAmbient = uiState.ambientState.isAmbient,
        isPlaying = uiState.telemetry.isPlaying,
        keepScreenOnWhilePlaying = uiState.keepScreenOnWhilePlaying
    )

    DisposableEffect(keepScreenAwake, hostView) {
        hostView.keepScreenOn = keepScreenAwake
        if (keepScreenAwake) {
            activity.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            activity.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            hostView.keepScreenOn = false
            activity.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    val speechFallbackLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.filter { it.isNotBlank() }
                .orEmpty()
            if (matches.isNotEmpty()) {
                viewModel.onFallbackVoiceResults(matches)
            } else {
                viewModel.onFallbackVoiceError("Didn't catch that. Try again")
            }
        } else {
            viewModel.onFallbackVoiceError(null)
        }
    }

    val startVoiceFlow: () -> Unit = {
        if (viewModel.isDirectVoiceRecognizerAvailable()) {
            viewModel.startVoiceListening()
        } else {
            val intent = viewModel.buildVoiceRecognizerIntent()
            if (intent.resolveActivity(context.packageManager) != null) {
                speechFallbackLauncher.launch(intent)
            } else {
                viewModel.onFallbackVoiceError("Speech recognition unavailable on this device")
            }
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startVoiceFlow()
        } else {
            viewModel.onVoicePermissionDenied()
        }
    }

    val requestVoiceSearch: () -> Unit = {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            startVoiceFlow()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val isMainPlayerRotaryActive = !uiState.isChannelDrawerOpen &&
        !uiState.isSettingsSheetOpen &&
        !uiState.isAddChannelDialogOpen &&
        uiState.voiceSearchState is VoiceSearchState.Idle &&
        !uiState.ambientState.isAmbient

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(OledBlack)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        val isRoundViewport = configuration.isScreenRound
        val viewportSize = minOf(maxWidth, maxHeight)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .wearRotaryAction(
                    active = isMainPlayerRotaryActive,
                    onStep = viewModel::onCrownStep
                )
        ) {
            if (WearAmbientPolicy.shouldShowAmbientOverlay(uiState.ambientState.isAmbient)) {
                WatchAmbientOverlay(
                    activeChannel = uiState.activeChannel,
                    phase = uiState.telemetry.phase,
                    ambientState = uiState.ambientState,
                    isRoundViewport = isRoundViewport,
                    viewportSize = viewportSize,
                    onTapWake = { viewModel.onAmbientChanged(isAmbient = false) }
                )
            } else {
                WatchPlayerSurface(
                    player = player,
                    activeChannel = uiState.activeChannel,
                    telemetry = uiState.telemetry,
                    scaleMode = uiState.videoScaleMode,
                    brightnessFraction = uiState.effectiveBrightnessFraction,
                    isLowPowerActive = uiState.isLowPowerActive,
                    isActualWatchScreen = true,
                    isRoundViewport = isRoundViewport,
                    viewportSize = viewportSize,
                    onSingleTap = viewModel::toggleHudVisibility,
                    onDoubleTapCenter = viewModel::togglePlayPause,
                    onDoubleTapLeft = { viewModel.seekRelative(-10) },
                    onDoubleTapRight = { viewModel.seekRelative(10) },
                    onSwipeNextChannel = viewModel::zapNextChannel,
                    onSwipePrevChannel = viewModel::zapPreviousChannel,
                    onHorizontalSwipePreview = viewModel::updateHorizontalSwipePreview,
                    onSwipeUpFromBottom = viewModel::openChannelDrawer,
                    onSwipeDownFromTop = viewModel::openSettingsSheet,
                    onVerticalVolumeDrag = viewModel::adjustVolumeByDelta,
                    onVerticalBrightnessDrag = viewModel::adjustBrightnessByDelta,
                    onPinchScaleChange = viewModel::setVideoScaleMode,
                    onRetry = viewModel::retryStream,
                    onNextChannel = viewModel::zapNextChannel
                )

                RadialHudOverlay(
                    activeChannel = uiState.activeChannel,
                    telemetry = uiState.telemetry,
                    latencyMode = uiState.latencyMode,
                    scaleMode = uiState.videoScaleMode,
                    isHudVisible = uiState.isHudVisible &&
                        !uiState.isChannelDrawerOpen &&
                        !uiState.isSettingsSheetOpen &&
                        uiState.voiceSearchState is VoiceSearchState.Idle,
                    isRoundViewport = isRoundViewport,
                    viewportSize = viewportSize,
                    batteryPercent = uiState.batteryPercent,
                    isLowPowerActive = uiState.isLowPowerActive,
                    burnInProtectionRequired = uiState.ambientState.burnInProtectionRequired,
                    isActiveFavorite = uiState.activeChannel.id in uiState.favoriteChannelIds,
                    gestureFeedback = uiState.gestureFeedback,
                    swipePreviewChannel = uiState.swipePreviewChannel,
                    swipePreviewDirection = uiState.swipePreviewDirection,
                    onTogglePlayPause = viewModel::togglePlayPause,
                    onPrevChannel = viewModel::zapPreviousChannel,
                    onNextChannel = viewModel::zapNextChannel,
                    onJumpToLive = viewModel::jumpToLiveEdge,
                    onToggleMute = viewModel::toggleMute,
                    onToggleScale = viewModel::toggleVideoScaleMode,
                    onToggleActiveFavorite = viewModel::toggleActiveChannelFavorite,
                    onOpenChannels = viewModel::openChannelDrawer,
                    onOpenSettings = viewModel::openSettingsSheet,
                    onVoiceSearch = requestVoiceSearch
                )

                AnimatedVisibility(
                    visible = uiState.isChannelDrawerOpen,
                    enter = slideInVertically { it / 2 } + fadeIn(),
                    exit = slideOutVertically { it / 2 } + fadeOut()
                ) {
                    WatchChannelDrawer(
                        channels = uiState.channels,
                        activeChannelId = uiState.activeChannel.id,
                        favoriteChannelIds = uiState.favoriteChannelIds,
                        selectedCategory = uiState.selectedCategory,
                        isRoundViewport = isRoundViewport,
                        viewportSize = viewportSize,
                        onSelectCategory = viewModel::selectCategory,
                        onSelectChannel = viewModel::selectChannel,
                        onToggleFavorite = viewModel::toggleFavorite,
                        onRemoveCustomChannel = viewModel::removeCustomChannel,
                        onOpenAddChannel = viewModel::openAddChannelDialog,
                        onVoiceSearch = requestVoiceSearch,
                        onClose = viewModel::closeChannelDrawer
                    )
                }

                AnimatedVisibility(
                    visible = uiState.isSettingsSheetOpen,
                    enter = slideInVertically { -it / 2 } + fadeIn(),
                    exit = slideOutVertically { -it / 2 } + fadeOut()
                ) {
                    WatchQuickSettingsSheet(
                        latencyMode = uiState.latencyMode,
                        scaleMode = uiState.videoScaleMode,
                        telemetry = uiState.telemetry,
                        batteryPercent = uiState.batteryPercent,
                        isCharging = uiState.isCharging,
                        lowPowerPreference = uiState.lowPowerPreference,
                        isLowPowerActive = uiState.isLowPowerActive,
                        keepScreenOnWhilePlaying = uiState.keepScreenOnWhilePlaying,
                        crownMode = uiState.crownMode,
                        isRoundViewport = isRoundViewport,
                        viewportSize = viewportSize,
                        onSelectLatencyMode = viewModel::setLatencyMode,
                        onSelectScaleMode = viewModel::setVideoScaleMode,
                        onSelectLowPowerPreference = viewModel::setLowPowerPreference,
                        onToggleKeepScreenOn = viewModel::setKeepScreenOnWhilePlaying,
                        onToggleCrownMode = viewModel::toggleCrownMode,
                        onOpenAddChannel = viewModel::openAddChannelDialog,
                        onJumpToLiveEdge = viewModel::jumpToLiveEdge,
                        onClose = viewModel::closeSettingsSheet
                    )
                }

                AnimatedVisibility(
                    visible = uiState.voiceSearchState !is VoiceSearchState.Idle,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    WatchVoiceOverlay(
                        voiceState = uiState.voiceSearchState,
                        isRoundViewport = isRoundViewport,
                        viewportSize = viewportSize,
                        onRetryVoice = requestVoiceSearch,
                        onClose = viewModel::cancelVoiceSearch
                    )
                }

                if (uiState.isAddChannelDialogOpen) {
                    AddCustomChannelDialog(
                        isWatchScreen = true,
                        isRoundViewport = isRoundViewport,
                        viewportSize = viewportSize,
                        onDismiss = viewModel::closeAddChannelDialog,
                        onAddChannel = viewModel::addCustomChannel
                    )
                }
            }
        }
    }
}
