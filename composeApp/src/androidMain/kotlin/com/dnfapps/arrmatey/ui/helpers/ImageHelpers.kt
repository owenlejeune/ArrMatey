package com.dnfapps.arrmatey.ui.helpers

import android.content.Context
import android.graphics.Bitmap
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import coil3.compose.LocalPlatformContext
import coil3.request.CachePolicy
import coil3.request.ErrorResult
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.bitmapConfig
import coil3.request.crossfade
import coil3.request.transformations
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.atomic.AtomicBoolean

internal object ImageNetworkChangeTracker {
    private val registered = AtomicBoolean(false)
    private val _networkGeneration = MutableStateFlow(0)
    val networkGeneration: StateFlow<Int> = _networkGeneration.asStateFlow()

    @Volatile
    private var lastNetworkKey: String? = null

    fun observe(context: Context): StateFlow<Int> {
        if (registered.compareAndSet(false, true)) {
            val cm = context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            if (cm != null) {
                try {
                    cm.registerDefaultNetworkCallback(
                        object : ConnectivityManager.NetworkCallback() {
                            override fun onAvailable(network: Network) {
                                notifyIfChanged(network, cm.getNetworkCapabilities(network))
                            }

                            override fun onCapabilitiesChanged(
                                network: Network,
                                networkCapabilities: NetworkCapabilities,
                            ) {
                                notifyIfChanged(network, networkCapabilities)
                            }
                        },
                    )
                } catch (_: Exception) {
                    // Ignore in previews or environments without ACCESS_NETWORK_STATE
                }
            }
        }
        return networkGeneration
    }

    private fun notifyIfChanged(network: Network, capabilities: NetworkCapabilities?) {
        val isValidated = capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
        val isWifi = capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        val isCellular = capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true
        val key = "${network.networkHandle}:$isWifi:$isCellular:$isValidated"
        val previous = lastNetworkKey
        lastNetworkKey = key
        if (previous != null && previous != key && isValidated) {
            _networkGeneration.update { it + 1 }
        }
    }
}

@Composable
fun rememberRemoteImageData(
    url: String?,
    cacheKey: String? = url,
    crossfade: Boolean = true,
    trim: Boolean = true,
    onError: (ImageRequest, ErrorResult) -> Unit = { _, _ -> },
    onSuccess: (ImageRequest, SuccessResult) -> Unit = { _, _ -> },
    onStart: (ImageRequest) -> Unit = { _ -> },
    onCancel: (ImageRequest) -> Unit = { _ -> },
): ImageRequest {
    val context = LocalPlatformContext.current
    val currentOnError by rememberUpdatedState(onError)
    val currentOnSuccess by rememberUpdatedState(onSuccess)
    val currentOnStart by rememberUpdatedState(onStart)
    val currentOnCancel by rememberUpdatedState(onCancel)

    var hasFailed by remember(url) { mutableStateOf(false) }
    var retryNonce by remember(url) { mutableIntStateOf(0) }

    val networkGeneration by ImageNetworkChangeTracker.observe(context).collectAsState()
    var lastSeenGeneration by remember(url) { mutableIntStateOf(networkGeneration) }

    LaunchedEffect(url, networkGeneration) {
        if (networkGeneration != lastSeenGeneration) {
            lastSeenGeneration = networkGeneration
            if (hasFailed) {
                hasFailed = false
                retryNonce++
            }
        }
    }

    return remember(url, cacheKey, crossfade, trim, retryNonce) {
        ImageRequest
            .Builder(context)
            .data(url)
            .diskCacheKey(cacheKey)
            .networkCachePolicy(CachePolicy.ENABLED)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .crossfade(crossfade)
            .listener(
                onError = { req, err ->
                    hasFailed = true
                    currentOnError(req, err)
                },
                onSuccess = { req, res ->
                    hasFailed = false
                    currentOnSuccess(req, res)
                },
                onStart = { req -> currentOnStart(req) },
                onCancel = { req -> currentOnCancel(req) },
            ).apply {
                if (retryNonce > 0) {
                    memoryCacheKeyExtra("retry", retryNonce.toString())
                }
                if (trim) {
                    bitmapConfig(Bitmap.Config.ARGB_8888)
                    transformations(TrimTransparencyTransformation())
                }
            }.build()
    }
}
