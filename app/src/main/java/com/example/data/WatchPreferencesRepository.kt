package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.ChannelCategory
import com.example.model.LatencyMode
import com.example.model.LiveChannel
import com.example.model.LowPowerPreference
import com.example.model.VideoScaleMode
import com.example.model.WatchShape
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.watchDataStore: DataStore<Preferences> by preferencesDataStore(name = "wristtv_prefs")

data class WatchPreferences(
    val lastChannelId: String = ChannelCatalog.defaultChannels.first().id,
    val favoriteChannelIds: Set<String> = setOf("dw_en", "nasa_uhd"),
    val latencyMode: LatencyMode = LatencyMode.ULTRA_LOW,
    val videoScaleMode: VideoScaleMode = VideoScaleMode.FILL,
    val watchShape: WatchShape = WatchShape.ROUND,
    val isFullScreenHandheld: Boolean = false,
    val lowPowerPreference: LowPowerPreference = LowPowerPreference.AUTO,
    val customChannels: List<LiveChannel> = emptyList()
)

class WatchPreferencesRepository(private val context: Context) {

    private object Keys {
        val LAST_CHANNEL_ID = stringPreferencesKey("last_channel_id")
        val FAVORITES = stringSetPreferencesKey("favorite_channels")
        val LATENCY_MODE = stringPreferencesKey("latency_mode")
        val SCALE_MODE = stringPreferencesKey("scale_mode")
        val WATCH_SHAPE = stringPreferencesKey("watch_shape")
        val FULLSCREEN_HANDHELD = booleanPreferencesKey("fullscreen_handheld")
        val LOW_POWER_PREF = stringPreferencesKey("low_power_preference")
        val CUSTOM_CHANNELS = stringPreferencesKey("custom_channels_json")
    }

    val preferencesFlow: Flow<WatchPreferences> = context.watchDataStore.data.map { prefs ->
        WatchPreferences(
            lastChannelId = prefs[Keys.LAST_CHANNEL_ID] ?: ChannelCatalog.defaultChannels.first().id,
            favoriteChannelIds = prefs[Keys.FAVORITES] ?: setOf("dw_en", "nasa_uhd"),
            latencyMode = prefs[Keys.LATENCY_MODE]?.let { name ->
                LatencyMode.entries.firstOrNull { it.name == name }
            } ?: LatencyMode.ULTRA_LOW,
            videoScaleMode = prefs[Keys.SCALE_MODE]?.let { name ->
                VideoScaleMode.entries.firstOrNull { it.name == name }
            } ?: VideoScaleMode.FILL,
            watchShape = prefs[Keys.WATCH_SHAPE]?.let { name ->
                WatchShape.entries.firstOrNull { it.name == name }
            } ?: WatchShape.ROUND,
            isFullScreenHandheld = prefs[Keys.FULLSCREEN_HANDHELD] ?: false,
            lowPowerPreference = prefs[Keys.LOW_POWER_PREF]?.let { name ->
                LowPowerPreference.entries.firstOrNull { it.name == name }
            } ?: LowPowerPreference.AUTO,
            customChannels = decodeCustomChannels(prefs[Keys.CUSTOM_CHANNELS])
        )
    }

    suspend fun setLastChannelId(channelId: String) {
        context.watchDataStore.edit { it[Keys.LAST_CHANNEL_ID] = channelId }
    }

    suspend fun toggleFavorite(channelId: String) {
        context.watchDataStore.edit { prefs ->
            val current = prefs[Keys.FAVORITES] ?: setOf("dw_en", "nasa_uhd")
            prefs[Keys.FAVORITES] = if (channelId in current) {
                current - channelId
            } else {
                current + channelId
            }
        }
    }

    suspend fun setLatencyMode(mode: LatencyMode) {
        context.watchDataStore.edit { it[Keys.LATENCY_MODE] = mode.name }
    }

    suspend fun setVideoScaleMode(mode: VideoScaleMode) {
        context.watchDataStore.edit { it[Keys.SCALE_MODE] = mode.name }
    }

    suspend fun setWatchShape(shape: WatchShape) {
        context.watchDataStore.edit { it[Keys.WATCH_SHAPE] = shape.name }
    }

    suspend fun setFullScreenHandheld(fullScreen: Boolean) {
        context.watchDataStore.edit { it[Keys.FULLSCREEN_HANDHELD] = fullScreen }
    }

    suspend fun setLowPowerPreference(preference: LowPowerPreference) {
        context.watchDataStore.edit { it[Keys.LOW_POWER_PREF] = preference.name }
    }

    suspend fun addCustomChannel(name: String, callSign: String, streamUrl: String) {
        context.watchDataStore.edit { prefs ->
            val existing = decodeCustomChannels(prefs[Keys.CUSTOM_CHANNELS]).toMutableList()
            val nextNumber = ChannelCatalog.defaultChannels.size + existing.size + 1
            val cleanCallSign = callSign.trim().uppercase().take(4).ifEmpty {
                name.trim().uppercase().take(3).ifEmpty { "TV" }
            }
            val newChannel = LiveChannel(
                id = "custom_${System.currentTimeMillis()}",
                number = nextNumber,
                name = name.trim(),
                callSign = cleanCallSign,
                category = ChannelCategory.CUSTOM,
                streamUrl = streamUrl.trim(),
                accentHex = 0xFFF59E0B,
                programTitle = "Custom HLS Live Stream",
                isCustom = true
            )
            existing.add(newChannel)
            prefs[Keys.CUSTOM_CHANNELS] = encodeCustomChannels(existing)
            prefs[Keys.LAST_CHANNEL_ID] = newChannel.id
        }
    }

    suspend fun removeCustomChannel(channelId: String) {
        context.watchDataStore.edit { prefs ->
            val filtered = decodeCustomChannels(prefs[Keys.CUSTOM_CHANNELS])
                .filterNot { it.id == channelId }
                .mapIndexed { index, ch ->
                    ch.copy(number = ChannelCatalog.defaultChannels.size + index + 1)
                }
            prefs[Keys.CUSTOM_CHANNELS] = encodeCustomChannels(filtered)
        }
    }

    private fun encodeCustomChannels(channels: List<LiveChannel>): String {
        val array = JSONArray()
        channels.forEach { ch ->
            val obj = JSONObject().apply {
                put("id", ch.id)
                put("number", ch.number)
                put("name", ch.name)
                put("callSign", ch.callSign)
                put("streamUrl", ch.streamUrl)
                put("accentHex", ch.accentHex)
                put("programTitle", ch.programTitle)
            }
            array.put(obj)
        }
        return array.toString()
    }

    private fun decodeCustomChannels(raw: String?): List<LiveChannel> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    add(
                        LiveChannel(
                            id = obj.getString("id"),
                            number = obj.optInt("number", ChannelCatalog.defaultChannels.size + i + 1),
                            name = obj.getString("name"),
                            callSign = obj.optString("callSign", "TV"),
                            category = ChannelCategory.CUSTOM,
                            streamUrl = obj.getString("streamUrl"),
                            accentHex = obj.optLong("accentHex", 0xFFF59E0B),
                            programTitle = obj.optString("programTitle", "Custom HLS Live Stream"),
                            isCustom = true
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
