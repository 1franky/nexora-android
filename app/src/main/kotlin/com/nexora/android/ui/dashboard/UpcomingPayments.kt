package com.nexora.android.ui.dashboard

import com.nexora.android.data.account.AccountType
import com.nexora.android.data.dashboard.UpcomingCardPayment
import com.nexora.android.data.scheduledcharge.ScheduledCharge
import com.nexora.android.data.scheduledcharge.ScheduledChargeStatus
import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class UpcomingKind { CARD_PAYMENT, SCHEDULED_CHARGE }

/** Un pago por venir: el de una tarjeta (dashboard.upcomingPayments) o un cargo programado. */
data class UpcomingItem(val id: String, val kind: UpcomingKind, val title: String, val date: LocalDate, val amount: Double)

private fun parseDateOrNull(text: String?): LocalDate? = try {
    text?.let(LocalDate::parse)
} catch (_: Exception) {
    null
}

/**
 * Pagos que vencen de hoy a [days] días (ambos incluidos), ordenados por fecha
 * y, el mismo día, por nombre.
 *
 * Los cargos programados a una tarjeta de crédito se omiten: ese dinero sale
 * cuando se paga la tarjeta, que ya está en la lista; contarlos dos veces
 * inflaría el total.
 */
fun upcomingWithin(
    cardPayments: List<UpcomingCardPayment>,
    scheduledCharges: List<ScheduledCharge>,
    today: LocalDate,
    days: Long = UPCOMING_WINDOW_DAYS,
): List<UpcomingItem> {
    val window = today..today.plusDays(days)
    val cards = cardPayments.mapNotNull { payment ->
        payment.dueDateOrNull()?.let {
            UpcomingItem(payment.creditCardId, UpcomingKind.CARD_PAYMENT, payment.creditCardName, it, payment.expectedPayment)
        }
    }
    val charges = scheduledCharges
        .filter { it.status == ScheduledChargeStatus.ACTIVE && it.accountType != AccountType.CREDIT_CARD }
        .mapNotNull { charge ->
            parseDateOrNull(charge.nextRunDate)?.let {
                UpcomingItem(charge.id, UpcomingKind.SCHEDULED_CHARGE, charge.name, it, charge.amount)
            }
        }
    return (cards + charges).filter { it.date in window }.sortedWith(compareBy({ it.date }, { it.title }))
}

const val UPCOMING_WINDOW_DAYS = 30L

/** El pago de tarjeta con fecha más cercana; si ya venció también cuenta, es el más urgente. */
fun nextCardPayment(payments: List<UpcomingCardPayment>): UpcomingCardPayment? =
    payments.mapNotNull { payment -> payment.dueDateOrNull()?.let { payment to it } }.minByOrNull { it.second }?.first

/** Días de [today] a [date]; negativo si [date] ya pasó. */
fun daysUntil(date: LocalDate, today: LocalDate): Long = ChronoUnit.DAYS.between(today, date)
