package com.nexora.android.data.offline

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NetworkStatesTest {

    private val empty = NetworkStates<String>()

    @Test
    fun `sin redes no hay conexion`() {
        assertFalse(empty.isOnline)
    }

    @Test
    fun `una red con internet validado da conexion`() {
        assertTrue(empty.onCapabilities("wifi", hasInternet = true, isValidated = true).isOnline)
    }

    @Test
    fun `internet sin validar o validado sin internet no cuenta`() {
        assertFalse(empty.onCapabilities("wifi", hasInternet = true, isValidated = false).isOnline)
        assertFalse(empty.onCapabilities("wifi", hasInternet = false, isValidated = true).isOnline)
    }

    @Test
    fun `perder la unica red quita la conexion aunque el sistema aun la reporte activa`() {
        val online = empty.onCapabilities("wifi", hasInternet = true, isValidated = true)
        assertFalse(online.onLost("wifi").isOnline)
    }

    @Test
    fun `perder una red con otra validada mantiene la conexion`() {
        val both = empty
            .onCapabilities("wifi", hasInternet = true, isValidated = true)
            .onCapabilities("datos", hasInternet = true, isValidated = true)
        assertTrue(both.onLost("wifi").isOnline)
    }

    @Test
    fun `una red que deja de estar validada se actualiza`() {
        val online = empty.onCapabilities("wifi", hasInternet = true, isValidated = true)
        assertFalse(online.onCapabilities("wifi", hasInternet = true, isValidated = false).isOnline)
    }

    @Test
    fun `perder una red desconocida no cambia nada`() {
        val online = empty.onCapabilities("wifi", hasInternet = true, isValidated = true)
        assertTrue(online.onLost("datos").isOnline)
    }
}
