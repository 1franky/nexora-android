package com.nexora.android.ui.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class DayGroupingTest {

    private data class Movement(val id: String, val date: String)

    @Test
    fun `agrupa por dia con el dia mas reciente primero`() {
        val movements = listOf(
            Movement("a", "2026-12-01"),
            Movement("b", "2026-12-03"),
            Movement("c", "2026-12-01"),
            Movement("d", "2026-12-02"),
        )

        val groups = groupByDay(movements) { LocalDate.parse(it.date) }

        assertEquals(
            listOf(LocalDate.of(2026, 12, 3), LocalDate.of(2026, 12, 2), LocalDate.of(2026, 12, 1)),
            groups.map { it.date },
        )
        assertEquals(listOf("b"), groups[0].items.map { it.id })
        assertEquals(listOf("d"), groups[1].items.map { it.id })
    }

    @Test
    fun `dentro de un dia conserva el orden original`() {
        val movements = listOf(Movement("x", "2026-12-01"), Movement("y", "2026-12-01"), Movement("z", "2026-12-01"))

        val groups = groupByDay(movements) { LocalDate.parse(it.date) }

        assertEquals(listOf("x", "y", "z"), groups.single().items.map { it.id })
    }

    @Test
    fun `sin movimientos no hay grupos`() {
        assertTrue(groupByDay(emptyList<Movement>()) { LocalDate.parse(it.date) }.isEmpty())
    }
}
