package com.example.player

import com.example.model.ChannelCategory
import com.example.model.LiveChannel
import java.util.Locale
import kotlin.math.max

enum class VoiceAction {
    NEXT_CHANNEL,
    PREV_CHANNEL,
    PAUSE,
    PLAY,
    MUTE,
    UNMUTE,
    GO_LIVE
}

sealed interface VoiceMatchResult {
    data class ChannelMatch(val channel: LiveChannel) : VoiceMatchResult
    data class ActionMatch(val action: VoiceAction) : VoiceMatchResult
    data class NoMatch(val transcript: String) : VoiceMatchResult
}

internal object VoiceChannelMatcher {

    private val fillerWords = setOf(
        "switch", "change", "tune", "go", "play", "watch", "open", "put",
        "show", "find", "search", "for", "to", "on", "the", "tv", "stream", "please"
    )

    private val numberWords = mapOf(
        "zero" to 0,
        "one" to 1,
        "won" to 1,
        "first" to 1,
        "two" to 2,
        "to" to 2,
        "too" to 2,
        "second" to 2,
        "three" to 3,
        "third" to 3,
        "four" to 4,
        "for" to 4,
        "fourth" to 4,
        "five" to 5,
        "fifth" to 5,
        "six" to 6,
        "seven" to 7,
        "eight" to 8,
        "nine" to 9,
        "ten" to 10,
        "eleven" to 11,
        "twelve" to 12
    )

    fun matchCandidates(
        candidates: List<String>,
        channels: List<LiveChannel>
    ): VoiceMatchResult {
        val cleaned = candidates.map { it.trim() }.filter { it.isNotEmpty() }
        if (cleaned.isEmpty()) return VoiceMatchResult.NoMatch("")

        for (candidate in cleaned) {
            val result = matchSingle(candidate, channels)
            if (result !is VoiceMatchResult.NoMatch) {
                return result
            }
        }
        return VoiceMatchResult.NoMatch(cleaned.first())
    }

    fun matchSingle(
        rawTranscript: String,
        channels: List<LiveChannel>
    ): VoiceMatchResult {
        val normalized = normalize(rawTranscript)
        if (normalized.isEmpty()) return VoiceMatchResult.NoMatch(rawTranscript)

        // 1. Playback & navigation commands
        matchActionCommand(normalized)?.let { return VoiceMatchResult.ActionMatch(it) }

        // 2. Spoken channel number (e.g., "channel 2", "channel two", "number 4", or bare "3")
        extractChannelNumber(normalized)?.let { number ->
            channels.firstOrNull { it.number == number }?.let {
                return VoiceMatchResult.ChannelMatch(it)
            }
        }

        // 3. Score against call sign, channel name, category, and program title
        val queryTokens = normalized
            .split(" ")
            .filter { it.isNotBlank() && it !in fillerWords && it != "channel" && it != "number" }
        val condensedQuery = queryTokens.joinToString("")
        val cleanPhrase = queryTokens.joinToString(" ")

        if (cleanPhrase.isEmpty()) {
            return VoiceMatchResult.NoMatch(rawTranscript)
        }

        var bestChannel: LiveChannel? = null
        var bestScore = 0.0

        for (channel in channels) {
            val score = scoreChannel(channel, cleanPhrase, condensedQuery, queryTokens)
            if (score > bestScore) {
                bestScore = score
                bestChannel = channel
            }
        }

        return if (bestChannel != null && bestScore >= 0.55) {
            VoiceMatchResult.ChannelMatch(bestChannel)
        } else {
            VoiceMatchResult.NoMatch(rawTranscript)
        }
    }

