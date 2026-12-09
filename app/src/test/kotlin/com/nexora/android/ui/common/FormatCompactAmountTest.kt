package com.nexora.android.ui.common

import org.junit.Assert.assertEquals
import org.junit.Test

/** Monto corto para las celdas del calendario ("$512", "$1.5k"). */
class FormatCompactAmountTest {

    @Test
    fun `bajo mil va entero y redondeado`() {
        assertEquals("$0", formatCompactAmount(0.0))
        assertEquals("$512", formatCompactAmount(512.0))
        assertEquals("$203", formatCompactAmount(202.5))
        assertEquals("$999", formatCompactAmount(999.4))
    }

    @Test
    fun `desde mil va en miles con un decimal si hace falta`() {
        assertEquals("$1k", formatCompactAmount(999.5))
        assertEquals("$1k", formatCompactAmount(1000.0))
        assertEquals("$1.5k", formatCompactAmount(1_500.0))
        assertEquals("$1.2k", formatCompactAmount(1_240.8))
        assertEquals("$12k", formatCompactAmount(12_000.0))
        assertEquals("$999.9k", formatCompactAmount(999_940.0))
    }

    @Test
    fun `desde un millon va en millones`() {
        assertEquals("$1M", formatCompactAmount(999_950.0))
        assertEquals("$1.3M", formatCompactAmount(1_250_000.0))
    }

    @Test
    fun `los negativos llevan signo`() {
        assertEquals("-$1.5k", formatCompactAmount(-1_500.0))
    }
}
