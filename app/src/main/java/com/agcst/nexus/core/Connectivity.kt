package com.agcst.nexus.core

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged

fun Context.isOnline(): Boolean {
    return try {
        val manager = getSystemService(ConnectivityManager::class.java) ?: return false
        val capabilities = manager.getNetworkCapabilities(manager.activeNetwork) ?: return false
        capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    } catch (_: Exception) {
        false
    }
}

fun Context.connectivityFlow(): Flow<Boolean> = callbackFlow {
    val manager = getSystemService(ConnectivityManager::class.java)
    if (manager == null) {
        trySend(false)
        awaitClose { }
        return@callbackFlow
    }

    fun emitCurrent() {
        trySend(isOnline())
    }

    val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) = emitCurrent()

        override fun onLost(network: Network) = emitCurrent()

        override fun onCapabilitiesChanged(
            network: Network,
            networkCapabilities: NetworkCapabilities,
        ) = emitCurrent()
    }

    emitCurrent()
    try {
        manager.registerDefaultNetworkCallback(callback)
    } catch (_: Exception) {
        trySend(false)
    }

    awaitClose {
        runCatching { manager.unregisterNetworkCallback(callback) }
    }
}.distinctUntilChanged().conflate()