    private fun matchActionCommand(normalized: String): VoiceAction? {
        val tokens = normalized.split(" ").filter { it.isNotBlank() }.toSet()
        return when {
            "unmute" in tokens || normalized.contains("sound on") || normalized.contains("volume on") ->
                VoiceAction.UNMUTE
            "mute" in tokens || "silence" in tokens || normalized.contains("sound off") ->
                VoiceAction.MUTE
            "next" in tokens || normalized.contains("channel up") ->
                VoiceAction.NEXT_CHANNEL
            "previous" in tokens || "prev" in tokens || normalized.contains("last channel") ||
                normalized.contains("channel down") || normalized == "back" ->
                VoiceAction.PREV_CHANNEL
            "pause" in tokens || normalized == "stop" || normalized == "stop playing" ->
                VoiceAction.PAUSE
            normalized == "play" || normalized == "resume" || normalized == "continue" ->
                VoiceAction.PLAY
            normalized.contains("go live") || normalized.contains("live edge") ->
                VoiceAction.GO_LIVE
            else -> null
        }
    }

    private fun extractChannelNumber(normalized: String): Int? {
        val tokens = normalized.split(" ").filter { it.isNotBlank() }
        // Direct bare number like "2" or "two"
        if (tokens.size == 1) {
            tokens[0].toIntOrNull()?.let { return it }
            numberWords[tokens[0]]?.let { return it }
        }

        // Pattern after "channel" or "number" or "ch"
        for (i in 0 until tokens.lastIndex) {
            val head = tokens[i]
            if (head == "channel" || head == "number" || head == "ch") {
                val next = tokens[i + 1]
                next.toIntOrNull()?.let { return it }
                numberWords[next]?.let { return it }
            }
        }

        // Any explicit digit token if no name keywords matched better (e.g., "france 24" stays name-matched unless "24" is channel 24)
        if ("channel" in tokens || "number" in tokens) {
            tokens.firstNotNullOfOrNull { it.toIntOrNull() ?: numberWords[it] }?.let { return it }
        }
        return null
    }

    private fun scoreChannel(
        channel: LiveChannel,
        cleanPhrase: String,
        condensedQuery: String,
        queryTokens: List<String>
    ): Double {
        val nameNorm = normalize(channel.name)
        val callSignNorm = normalize(channel.callSign)
        val condensedName = nameNorm.replace(" ", "")
        val categoryNorm = normalize(channel.category.label)

        if (cleanPhrase == callSignNorm || condensedQuery == callSignNorm) return 1.0
        if (cleanPhrase == nameNorm || condensedQuery == condensedName) return 0.98
        if (nameNorm.contains(cleanPhrase) || cleanPhrase.contains(nameNorm)) return 0.9
        if (callSignNorm.length >= 2 && cleanPhrase.contains(callSignNorm)) return 0.85

        val nameTokens = nameNorm.split(" ").filter { it.isNotBlank() }
        var tokenScore = 0.0
        for (qt in queryTokens) {
            if (qt == callSignNorm) {
                tokenScore = max(tokenScore, 0.95)
            } else if (qt in nameTokens) {
                tokenScore = max(tokenScore, 0.85)
            } else if (qt == categoryNorm &&
                channel.category != ChannelCategory.ALL &&
                channel.category != ChannelCategory.FAVORITES
            ) {
                tokenScore = max(tokenScore, 0.68)
            } else {
                for (nt in nameTokens) {
                    val sim = similarity(qt, nt)
                    if (sim >= 0.72) {
                        tokenScore = max(tokenScore, sim * 0.82)
                    }
                }
                val simCall = similarity(qt, callSignNorm)
                if (simCall >= 0.72) {
                    tokenScore = max(tokenScore, simCall * 0.86)
                }
            }
        }
        return tokenScore
    }

    private fun normalize(text: String): String {
        return text
            .lowercase(Locale.US)
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun similarity(a: String, b: String): Double {
        if (a.isEmpty() || b.isEmpty()) return 0.0
        if (a == b) return 1.0
        val maxLen = max(a.length, b.length)
        val dist = levenshtein(a, b)
        return (1.0 - dist.toDouble() / maxLen.toDouble()).coerceIn(0.0, 1.0)
    }

    private fun levenshtein(a: String, b: String): Int {
        val dp = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            var prev = dp[0]
            dp[0] = i
            for (j in 1..b.length) {
                val temp = dp[j]
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                dp[j] = minOf(dp[j] + 1, dp[j - 1] + 1, prev + cost)
                prev = temp
            }
        }
        return dp[b.length]
    }
}
