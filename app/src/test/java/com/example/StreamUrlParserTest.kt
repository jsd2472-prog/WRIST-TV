package com.example

import com.example.data.StreamUrlParser
import com.example.data.StreamUrlValidationResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StreamUrlParserTest {

    @Test
    fun validHttpsUrl_extractsNormalizedUrlAndDerivedLabels() {
        val result = StreamUrlParser.validateAndParse("  https://live.nasa.gov/hls/index.m3u8  ")
        assertTrue(result is StreamUrlValidationResult.Valid)
        val valid = result as StreamUrlValidationResult.Valid
        assertEquals("https://live.nasa.gov/hls/index.m3u8", valid.normalizedUrl)
        assertEquals("Nasa", valid.suggestedName)
        assertEquals("NASA", valid.suggestedCallSign)
    }

    @Test
    fun bareHostnameAndPath_prependsHttpsAutomatically() {
        val result = StreamUrlParser.validateAndParse("cdn.example.org/streams/bloomberg_live.m3u8")
        assertTrue(result is StreamUrlValidationResult.Valid)
        val valid = result as StreamUrlValidationResult.Valid
        assertEquals("https://cdn.example.org/streams/bloomberg_live.m3u8", valid.normalizedUrl)
        assertEquals("Bloomberg Live", valid.suggestedName)
        assertEquals("BLOO", valid.suggestedCallSign)
    }

    @Test
    fun resolveNameAndCallSign_fallsBackToDerivedWhenBlank() {
        val valid = StreamUrlParser.validateAndParse("https://demo.tv/news/live.m3u8")
            as StreamUrlValidationResult.Valid
        val (name, callSign) = StreamUrlParser.resolveNameAndCallSign("", "", valid)
        assertEquals("Demo", name)
        assertEquals("DEMO", callSign)

        val (customName, customTag) = StreamUrlParser.resolveNameAndCallSign("World News", "wn24!", valid)
        assertEquals("World News", customName)
        assertEquals("WN24", customTag)
    }

    @Test
    fun rejectsBlankHttpAndInvalidHostInputs() {
        assertTrue(StreamUrlParser.validateAndParse("   ") is StreamUrlValidationResult.Invalid)
        assertTrue(StreamUrlParser.validateAndParse("http://example.com/live.m3u8") is StreamUrlValidationResult.Invalid)
        assertTrue(StreamUrlParser.validateAndParse("ftp://example.com/live.m3u8") is StreamUrlValidationResult.Invalid)
        assertTrue(StreamUrlParser.validateAndParse("https://localhost/live.m3u8") is StreamUrlValidationResult.Invalid)
        assertTrue(StreamUrlParser.validateAndParse("https://example.com/my stream.m3u8") is StreamUrlValidationResult.Invalid)
    }
}
