package com.nexora.android.ui.components

import kotlin.math.roundToInt

/** Nivel de una barra de progreso: sano (verde), alerta (ámbar) o excedido (rojo). */
enum class ProgressLevel { HEALTHY, WARNING, EXCEEDED }

/**
 * [fraction] es lo que dibuja la barra (0..1, topada); [percent] es lo que se lee
 * (puede pasar de 100 para que "excedido" se note en el texto).
 */
data class Progress(val fraction: Float, val percent: Int, val level: ProgressLevel)

/** Desde aquí (inclusive) el uso deja de ser "sano": 80 % del total. */
private const val WARNING_RATIO = 0.8

/**
 * Progreso de [used] sobre [total] — crédito usado, avance de un plan, etc. Llegar
 * exactamente al total es alerta, no excedido (una tarjeta al tope aún no se pasó).
 * Sin total positivo no hay base para un porcentaje y la barra queda vacía.
 */
fun progressOf(used: Double, total: Double): Progress {
    if (total <= 0.0) return Progress(fraction = 0f, percent = 0, level = ProgressLevel.HEALTHY)
    val ratio = used.coerceAtLeast(0.0) / total
    val level = when {
        ratio > 1.0 -> ProgressLevel.EXCEEDED
        ratio >= WARNING_RATIO -> ProgressLevel.WARNING
        else -> ProgressLevel.HEALTHY
    }
    return Progress(fraction = ratio.coerceAtMost(1.0).toFloat(), percent = (ratio * 100).roundToInt(), level = level)
}
