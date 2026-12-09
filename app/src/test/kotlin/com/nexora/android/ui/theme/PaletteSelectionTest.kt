package com.nexora.android.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Debe dar exactamente lo mismo que nexora-web (src/theme/pickColor.ts y
 * tests/pickColor.test.ts, W14.1): la misma categoría o tarjeta, el mismo color
 * en ambas apps.
 */
class PaletteSelectionTest {

    @Test
    fun `stableHash coincide con los vectores de referencia de FNV-1a 32 (mismos que web)`() {
        assertEquals(0x811c9dc5L, stableHash(""))
        assertEquals(0xe40c292cL, stableHash("a"))
        assertEquals(0xbf9cf968L, stableHash("foobar"))
    }

    @Test
    fun `el orden de las paletas es el mismo que en web`() {
        assertEquals(
            listOf("green", "red", "pink", "blue", "orange", "violet", "teal", "amber"),
            CategoryHue.entries.map { it.name.lowercase() },
        )
        assertEquals(
            listOf("blue", "violet", "green", "pink", "orange", "graphite"),
            CardGradient.entries.map { it.name.lowercase() },
        )
    }

    @Test
    fun `sin color guardado el tono es FNV-1a del id modulo el tamano de la paleta`() {
        // Esperados calculados aparte (hash % 8 y hash % 6); un hash >= 2^31 prueba
        // que se toma sin signo, como `>>> 0` en web.
        assertEquals(CategoryHue.VIOLET, categoryHueFor("")) // 0x811c9dc5
        assertEquals(CategoryHue.ORANGE, categoryHueFor("a")) // 0xe40c292c
        assertEquals(CategoryHue.GREEN, categoryHueFor("foobar")) // 0xbf9cf968
        assertEquals(CategoryHue.PINK, categoryHueFor("3f1c2a9e-0d4b-4e7a-9a51-2b6c8d0e1f23")) // 0xf8e71d7a
        assertEquals(CardGradient.BLUE, cardGradientFor("3f1c2a9e-0d4b-4e7a-9a51-2b6c8d0e1f23"))
        assertEquals(CardGradient.ORANGE, cardGradientFor("tarjeta-a")) // 0x1dce32d0
        assertEquals(CardGradient.GREEN, cardGradientFor("categoria-1")) // 0x2bf6bd52
    }

    @Test
    fun `cada tono es alcanzable con algun id`() {
        assertEquals(CategoryHue.entries.toSet(), (0 until 200).map { categoryHueFor("id-$it") }.toSet())
        assertEquals(CardGradient.entries.toSet(), (0 until 200).map { cardGradientFor("id-$it") }.toSet())
    }

    @Test
    fun `un color guardado conocido gana sobre el hash`() {
        CategoryHue.entries.forEach { assertEquals(it, categoryHueFor("cualquier-id", saved = it.name.lowercase())) }
        CardGradient.entries.forEach { assertEquals(it, cardGradientFor("cualquier-id", saved = it.name.lowercase())) }
    }

    @Test
    fun `un color guardado desconocido o vacio se ignora y se usa el hash`() {
        val byHash = categoryHueFor("cualquier-id")
        assertEquals(byHash, categoryHueFor("cualquier-id", saved = "morado-que-ya-no-existe"))
        assertEquals(byHash, categoryHueFor("cualquier-id", saved = null))
        assertEquals(byHash, categoryHueFor("cualquier-id", saved = ""))
        // Igual que web: la clave es exacta, en minúsculas.
        assertEquals(byHash, categoryHueFor("cualquier-id", saved = "TEAL"))
    }
}
