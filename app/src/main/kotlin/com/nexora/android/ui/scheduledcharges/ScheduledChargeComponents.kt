package com.nexora.android.ui.scheduledcharges

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nexora.android.R
import com.nexora.android.data.account.AccountType
import com.nexora.android.data.scheduledcharge.ScheduledCharge
import com.nexora.android.data.scheduledcharge.ScheduledChargeFrequency
import com.nexora.android.data.scheduledcharge.ScheduledChargeStatus
import com.nexora.android.ui.common.formatAmount
import com.nexora.android.ui.common.formatDateMedium
import com.nexora.android.ui.components.AppCard
import com.nexora.android.ui.components.CategoryIconTile
import com.nexora.android.ui.components.NexoraPreviews
import com.nexora.android.ui.components.PreviewSurface
import com.nexora.android.ui.theme.NexoraExtendedTheme
import com.nexora.android.ui.theme.NexoraShape
import com.nexora.android.ui.theme.categoryHueFor

/** «Cada día 15» / «Cada 3 de marzo». */
@Composable
fun frequencyLabel(frequency: ScheduledChargeFrequency, dayOfMonth: Int, monthOfYear: Int?): String =
    frequencyDescription(
        frequency = frequency,
        dayOfMonth = dayOfMonth,
        monthOfYear = monthOfYear,
        monthlyTemplate = stringResource(R.string.scheduled_charges_frequency_monthly_desc),
        yearlyTemplate = stringResource(R.string.scheduled_charges_frequency_yearly_desc),
    )

/** "$119 MXN" / "$119.50 MXN": formatAmount (centavos solo si los hay) + el código de la moneda de la cuenta, que puede no ser MXN. */
fun formatAmountWithCurrency(amount: Double, currency: String): String = "${formatAmount(amount)} $currency"

/** Estado del cargo en píldora: activo en violeta tenue, pausado en ámbar, terminado o cancelado en gris. */
@Composable
fun ScheduledChargeStatusChip(status: ScheduledChargeStatus) {
    val extended = NexoraExtendedTheme.colors
    val (label, background, content) = when (status) {
        ScheduledChargeStatus.ACTIVE -> Triple(stringResource(R.string.scheduled_charges_status_active), extended.primarySoft, extended.onPrimarySoft)
        ScheduledChargeStatus.PAUSED -> Triple(stringResource(R.string.scheduled_charges_status_paused), extended.warning.copy(alpha = 0.16f), extended.warning)
        ScheduledChargeStatus.FINISHED -> Triple(stringResource(R.string.scheduled_charges_status_finished), extended.surfaceMuted, MaterialTheme.colorScheme.onSurfaceVariant)
        ScheduledChargeStatus.CANCELLED -> Triple(stringResource(R.string.scheduled_charges_status_cancelled), extended.surfaceMuted, MaterialTheme.colorScheme.onSurfaceVariant)
    }
    Text(
        label,
        style = MaterialTheme.typography.labelMedium,
        color = content,
        maxLines = 1,
        modifier = Modifier
            .background(background, NexoraShape.pill)
            .padding(horizontal = 8.dp, vertical = 2.dp),
    )
}

/**
 * Cargo programado: ícono con el color de su categoría, nombre y estado, monto a la
 * derecha; debajo frecuencia (y cuenta), próxima/última ejecución, el error si se pausó
 * solo, y las acciones de siempre (pausar o reanudar, editar, cancelar).
 */
