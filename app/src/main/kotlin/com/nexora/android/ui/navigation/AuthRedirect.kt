package com.nexora.android.ui.navigation

/** A dónde mandar al usuario cuando cambia la sesión. */
enum class AuthRedirect { DASHBOARD, LOGIN }

/**
 * Solo una transición real de sesión (login: false → true; logout: true → false)
 * reinicia la navegación. El primer valor que llega al crear —o recrear, al rotar
 * o cambiar el tema— no tiene [previous]: ahí el NavHost ya arranca en su
 * destino inicial o restaura el back stack guardado, y navegar lo borraría.
 */
fun authRedirect(previous: Boolean?, current: Boolean?): AuthRedirect? {
    if (previous == null || current == null || previous == current) return null
    return if (current) AuthRedirect.DASHBOARD else AuthRedirect.LOGIN
}
