package com.nexora.android.ui.transactions

import com.nexora.android.data.transaction.Transaction
import com.nexora.android.data.transaction.TransactionType
import com.nexora.android.ui.common.formatAmount

/** Ícono de una fila de movimiento según su tipo (antes todas las salidas usaban la misma flecha roja). */
enum class MovementIcon { INCOME, EXPENSE, TRANSFER, CARD_PURCHASE, CARD_PAYMENT, REFUND, ADJUSTMENT }

enum class MovementAction { EDIT, DELETE }

fun movementIconFor(type: TransactionType): MovementIcon = when (type) {
    TransactionType.INCOME -> MovementIcon.INCOME
    TransactionType.EXPENSE -> MovementIcon.EXPENSE
    TransactionType.TRANSFER -> MovementIcon.TRANSFER
    TransactionType.CREDIT_CARD_PURCHASE -> MovementIcon.CARD_PURCHASE
    TransactionType.CREDIT_CARD_PAYMENT -> MovementIcon.CARD_PAYMENT
    TransactionType.REFUND -> MovementIcon.REFUND
    TransactionType.ADJUSTMENT -> MovementIcon.ADJUSTMENT
}

/**
 * Clave para el color (categoryHueFor, FNV-1a como en web): la categoría si la
 * tiene; si no (transferencias, pagos de tarjeta), el tipo, para que todos los
 * de un mismo tipo compartan color.
 */
fun hueKeyFor(transaction: Transaction): String = transaction.categoryId ?: transaction.type.name

/** Monto con signo según el efecto en el saldo: "+$1,500", "-$112.50"; cero sin signo. */
fun signedAmount(balanceEffect: Double): String =
    if (balanceEffect > 0) "+${formatAmount(balanceEffect)}" else formatAmount(balanceEffect)

/**
 * Qué se puede hacer con un movimiento desde Movimientos (se conserva la regla anterior):
 * editar solo lo que crea la hoja "Nuevo movimiento" (ingreso y gasto); una
 * transferencia se corrige borrándola y creándola otra vez; compras y pagos de
 * tarjeta se gestionan desde el detalle de la tarjeta; reembolsos y ajustes no se tocan.
 */
fun movementActions(type: TransactionType): Set<MovementAction> = when (type) {
    TransactionType.INCOME, TransactionType.EXPENSE -> setOf(MovementAction.EDIT, MovementAction.DELETE)
    TransactionType.TRANSFER -> setOf(MovementAction.DELETE)
    else -> emptySet()
}
