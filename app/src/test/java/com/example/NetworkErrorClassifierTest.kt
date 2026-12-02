package com.example

import androidx.media3.common.PlaybackException
import com.example.player.NetworkErrorClassifier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class NetworkErrorClassifierTest {

    @Test
    fun `detects nested UnknownHostException as network error`() {
        val wrapped = RuntimeException(IOException(UnknownHostException("dwamdstream102.akamaized.net")))
        assertTrue(
            NetworkErrorClassifier.isNetworkRelatedError(
                errorCode = PlaybackException.ERROR_CODE_IO_UNSPECIFIED,
                throwable = wrapped
            )
        )
        assertEquals(
            "Host unreachable",
            NetworkErrorClassifier.friendlyErrorMessage(
                errorCode = PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
                errorCodeName = "ERROR_CODE_IO_NETWORK_CONNECTION_FAILED",
                throwable = wrapped,
                localizedMessage = "Source error"
            )
        )
    }

    @Test
    fun `maps timeout and connection refused and HTTP errors cleanly`() {
        assertEquals(
            "Stream timed out",
            NetworkErrorClassifier.friendlyErrorMessage(
                errorCode = PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT,
                errorCodeName = "ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT",
                throwable = SocketTimeoutException("timeout"),
                localizedMessage = null
            )
        )
        assertEquals(
            "Connection refused",
            NetworkErrorClassifier.friendlyErrorMessage(
                errorCode = PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
                errorCodeName = "ERROR_CODE_IO_NETWORK_CONNECTION_FAILED",
                throwable = ConnectException("refused"),
                localizedMessage = null
            )
        )
        assertEquals(
            "Stream unavailable (ERROR_CODE_IO_BAD_HTTP_STATUS)",
            NetworkErrorClassifier.friendlyErrorMessage(
                errorCode = PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS,
                errorCodeName = "ERROR_CODE_IO_BAD_HTTP_STATUS",
                throwable = IOException("404"),
                localizedMessage = null
            )
        )
        assertFalse(
            NetworkErrorClassifier.isNetworkRelatedError(
                errorCode = PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
                throwable = IllegalStateException("codec")
            )
        )
    }
}
