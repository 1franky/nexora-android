package com.nexora.android.ui.transactions

import com.nexora.android.data.transaction.Transaction
import com.nexora.android.data.transaction.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Test

class MovementPresentationTest {

    private fun tx(type: TransactionType, categoryId: String? = null, effect: Double = -10.0) = Transaction(
        id = "t", accountId = "a", type = type, amount = 10.0, balanceEffect = effect, date = "2026-12-03", categoryId = categoryId,
    )

    @Test
    fun `cada tipo tiene su icono`() {
        assertEquals(MovementIcon.INCOME, movementIconFor(TransactionType.INCOME))
        assertEquals(MovementIcon.EXPENSE, movementIconFor(TransactionType.EXPENSE))
        assertEquals(MovementIcon.TRANSFER, movementIconFor(TransactionType.TRANSFER))
        assertEquals(MovementIcon.CARD_PURCHASE, movementIconFor(TransactionType.CREDIT_CARD_PURCHASE))
        assertEquals(MovementIcon.CARD_PAYMENT, movementIconFor(TransactionType.CREDIT_CARD_PAYMENT))
        assertEquals(MovementIcon.REFUND, movementIconFor(TransactionType.REFUND))
        assertEquals(MovementIcon.ADJUSTMENT, movementIconFor(TransactionType.ADJUSTMENT))
    }

    @Test
    fun `el color sale de la categoria y, sin categoria, del tipo`() {
        assertEquals("cat-1", hueKeyFor(tx(TransactionType.EXPENSE, categoryId = "cat-1")))
        assertEquals("TRANSFER", hueKeyFor(tx(TransactionType.TRANSFER)))
    }

    @Test
    fun `el monto lleva signo segun el efecto en el saldo`() {
        assertEquals("+$1,500", signedAmount(1500.0))
        assertEquals("-$112.50", signedAmount(-112.5))
        assertEquals("$0", signedAmount(0.0))
    }

    @Test
    fun `editar solo ingresos y gastos, borrar tambien transferencias`() {
        val both = setOf(MovementAction.EDIT, MovementAction.DELETE)
        assertEquals(both, movementActions(TransactionType.INCOME))
        assertEquals(both, movementActions(TransactionType.EXPENSE))
        assertEquals(setOf(MovementAction.DELETE), movementActions(TransactionType.TRANSFER))
        // Compras y pagos de tarjeta se gestionan desde el detalle de la tarjeta.
        assertEquals(emptySet<MovementAction>(), movementActions(TransactionType.CREDIT_CARD_PURCHASE))
        assertEquals(emptySet<MovementAction>(), movementActions(TransactionType.CREDIT_CARD_PAYMENT))
        assertEquals(emptySet<MovementAction>(), movementActions(TransactionType.REFUND))
        assertEquals(emptySet<MovementAction>(), movementActions(TransactionType.ADJUSTMENT))
    }
}
