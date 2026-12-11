package com.nexora.android.ui.savingsgoals

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.nexora.android.R
import com.nexora.android.data.account.AccountRepository
import com.nexora.android.data.savingsgoal.SavingsContribution
import com.nexora.android.data.savingsgoal.SavingsGoal
import com.nexora.android.data.savingsgoal.SavingsGoalRepository
import com.nexora.android.data.savingsgoal.SavingsGoalStatus
import com.nexora.android.data.savingsgoal.SavingsPeriod
import com.nexora.android.data.savingsgoal.SavingsStrategy
import com.nexora.android.ui.common.formatDateMedium
import com.nexora.android.ui.components.AppCard
import com.nexora.android.ui.components.CircleIconButton
import com.nexora.android.ui.components.PageHeader
import com.nexora.android.ui.components.PillButton
import com.nexora.android.ui.dashboard.BackButton
import com.nexora.android.ui.dashboard.ErrorState
import com.nexora.android.ui.dashboard.LoadingState
import com.nexora.android.ui.theme.NexoraExtendedTheme
import com.nexora.android.ui.theme.NexoraShape
import java.math.BigDecimal
import java.time.LocalDate

/** Qué periodo/casilla abre la hoja de «Aportar». */
private data class ContributionTarget(val periodId: String?, val cellId: String? = null)

/**
 * Detalle de una meta (A17): avance, racha, tablero o ruleta según el plan, lista de
 * periodos con sus aportaciones (borrables), y editar nombre/meta o cancelar.
 */
@Composable
fun SavingsGoalDetailScreen(
    goalId: String,
    savingsGoalRepository: SavingsGoalRepository,
    accountRepository: AccountRepository,
    onNavigateBack: () -> Unit,
) {
    val viewModel: SavingsGoalDetailViewModel = viewModel(
        key = "savings-goal-$goalId",
        factory = viewModelFactory { initializer { SavingsGoalDetailViewModel(goalId, savingsGoalRepository, accountRepository) } },
    )
    val loadError = stringResource(R.string.savings_goals_load_error)
    val actionError = stringResource(R.string.savings_goals_action_error)
    val saveError = stringResource(R.string.savings_goals_save_error)
    LaunchedEffect(goalId) { if (viewModel.uiState !is SavingsGoalDetailUiState.Success) viewModel.load(loadError) }
    LaunchedEffect(viewModel.cancelled) { if (viewModel.cancelled) onNavigateBack() }

    var contributing by remember { mutableStateOf<ContributionTarget?>(null) }
    var deleting by remember { mutableStateOf<SavingsContribution?>(null) }
    var editing by remember { mutableStateOf(false) }
    var cancelling by remember { mutableStateOf(false) }
    val today = remember { LocalDate.now() }

    val state = viewModel.uiState
    val goal = (state as? SavingsGoalDetailUiState.Success)?.goal
    val editable = goal != null && goal.status != SavingsGoalStatus.CANCELLED

    Column(Modifier.fillMaxSize()) {
        PageHeader(
            title = goal?.name ?: stringResource(R.string.savings_goals_title),
            overline = goal?.let { stringResource(strategyLabelRes(it.strategy)) },
            navigation = { BackButton(onClick = onNavigateBack) },
        ) {
            if (editable) {
                CircleIconButton(Icons.Outlined.Edit, stringResource(R.string.savings_goals_edit_title), onClick = { editing = true })
                CircleIconButton(
                    Icons.Outlined.EventBusy,
                    stringResource(R.string.savings_goals_detail_cancel),
                    onClick = { cancelling = true },
                    tint = NexoraExtendedTheme.colors.expense,
                )
            }
        }
        when (state) {
            SavingsGoalDetailUiState.Loading -> LoadingState()
            is SavingsGoalDetailUiState.Error -> ErrorState(state.message, onRetry = { viewModel.load(loadError) })
            is SavingsGoalDetailUiState.Success -> DetailContent(
                goal = state.goal,
                accountNameById = remember(state.accounts) { state.accounts.associate { it.id to it.name } },
                today = today,
                busy = viewModel.busy,
                actionError = viewModel.actionError,
                spunPeriodId = viewModel.spunPeriodId,
                onContribute = { periodId, cellId ->
                    viewModel.dismissError()
                    contributing = ContributionTarget(periodId, cellId)
                },
                onSpin = { viewModel.spin(it, actionError) },
                onDeleteContribution = { deleting = it },
            )
        }
    }

    if (state is SavingsGoalDetailUiState.Success) {
        contributing?.let { target ->
            ContributionSheet(
                goal = state.goal,
                accounts = state.accounts,
                initialPeriodId = target.periodId,
                initialCellId = target.cellId,
                busy = viewModel.busy,
                error = viewModel.actionError,
                onDismiss = { contributing = null },
                onSubmit = { request ->
                    viewModel.contribute(request, actionError) {
                        contributing = null
                        viewModel.clearSpin()
                    }
                },
            )
        }
        if (editing) {
            EditGoalSheet(
                goal = state.goal,
                busy = viewModel.busy,
                error = viewModel.actionError,
                onDismiss = { editing = false; viewModel.dismissError() },
                onSave = { name, target -> viewModel.update(name, target, saveError) { editing = false } },
            )
        }
        deleting?.let { contribution ->
            AlertDialog(
                onDismissRequest = { deleting = null },
                title = { Text(stringResource(R.string.savings_goals_detail_delete_contribution)) },
                text = {
                    Text(
                        stringResource(
                            R.string.savings_goals_delete_contribution_message,
                            goalMoney(contribution.amount, state.goal.currency),
                        ),
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        deleting = null
                        viewModel.deleteContribution(contribution.id, actionError)
                    }) { Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error) }
                },
                dismissButton = { TextButton(onClick = { deleting = null }) { Text(stringResource(R.string.back)) } },
            )
        }
        if (cancelling) {
            AlertDialog(
                onDismissRequest = { cancelling = false },
                title = { Text(stringResource(R.string.savings_goals_detail_cancel)) },
                text = { Text(stringResource(R.string.savings_goals_cancel_message, state.goal.name)) },
                confirmButton = {
                    TextButton(onClick = {
                        cancelling = false
                        viewModel.cancel(actionError)
                    }) { Text(stringResource(R.string.savings_goals_detail_cancel), color = MaterialTheme.colorScheme.error) }
                },
                dismissButton = { TextButton(onClick = { cancelling = false }) { Text(stringResource(R.string.back)) } },
            )
        }
    }
}

