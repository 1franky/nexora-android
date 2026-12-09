package com.nexora.android.ui.common

import java.time.LocalDate
import java.time.YearMonth

private const val DAYS_PER_WEEK = 7

/**
 * Cuadrícula del calendario mensual, semanas de lunes a domingo (como en México):
 * cada fila tiene 7 celdas y `null` marca los huecos antes del día 1 y después del
 * último día del mes.
 */
fun calendarGrid(month: YearMonth): List<List<LocalDate?>> {
    // DayOfWeek.value: lunes = 1 … domingo = 7, así que los huecos iniciales son value - 1.
    val leading = month.atDay(1).dayOfWeek.value - 1
    val days = (1..month.lengthOfMonth()).map { month.atDay(it) }
    val cells: List<LocalDate?> = List(leading) { null } + days
    return cells.chunked(DAYS_PER_WEEK) { week -> week + List(DAYS_PER_WEEK - week.size) { null } }
}
