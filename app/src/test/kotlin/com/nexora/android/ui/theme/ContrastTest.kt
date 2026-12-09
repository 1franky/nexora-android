package com.nexora.android.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Contraste WCAG de los tokens (plan-rediseno-visual.md, sección 3: "texto sobre
 * degradados ≥ 4.5:1 en ambos modos"). Comprueba los valores reales de Color.kt;
 * un token que se mueva por debajo del mínimo rompe aquí y no en una captura.
 */
class ContrastTest {

    private fun assertAtLeast(min: Double, fg: Color, bg: Color, what: String) {
        val ratio = contrastRatio(fg, bg)
        assertTrue("$what: ${"%.2f".format(ratio)} < $min", ratio >= min)
    }

    @Test
    fun `contrastRatio da los valores de referencia de WCAG`() {
        assertEquals(21.0, contrastRatio(Color.Black, Color.White), 0.01)
        assertEquals(1.0, contrastRatio(Color.White, Color.White), 0.0001)
        // #777777 sobre blanco: 4.48 (el gris clásico que no llega a AA).
        assertEquals(4.48, contrastRatio(Color(0xFF777777), Color.White), 0.01)
        // #6C4BF4 (primary claro) sobre blanco, calculado aparte: 5.32.
        assertEquals(5.32, contrastRatio(Color(0xFF6C4BF4), Color.White), 0.01)
        // Canal muy oscuro (≤ 0.03928) usa el tramo lineal c / 12.92: #050505 vs negro = 1.03.
        assertEquals(1.03, contrastRatio(Color(0xFF050505), Color.Black), 0.005)
        // Simétrica: el orden de los argumentos no importa.
        assertEquals(contrastRatio(Color(0xFF6C4BF4), Color.White), contrastRatio(Color.White, Color(0xFF6C4BF4)), 0.0001)
    }

    @Test
    fun `texto blanco se lee sobre ambos extremos del degradado hero en los dos modos`() {
        listOf(LightHeroGradientStart, LightHeroGradientEnd, DarkHeroGradientStart, DarkHeroGradientEnd).forEach {
            assertAtLeast(4.5, Color.White, it, "blanco sobre hero $it")
        }
    }

    @Test
    fun `texto blanco se lee sobre ambos extremos de todos los degradados de tarjeta`() {
        CardGradient.entries.forEach { gradient ->
            val (start, end) = cardGradientColors(gradient)
            assertAtLeast(4.5, Color.White, start, "blanco sobre inicio de $gradient")
            assertAtLeast(4.5, Color.White, end, "blanco sobre fin de $gradient")
        }
    }

    @Test
    fun `onPrimary se lee sobre primary en los dos modos`() {
        assertAtLeast(4.5, LightOnPrimary, LightPrimary, "onPrimary claro")
        assertAtLeast(4.5, DarkOnPrimary, DarkPrimary, "onPrimary oscuro")
    }

    @Test
    fun `primary se lee como texto sobre surface y background en los dos modos`() {
        assertAtLeast(4.5, LightPrimary, LightSurface, "primary sobre surface claro")
        assertAtLeast(4.5, LightPrimary, LightBackground, "primary sobre background claro")
        assertAtLeast(4.5, DarkPrimary, DarkSurface, "primary sobre surface oscuro")
        assertAtLeast(4.5, DarkPrimary, DarkBackground, "primary sobre background oscuro")
    }

    @Test
    fun `el borde de los campos se distingue de surface en los dos modos`() {
        assertAtLeast(3.0, LightFieldOutline, LightSurface, "fieldOutline claro")
        assertAtLeast(3.0, DarkFieldOutline, DarkSurface, "fieldOutline oscuro")
    }
}
