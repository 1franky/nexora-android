package com.nexora.android.ui.dashboard

import com.nexora.android.data.account.AccountType
import com.nexora.android.data.dashboard.UpcomingCardPayment
import com.nexora.android.data.scheduledcharge.ScheduledCharge
import com.nexora.android.data.scheduledcharge.ScheduledChargeFrequency
import com.nexora.android.data.scheduledcharge.ScheduledChargeStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class UpcomingPaymentsTest {

    private val today = LocalDate.of(2026, 12, 9)

    private fun card(id: String, due: String, amount: Double = 100.0) =
        UpcomingCardPayment(creditCardId = id, creditCardName = "Tarjeta $id", dueDate = due, expectedPayment = amount)

    private fun charge(
        id: String,
        next: String?,
        amount: Double = 50.0,
        accountType: AccountType = AccountType.DEBIT,
        status: ScheduledChargeStatus = ScheduledChargeStatus.ACTIVE,
    ) = ScheduledCharge(
        id = id,
        accountId = "acc",
        accountName = "Cuenta",
        accountType = accountType,
        currency = "MXN",
        name = "Cargo $id",
        amount = amount,
        frequency = ScheduledChargeFrequency.MONTHLY,
        dayOfMonth = 1,
        startDate = "2026-01-01",
        nextRunDate = next,
        status = status,
        createdAt = "2026-01-01T00:00:00Z",
    )

    @Test
    fun `junta pagos de tarjeta y cargos programados ordenados por fecha`() {
        val items = upcomingWithin(
            cardPayments = listOf(card("a", "2026-12-20", 300.0)),
            scheduledCharges = listOf(charge("x", "2026-12-15", 22.0), charge("y", "2026-12-09", 180.0)),
            today = today,
        )

        assertEquals(
            listOf(
                UpcomingItem("y", UpcomingKind.SCHEDULED_CHARGE, "Cargo y", LocalDate.of(2026, 12, 9), 180.0),
                UpcomingItem("x", UpcomingKind.SCHEDULED_CHARGE, "Cargo x", LocalDate.of(2026, 12, 15), 22.0),
                UpcomingItem("a", UpcomingKind.CARD_PAYMENT, "Tarjeta a", LocalDate.of(2026, 12, 20), 300.0),
            ),
            items,
        )
    }

    @Test
    fun `el mismo dia se ordenan por nombre`() {
        val items = upcomingWithin(
            cardPayments = listOf(card("m", "2026-12-15")),
            scheduledCharges = listOf(charge("z", "2026-12-15"), charge("b", "2026-12-15")),
            today = today,
        ).map { it.title }

        assertEquals(listOf("Cargo b", "Cargo z", "Tarjeta m"), items)
    }

    @Test
    fun `la ventana va de hoy a 30 dias, ambos incluidos`() {
        val items = upcomingWithin(
            cardPayments = listOf(card("ayer", "2026-12-08"), card("hoy", "2026-12-09"), card("dia30", "2027-01-08"), card("dia31", "2027-01-09")),
            scheduledCharges = listOf(charge("ayer", "2026-12-08"), charge("dia30", "2027-01-08"), charge("dia31", "2027-01-09")),
            today = today,
        )

        assertEquals(listOf("hoy", "dia30", "dia30"), items.map { it.id })
    }

    @Test
    fun `los cargos a tarjeta de credito no cuentan porque ya van dentro del pago de esa tarjeta`() {
        val items = upcomingWithin(
            cardPayments = emptyList(),
            scheduledCharges = listOf(
                charge("tdc", "2026-12-10", accountType = AccountType.CREDIT_CARD),
                charge("ahorro", "2026-12-10", accountType = AccountType.SAVINGS),
            ),
            today = today,
        )

        assertEquals(listOf("ahorro"), items.map { it.id })
    }

    @Test
    fun `solo cuentan los cargos activos con proxima fecha`() {
        val items = upcomingWithin(
            cardPayments = emptyList(),
            scheduledCharges = listOf(
                charge("activo", "2026-12-10"),
                charge("pausado", "2026-12-10", status = ScheduledChargeStatus.PAUSED),
                charge("sin-fecha", null),
            ),
            today = today,
        )

        assertEquals(listOf("activo"), items.map { it.id })
    }

    @Test
    fun `ignora fechas que no se pueden leer`() {
        val items = upcomingWithin(listOf(card("mala", "pronto")), listOf(charge("mala", "x")), today)

        assertEquals(emptyList<UpcomingItem>(), items)
    }

    @Test
    fun `el proximo pago de tarjeta es el de fecha mas cercana, aunque ya haya vencido`() {
        val next = nextCardPayment(listOf(card("b", "2026-12-20"), card("vencido", "2026-12-05"), card("c", "2026-12-11")))

        assertEquals("vencido", next?.creditCardId)
    }

    @Test
    fun `sin pagos de tarjeta no hay proximo pago`() {
        assertNull(nextCardPayment(listOf(card("mala", "pronto"))))
        assertNull(nextCardPayment(emptyList()))
    }

    @Test
    fun `dias que faltan para una fecha`() {
        assertEquals(0L, daysUntil(today, today))
        assertEquals(1L, daysUntil(LocalDate.of(2026, 12, 10), today))
        assertEquals(30L, daysUntil(LocalDate.of(2027, 1, 8), today))
        assertEquals(-4L, daysUntil(LocalDate.of(2026, 12, 5), today))
    }

    @Test
    fun `hoy, manana y ayer tienen nombre propio y el resto no`() {
        assertEquals(RelativeDay.TODAY, relativeDay(today, today))
        assertEquals(RelativeDay.TOMORROW, relativeDay(LocalDate.of(2026, 12, 10), today))
        assertEquals(RelativeDay.YESTERDAY, relativeDay(LocalDate.of(2026, 12, 8), today))
        assertNull(relativeDay(LocalDate.of(2026, 12, 11), today))
        assertNull(relativeDay(LocalDate.of(2026, 12, 7), today))
    }
}
