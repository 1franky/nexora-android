package com.nexora.android.ui.common

import java.time.LocalDate

data class DayGroup<T>(val date: LocalDate, val items: List<T>)

/**
 * Agrupa movimientos (o lo que sea fechado) por día para las listas "por día":
 * el día más reciente primero y, dentro de cada día, el orden en que llegaron
 * (el API ya los manda ordenados; reordenarlos aquí escondería ese criterio).
 */
fun <T> groupByDay(items: List<T>, dateOf: (T) -> LocalDate): List<DayGroup<T>> =
    items.groupBy(dateOf)
        .map { (date, dayItems) -> DayGroup(date, dayItems) }
        .sortedByDescending { it.date }
