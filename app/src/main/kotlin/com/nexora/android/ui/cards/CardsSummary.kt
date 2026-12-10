package com.nexora.android.ui.cards

import com.nexora.android.data.creditcard.CreditCard
import com.nexora.android.data.creditcard.CreditCardStatus
import com.nexora.android.ui.dashboard.daysUntil
import java.time.LocalDate

/** Tarjeta con el pago más cercano y su fecha límite. */
data class NextDue(val cardName: String, val date: LocalDate)

/** Resumen "Por pagar" de la lista de tarjetas, solo con lo que ya manda el API (deuda y fecha límite). */
data class PayableSummary(
    val total: Double,
    val cardsWithDebt: Int,
    val nextDue: NextDue?,
    /** Límite y disponible sumados de todas las tarjetas activas (deban o no), para el "crédito usado" total. */
    val creditLimit: Double,
    val available: Double,
)

/**
 * Suma la deuda de las tarjetas activas que deben algo (una archivada o con saldo a
 * favor no cuenta) y toma, entre ellas, la de fecha límite más cercana; con la misma
 * fecha, la de nombre alfabéticamente primero.
 */
fun payableSummary(cards: List<CreditCard>): PayableSummary {
    val active = cards.filter { it.status == CreditCardStatus.ACTIVE }
    val withDebt = active.filter { it.currentDebt > 0 }
    val nextDue = withDebt
        .mapNotNull { card -> parseDateOrNull(card.nextPaymentDueDate)?.let { NextDue(card.name, it) } }
        .minWithOrNull(compareBy({ it.date }, { it.cardName }))
    return PayableSummary(
        total = withDebt.sumOf { it.currentDebt },
        cardsWithDebt = withDebt.size,
        nextDue = nextDue,
        creditLimit = active.sumOf { it.creditLimit },
        available = active.sumOf { it.availableCredit },
    )
}

private fun parseDateOrNull(text: String): LocalDate? = try {
    LocalDate.parse(text)
} catch (_: Exception) {
    null
}

/** Búsqueda de la lista (sin cambios respecto a la versión anterior): nombre, banco o últimos 4, sin importar mayúsculas. */
fun filterCards(cards: List<CreditCard>, query: String): List<CreditCard> = cards.filter {
    it.name.contains(query, ignoreCase = true) ||
        it.bank.contains(query, ignoreCase = true) ||
        it.last4.contains(query, ignoreCase = true)
}

/**
 * Días de [today] a la fecha límite de pago, para el chip "Vence en N días" de la
 * lista (negativo si ya venció). Igual que en web, solo una tarjeta activa con
 * deuda lleva chip: si no debe, está archivada o la fecha no se lee, null.
 */
fun paymentDueInDays(card: CreditCard, today: LocalDate): Long? {
    if (card.status != CreditCardStatus.ACTIVE || card.currentDebt <= 0) return null
    return parseDateOrNull(card.nextPaymentDueDate)?.let { daysUntil(it, today) }
}
