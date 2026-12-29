package com.nexora.android.ui.savingsgoals

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.nexora.android.R
import com.nexora.android.data.account.Account
import com.nexora.android.data.savingsgoal.ContributionRequest
import com.nexora.android.data.savingsgoal.SavingsGoal
import com.nexora.android.data.savingsgoal.SavingsSlotStatus
import com.nexora.android.data.savingsgoal.SavingsStrategy
import com.nexora.android.ui.common.formatAmount
import com.nexora.android.ui.common.formatDateMedium
import com.nexora.android.ui.components.PillButton
import com.nexora.android.ui.theme.NexoraExtendedTheme
import com.nexora.android.ui.theme.NexoraShape
import java.math.BigDecimal
import java.time.LocalDate

/** Texto inicial del monto: sin ".0" para que se lea "1000" y no "1000.0". */
private fun amountText(value: Double?): String = value?.let { BigDecimal.valueOf(it).stripTrailingZeros().toPlainString() }.orEmpty()

/**
 * «Aportar» (como el pago de tarjeta): periodo, casilla (solo tablero), cuenta de
 * origen, monto sugerido editable con aviso de reajuste y fecha. El backend valida
 * todo de nuevo; aquí solo se evita mandar lo que seguro rechazaría.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContributionSheet(
    goal: SavingsGoal,
    accounts: List<Account>,
    initialPeriodId: String?,
    initialCellId: String?,
    busy: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onSubmit: (ContributionRequest) -> Unit,
) {
    val periods = remember(goal) { pendingPeriods(goal).filter { periodAction(goal, it) != PeriodAction.SPIN } }
    val sources = remember(goal, accounts) { eligibleSourceAccounts(accounts, goal) }
    val isBoard = goal.strategy == SavingsStrategy.BOARD
    val boardCells = remember(goal) { goal.cells.filter { it.status == SavingsSlotStatus.PENDING && it.periodId == null } }

    var periodId by remember { mutableStateOf(initialPeriodId?.takeIf { id -> periods.any { it.id == id } } ?: periods.firstOrNull()?.id) }
    var cellId by remember { mutableStateOf(if (isBoard) initialCellId else null) }
    var fromAccountId by remember { mutableStateOf(sources.singleOrNull()?.id) }
    var date by remember { mutableStateOf(LocalDate.now()) }
    var pickingDate by remember { mutableStateOf(false) }

    val period = periods.firstOrNull { it.id == periodId }
    val suggested = period?.let { suggestedContribution(goal, it, cellId) }
    // El monto se reinicia al sugerido cuando cambia el periodo o la casilla.
    var amount by remember(periodId, cellId) { mutableStateOf(amountText(suggested)) }
    val parsedAmount = parseAmount(amount)
    val notice = if (period != null && parsedAmount != null) contributionNotice(goal, period, cellId, parsedAmount) else null
    val needsCell = isBoard && period?.cellId == null && cellId == null
    val canSubmit = !busy && period != null && fromAccountId != null && parsedAmount != null && !needsCell

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(stringResource(R.string.savings_goals_contribution_title, goal.name), style = MaterialTheme.typography.titleLarge)

            SimpleDropdown(
                label = stringResource(R.string.savings_goals_contribution_period),
                options = periods.map {
                    it.id to stringResource(R.string.savings_goals_contribution_period_option, it.number, formatDateMedium(it.dueDate))
                },
                selectedId = periodId,
                onSelect = { periodId = it },
            )

            if (isBoard && period?.cellId == null) {
                SimpleDropdown(
                    label = stringResource(R.string.savings_goals_detail_board),
                    options = boardCells.map { it.id to stringResource(R.string.savings_goals_board_cell, it.position, amountLabel(it.amount, goal)) },
                    selectedId = cellId,
                    onSelect = { cellId = it },
                )
            }

            if (sources.isEmpty()) {
                Text(
                    stringResource(R.string.savings_goals_contribution_no_accounts, goal.currency),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            } else {
                SavingsAccountDropdown(
                    label = stringResource(R.string.savings_goals_contribution_from),
                    supporting = stringResource(R.string.savings_goals_contribution_from_hint, goal.currency),
                    accounts = sources,
                    selectedId = fromAccountId,
                    onSelect = { fromAccountId = it },
                )
            }

            OutlinedTextField(
                value = amount,
                onValueChange = { value -> amount = value.filter { it.isDigit() || it == '.' || it == ',' } },
                label = { Text(stringResource(R.string.savings_goals_contribution_amount)) },
                prefix = { Text("$") },
                suffix = if (goal.currency != "MXN") ({ Text(goal.currency) }) else null,
                isError = amount.isNotEmpty() && parsedAmount == null,
                supportingText = {
                    Text(
                        when {
                            amount.isNotEmpty() && parsedAmount == null -> stringResource(R.string.savings_goals_contribution_amount_invalid)
                            suggested != null -> stringResource(R.string.savings_goals_contribution_suggested, formatAmount(suggested))
                            else -> ""
                        },
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
            )

            notice?.let { NoticeBox(noticeText(it)) }

            SavingsDateField(
                label = stringResource(R.string.savings_goals_contribution_date),
                value = formatDateMedium(date.toString()),
                onPick = { pickingDate = true },
            )

            error?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }

            if (busy) {
                CircularProgressIndicator(Modifier.height(24.dp))
            }
            PillButton(
                text = stringResource(R.string.savings_goals_contribution_confirm),
                onClick = {
                    val selectedPeriod = period ?: return@PillButton
                    val from = fromAccountId ?: return@PillButton
                    val value = parsedAmount ?: return@PillButton
                    onSubmit(
                        ContributionRequest(
                            periodId = selectedPeriod.id,
                            fromAccountId = from,
                            // Igual al sugerido: se omite y el backend usa el monto exacto que toca.
                            amount = if (suggested != null && notice == null && value == suggested) null else value,
                            date = date.toString(),
                            cellId = if (isBoard && selectedPeriod.cellId == null) cellId else null,
                        ),
                    )
                },
                enabled = canSubmit,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    if (pickingDate) {
        SavingsDatePickerDialog(date, onDismiss = { pickingDate = false }) {
            date = it
            pickingDate = false
        }
    }
}

private fun amountLabel(amount: Double?, goal: SavingsGoal): String = amount?.let { goalMoney(it, goal.currency) }.orEmpty()

@Composable
private fun noticeText(notice: ContributionNotice): String = when (notice) {
    ContributionNotice.CompletesGoal -> stringResource(R.string.savings_goals_contribution_completes)
    is ContributionNotice.ExtraSavings -> stringResource(R.string.savings_goals_contribution_more, formatAmount(notice.extra))
    is ContributionNotice.Redistributes -> pluralStringResource(
        R.plurals.savings_goals_contribution_less,
        notice.pendingSlots,
        notice.pendingSlots,
        formatAmount(notice.shortfall),
        formatAmount(notice.perSlot),
    )
}

@Composable
private fun NoticeBox(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = NexoraExtendedTheme.colors.onPrimarySoft,
        modifier = Modifier
            .fillMaxWidth()
            .background(NexoraExtendedTheme.colors.primarySoft, NexoraShape.iconTile)
            .padding(12.dp),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SimpleDropdown(label: String, options: List<Pair<String, String>>, selectedId: String?, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = options.firstOrNull { it.first == selectedId }?.second.orEmpty(),
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, true),
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }, modifier = Modifier.exposedDropdownSize()) {
            options.forEach { (id, text) ->
                DropdownMenuItem(text = { Text(text) }, onClick = { onSelect(id); expanded = false })
            }
        }
    }
}
