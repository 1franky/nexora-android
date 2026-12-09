package com.nexora.android.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class ProgressLevelTest {

    @Test
    fun `uso bajo es sano y el porcentaje se redondea`() {
        val progress = progressOf(used = 7_320.0, total = 25_000.0)
        assertEquals(29, progress.percent)
        assertEquals(0.2928f, progress.fraction, 0.0001f)
        assertEquals(ProgressLevel.HEALTHY, progress.level)
    }

    @Test
    fun `el porcentaje se redondea al entero mas cercano, no se trunca`() {
        assertEquals(67, progressOf(used = 2.0, total = 3.0).percent)
    }

    @Test
    fun `justo antes del umbral sigue sano y en el umbral pasa a alerta`() {
        assertEquals(ProgressLevel.HEALTHY, progressOf(used = 79.9, total = 100.0).level)
        assertEquals(ProgressLevel.WARNING, progressOf(used = 80.0, total = 100.0).level)
    }

    @Test
    fun `llegar exactamente al total es alerta, no excedido`() {
        val progress = progressOf(used = 100.0, total = 100.0)
        assertEquals(ProgressLevel.WARNING, progress.level)
        assertEquals(100, progress.percent)
        assertEquals(1f, progress.fraction, 0f)
    }

    @Test
    fun `pasarse del total es excedido, el porcentaje lo refleja y la barra se topa en 1`() {
        val progress = progressOf(used = 150.0, total = 100.0)
        assertEquals(ProgressLevel.EXCEEDED, progress.level)
        assertEquals(150, progress.percent)
        assertEquals(1f, progress.fraction, 0f)
    }

    @Test
    fun `uso negativo se trata como cero`() {
        val progress = progressOf(used = -20.0, total = 100.0)
        assertEquals(0, progress.percent)
        assertEquals(0f, progress.fraction, 0f)
        assertEquals(ProgressLevel.HEALTHY, progress.level)
    }

    @Test
    fun `sin total no hay base para un porcentaje`() {
        val progress = progressOf(used = 50.0, total = 0.0)
        assertEquals(0, progress.percent)
        assertEquals(0f, progress.fraction, 0f)
        assertEquals(ProgressLevel.HEALTHY, progress.level)
    }
}
