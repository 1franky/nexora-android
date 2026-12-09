package com.nexora.android.ui.common

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Regla común con nexora-web: centavos solo cuando los hay. Con centavos
 * distintos de cero, 2 decimales; si el monto es entero, sin decimales.
 */
class FormatAmountTest {

    @Test
    fun `cero va sin decimales`() {
        assertEquals("$0", formatAmount(0.0))
    }

    @Test
    fun `un entero va sin decimales y con separador de miles`() {
        assertEquals("$95", formatAmount(95.0))
        assertEquals("$14,500", formatAmount(14_500.0))
        assertEquals("$1,234,567", formatAmount(1_234_567.0))
    }

    @Test
    fun `con centavos van siempre dos decimales`() {
        assertEquals("$202.50", formatAmount(202.5))
        assertEquals("$4,384.30", formatAmount(4_384.3))
        assertEquals("$0.05", formatAmount(0.05))
        assertEquals("$1,000.01", formatAmount(1_000.01))
    }

    @Test
    fun `el ruido de punto flotante no inventa decimales`() {
        assertEquals("$0.30", formatAmount(0.1 + 0.2))
        assertEquals("$3", formatAmount(1.1 + 1.9))
    }

    @Test
    fun `se redondea a centavos, la mitad hacia arriba`() {
        assertEquals("$1.24", formatAmount(1.235))
        // La mitad sube aunque el centavo sea par (no es redondeo bancario).
        assertEquals("$1.23", formatAmount(1.225))
        // 1.005 en binario es 1.00499…; se redondea sobre el decimal que se escribe,
        // igual que Intl.NumberFormat en web.
        assertEquals("$1.01", formatAmount(1.005))
        assertEquals("$10", formatAmount(9.999))
        assertEquals("$10", formatAmount(10.004))
    }

    @Test
    fun `los negativos llevan el signo menos delante`() {
        assertEquals("-$500", formatAmount(-500.0))
        assertEquals("-$22.50", formatAmount(-22.5))
        assertEquals("-$1,241", formatAmount(-1_241.0))
    }

    @Test
    fun `un negativo que redondea a cero no lleva signo`() {
        assertEquals("$0", formatAmount(-0.001))
    }
}
