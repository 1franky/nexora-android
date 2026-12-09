package com.nexora.android.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PaletteSelectionTest {

    @Test
    fun `el mismo id siempre da el mismo color de categoria`() {
        val id = "3f1c2a9e-1111-4bbb-8ccc-0123456789ab"
        assertEquals(categoryHueFor(id), categoryHueFor(id))
    }

    @Test
    fun `el color se elige con el hash de String de Java modulo el tamano de la paleta`() {
        // Algoritmo documentado para que nexora-web pueda reproducirlo igual:
        // h = 31*h + charCode (int de 32 bits), índice = floorMod(h, n).
        val id = "abc" // "abc".hashCode() == 96354
        assertEquals(CategoryHue.entries[Math.floorMod(96354, CategoryHue.entries.size)], categoryHueFor(id))
        assertEquals(CardGradient.entries[Math.floorMod(96354, CardGradient.entries.size)], cardGradientFor(id))
    }

    @Test
    fun `un hash negativo no rompe la eleccion`() {
        // "polygenelubricants".hashCode() == Int.MIN_VALUE: el caso extremo de abs().
        val id = "polygenelubricants"
        assertTrue(id.hashCode() < 0)
        assertEquals(CategoryHue.entries[Math.floorMod(id.hashCode(), CategoryHue.entries.size)], categoryHueFor(id))
    }

    @Test
    fun `un hash negativo usa modulo positivo, no el valor absoluto del resto`() {
        // "categoria-negativa".hashCode() == -551004277: floorMod da 3 con 8 tonos,
        // mientras que abs(h % 8) daría 5 — web debe replicar floorMod, no abs.
        assertEquals(CategoryHue.entries[3], categoryHueFor("categoria-negativa"))
    }

    @Test
    fun `distintos ids reparten colores distintos`() {
        val hues = (1..50).map { categoryHueFor("categoria-$it") }.toSet()
        assertEquals(CategoryHue.entries.toSet(), hues)
    }

    @Test
    fun `un color guardado gana sobre el hash, sin importar mayusculas`() {
        assertEquals(CategoryHue.TEAL, categoryHueFor("abc", saved = "teal"))
        assertEquals(CategoryHue.PINK, categoryHueFor("abc", saved = "PINK"))
        assertEquals(CategoryHue.AMBER, categoryHueFor("abc", saved = " amber "))
        assertEquals(CardGradient.GRAPHITE, cardGradientFor("abc", saved = "Graphite"))
    }

    @Test
    fun `un color guardado desconocido o vacio cae al hash`() {
        assertEquals(categoryHueFor("abc"), categoryHueFor("abc", saved = "magenta"))
        assertEquals(categoryHueFor("abc"), categoryHueFor("abc", saved = " "))
        assertEquals(cardGradientFor("abc"), cardGradientFor("abc", saved = "#FF0000"))
    }
}
