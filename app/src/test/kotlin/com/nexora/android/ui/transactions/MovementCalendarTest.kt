package com.nexora.android.ui.transactions

import com.nexora.android.data.transaction.Transaction
import com.nexora.android.data.transaction.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class MovementCalendarTest {

    private val december = YearMonth.of(2026, 12)
    private var nextId = 0
    private fun tx(date: String, amount: Double, type: TransactionType = TransactionType.EXPENSE) = Transaction(
        id = "t${nextId++}", accountId = "a", type = type, amount = amount, balanceEffect = -amount, date = date,
    )

    @Test
    fun `suma el gasto de cada dia del mes`() {
        val totals = dailyExpenseTotals(
            listOf(tx("2026-12-01", 500.0), tx("2026-12-01", 12.0), tx("2026-12-03", 202.5)),
            december,
        )

        assertEquals(mapOf(LocalDate.of(2026, 12, 1) to 512.0, LocalDate.of(2026, 12, 3) to 202.5), totals)
    }

    @Test
    fun `solo cuentan gastos y compras con tarjeta del mes pedido`() {
        val totals = dailyExpenseTotals(
            listOf(
                tx("2026-12-02", 10.0, TransactionType.CREDIT_CARD_PURCHASE),
                tx("2026-12-02", 900.0, TransactionType.INCOME),
                tx("2026-12-02", 300.0, TransactionType.TRANSFER),
                tx("2026-12-02", 200.0, TransactionType.CREDIT_CARD_PAYMENT),
                tx("2026-11-30", 50.0),
                tx("2027-01-01", 60.0),
                tx("fecha-mala", 70.0),
            ),
            december,
        )

        assertEquals(mapOf(LocalDate.of(2026, 12, 2) to 10.0), totals)
    }

    @Test
    fun `el resumen del mes da el total y los dias con gasto`() {
        val summary = monthSummary(mapOf(LocalDate.of(2026, 12, 1) to 512.0, LocalDate.of(2026, 12, 3) to 202.5))

        assertEquals(MonthCalendarSummary(total = 714.5, daysWithExpense = 2), summary)
    }

    @Test
    fun `sin gastos el resumen es cero`() {
        assertEquals(MonthCalendarSummary(total = 0.0, daysWithExpense = 0), monthSummary(emptyMap()))
    }

    @Test
    fun `la intensidad crece con el monto en tres niveles`() {
        assertEquals(0, heatLevel(0.0, max = 900.0))
        assertEquals(1, heatLevel(1.0, max = 900.0))
        assertEquals(1, heatLevel(300.0, max = 900.0))
        assertEquals(2, heatLevel(301.0, max = 900.0))
        assertEquals(2, heatLevel(600.0, max = 900.0))
        assertEquals(3, heatLevel(601.0, max = 900.0))
        assertEquals(3, heatLevel(900.0, max = 900.0))
    }

    @Test
    fun `sin maximo no hay intensidad`() {
        assertEquals(0, heatLevel(10.0, max = 0.0))
    }

    @Test
    fun `un monto por encima del maximo se queda en el nivel mas alto`() {
        assertEquals(3, heatLevel(2000.0, max = 900.0))
    }

    @Test
    fun `al abrir se selecciona hoy si el mes es el actual`() {
        val today = LocalDate.of(2026, 12, 9)

        assertEquals(today, initialSelectedDay(december, today))
        assertNull(initialSelectedDay(YearMonth.of(2026, 11), today))
    }

    @Test
    fun `tocar un dia lo selecciona y tocarlo otra vez lo quita`() {
        val day = LocalDate.of(2026, 12, 3)
        val other = LocalDate.of(2026, 12, 4)

        assertEquals(day, toggleDay(selected = null, tapped = day))
        assertEquals(other, toggleDay(selected = day, tapped = other))
        assertNull(toggleDay(selected = day, tapped = day))
    }

    @Test
    fun `los movimientos de un dia conservan su orden`() {
        val a = tx("2026-12-03", 1.0)
        val b = tx("2026-12-04", 2.0)
        val c = tx("2026-12-03", 3.0, TransactionType.INCOME)

        assertEquals(listOf(a, c), transactionsOn(listOf(a, b, c), LocalDate.of(2026, 12, 3)))
    }
}
