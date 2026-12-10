package com.nexora.android.ui.common

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

// Mismo criterio que formatCurrency en nexora-web/dataviz/format.ts: es-MX, sin decimales.
private val currencyFormatter: NumberFormat = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-MX")).apply {
    maximumFractionDigits = 0
}

fun formatCurrency(value: Double): String = currencyFormatter.format(value)

private val dateShortFormatter = DateTimeFormatter.ofPattern("d MMM", Locale.forLanguageTag("es-MX"))

/** "2026-08-29" -> "29 ago" — mismo criterio que formatDateShort en nexora-web. */
fun formatDateShort(isoDate: String): String = try {
    LocalDate.parse(isoDate).format(dateShortFormatter).replace(".", "")
} catch (_: Exception) {
    isoDate
}

private val dateMediumFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.forLanguageTag("es-MX"))

/**
 * "2026-10-15" -> "15 oct 2026" (A15, cargos programados): como [formatDateShort] pero con
 * año — un cargo anual o una fecha de inicio/fin pueden caer en otro año.
 */
fun formatDateMedium(isoDate: String): String = try {
    LocalDate.parse(isoDate).format(dateMediumFormatter).replace(".", "")
} catch (_: Exception) {
    isoDate
}

private val dateTimeShortFormatter = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale.forLanguageTag("es-MX"))

/**
 * "2026-08-29T10:15:00Z" -> "29 ago 2026, 10:15" (A12, respuestas del SAT:
 * validUntil/lastSyncAt). Tolera tanto un instante con zona/offset como un
 * date-time "naive" sin zona (formato distinto que puede mandar el backend
 * según el campo) — se muestra en la hora local del dispositivo.
 */
fun formatDateTimeShort(isoDateTime: String): String = try {
    val instant = try {
        Instant.parse(isoDateTime)
    } catch (_: Exception) {
        LocalDateTime.parse(isoDateTime).atZone(ZoneId.systemDefault()).toInstant()
    }
    instant.atZone(ZoneId.systemDefault()).format(dateTimeShortFormatter).replace(".", "")
} catch (_: Exception) {
    isoDateTime
}

private val esMxSymbols = DecimalFormatSymbols(Locale.forLanguageTag("es-MX"))

/**
 * Monto con centavos solo cuando los hay (misma regla que nexora-web): "$202.50",
 * "$4,384.30", pero "$95" y "$14,500". Se redondea a centavos (mitad hacia arriba)
 * con BigDecimal desde la representación decimal más corta del Double, así que el
 * ruido de punto flotante (0.1 + 0.2) no aparece como decimales. El signo va
 * delante del símbolo ("-$22.50") y un monto que redondea a cero no lleva signo.
 *
 * Variante de [formatCurrency] para el rediseño: las pantallas que aún usan
 * [formatCurrency] la adoptan en su fase.
 */
fun formatAmount(value: Double): String {
    val cents = BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP)
    val absolute = cents.abs()
    val hasCents = absolute.remainder(BigDecimal.ONE).signum() != 0
    val digits = DecimalFormat(if (hasCents) "#,##0.00" else "#,##0", esMxSymbols).format(absolute)
    val sign = if (cents.signum() < 0) "-" else ""
    return "$sign$$digits"
}

private val THOUSAND = BigDecimal(1_000)
private val MILLION = BigDecimal(1_000_000)

/**
 * Monto corto para espacios chicos (celdas del calendario): "$512", "$1.5k",
 * "$1.3M". Bajo mil se redondea a entero; desde mil, a un decimal que se omite
 * si es cero. Si al redondear se llega al siguiente escalón, se usa ese ("$1k", "$1M").
 */
fun formatCompactAmount(value: Double): String {
    val absolute = BigDecimal.valueOf(value).abs()
    val sign = if (value < 0) "-" else ""
    val units = absolute.setScale(0, RoundingMode.HALF_UP)
    if (units < THOUSAND) return "$sign$$units"
    val thousands = absolute.divide(THOUSAND).setScale(1, RoundingMode.HALF_UP)
    if (thousands < THOUSAND) return "$sign$${thousands.stripTrailingZeros().toPlainString()}k"
    val millions = absolute.divide(MILLION).setScale(1, RoundingMode.HALF_UP)
    return "$sign$${millions.stripTrailingZeros().toPlainString()}M"
}