@Composable
fun ScheduledChargeCard(
    charge: ScheduledCharge,
    showAccount: Boolean,
    busy: Boolean,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onEdit: () -> Unit,
    onCancel: () -> Unit,
) {
    val inactive = charge.status == ScheduledChargeStatus.FINISHED || charge.status == ScheduledChargeStatus.CANCELLED
    val primaryText = if (inactive) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface

    AppCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            CategoryIconTile(icon = Icons.Outlined.EventRepeat, hue = categoryHueFor(charge.categoryId ?: charge.id))
            Column(Modifier.weight(1f)) {
                Text(charge.name, style = MaterialTheme.typography.titleMedium, color = primaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val subtitle = listOfNotNull(
                    frequencyLabel(charge.frequency, charge.dayOfMonth, charge.monthOfYear),
                    if (showAccount) charge.accountName else null,
                ).joinToString(" · ")
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(formatAmountWithCurrency(charge.amount, charge.currency), style = MaterialTheme.typography.titleMedium, color = primaryText)
                ScheduledChargeStatusChip(charge.status)
            }
        }

        val nextRun = charge.nextRunDate
        val scheduleLine = when {
            charge.status == ScheduledChargeStatus.ACTIVE && nextRun != null ->
                stringResource(R.string.scheduled_charges_next_run, formatDateMedium(nextRun))
            charge.endDate != null && charge.status != ScheduledChargeStatus.CANCELLED ->
                stringResource(R.string.scheduled_charges_ends_on, formatDateMedium(charge.endDate))
            else -> null
        }
        val lastRun = charge.lastRunDate?.let { stringResource(R.string.scheduled_charges_last_run, formatDateMedium(it)) }
        if (scheduleLine != null || lastRun != null) {
            Column(Modifier.padding(top = 10.dp)) {
                if (scheduleLine != null) Text(scheduleLine, style = MaterialTheme.typography.bodyMedium)
                if (lastRun != null) {
                    Text(lastRun, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        if (charge.status == ScheduledChargeStatus.PAUSED && !charge.lastError.isNullOrBlank()) {
            Text(
                charge.lastError,
                style = MaterialTheme.typography.bodySmall,
                color = NexoraExtendedTheme.colors.expense,
                modifier = Modifier
                    .padding(top = 10.dp)
                    .fillMaxWidth()
                    .background(NexoraExtendedTheme.colors.expense.copy(alpha = 0.10f), NexoraShape.iconTile)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            )
        }

        if (!inactive) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (busy) {
                    Box(Modifier.padding(end = 12.dp)) { CircularProgressIndicator(modifier = Modifier.size(20.dp)) }
                }
                if (charge.status == ScheduledChargeStatus.ACTIVE) {
                    TextButton(onClick = onPause, enabled = !busy) { Text(stringResource(R.string.scheduled_charges_action_pause)) }
                } else {
                    TextButton(onClick = onResume, enabled = !busy) { Text(stringResource(R.string.scheduled_charges_action_resume)) }
                }
                TextButton(onClick = onEdit, enabled = !busy) { Text(stringResource(R.string.action_edit)) }
                TextButton(onClick = onCancel, enabled = !busy) {
                    Text(
                        stringResource(R.string.scheduled_charges_action_cancel),
                        color = if (busy) Color.Unspecified else NexoraExtendedTheme.colors.expense,
                    )
                }
            }
        }
    }
}

/**
 * Contenido de la sección «Cargos programados» dentro del detalle de una
 * tarjeta (carga/error/vacío/lista) — misma forma que InstallmentPlansSection.
 * Las hojas y diálogos viven en la pantalla que la contiene.
 */
@Composable
fun ScheduledChargesSectionContent(
    state: ScheduledChargesUiState,
    busyChargeId: String?,
    actionError: String?,
    onRetry: () -> Unit,
    onPause: (ScheduledCharge) -> Unit,
    onResume: (ScheduledCharge) -> Unit,
    onEdit: (ScheduledCharge) -> Unit,
    onCancel: (ScheduledCharge) -> Unit,
) {
    when (state) {
        ScheduledChargesUiState.Loading -> Box(Modifier.fillMaxWidth().padding(vertical = 16.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(modifier = Modifier.size(28.dp))
        }
        is ScheduledChargesUiState.Error -> Column {
            Text(state.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
            TextButton(onClick = onRetry) { Text(stringResource(R.string.retry)) }
        }
        is ScheduledChargesUiState.Success -> {
            if (state.charges.isEmpty()) {
                Text(
                    stringResource(R.string.scheduled_charges_account_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (actionError != null) {
                        Text(actionError, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                    state.charges.forEach { charge ->
                        ScheduledChargeCard(
                            charge = charge,
                            showAccount = false,
                            busy = busyChargeId == charge.id,
                            onPause = { onPause(charge) },
                            onResume = { onResume(charge) },
                            onEdit = { onEdit(charge) },
                            onCancel = { onCancel(charge) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CancelScheduledChargeDialog(charge: ScheduledCharge, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.scheduled_charges_cancel_title)) },
        text = { Text(stringResource(R.string.scheduled_charges_cancel_message, charge.name)) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(R.string.scheduled_charges_cancel_confirm), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.back)) } },
    )
}

@NexoraPreviews
@Composable
private fun ScheduledChargeCardPreview() = PreviewSurface {
    val base = ScheduledCharge(
        id = "sc-1", accountId = "acc-1", accountName = "Nómina BBVA", accountType = AccountType.DEBIT, currency = "MXN",
        name = "Netflix", amount = 219.0, frequency = ScheduledChargeFrequency.MONTHLY, dayOfMonth = 15,
        startDate = "2026-01-15", nextRunDate = "2026-12-15", lastRunDate = "2026-11-15",
        status = ScheduledChargeStatus.ACTIVE, createdAt = "2026-01-01T00:00:00Z",
    )
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ScheduledChargeCard(base, showAccount = true, busy = false, onPause = {}, onResume = {}, onEdit = {}, onCancel = {})
        ScheduledChargeCard(
            base.copy(id = "sc-2", name = "Gimnasio", amount = 549.5, status = ScheduledChargeStatus.PAUSED, lastError = "La categoría se archivó."),
            showAccount = false, busy = false, onPause = {}, onResume = {}, onEdit = {}, onCancel = {},
        )
    }
}
