package com.nexora.android.ui.transactions

import com.nexora.android.data.transaction.Transaction
import com.nexora.android.ui.dashboard.EXPENSE_TYPES
import com.nexora.android.ui.dashboard.localDateOrNull
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.ceil

/** Pie del calendario: gasto del mes y cuántos días tuvieron gasto. */
data class MonthCalendarSummary(val total: Double, val daysWithExpense: Int)

/** Gasto (gastos y compras con tarjeta, como el Inicio) de cada día de [month] que tuvo alguno. */
fun dailyExpenseTotals(transactions: List<Transaction>, month: YearMonth): Map<LocalDate, Double> =
    transactions
        .filter { it.type in EXPENSE_TYPES }
        .mapNotNull { tx -> tx.localDateOrNull()?.takeIf { YearMonth.from(it) == month }?.let { it to tx.amount } }
        .groupBy({ it.first }, { it.second })
        .mapValues { (_, amounts) -> amounts.sum() }

fun monthSummary(totals: Map<LocalDate, Double>): MonthCalendarSummary =
    MonthCalendarSummary(total = totals.values.sum(), daysWithExpense = totals.size)

private const val HEAT_LEVELS = 3

/**
 * Intensidad del fondo de un día (0 = sin gasto, 1..3 = más intenso cuanto más
 * se acerca al día de mayor gasto del mes, [max]).
 */
fun heatLevel(amount: Double, max: Double): Int {
    if (amount <= 0 || max <= 0) return 0
    return ceil(amount / max * HEAT_LEVELS).toInt().coerceAtMost(HEAT_LEVELS)
}

/** Al abrir el calendario: hoy si se está viendo el mes actual; si no, ningún día. */
fun initialSelectedDay(month: YearMonth, today: LocalDate): LocalDate? = today.takeIf { YearMonth.from(it) == month }

/** Tocar un día lo selecciona; tocar el que ya estaba seleccionado lo quita. */
fun toggleDay(selected: LocalDate?, tapped: LocalDate): LocalDate? = if (tapped == selected) null else tapped

/** Movimientos (de cualquier tipo) de [day], en el orden en que llegaron. */
fun transactionsOn(transactions: List<Transaction>, day: LocalDate): List<Transaction> =
    transactions.filter { it.localDateOrNull() == day }
