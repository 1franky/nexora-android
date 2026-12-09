package com.nexora.android.ui.dashboard

import com.nexora.android.data.transaction.Transaction
import com.nexora.android.data.transaction.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class HomeStatsTest {

    // Miércoles 9 de diciembre de 2026: la semana empieza el lunes 7.
    private val today = LocalDate.of(2026, 12, 9)

    private var nextId = 0
    private fun tx(date: String, amount: Double, type: TransactionType = TransactionType.EXPENSE) = Transaction(
        id = "t${nextId++}",
        accountId = "acc",
        type = type,
        amount = amount,
        balanceEffect = -amount,
        date = date,
    )

    @Test
    fun `hoy suma solo los gastos con fecha de hoy`() {
        val summary = spendingSummary(
            listOf(tx("2026-12-09", 100.0), tx("2026-12-09", 50.5), tx("2026-12-08", 999.0)),
            today,
        )

        assertEquals(150.5, summary.today, 0.0)
    }

    @Test
    fun `cuentan como gasto los gastos y las compras con tarjeta, nada mas`() {
        val summary = spendingSummary(
            listOf(
                tx("2026-12-09", 10.0, TransactionType.EXPENSE),
                tx("2026-12-09", 20.0, TransactionType.CREDIT_CARD_PURCHASE),
                tx("2026-12-09", 400.0, TransactionType.INCOME),
                tx("2026-12-09", 300.0, TransactionType.TRANSFER),
                tx("2026-12-09", 200.0, TransactionType.CREDIT_CARD_PAYMENT),
                tx("2026-12-09", 5.0, TransactionType.REFUND),
                tx("2026-12-09", 7.0, TransactionType.ADJUSTMENT),
            ),
            today,
        )

        assertEquals(30.0, summary.today, 0.0)
        assertEquals(2, summary.monthCount)
    }

    @Test
    fun `la semana va del lunes a hoy`() {
        val summary = spendingSummary(
            listOf(
                tx("2026-12-06", 1000.0), // domingo de la semana anterior
                tx("2026-12-07", 10.0), // lunes
                tx("2026-12-09", 5.0), // hoy
                tx("2026-12-10", 2000.0), // mañana: todavía no pasa
            ),
            today,
        )

        assertEquals(15.0, summary.thisWeek, 0.0)
    }

    @Test
    fun `la semana puede empezar en el mes anterior`() {
        // Jueves 3 de diciembre: la semana empezó el lunes 30 de noviembre.
        val summary = spendingSummary(
            listOf(tx("2026-11-29", 1000.0), tx("2026-11-30", 40.0), tx("2026-12-02", 2.0)),
            LocalDate.of(2026, 12, 3),
        )

        assertEquals(42.0, summary.thisWeek, 0.0)
    }

    @Test
    fun `en lunes la semana es solo hoy`() {
        val summary = spendingSummary(
            listOf(tx("2026-12-06", 1000.0), tx("2026-12-07", 8.0)),
            LocalDate.of(2026, 12, 7),
        )

        assertEquals(8.0, summary.thisWeek, 0.0)
    }

    @Test
    fun `el total y el numero de gastos son los del mes en curso`() {
        val summary = spendingSummary(
            listOf(tx("2026-11-30", 1000.0), tx("2026-12-01", 100.0), tx("2026-12-09", 50.0), tx("2027-01-01", 7.0)),
            today,
        )

        assertEquals(150.0, summary.monthTotal, 0.0)
        assertEquals(2, summary.monthCount)
    }

    @Test
    fun `el promedio diario reparte el gasto del mes entre los dias transcurridos`() {
        val summary = spendingSummary(listOf(tx("2026-12-01", 600.0), tx("2026-12-05", 300.0)), today)

        // 900 entre 9 días (del 1 al 9, hoy incluido).
        assertEquals(100.0, summary.dailyAverage, 1e-9)
    }

    @Test
    fun `el primer dia del mes el promedio es el gasto de hoy`() {
        val summary = spendingSummary(listOf(tx("2026-12-01", 75.0)), LocalDate.of(2026, 12, 1))

        assertEquals(75.0, summary.dailyAverage, 1e-9)
    }

    @Test
    fun `sin movimientos todo es cero`() {
        val summary = spendingSummary(emptyList(), today)

        assertEquals(SpendingSummary(today = 0.0, thisWeek = 0.0, dailyAverage = 0.0, monthTotal = 0.0, monthCount = 0), summary)
    }

    @Test
    fun `ignora fechas que no se pueden leer`() {
        val summary = spendingSummary(listOf(tx("no-es-fecha", 500.0), tx("2026-12-09", 1.0)), today)

        assertEquals(1.0, summary.today, 0.0)
        assertEquals(1, summary.monthCount)
    }

    @Test
    fun `acepta fecha con hora`() {
        val summary = spendingSummary(listOf(tx("2026-12-09T10:15:00", 12.0)), today)

        assertEquals(12.0, summary.today, 0.0)
    }

    @Test
    fun `los ultimos 7 dias van del mas antiguo a hoy, con ceros en los dias sin gasto`() {
        val days = lastSevenDays(
            listOf(
                tx("2026-12-02", 999.0), // hace 7 días: fuera
                tx("2026-12-03", 30.0),
                tx("2026-12-03", 12.0),
                tx("2026-12-06", 5.0),
                tx("2026-12-09", 20.0),
                tx("2026-12-09", 100.0, TransactionType.INCOME),
                tx("2026-12-10", 50.0), // mañana: fuera
            ),
            today,
        )

        assertEquals((3..9).map { LocalDate.of(2026, 12, it) }, days.map { it.date })
        assertEquals(listOf(42.0, 0.0, 0.0, 5.0, 0.0, 0.0, 20.0), days.map { it.amount })
    }

    @Test
    fun `las barras se miden contra el dia mas alto`() {
        assertEquals(listOf(0.5f, 1f, 0f, 0.25f), barFractions(listOf(50.0, 100.0, 0.0, 25.0)))
    }

    @Test
    fun `sin gasto en la semana todas las barras quedan en cero`() {
        assertEquals(listOf(0f, 0f, 0f), barFractions(listOf(0.0, 0.0, 0.0)))
    }

    @Test
    fun `el saludo depende de la hora del dia`() {
        assertEquals(DayPart.NIGHT, dayPartOf(4))
        assertEquals(DayPart.MORNING, dayPartOf(5))
        assertEquals(DayPart.MORNING, dayPartOf(11))
        assertEquals(DayPart.AFTERNOON, dayPartOf(12))
        assertEquals(DayPart.AFTERNOON, dayPartOf(18))
        assertEquals(DayPart.NIGHT, dayPartOf(19))
        assertEquals(DayPart.NIGHT, dayPartOf(0))
    }
}
