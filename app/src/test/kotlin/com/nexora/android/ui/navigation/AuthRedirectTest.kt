package com.nexora.android.ui.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AuthRedirectTest {

    @Test
    fun `primer valor tras crear o recrear la Activity no navega`() {
        assertNull(authRedirect(previous = null, current = true))
        assertNull(authRedirect(previous = null, current = false))
        assertNull(authRedirect(previous = null, current = null))
    }

    @Test
    fun `login real lleva a Dashboard`() {
        assertEquals(AuthRedirect.DASHBOARD, authRedirect(previous = false, current = true))
    }

    @Test
    fun `logout real lleva a Login`() {
        assertEquals(AuthRedirect.LOGIN, authRedirect(previous = true, current = false))
    }

    @Test
    fun `sin cambio de sesion no navega`() {
        assertNull(authRedirect(previous = true, current = true))
        assertNull(authRedirect(previous = false, current = false))
    }

    @Test
    fun `estado desconocido de nuevo no navega`() {
        assertNull(authRedirect(previous = true, current = null))
        assertNull(authRedirect(previous = false, current = null))
    }
}
