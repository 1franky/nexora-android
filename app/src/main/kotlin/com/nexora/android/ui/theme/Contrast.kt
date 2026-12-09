package com.nexora.android.ui.theme

import androidx.compose.ui.graphics.Color
import kotlin.math.pow

/**
 * Razón de contraste WCAG 2.x entre dos colores opacos: (L1 + 0.05) / (L2 + 0.05)
 * con L1 la luminancia relativa mayor. Va de 1 (iguales) a 21 (negro/blanco).
 */
fun contrastRatio(a: Color, b: Color): Double {
    val la = relativeLuminance(a)
    val lb = relativeLuminance(b)
    return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
}

/** Luminancia relativa WCAG de un color sRGB (canales linealizados y ponderados). */
private fun relativeLuminance(color: Color): Double =
    0.2126 * linear(color.red) + 0.7152 * linear(color.green) + 0.0722 * linear(color.blue)

private fun linear(channel: Float): Double {
    val c = channel.toDouble()
    return if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
}
