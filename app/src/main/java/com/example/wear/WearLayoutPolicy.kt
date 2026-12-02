package com.example.wear

import com.example.model.PlaybackPhase

data class WearAmbientState(
    val isAmbient: Boolean = false,
    val isLowBitAmbient: Boolean = false,
    val burnInProtectionRequired: Boolean = false,
    val ambientTickCount: Int = 0
)

data class WearViewportMetrics(
    val isCompactWatch: Boolean,
    val safeHorizontalPadDp: Float,
    val safeVerticalPadDp: Float,
    val transportButtonSizeDp: Float,
    val centerPlaySizeDp: Float,
    val transportSpacingDp: Float,
    val useTwoRowActions: Boolean,
    val dialogHorizontalPadDp: Float
)

object WearLayoutPolicy {

    const val SMALL_ROUND_THRESHOLD_DP = 215f
    const val ACTION_SPLIT_THRESHOLD_DP = 350f
    const val BURN_IN_MIN_INSET_DP = 10f

    fun computeMetrics(
        viewportMinDp: Float,
        isRoundViewport: Boolean,
        burnInProtectionRequired: Boolean = false
    ): WearViewportMetrics {
        val safeViewport = viewportMinDp.coerceAtLeast(160f)
        val isCompact = safeViewport < SMALL_ROUND_THRESHOLD_DP
        val baseHoriz = if (isRoundViewport) {
            (safeViewport * 0.145f).coerceAtLeast(22f)
        } else {
            14f
        }
        val baseVert = if (isRoundViewport) {
            (safeViewport * 0.088f).coerceAtLeast(14f)
        } else {
            12f
        }
        val burnInFloor = if (burnInProtectionRequired) BURN_IN_MIN_INSET_DP else 0f

        return WearViewportMetrics(
            isCompactWatch = isCompact,
            safeHorizontalPadDp = maxOf(baseHoriz, burnInFloor),
            safeVerticalPadDp = maxOf(baseVert, burnInFloor),
            transportButtonSizeDp = if (isCompact) 36f else 40f,
            centerPlaySizeDp = if (isCompact) 48f else 54f,
            transportSpacingDp = if (isCompact) 8f else 14f,
            useTwoRowActions = isRoundViewport && safeViewport < ACTION_SPLIT_THRESHOLD_DP,
            dialogHorizontalPadDp = if (isRoundViewport) (safeViewport * 0.12f).coerceAtLeast(18f) else 16f
        )
    }
}

object WearAmbientPolicy {
    fun shouldKeepScreenOn(
        phase: PlaybackPhase,
        isAmbient: Boolean,
        isPlaying: Boolean = false,
        keepScreenOnWhilePlaying: Boolean = true
    ): Boolean {
        if (!keepScreenOnWhilePlaying || isAmbient) return false
        return isPlaying ||
            phase == PlaybackPhase.LIVE ||
            phase == PlaybackPhase.BUFFERING ||
            phase == PlaybackPhase.CONNECTING
    }

    fun shouldShowAmbientOverlay(isAmbient: Boolean): Boolean = isAmbient
}
