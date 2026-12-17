package com.naitik.gaming

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities

data class NetworkStatus(
    val connected: Boolean,
    val connectionType: String
)

class GamingNetwork(context: Context) {

    private val connectivityManager =
        context.getSystemService(
            Context.CONNECTIVITY_SERVICE
        ) as ConnectivityManager

    fun getNetworkStatus(): NetworkStatus {
        val network = connectivityManager.activeNetwork
            ?: return NetworkStatus(false, "Disconnected")

        val capabilities =
            connectivityManager.getNetworkCapabilities(network)
                ?: return NetworkStatus(false, "Disconnected")

        val type = when {
            capabilities.hasTransport(
                NetworkCapabilities.TRANSPORT_WIFI
            ) -> "Wi-Fi"

            capabilities.hasTransport(
                NetworkCapabilities.TRANSPORT_CELLULAR
            ) -> "Mobile Data"

            capabilities.hasTransport(
                NetworkCapabilities.TRANSPORT_ETHERNET
            ) -> "Ethernet"

            else -> "Other"
        }

        return NetworkStatus(
            connected = true,
            connectionType = type
        )
    }
}
