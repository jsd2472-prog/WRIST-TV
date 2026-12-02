package com.example.player

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import androidx.media3.common.PlaybackException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

interface NetworkConnectivityMonitor {
    val isOnline: StateFlow<Boolean>
    fun refresh(): Boolean
    fun release()
}

internal object NetworkErrorClassifier {

    fun isNetworkRelatedError(errorCode: Int, throwable: Throwable?): Boolean {
        if (errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED ||
            errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT ||
            errorCode == PlaybackException.ERROR_CODE_IO_UNSPECIFIED
        ) {
            return true
        }
        return hasCause<UnknownHostException>(throwable) ||
            hasCause<ConnectException>(throwable) ||
            hasCause<SocketTimeoutException>(throwable) ||
            hasCause<NoRouteToHostException>(throwable)
    }

    fun friendlyErrorMessage(
        errorCode: Int,
        errorCodeName: String,
        throwable: Throwable?,
        localizedMessage: String?
    ): String {
        return when {
            hasCause<UnknownHostException>(throwable) -> "Host unreachable"
            errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT ||
                hasCause<SocketTimeoutException>(throwable) -> "Stream timed out"
            errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED ||
                hasCause<ConnectException>(throwable) -> "Connection refused"
            errorCode == PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS ->
                "Stream unavailable ($errorCodeName)"
            else -> localizedMessage ?: "Broadcast interrupted"
        }
    }

    private inline fun <reified T : Throwable> hasCause(throwable: Throwable?): Boolean {
        var current: Throwable? = throwable
        var depth = 0
        while (current != null && depth < 10) {
            if (current is T) return true
            current = current.cause
            depth++
        }
        return false
    }
}

class AndroidNetworkMonitor(context: Context) : NetworkConnectivityMonitor {

    private val connectivityManager =
        context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    private val _isOnline = MutableStateFlow(computeIsOnline())
    override val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            _isOnline.value = computeIsOnline()
        }

        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
            _isOnline.value = computeIsOnline()
        }

        override fun onLost(network: Network) {
            _isOnline.value = computeIsOnline()
        }

        override fun onUnavailable() {
            _isOnline.value = false
        }
    }

    init {
        runCatching {
            connectivityManager.registerDefaultNetworkCallback(networkCallback)
        }
    }

    override fun refresh(): Boolean {
        val online = computeIsOnline()
        _isOnline.value = online
        return online
    }

    override fun release() {
        runCatching {
            connectivityManager.unregisterNetworkCallback(networkCallback)
        }
    }

    private fun computeIsOnline(): Boolean {
        val activeNetwork = connectivityManager.activeNetwork ?: return false
        val capabilities = connectivityManager.getNetworkCapabilities(activeNetwork) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }
}
