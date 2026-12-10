package com.nexora.android.data.offline

/**
 * Qué redes reportaron los callbacks de ConnectivityManager y si cada una sirve
 * (internet validado). Inmutable y sin tipos de Android para poder probarla;
 * [K] es `android.net.Network` en la app.
 *
 * Por qué existe: antes, en `onLost` se volvía a consultar
 * `connectivityManager.activeNetwork`, que en ese instante todavía devuelve la red
 * que se está perdiendo — el banner "Sin conexión" no aparecía hasta reabrir la
 * app. Aquí la red perdida se quita del mapa y listo.
 */
class NetworkStates<K>(private val usable: Map<K, Boolean> = emptyMap()) {

    val isOnline: Boolean get() = usable.values.any { it }

    fun onCapabilities(network: K, hasInternet: Boolean, isValidated: Boolean): NetworkStates<K> =
        NetworkStates(usable + (network to (hasInternet && isValidated)))

    fun onLost(network: K): NetworkStates<K> = NetworkStates(usable - network)
}
