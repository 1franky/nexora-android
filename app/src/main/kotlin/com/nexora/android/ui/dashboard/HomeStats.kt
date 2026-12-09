package com.nexora.android.ui.dashboard

import com.nexora.android.data.transaction.Transaction
import com.nexora.android.data.transaction.TransactionType
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.TemporalAdjusters

/** Igual criterio que EXPENSE_TYPES en DashboardService (nexora-api): gasto = EXPENSE + CREDIT_CARD_PURCHASE. */
internal val EXPENSE_TYPES = setOf(TransactionType.EXPENSE, TransactionType.CREDIT_CARD_PURCHASE)

/** Cifras de gasto del Inicio, calculadas en el dispositivo a partir de los movimientos. */
data class SpendingSummary(
    val today: Double,
    /** De lunes a hoy (la semana empieza en lunes, igual que el calendario). */
    val thisWeek: Double,
    /** Gasto del mes entre los días transcurridos, hoy incluido. */
    val dailyAverage: Double,
    val monthTotal: Double,
    val monthCount: Int,
)

data class DayTotal(val date: LocalDate, val amount: Double)

enum class DayPart { MORNING, AFTERNOON, NIGHT }

/** Fecha de un movimiento; el API manda "2026-12-09" pero se tolera un date-time. Null si no se puede leer. */
internal fun Transaction.localDateOrNull(): LocalDate? = try {
    LocalDate.parse(date.take(ISO_DATE_LENGTH))
} catch (_: Exception) {
    null
}

private const val ISO_DATE_LENGTH = 10

/** Gastos (ver [EXPENSE_TYPES]) con su fecha ya leída; los que no tienen fecha legible se descartan. */
private fun List<Transaction>.datedExpenses(): List<Pair<LocalDate, Double>> =
    filter { it.type in EXPENSE_TYPES }.mapNotNull { tx -> tx.localDateOrNull()?.let { it to tx.amount } }

fun spendingSummary(transactions: List<Transaction>, today: LocalDate): SpendingSummary {
    val expenses = transactions.datedExpenses()
    val weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val month = YearMonth.from(today)
    val monthExpenses = expenses.filter { (date, _) -> YearMonth.from(date) == month }
    val monthTotal = monthExpenses.sumOf { it.second }
    return SpendingSummary(
        today = expenses.filter { (date, _) -> date == today }.sumOf { it.second },
        thisWeek = expenses.filter { (date, _) -> date in weekStart..today }.sumOf { it.second },
        dailyAverage = monthTotal / today.dayOfMonth,
        monthTotal = monthTotal,
        monthCount = monthExpenses.size,
    )
}

/** Gasto por día de los últimos 7 días, del más antiguo a hoy; los días sin gasto van en cero. */
fun lastSevenDays(transactions: List<Transaction>, today: LocalDate): List<DayTotal> {
    val byDate = transactions.datedExpenses().groupBy({ it.first }, { it.second })
    return (DAYS_IN_CHART - 1 downTo 0).map { back ->
        val date = today.minusDays(back.toLong())
        DayTotal(date, byDate[date]?.sum() ?: 0.0)
    }
}

private const val DAYS_IN_CHART = 7

/** Alto relativo de cada barra (0..1) respecto al valor más alto; todo en cero si no hay gasto. */
fun barFractions(values: List<Double>): List<Float> {
    val max = values.maxOrNull() ?: 0.0
    return values.map { if (max > 0) (it / max).toFloat() else 0f }
}

/** "Buenos días" de 5 a 11, "Buenas tardes" de 12 a 18 y "Buenas noches" el resto. */
fun dayPartOf(hour: Int): DayPart = when (hour) {
    in MORNING_START until AFTERNOON_START -> DayPart.MORNING
    in AFTERNOON_START until NIGHT_START -> DayPart.AFTERNOON
    else -> DayPart.NIGHT
}

private const val MORNING_START = 5
private const val AFTERNOON_START = 12
private const val NIGHT_START = 19
