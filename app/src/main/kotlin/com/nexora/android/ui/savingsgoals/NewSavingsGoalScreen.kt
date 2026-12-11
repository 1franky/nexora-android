package com.nexora.android.ui.savingsgoals

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.nexora.android.R
import com.nexora.android.data.account.Account
import com.nexora.android.data.account.AccountRepository
import com.nexora.android.data.savingsgoal.SavingsFrequency
import com.nexora.android.data.savingsgoal.SavingsGoalRepository
import com.nexora.android.data.savingsgoal.SavingsPlanOption
import com.nexora.android.data.savingsgoal.SavingsPlanPreview
import com.nexora.android.data.savingsgoal.SavingsStrategy
import com.nexora.android.ui.common.formatAmount
import com.nexora.android.ui.common.formatDateMedium
import com.nexora.android.ui.components.AppCard
import com.nexora.android.ui.components.CircleIconButton
import com.nexora.android.ui.components.IconTile
import com.nexora.android.ui.components.PageHeader
import com.nexora.android.ui.components.PillButton
import com.nexora.android.ui.components.PillVariant
import com.nexora.android.ui.components.Segment
import com.nexora.android.ui.components.SegmentedControl
import com.nexora.android.ui.theme.NexoraExtendedTheme
import com.nexora.android.ui.theme.NexoraShape
import kotlin.math.roundToLong

/**
 * Asistente de nueva meta (A17), en 4 pasos: monto y plazo, cuenta y frecuencia,
 * comparación de los 6 planes (con el incremento de las escaleras) y nombre.
 * Al crear la meta se llama a [onCreated] con su id para abrir el detalle.
 */
