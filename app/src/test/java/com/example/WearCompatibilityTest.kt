package com.example

import com.example.model.PlaybackPhase
import com.example.wear.RotaryStepAccumulator
import com.example.wear.WearAmbientPolicy
import com.example.wear.WearLayoutPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WearCompatibilityTest {

    @Test
    fun rotaryAccumulator_ignoresSubThresholdAndTriggersDetents() {
        val accumulator = RotaryStepAccumulator(stepThresholdPx = 48f)

        assertEquals(0, accumulator.accumulate(20f))
        assertEquals(0, accumulator.accumulate(20f))
        assertEquals(1, accumulator.accumulate(12f)) // total 52 -> 1 step, 4f left
        assertEquals(0, accumulator.accumulate(40f)) // total 44 -> 0
        assertEquals(1, accumulator.accumulate(10f)) // total 54 -> 1 step
    }

    @Test
    fun rotaryAccumulator_resetsOnDirectionReversal() {
        val accumulator = RotaryStepAccumulator(stepThresholdPx = 48f)

        assertEquals(0, accumulator.accumulate(40f))
        // Direction reverses before crossing threshold: should reset positive remainder
        assertEquals(0, accumulator.accumulate(-24f))
        assertEquals(-1, accumulator.accumulate(-26f))

        accumulator.reset()
        assertEquals(0, accumulator.accumulate(-24f))
    }

    @Test
    fun wearLayoutPolicy_smallRound192dpFitsTransportClusterWithinSafeWidth() {
        val metrics = WearLayoutPolicy.computeMetrics(
            viewportMinDp = 192f,
            isRoundViewport = true,
            burnInProtectionRequired = true
        )

        assertTrue(metrics.isCompactWatch)
        assertTrue(metrics.useTwoRowActions)
        assertTrue(metrics.safeHorizontalPadDp >= WearLayoutPolicy.BURN_IN_MIN_INSET_DP)
        assertTrue(metrics.safeVerticalPadDp >= WearLayoutPolicy.BURN_IN_MIN_INSET_DP)

        val availableWidth = 192f - (metrics.safeHorizontalPadDp * 2f)
        val transportClusterWidth =
            (metrics.transportButtonSizeDp * 2f) +
                metrics.centerPlaySizeDp +
                (metrics.transportSpacingDp * 2f)
        assertTrue(
            "Expected transport cluster ($transportClusterWidth) <= available width ($availableWidth)",
            transportClusterWidth <= availableWidth
        )
    }

    @Test
    fun wearLayoutPolicy_standardRoundAndLargeFlatScreen() {
        val standardRound = WearLayoutPolicy.computeMetrics(
            viewportMinDp = 227f,
            isRoundViewport = true,
            burnInProtectionRequired = false
        )
        assertFalse(standardRound.isCompactWatch)
        assertTrue(standardRound.useTwoRowActions)

        val tabletOrHandheld = WearLayoutPolicy.computeMetrics(
            viewportMinDp = 400f,
            isRoundViewport = false,
            burnInProtectionRequired = false
        )
        assertFalse(tabletOrHandheld.isCompactWatch)
        assertFalse(tabletOrHandheld.useTwoRowActions)
    }

    @Test
    fun wearAmbientPolicy_disablesKeepScreenOnInAmbientOrStandbyPhases() {
        assertTrue(WearAmbientPolicy.shouldKeepScreenOn(PlaybackPhase.LIVE, isAmbient = false))
        assertTrue(WearAmbientPolicy.shouldKeepScreenOn(PlaybackPhase.BUFFERING, isAmbient = false))
        assertTrue(WearAmbientPolicy.shouldKeepScreenOn(PlaybackPhase.CONNECTING, isAmbient = false))
        assertTrue(
            WearAmbientPolicy.shouldKeepScreenOn(
                phase = PlaybackPhase.PAUSED,
                isAmbient = false,
                isPlaying = true,
                keepScreenOnWhilePlaying = true
            )
        )

        assertFalse(
            WearAmbientPolicy.shouldKeepScreenOn(
                phase = PlaybackPhase.LIVE,
                isAmbient = false,
                isPlaying = true,
                keepScreenOnWhilePlaying = false
            )
        )
        assertFalse(WearAmbientPolicy.shouldKeepScreenOn(PlaybackPhase.LIVE, isAmbient = true))
        assertFalse(WearAmbientPolicy.shouldKeepScreenOn(PlaybackPhase.PAUSED, isAmbient = false))
        assertFalse(WearAmbientPolicy.shouldKeepScreenOn(PlaybackPhase.OFFLINE, isAmbient = false))
        assertFalse(WearAmbientPolicy.shouldKeepScreenOn(PlaybackPhase.ERROR, isAmbient = false))

        assertTrue(WearAmbientPolicy.shouldShowAmbientOverlay(isAmbient = true))
        assertFalse(WearAmbientPolicy.shouldShowAmbientOverlay(isAmbient = false))
    }
}
