package com.nexora.android.ui.common

/**
 * Subtítulo de una fila de movimiento: `fecha · hora · método`, con las partes ya
 * formateadas. Las ausentes o en blanco se omiten sin dejar separadores sueltos
 * (el API hoy solo da fecha para la mayoría de los movimientos).
 */
fun movementSubtitle(date: String?, time: String?, method: String?): String =
    listOf(date, time, method)
        .mapNotNull { it?.trim()?.takeIf(String::isNotEmpty) }
        .joinToString(" · ")
