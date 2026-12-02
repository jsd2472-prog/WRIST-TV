package com.example.data

import java.net.URI
import java.util.Locale

sealed interface StreamUrlValidationResult {
    data class Valid(
        val normalizedUrl: String,
        val suggestedName: String,
        val suggestedCallSign: String
    ) : StreamUrlValidationResult

    data class Invalid(val errorMessage: String) : StreamUrlValidationResult
}

object StreamUrlParser {

    fun validateAndParse(rawInput: String): StreamUrlValidationResult {
        val cleaned = rawInput
            .trim()
            .trim('"', '\'')
            .replace("\n", "")
            .replace("\r", "")

        if (cleaned.isEmpty()) {
            return StreamUrlValidationResult.Invalid("Enter a live stream URL")
        }

        if (cleaned.any { it.isWhitespace() }) {
            return StreamUrlValidationResult.Invalid("Stream URL cannot contain spaces")
        }

        val lower = cleaned.lowercase(Locale.US)
        if (lower.startsWith("http://")) {
            return StreamUrlValidationResult.Invalid("Use an https:// stream URL")
        }

        val hasScheme = cleaned.contains("://")
        if (hasScheme && !lower.startsWith("https://")) {
            return StreamUrlValidationResult.Invalid("Only https:// stream URLs are supported")
        }

        val candidate = if (hasScheme) cleaned else "https://$cleaned"
        val uri = runCatching { URI(candidate) }.getOrNull()
            ?: return StreamUrlValidationResult.Invalid("Enter a valid https:// stream URL")

        val host = uri.host?.trim().orEmpty()
        if (host.isEmpty() || !host.contains('.')) {
            return StreamUrlValidationResult.Invalid("Enter a valid host (e.g. stream.example.com)")
        }

        val normalizedUrl = uri.toString()
        val suggestedName = deriveChannelName(host, uri.path.orEmpty())
        val suggestedCallSign = deriveCallSign(suggestedName)

        return StreamUrlValidationResult.Valid(
            normalizedUrl = normalizedUrl,
            suggestedName = suggestedName,
            suggestedCallSign = suggestedCallSign
        )
    }

    fun resolveNameAndCallSign(
        rawName: String,
        rawCallSign: String,
        parsed: StreamUrlValidationResult.Valid
    ): Pair<String, String> {
        val finalName = rawName.trim().ifEmpty { parsed.suggestedName }
        val finalCallSign = rawCallSign.trim()
            .uppercase(Locale.US)
            .filter { it.isLetterOrDigit() }
            .take(4)
            .ifEmpty { deriveCallSign(finalName) }
        return finalName to finalCallSign
    }

    private fun deriveChannelName(host: String, path: String): String {
        val pathFile = path.substringAfterLast('/')
            .substringBeforeLast('.')
            .replace('_', ' ')
            .replace('-', ' ')
            .trim()

        val genericFiles = setOf(
            "index", "playlist", "master", "stream", "live", "manifest", "chunklist", "video", ""
        )
        val rawLabel = if (pathFile.lowercase(Locale.US) !in genericFiles && pathFile.length >= 2) {
            pathFile
        } else {
            val hostParts = host.lowercase(Locale.US)
                .removePrefix("www.")
                .removePrefix("live.")
                .removePrefix("cdn.")
                .removePrefix("stream.")
                .split('.')
            hostParts.firstOrNull { it.isNotBlank() } ?: host
        }

        return rawLabel
            .split(' ')
            .filter { it.isNotBlank() }
            .joinToString(" ") { token ->
                token.replaceFirstChar { ch ->
                    if (ch.isLowerCase()) ch.titlecase(Locale.US) else ch.toString()
                }
            }
            .take(28)
            .ifEmpty { "Live Stream" }
    }

    private fun deriveCallSign(name: String): String {
        val alphaNum = name.uppercase(Locale.US).filter { it.isLetterOrDigit() }
        return alphaNum.take(4).ifEmpty { "LIVE" }
    }
}
