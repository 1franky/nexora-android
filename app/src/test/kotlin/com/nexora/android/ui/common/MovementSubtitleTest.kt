package com.nexora.android.ui.common

import org.junit.Assert.assertEquals
import org.junit.Test

class MovementSubtitleTest {

    @Test
    fun `une fecha, hora y metodo con punto medio`() {
        assertEquals("3 dic · 8:40 · TDC Nu", movementSubtitle(date = "3 dic", time = "8:40", method = "TDC Nu"))
    }

    @Test
    fun `omite las partes ausentes o en blanco sin dejar separadores sueltos`() {
        assertEquals("3 dic · Efectivo", movementSubtitle(date = "3 dic", time = null, method = "Efectivo"))
        assertEquals("Efectivo", movementSubtitle(date = " ", time = null, method = "Efectivo"))
        assertEquals("3 dic", movementSubtitle(date = "3 dic", time = "", method = null))
    }

    @Test
    fun `recorta espacios de cada parte`() {
        assertEquals("3 dic · Efectivo", movementSubtitle(date = " 3 dic ", time = null, method = "Efectivo  "))
    }

    @Test
    fun `sin ninguna parte queda vacio`() {
        assertEquals("", movementSubtitle(date = null, time = null, method = null))
    }
}