@Composable
private fun DetailContent(
    goal: SavingsGoal,
    /** La aportación solo trae el id de la cuenta de origen; el nombre sale del catálogo. */
    accountNameById: Map<String, String>,
    today: LocalDate,
    busy: Boolean,
    actionError: String?,
    spunPeriodId: String?,
    onContribute: (periodId: String?, cellId: String?) -> Unit,
    onSpin: (periodId: String) -> Unit,
    onDeleteContribution: (SavingsContribution) -> Unit,
) {
    val active = goal.status == SavingsGoalStatus.ACTIVE
    // Ruleta: el periodo recién girado (para revelar) o el siguiente que falta girar/pagar.
    val roulettePeriod = if (goal.strategy == SavingsStrategy.ROULETTE && active) {
        goal.periods.firstOrNull { it.id == spunPeriodId } ?: goal.nextPeriod
    } else {
        null
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "summary") { SummaryCard(goal, busy, onContribute = { onContribute(goal.nextPeriod?.id, null) }) }
        actionError?.let { error ->
            item(key = "error") { Text(error, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error) }
        }
        if (goal.strategy == SavingsStrategy.BOARD) {
            item(key = "board") { SavingsBoard(goal, onPickCell = { cell -> onContribute(goal.nextPeriod?.id, cell.id) }) }
        }
        roulettePeriod?.let { period ->
            item(key = "roulette-${period.id}") {
                RouletteCard(
                    goal = goal,
                    period = period,
                    justSpun = spunPeriodId == period.id,
                    busy = busy,
                    onSpin = { onSpin(period.id) },
                    onContribute = { onContribute(period.id, null) },
                )
            }
        }
        item(key = "periods-title") {
            Text(
                stringResource(R.string.savings_goals_detail_periods),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        items(goal.periods, key = { it.id }) { period ->
            PeriodRow(
                goal = goal,
                period = period,
                accountNameById = accountNameById,
                today = today,
                busy = busy,
                onContribute = { onContribute(period.id, null) },
                onSpin = { onSpin(period.id) },
                onDeleteContribution = onDeleteContribution,
            )
        }
    }
}

@Composable
private fun SummaryCard(goal: SavingsGoal, busy: Boolean, onContribute: () -> Unit) {
    val extended = NexoraExtendedTheme.colors
    AppCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                goalMoney(goal.contributedAmount, goal.currency),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.weight(1f),
            )
            GoalStatusChip(goal.status)
        }
        GoalProgress(goal, Modifier.padding(top = 8.dp))
        StreakLabel(goal.streak, Modifier.padding(top = 10.dp))
        Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            listOf(
                stringResource(R.string.savings_goals_detail_account, goal.accountName),
                savingsFrequencyLabel(goal.frequency, goal.dayOfMonth),
                stringResource(R.string.savings_goals_periods_count, goal.paidPeriodCount, goal.periodCount),
                stringResource(R.string.savings_goals_ends, formatDateMedium(goal.endDate)),
            ).forEach { line ->
                Text(line, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        when (goal.status) {
            SavingsGoalStatus.COMPLETED -> Banner(
                stringResource(R.string.savings_goals_detail_completed, goalMoney(goal.contributedAmount, goal.currency)),
                background = extended.income.copy(alpha = 0.14f),
                content = extended.income,
            )
            SavingsGoalStatus.CANCELLED -> Banner(
                stringResource(R.string.savings_goals_detail_cancelled_note),
                background = extended.surfaceMuted,
                content = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            SavingsGoalStatus.ACTIVE -> goal.nextPeriod?.let { next ->
                Text(
                    nextPeriodLabel(goal, next),
                    style = MaterialTheme.typography.titleSmall,
                    color = if (next.overdue) extended.expense else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(top = 12.dp),
                )
                // Ruleta sin girar: el botón de la ruleta es el que manda; aportar llega después.
                if (periodAction(goal, next) != PeriodAction.SPIN) {
                    PillButton(
                        stringResource(R.string.savings_goals_detail_contribute),
                        onClick = onContribute,
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun Banner(text: String, background: Color, content: Color) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = content,
        modifier = Modifier
            .padding(top = 12.dp)
            .fillMaxWidth()
            .background(background, NexoraShape.iconTile)
            .padding(12.dp),
    )
}

@Composable
private fun PeriodRow(
    goal: SavingsGoal,
    period: SavingsPeriod,
    accountNameById: Map<String, String>,
    today: LocalDate,
    busy: Boolean,
    onContribute: () -> Unit,
    onSpin: () -> Unit,
    onDeleteContribution: (SavingsContribution) -> Unit,
) {
    val status = periodDisplayStatus(period, today)
    val action = periodAction(goal, period)
    val amount = period.amount?.let { goalMoney(it, goal.currency) } ?: stringResource(
        if (goal.strategy == SavingsStrategy.BOARD) R.string.savings_goals_period_amount_board else R.string.savings_goals_period_amount_hidden,
    )
    AppCard(
        Modifier.fillMaxWidth(),
        onClick = when {
            busy -> null
            action == PeriodAction.CONTRIBUTE || action == PeriodAction.PICK_CELL -> onContribute
            action == PeriodAction.SPIN -> onSpin
            else -> null
        },
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.savings_goals_period_number, period.number), style = MaterialTheme.typography.titleSmall)
                Text(
                    formatDateMedium(period.dueDate),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(amount, style = MaterialTheme.typography.titleSmall)
                PeriodStatusChip(status)
            }
        }
        if (period.contributions.isNotEmpty()) {
            HorizontalDivider(Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant)
            period.contributions.forEach { contribution ->
                ContributionLine(
                    goal = goal,
                    contribution = contribution,
                    fromAccountName = accountNameById[contribution.fromAccountId].orEmpty(),
                    busy = busy,
                    onDelete = { onDeleteContribution(contribution) },
                )
            }
        }
    }
}

@Composable
private fun ContributionLine(
    goal: SavingsGoal,
    contribution: SavingsContribution,
    fromAccountName: String,
    busy: Boolean,
    onDelete: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(
                R.string.savings_goals_detail_contribution,
                goalMoney(contribution.amount, goal.currency),
                fromAccountName,
                formatDateMedium(contribution.date),
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        if (goal.status != SavingsGoalStatus.CANCELLED) {
            IconButton(onClick = onDelete, enabled = !busy, modifier = Modifier.size(40.dp)) {
                Icon(
                    Icons.Outlined.Delete,
                    contentDescription = stringResource(R.string.savings_goals_detail_delete_contribution),
                    tint = NexoraExtendedTheme.colors.expense,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditGoalSheet(
    goal: SavingsGoal,
    busy: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onSave: (name: String, target: Long) -> Unit,
) {
    var name by remember { mutableStateOf(goal.name) }
    var target by remember { mutableStateOf(BigDecimal.valueOf(goal.targetAmount).stripTrailingZeros().toPlainString()) }
    val parsedTarget = parseWholeAmount(target)
    val nameValid = name.isNotBlank() && name.trim().length <= SAVINGS_GOAL_NAME_MAX

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(stringResource(R.string.savings_goals_edit_title), style = MaterialTheme.typography.titleLarge)
            Text(
                stringResource(R.string.savings_goals_edit_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(R.string.savings_goals_wizard_name)) },
                isError = !nameValid,
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = target,
                onValueChange = { value -> target = value.filter { it.isDigit() || it == ',' } },
                label = { Text(stringResource(R.string.savings_goals_wizard_amount)) },
                prefix = { Text("$") },
                isError = parsedTarget == null,
                supportingText = if (parsedTarget == null) ({ Text(stringResource(R.string.savings_goals_edit_amount_invalid)) }) else null,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
            )
            error?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
            PillButton(
                stringResource(R.string.action_save),
                onClick = { parsedTarget?.let { onSave(name, it) } },
                enabled = !busy && nameValid && parsedTarget != null,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
