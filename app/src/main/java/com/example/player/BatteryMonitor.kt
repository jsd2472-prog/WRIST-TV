package com.example.player

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.core.content.ContextCompat
import com.example.model.BatteryStatus
import com.example.model.LowPowerPreference
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

interface BatteryStateMonitor {
    val batteryStatus: StateFlow<BatteryStatus>
    fun release()
}

internal object LowPowerPolicy {
    const val BATTERY_THRESHOLD_PERCENT = 20
    const val MAX_LOW_POWER_BRIGHTNESS = 0.42f
    const val LOW_POWER_MAX_VIDEO_FPS = 30
    const val LOW_POWER_MAX_VIDEO_WIDTH = 854
    const val LOW_POWER_MAX_VIDEO_HEIGHT = 480
    const val NORMAL_POLL_INTERVAL_MS = 400L
    const val LOW_POWER_POLL_INTERVAL_MS = 1500L

    fun shouldActivateLowPower(
        preference: LowPowerPreference,
        batteryPercent: Int,
        isCharging: Boolean
    ): Boolean {
        return when (preference) {
            LowPowerPreference.ON -> true
            LowPowerPreference.OFF -> false
            LowPowerPreference.AUTO -> batteryPercent in 0 until BATTERY_THRESHOLD_PERCENT && !isCharging
        }
    }

    fun effectiveBrightness(userBrightness: Float, isLowPowerActive: Boolean): Float {
        val clamped = userBrightness.coerceIn(0.1f, 1f)
        return if (isLowPowerActive) {
            minOf(clamped, MAX_LOW_POWER_BRIGHTNESS)
        } else {
            clamped
        }
    }

    fun telemetryPollIntervalMs(isLowPowerActive: Boolean): Long {
        return if (isLowPowerActive) LOW_POWER_POLL_INTERVAL_MS else NORMAL_POLL_INTERVAL_MS
    }

    fun parseBatteryIntent(intent: Intent?): BatteryStatus? {
        intent ?: return null
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        if (level < 0 || scale <= 0) return null
        val percent = ((level * 100f) / scale.toFloat()).toInt().coerceIn(0, 100)
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN)
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        return BatteryStatus(levelPercent = percent, isCharging = isCharging)
    }
}

class AndroidBatteryMonitor(context: Context) : BatteryStateMonitor {

    private val appContext = context.applicationContext
    private val batteryManager =
        appContext.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager

    private val _batteryStatus = MutableStateFlow(readInitialStatus())
    override val batteryStatus: StateFlow<BatteryStatus> = _batteryStatus.asStateFlow()

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            LowPowerPolicy.parseBatteryIntent(intent)?.let { parsed ->
                _batteryStatus.value = parsed
            }
        }
    }

    init {
        runCatching {
            val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
            val sticky = ContextCompat.registerReceiver(
                appContext,
                receiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
            LowPowerPolicy.parseBatteryIntent(sticky)?.let { parsed ->
                _batteryStatus.value = parsed
            }
        }
    }

    private fun readInitialStatus(): BatteryStatus {
        val intent = runCatching {
            appContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()
        LowPowerPolicy.parseBatteryIntent(intent)?.let { return it }

        val capacity = batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            ?.takeIf { it in 0..100 }
            ?: 100
        val charging = batteryManager?.isCharging ?: false
        return BatteryStatus(levelPercent = capacity, isCharging = charging)
    }

    override fun release() {
        runCatching {
            appContext.unregisterReceiver(receiver)
        }
    }
}