@Composable
fun NewSavingsGoalScreen(
    savingsGoalRepository: SavingsGoalRepository,
    accountRepository: AccountRepository,
    onClose: () -> Unit,
    onCreated: (goalId: String) -> Unit,
) {
    val viewModel: NewSavingsGoalViewModel = viewModel(
        factory = viewModelFactory { initializer { NewSavingsGoalViewModel(savingsGoalRepository, accountRepository) } },
    )
    val accountsError = stringResource(R.string.savings_goals_load_error)
    val previewError = stringResource(R.string.savings_goals_preview_error)
    val saveError = stringResource(R.string.savings_goals_save_error)
    LaunchedEffect(Unit) { if (viewModel.savingsAccounts == null) viewModel.loadAccounts(accountsError) }

    val state = viewModel.state
    LaunchedEffect(state.createdGoalId) { state.createdGoalId?.let(onCreated) }
    BackHandler(enabled = state.step > 1) { viewModel.back() }

    val year = proposedGoalYear(state.today)
    val defaultName = if (state.term == GoalTerm.ANNUAL) {
        stringResource(R.string.savings_goals_wizard_name_default_year, year)
    } else {
        stringResource(R.string.savings_goals_wizard_name_default)
    }

    Column(Modifier.fillMaxSize().imePadding()) {
        PageHeader(
            title = stringResource(R.string.savings_goals_wizard_title),
            overline = stringResource(R.string.savings_goals_wizard_step, state.step, WIZARD_STEPS),
            navigation = {
                CircleIconButton(Icons.Outlined.Close, stringResource(R.string.savings_goals_wizard_close), onClick = onClose)
            },
        )
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            when (state.step) {
                1 -> AmountAndTermStep(state, viewModel)
                2 -> AccountAndFrequencyStep(state, viewModel, viewModel.savingsAccounts, viewModel.accountsError) {
                    viewModel.loadAccounts(accountsError)
                }
                3 -> PlansStep(
                    state = state,
                    onSelect = viewModel::onStrategyChange,
                    onLadderStepChange = { viewModel.onLadderStepChange(it, previewError) },
                    onRetry = { viewModel.retryPreview(previewError) },
                )
                else -> NameStep(state, viewModel, viewModel.savingsAccounts.orEmpty())
            }
            state.error?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error) }
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (state.step > 1) {
                PillButton(
                    text = stringResource(R.string.back),
                    onClick = { viewModel.back() },
                    variant = PillVariant.TONAL,
                    enabled = !state.isSaving,
                    modifier = Modifier.weight(1f),
                )
            }
            PillButton(
                text = stringResource(if (state.step == WIZARD_STEPS) R.string.savings_goals_wizard_create else R.string.savings_goals_wizard_next),
                onClick = { viewModel.next(defaultName, if (state.step == 2) previewError else saveError) },
                enabled = state.canContinue,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun StepTitle(text: String) {
    Text(text, style = MaterialTheme.typography.headlineSmall)
}

@Composable
private fun AmountAndTermStep(state: NewSavingsGoalState, viewModel: NewSavingsGoalViewModel) {
    StepTitle(
        if (proposesNextYear(state.today)) {
            stringResource(R.string.savings_goals_wizard_question_year, proposedGoalYear(state.today))
        } else {
            stringResource(R.string.savings_goals_wizard_question)
        },
    )
    OutlinedTextField(
        value = state.target,
        onValueChange = viewModel::onTargetChange,
        label = { Text(stringResource(R.string.savings_goals_wizard_amount)) },
        prefix = { Text("$") },
        supportingText = { Text(stringResource(R.string.savings_goals_wizard_amount_hint)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth(),
    )

    Text(stringResource(R.string.savings_goals_wizard_term), style = MaterialTheme.typography.titleMedium)
    val terms = GoalTerm.entries
    SegmentedControl(
        segments = terms.map { Segment(stringResource(termLabelRes(it))) },
        selectedIndex = terms.indexOf(state.term),
        onSelect = { viewModel.onTermChange(terms[it]) },
    )
    if (state.term == GoalTerm.CUSTOM) {
        var pickingStart by remember { mutableStateOf(false) }
        var pickingEnd by remember { mutableStateOf(false) }
        SavingsDateField(
            label = stringResource(R.string.savings_goals_wizard_start),
            value = formatDateMedium(state.customStart.toString()),
            onPick = { pickingStart = true },
        )
        SavingsDateField(
            label = stringResource(R.string.savings_goals_wizard_end),
            value = formatDateMedium(state.customEnd.toString()),
            onPick = { pickingEnd = true },
            error = if (state.range.isValid) null else stringResource(R.string.savings_goals_wizard_end_invalid),
        )
        if (pickingStart) {
            SavingsDatePickerDialog(state.customStart, onDismiss = { pickingStart = false }) {
                viewModel.onCustomStartChange(it)
                pickingStart = false
            }
        }
        if (pickingEnd) {
            SavingsDatePickerDialog(state.customEnd, onDismiss = { pickingEnd = false }) {
                viewModel.onCustomEndChange(it)
                pickingEnd = false
            }
        }
    } else {
        Text(
            stringResource(
                R.string.savings_goals_wizard_range,
                formatDateMedium(state.range.start.toString()),
                formatDateMedium(state.range.end.toString()),
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun termLabelRes(term: GoalTerm): Int = when (term) {
    GoalTerm.ANNUAL -> R.string.savings_goals_term_annual
    GoalTerm.SEMIANNUAL -> R.string.savings_goals_term_semiannual
    GoalTerm.CUSTOM -> R.string.savings_goals_term_custom
}

@Composable
private fun AccountAndFrequencyStep(
    state: NewSavingsGoalState,
    viewModel: NewSavingsGoalViewModel,
    accounts: List<Account>?,
    accountsError: String?,
    onRetry: () -> Unit,
) {
    StepTitle(stringResource(R.string.savings_goals_wizard_account_title))
    when {
        accountsError != null -> Column {
            Text(accountsError, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
            TextButton(onClick = onRetry) { Text(stringResource(R.string.retry)) }
        }
        accounts == null -> CircularProgressIndicator(Modifier.size(28.dp))
        accounts.isEmpty() -> Text(
            stringResource(R.string.savings_goals_wizard_no_accounts),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
        )
        else -> SavingsAccountDropdown(
            label = stringResource(R.string.savings_goals_wizard_account),
            supporting = stringResource(R.string.savings_goals_wizard_account_hint),
            accounts = accounts,
            selectedId = state.accountId,
            onSelect = viewModel::onAccountChange,
        )
    }

    Text(stringResource(R.string.savings_goals_wizard_frequency), style = MaterialTheme.typography.titleMedium)
    val frequencies = SavingsFrequency.entries
    SegmentedControl(
        segments = frequencies.map {
            Segment(
                stringResource(
                    if (it == SavingsFrequency.SEMIMONTHLY) R.string.savings_goals_frequency_semimonthly else R.string.savings_goals_frequency_monthly,
                ),
            )
        },
        selectedIndex = frequencies.indexOf(state.frequency),
        onSelect = { viewModel.onFrequencyChange(frequencies[it]) },
    )
    if (state.frequency == SavingsFrequency.MONTHLY) {
        OutlinedTextField(
            value = state.dayOfMonth,
            onValueChange = viewModel::onDayChange,
            label = { Text(stringResource(R.string.savings_goals_wizard_day)) },
            supportingText = { Text(stringResource(R.string.savings_goals_wizard_day_hint)) },
            isError = state.dayOfMonth.isNotEmpty() && state.day == null,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(),
        )
    } else {
        Text(
            savingsFrequencyLabel(state.frequency, null),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun PlansStep(
    state: NewSavingsGoalState,
    onSelect: (SavingsStrategy) -> Unit,
    onLadderStepChange: (Long) -> Unit,
    onRetry: () -> Unit,
) {
    StepTitle(stringResource(R.string.savings_goals_wizard_plans_title))
    val preview = state.preview
    if (preview == null) {
        when {
            state.previewError != null -> Column {
                Text(state.previewError, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                TextButton(onClick = onRetry) { Text(stringResource(R.string.retry)) }
            }
            else -> Box(Modifier.fillMaxWidth().padding(vertical = 32.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        }
        return
    }

    Text(
        listOf(
            pluralStringResource(R.plurals.savings_goals_wizard_period_count, preview.periodCount, preview.periodCount),
            savingsFrequencyLabel(state.frequency, state.day),
        ).joinToString(" · "),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    LadderStepSelector(preview, loading = state.previewLoading, onChange = onLadderStepChange)
    state.previewError?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }

    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        STRATEGY_ORDER.mapNotNull { strategy -> preview.plans.firstOrNull { it.strategy == strategy } }.forEach { plan ->
            PlanOptionCard(plan, selected = state.strategy == plan.strategy, onClick = { onSelect(plan.strategy) })
        }
    }
}

/** Paso de 5 pesos en metas grandes (incrementos "bonitos"), de 1 en las chicas. */
private fun ladderNudge(maxStep: Long): Long = if (maxStep >= 100) 5 else 1

@Composable
private fun LadderStepSelector(preview: SavingsPlanPreview, loading: Boolean, onChange: (Long) -> Unit) {
    val maxStep = preview.maxLadderStep.toWholePesos()
    if (maxStep <= 0) return
    val current = preview.ladderStep.toWholePesos()
    // Valor local mientras se arrastra: la vista previa se vuelve a pedir al soltar.
    var dragging by remember(current) { mutableFloatStateOf(current.toFloat()) }
    val nudge = ladderNudge(maxStep)

    AppCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.savings_goals_wizard_ladder_step, formatAmount(dragging.roundToLong().toDouble())),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.weight(1f),
            )
            if (loading) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onChange(clampLadderStep(current - nudge, maxStep)) }, enabled = current > 0) {
                Icon(Icons.Outlined.Remove, contentDescription = stringResource(R.string.savings_goals_wizard_ladder_decrease))
            }
            Slider(
                value = dragging,
                onValueChange = { dragging = it },
                onValueChangeFinished = { onChange(dragging.roundToLong()) },
                valueRange = 0f..maxStep.toFloat(),
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { onChange(clampLadderStep(current + nudge, maxStep)) }, enabled = current < maxStep) {
                Icon(Icons.Outlined.Add, contentDescription = stringResource(R.string.savings_goals_wizard_ladder_increase))
            }
        }
        Text(
            stringResource(R.string.savings_goals_wizard_ladder_step_max, formatAmount(maxStep.toDouble())),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun PlanOptionCard(plan: SavingsPlanOption, selected: Boolean, onClick: () -> Unit) {
    val extended = NexoraExtendedTheme.colors
    val min = formatAmount(plan.minAmount)
    val max = formatAmount(plan.maxAmount)
    val range = if (plan.minAmount == plan.maxAmount) {
        stringResource(R.string.savings_goals_wizard_fixed_amount, min)
    } else {
        stringResource(R.string.savings_goals_wizard_amount_range, min, max)
    }
    AppCard(
        Modifier
            .fillMaxWidth()
            .then(if (selected) Modifier.border(BorderStroke(2.dp, MaterialTheme.colorScheme.primary), NexoraShape.card) else Modifier)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IconTile(icon = strategyIcon(plan.strategy), background = extended.primarySoft, tint = extended.onPrimarySoft, size = 40.dp)
            Column(Modifier.weight(1f)) {
                Text(stringResource(strategyLabelRes(plan.strategy)), style = MaterialTheme.typography.titleMedium)
                Text(range, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            RadioButton(selected = selected, onClick = null)
        }
        Text(
            stringResource(strategyDescriptionRes(plan.strategy)),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp, bottom = 10.dp),
        )
        PlanBarChart(
            amounts = plan.amounts,
            description = stringResource(R.string.savings_goals_wizard_chart_description, min, max),
            color = if (selected) MaterialTheme.colorScheme.primary else extended.onPrimarySoft.copy(alpha = 0.6f),
            height = 48.dp,
        )
    }
}

@Composable
private fun NameStep(state: NewSavingsGoalState, viewModel: NewSavingsGoalViewModel, accounts: List<Account>) {
    StepTitle(stringResource(R.string.savings_goals_wizard_name_title))
    OutlinedTextField(
        value = state.name,
        onValueChange = viewModel::onNameChange,
        label = { Text(stringResource(R.string.savings_goals_wizard_name)) },
        isError = state.name.trim().length > SAVINGS_GOAL_NAME_MAX,
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
    AppCard(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SummaryRow(R.string.savings_goals_wizard_summary_amount, state.targetAmount?.let { formatAmount(it.toDouble()) }.orEmpty())
            SummaryRow(
                R.string.savings_goals_wizard_summary_term,
                stringResource(
                    R.string.savings_goals_wizard_range,
                    formatDateMedium(state.range.start.toString()),
                    formatDateMedium(state.range.end.toString()),
                ),
            )
            SummaryRow(R.string.savings_goals_wizard_summary_account, accounts.firstOrNull { it.id == state.accountId }?.name.orEmpty())
            SummaryRow(R.string.savings_goals_wizard_summary_frequency, savingsFrequencyLabel(state.frequency, state.day))
            state.strategy?.let { SummaryRow(R.string.savings_goals_wizard_summary_plan, stringResource(strategyLabelRes(it))) }
        }
    }
    if (state.isSaving) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { CircularProgressIndicator(Modifier.size(28.dp)) }
    }
}

@Composable
private fun SummaryRow(label: Int, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            stringResource(label),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.4f),
        )
        Text(value, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(0.6f))
    }
}
