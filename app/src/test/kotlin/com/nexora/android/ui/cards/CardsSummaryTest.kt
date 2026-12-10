package com.nexora.android.ui.cards

import com.nexora.android.data.creditcard.CreditCard
import com.nexora.android.data.creditcard.CreditCardStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class CardsSummaryTest {

    private fun card(
        id: String,
        debt: Double,
        due: String = "2026-12-28",
        status: CreditCardStatus = CreditCardStatus.ACTIVE,
        name: String = "Tarjeta $id",
        bank: String = "Banco",
        last4: String = "0000",
    ) = CreditCard(
        id = id, accountId = "acc-$id", name = name, bank = bank, last4 = last4, currency = "MXN",
        creditLimit = 10_000.0, currentDebt = debt, availableCredit = 10_000.0 - debt,
        closingDay = 5, paymentDueDay = 25, nextClosingDate = "2026-12-05", nextPaymentDueDate = due, status = status,
    )

    @Test
    fun `por pagar suma la deuda de las tarjetas activas`() {
        val summary = payableSummary(listOf(card("a", 3_450.0), card("b", 7_320.5), card("c", 900.0, status = CreditCardStatus.ARCHIVED)))

        assertEquals(10_770.5, summary.total, 1e-9)
        assertEquals(2, summary.cardsWithDebt)
    }

    @Test
    fun `una tarjeta sin deuda o con saldo a favor no suma ni cuenta`() {
        val summary = payableSummary(listOf(card("a", 0.0), card("b", -150.0), card("c", 100.0)))

        assertEquals(100.0, summary.total, 1e-9)
        assertEquals(1, summary.cardsWithDebt)
    }

    @Test
    fun `el proximo pago es el de fecha mas cercana entre las que tienen deuda`() {
        val summary = payableSummary(
            listOf(
                card("lejos", 100.0, due = "2026-12-28", name = "Alfa"),
                card("sin-deuda", 0.0, due = "2026-12-11", name = "Azul"),
                card("archivada", 50.0, due = "2026-12-12", status = CreditCardStatus.ARCHIVED),
                card("cerca", 200.0, due = "2026-12-20", name = "Zeta"),
            ),
        )

        assertEquals(NextDue(cardName = "Zeta", date = LocalDate.of(2026, 12, 20)), summary.nextDue)
    }

    @Test
    fun `con la misma fecha gana el nombre en orden alfabetico`() {
        val summary = payableSummary(listOf(card("x", 1.0, name = "Ba"), card("y", 1.0, name = "Ab")))

        assertEquals("Ab", summary.nextDue?.cardName)
    }

    @Test
    fun `ignora fechas de pago que no se pueden leer`() {
        val summary = payableSummary(listOf(card("mala", 100.0, due = "pronto"), card("buena", 100.0, due = "2026-12-28", name = "Nu")))

        assertEquals("Nu", summary.nextDue?.cardName)
        assertEquals(200.0, summary.total, 1e-9)
    }

    @Test
    fun `sin deuda no hay proximo pago`() {
        val summary = payableSummary(listOf(card("a", 0.0)))

        assertEquals(PayableSummary(total = 0.0, cardsWithDebt = 0, nextDue = null, creditLimit = 10_000.0, available = 10_000.0), summary)
        assertNull(payableSummary(emptyList()).nextDue)
    }

    @Test
    fun `limite y disponible suman todas las tarjetas activas, deban o no`() {
        val summary = payableSummary(
            listOf(card("a", 2_000.0), card("b", 0.0), card("c", 500.0, status = CreditCardStatus.ARCHIVED)),
        )

        assertEquals(20_000.0, summary.creditLimit, 1e-9)
        assertEquals(18_000.0, summary.available, 1e-9)
    }

    private val today = LocalDate.of(2026, 12, 10)

    @Test
    fun `dias al pago de una tarjeta activa con deuda`() {
        assertEquals(18L, paymentDueInDays(card("a", 100.0, due = "2026-12-28"), today))
        assertEquals(0L, paymentDueInDays(card("a", 100.0, due = "2026-12-10"), today))
        assertEquals(-2L, paymentDueInDays(card("a", 100.0, due = "2026-12-08"), today))
    }

    @Test
    fun `sin chip de vencimiento si no debe, esta archivada o la fecha no se lee`() {
        assertNull(paymentDueInDays(card("a", 0.0), today))
        assertNull(paymentDueInDays(card("a", -50.0), today))
        assertNull(paymentDueInDays(card("a", 100.0, status = CreditCardStatus.ARCHIVED), today))
        assertNull(paymentDueInDays(card("a", 100.0, due = "pronto"), today))
    }

    @Test
    fun `la busqueda mira nombre, banco y ultimos 4 sin importar mayusculas`() {
        val cards = listOf(
            card("1", 0.0, name = "Oro", bank = "BBVA", last4 = "1234"),
            card("2", 0.0, name = "Nu", bank = "Nu México", last4 = "9876"),
            card("3", 0.0, name = "Azul", bank = "Banamex", last4 = "5555"),
        )

        assertEquals(listOf("1"), filterCards(cards, "oro").map { it.id })
        assertEquals(listOf("1"), filterCards(cards, "bbva").map { it.id })
        assertEquals(listOf("2"), filterCards(cards, "987").map { it.id })
        assertEquals(listOf("1", "2", "3"), filterCards(cards, "").map { it.id })
        assertEquals(emptyList<String>(), filterCards(cards, "zzz").map { it.id })
    }
}
