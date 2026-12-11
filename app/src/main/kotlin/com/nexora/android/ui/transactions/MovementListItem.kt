package com.nexora.android.ui.transactions

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.nexora.android.R
import com.nexora.android.data.transaction.Transaction
import com.nexora.android.data.transaction.TransactionType
import com.nexora.android.ui.common.DayGroup
import com.nexora.android.ui.common.formatDateShort
import com.nexora.android.ui.common.movementSubtitle
import com.nexora.android.ui.components.AppCard
import com.nexora.android.ui.components.MovementRow
import com.nexora.android.ui.components.NexoraPreviews
import com.nexora.android.ui.components.PreviewSurface
import com.nexora.android.ui.dashboard.SectionTitle
import com.nexora.android.ui.dashboard.dayLabel
import com.nexora.android.ui.theme.NexoraExtendedTheme
import com.nexora.android.ui.theme.categoryHueFor
import java.time.LocalDate

/** Nombres que necesita una fila para mostrar cuenta, categoría y contraparte. */
internal class MovementNames(val accountNameById: Map<String, String>, val categoryNameById: Map<String, String>)

internal fun MovementIcon.vector(): ImageVector = when (this) {
    MovementIcon.INCOME -> Icons.Outlined.ArrowDownward
    MovementIcon.EXPENSE -> Icons.Outlined.ShoppingBag
    MovementIcon.TRANSFER -> Icons.Outlined.SwapHoriz
    MovementIcon.CARD_PURCHASE -> Icons.Outlined.CreditCard
    MovementIcon.CARD_PAYMENT -> Icons.Outlined.Payments
    MovementIcon.REFUND -> Icons.AutoMirrored.Outlined.Undo
    MovementIcon.ADJUSTMENT -> Icons.Outlined.Tune
}

@Composable
private fun typeLabel(type: TransactionType): String = stringResource(
    when (type) {
        TransactionType.INCOME -> R.string.transactions_kind_income
        TransactionType.EXPENSE -> R.string.transactions_kind_expense
        TransactionType.TRANSFER -> R.string.transactions_kind_transfer
        TransactionType.CREDIT_CARD_PURCHASE -> R.string.movement_type_card_purchase
        TransactionType.CREDIT_CARD_PAYMENT -> R.string.movement_type_card_payment
        TransactionType.REFUND -> R.string.movement_type_refund
        TransactionType.ADJUSTMENT -> R.string.movement_type_adjustment
    },
)

/**
 * Fila de un movimiento con el lenguaje del rediseño: cuadro de ícono con el color
 * de su categoría, título, insignia "Programado" y subtítulo `fecha · método`
 * (el API no manda hora). La comparten Movimientos y Gastos del mes.
 *
 * Transferencias y pagos de tarjeta no tienen categoría propia: lo que importa es
 * la otra cuenta. Viendo "todas las cuentas" ([showAccount]) el monto con signo es
 * de la cuenta propia, así que esa va de título y la contraparte ("Transferencia a
 * X") de método; con una sola cuenta elegida, la contraparte es el título.
 *
 * Con [onEdit] o [onDelete], tocar la fila abre un menú con esas acciones.
 */
@Composable
internal fun TransactionMovementRow(
    transaction: Transaction,
    names: MovementNames,
    showAccount: Boolean,
    onEdit: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
) {
    val accountName = names.accountNameById[transaction.accountId]
    val counterName = transaction.counterAccountId?.let { names.accountNameById[it] }
    val direction = counterName?.let {
        stringResource(if (transaction.balanceEffect < 0) R.string.transactions_transfer_to else R.string.transactions_transfer_from, it)
    }
    val related = resolveRelatedLabel(transaction, names.categoryNameById)
    val title = when {
        direction != null && showAccount -> accountName ?: direction
        else -> related ?: direction ?: transaction.description ?: typeLabel(transaction.type)
    }
    val method = when {
        direction != null && showAccount -> direction
        direction != null -> null
        showAccount -> accountName
        else -> null
    }
    var menuOpen by remember { mutableStateOf(false) }
    val hasActions = onEdit != null || onDelete != null
    Box {
        MovementRow(
            icon = movementIconFor(transaction.type).vector(),
            hue = categoryHueFor(hueKeyFor(transaction)),
            title = title,
            subtitle = movementSubtitle(date = formatDateShort(transaction.date), time = null, method = method),
            amount = signedAmount(transaction.balanceEffect),
            amountColor = if (transaction.balanceEffect > 0) NexoraExtendedTheme.colors.income else MaterialTheme.colorScheme.onSurface,
            badge = when {
                transaction.savingsGoalId != null -> stringResource(R.string.savings_goals_badge)
                transaction.scheduledChargeId != null -> stringResource(R.string.scheduled_charges_badge)
                else -> null
            },
            onClick = if (hasActions) ({ menuOpen = true }) else null,
        )
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            if (onEdit != null) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.action_edit)) },
                    leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                    onClick = { menuOpen = false; onEdit() },
                )
            }
            if (onDelete != null) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.action_delete), color = NexoraExtendedTheme.colors.expense) },
                    leadingIcon = { Icon(Icons.Outlined.Delete, contentDescription = null, tint = NexoraExtendedTheme.colors.expense) },
                    onClick = { menuOpen = false; onDelete() },
                )
            }
        }
    }
}

/** Las filas de un día en una tarjeta, separadas por un divisor tenue. */
@Composable
internal fun MovementCard(transactions: List<Transaction>, row: @Composable (Transaction) -> Unit) {
    AppCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {
        transactions.forEachIndexed { index, transaction ->
            if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            row(transaction)
        }
    }
}

/** Lista agrupada por día ("Hoy", "Ayer", "3 dic"): título del día y su tarjeta de filas. */
internal fun LazyListScope.movementDayGroups(
    groups: List<DayGroup<Transaction>>,
    today: LocalDate,
    modifier: Modifier = Modifier,
    row: @Composable (Transaction) -> Unit,
) {
    items(groups, key = { it.date.toString() }) { group ->
        Column(modifier) {
            SectionTitle(dayLabel(group.date, today), Modifier.padding(top = 10.dp))
            MovementCard(group.items, row)
        }
    }
}

@NexoraPreviews
@Composable
private fun TransactionMovementRowPreview() = PreviewSurface {
    val names = MovementNames(
        accountNameById = mapOf("nu" to "Nu", "cash" to "Efectivo", "deb" to "Santander Débito"),
        categoryNameById = mapOf("super" to "Despensa", "transporte" to "Transporte", "sueldo" to "Sueldo"),
    )
    val tx = { id: String, type: TransactionType, effect: Double, account: String, category: String?, counter: String? ->
        Transaction(
            id = id, accountId = account, type = type, amount = kotlin.math.abs(effect), balanceEffect = effect,
            date = "2026-12-03", categoryId = category, counterAccountId = counter,
        )
    }
    MovementCard(
        listOf(
            tx("1", TransactionType.CREDIT_CARD_PURCHASE, -112.5, "nu", "transporte", null),
            tx("2", TransactionType.EXPENSE, -1240.8, "cash", "super", null),
            tx("3", TransactionType.INCOME, 14500.0, "deb", "sueldo", null),
            tx("4", TransactionType.TRANSFER, -2000.0, "deb", null, "cash"),
        ),
    ) { TransactionMovementRow(it, names, showAccount = true) }
}
