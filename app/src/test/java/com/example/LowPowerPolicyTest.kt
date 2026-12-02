package com.example

import com.example.model.LowPowerPreference
import com.example.player.LowPowerPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LowPowerPolicyTest {

    @Test
    fun `auto mode activates strictly below 20 percent when unplugged`() {
        assertTrue(LowPowerPolicy.shouldActivateLowPower(LowPowerPreference.AUTO, 19, isCharging = false))
        assertTrue(LowPowerPolicy.shouldActivateLowPower(LowPowerPreference.AUTO, 5, isCharging = false))
        assertFalse(LowPowerPolicy.shouldActivateLowPower(LowPowerPreference.AUTO, 20, isCharging = false))
        assertFalse(LowPowerPolicy.shouldActivateLowPower(LowPowerPreference.AUTO, 85, isCharging = false))
        assertFalse(LowPowerPolicy.shouldActivateLowPower(LowPowerPreference.AUTO, 12, isCharging = true))
    }

    @Test
    fun `manual overrides enforce ON and OFF regardless of battery level`() {
        assertTrue(LowPowerPolicy.shouldActivateLowPower(LowPowerPreference.ON, 95, isCharging = true))
        assertFalse(LowPowerPolicy.shouldActivateLowPower(LowPowerPreference.OFF, 8, isCharging = false))
    }

    @Test
    fun `effective brightness dims bright screen without brightening already dim screen`() {
        assertEquals(0.42f, LowPowerPolicy.effectiveBrightness(0.85f, isLowPowerActive = true), 0.001f)
        assertEquals(0.25f, LowPowerPolicy.effectiveBrightness(0.25f, isLowPowerActive = true), 0.001f)
        assertEquals(0.85f, LowPowerPolicy.effectiveBrightness(0.85f, isLowPowerActive = false), 0.001f)
    }

    @Test
    fun `telemetry polling slows down in low power mode`() {
        assertEquals(400L, LowPowerPolicy.telemetryPollIntervalMs(isLowPowerActive = false))
        assertEquals(1500L, LowPowerPolicy.telemetryPollIntervalMs(isLowPowerActive = true))
    }
}
