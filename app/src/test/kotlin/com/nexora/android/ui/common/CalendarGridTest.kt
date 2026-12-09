package com.nexora.android.ui.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class CalendarGridTest {

    @Test
    fun `diciembre 2026 empieza en martes, con un hueco el lunes`() {
        val grid = calendarGrid(YearMonth.of(2026, 12))

        assertEquals(listOf(null) + (1..6).map { LocalDate.of(2026, 12, it) }, grid.first())
        // 31 cae en jueves: la última semana termina con tres huecos.
        assertEquals((28..31).map { LocalDate.of(2026, 12, it) } + listOf(null, null, null), grid.last())
        assertEquals(5, grid.size)
    }

    @Test
    fun `un mes que empieza en lunes no tiene hueco inicial`() {
        // Junio 2026 empieza en lunes.
        val grid = calendarGrid(YearMonth.of(2026, 6))

        assertEquals(LocalDate.of(2026, 6, 1), grid.first().first())
    }

    @Test
    fun `un mes que empieza en domingo deja seis huecos`() {
        // Noviembre 2026 empieza en domingo.
        val firstWeek = calendarGrid(YearMonth.of(2026, 11)).first()

        (0..5).forEach { assertNull(firstWeek[it]) }
        assertEquals(LocalDate.of(2026, 11, 1), firstWeek[6])
    }

    @Test
    fun `febrero de 28 dias que empieza en lunes cabe en cuatro semanas exactas`() {
        // Febrero 2027: 28 días, empieza en lunes.
        val grid = calendarGrid(YearMonth.of(2027, 2))

        assertEquals(4, grid.size)
        assertEquals(LocalDate.of(2027, 2, 28), grid.last().last())
    }

    @Test
    fun `todas las semanas tienen siete celdas y aparecen todos los dias en orden`() {
        val month = YearMonth.of(2026, 8) // empieza en sábado y ocupa 6 semanas
        val grid = calendarGrid(month)

        assertEquals(6, grid.size)
        grid.forEach { assertEquals(7, it.size) }
        assertEquals((1..31).map { month.atDay(it) }, grid.flatten().filterNotNull())
    }
}
