package com.nexora.android.data.offline

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Expone si el dispositivo tiene internet como [StateFlow] observable —
 * para el banner "sin conexión" (NexoraNavHost) y para disparar
 * [com.nexora.android.sync.SyncWorker] en cuanto vuelve la conexión, sin
 * esperar a que WorkManager reevalúe su constraint por su cuenta.
 */
class ConnectivityObserver(context: Context) {

    private val connectivityManager =
        context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    private val _isOnline = MutableStateFlow(currentlyOnline())
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    /**
     * Redes vistas por los callbacks. Llegan todas por el mismo hilo de
     * ConnectivityManager, pero se sincroniza por si acaso.
     */
    private var networks = NetworkStates<Network>()

    /** Se llama una sola vez desde AppContainer al arrancar la app. */
    fun start() {
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        connectivityManager.registerNetworkCallback(
            request,
            object : ConnectivityManager.NetworkCallback() {
                // onAvailable no hace nada: justo después llega onCapabilitiesChanged
                // con las capacidades de esa red (validada o no), que es lo que importa.

                override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                    update {
                        it.onCapabilities(
                            network,
                            hasInternet = networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET),
                            isValidated = networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED),
                        )
                    }
                }

                // No se vuelve a consultar activeNetwork: en este instante todavía
                // devuelve la red que se está perdiendo (ver NetworkStates).
                override fun onLost(network: Network) {
                    update { it.onLost(network) }
                }
            },
        )
    }

    private fun update(change: (NetworkStates<Network>) -> NetworkStates<Network>) {
        synchronized(this) {
            networks = change(networks)
            _isOnline.value = networks.isOnline
        }
    }

    /** Solo para el valor inicial, antes de que lleguen los callbacks. */
    private fun currentlyOnline(): Boolean {
        val capabilities = connectivityManager.getNetworkCapabilities(connectivityManager.activeNetwork) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }
}
