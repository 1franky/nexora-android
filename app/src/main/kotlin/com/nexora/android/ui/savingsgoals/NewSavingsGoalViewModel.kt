package com.nexora.android.ui.savingsgoals

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nexora.android.data.account.Account
import com.nexora.android.data.account.AccountRepository
import com.nexora.android.data.common.ApiException
import com.nexora.android.data.savingsgoal.SavingsFrequency
import com.nexora.android.data.savingsgoal.SavingsGoalRepository
import com.nexora.android.data.savingsgoal.SavingsGoalRequest
import com.nexora.android.data.savingsgoal.SavingsPlanPreview
import com.nexora.android.data.savingsgoal.SavingsPlanPreviewRequest
import com.nexora.android.data.savingsgoal.SavingsStrategy
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.time.LocalDate

const val SAVINGS_GOAL_NAME_MAX = 120
const val WIZARD_STEPS = 4

/**
 * Estado del asistente de nueva meta (4 pasos). Puro, para probar las
 * validaciones de cada paso sin Android.
 */
data class NewSavingsGoalState(
    val today: LocalDate,
    val step: Int = 1,
    // Paso 1: monto y plazo
    val target: String = "",
    val term: GoalTerm = GoalTerm.ANNUAL,
    val customStart: LocalDate = defaultTermStart(today),
    val customEnd: LocalDate = annualTerm(today).end,
    // Paso 2: cuenta destino y frecuencia
    val accountId: String? = null,
    val frequency: SavingsFrequency = SavingsFrequency.SEMIMONTHLY,
    val dayOfMonth: String = "",
    // Paso 3: plan
    val preview: SavingsPlanPreview? = null,
    val previewLoading: Boolean = false,
    val previewError: String? = null,
    val strategy: SavingsStrategy? = null,
    // Paso 4: nombre
    val name: String = "",
    val isSaving: Boolean = false,
    val error: String? = null,
    val createdGoalId: String? = null,
) {
    val targetAmount: Long? get() = parseWholeAmount(target)
    val range: TermRange get() = termRange(term, today, customStart, customEnd)
    val day: Int? get() = dayOfMonth.trim().toIntOrNull()?.takeIf { it in 1..31 }

    val step1Valid: Boolean get() = targetAmount != null && range.isValid
    val step2Valid: Boolean get() = accountId != null && (frequency == SavingsFrequency.SEMIMONTHLY || day != null)
    val step3Valid: Boolean get() = preview != null && strategy != null && !previewLoading
    val step4Valid: Boolean get() = name.isNotBlank() && name.trim().length <= SAVINGS_GOAL_NAME_MAX && !isSaving

    val canContinue: Boolean
        get() = when (step) {
            1 -> step1Valid
            2 -> step2Valid
            3 -> step3Valid
            else -> step4Valid
        }

    fun previewRequest(ladderStep: Long?, seed: Int?): SavingsPlanPreviewRequest? {
        val amount = targetAmount ?: return null
        return SavingsPlanPreviewRequest(
            targetAmount = amount,
            frequency = frequency,
            dayOfMonth = if (frequency == SavingsFrequency.MONTHLY) day else null,
            startDate = range.start.toString(),
            endDate = range.end.toString(),
            ladderStep = ladderStep,
            seed = seed,
        )
    }

    /** El seed solo viaja en la escalera sorpresa (para guardar el orden que vio el usuario). */
    fun createRequest(): SavingsGoalRequest? {
        val amount = targetAmount ?: return null
        val account = accountId ?: return null
        val plan = strategy ?: return null
        val shown = preview ?: return null
        return SavingsGoalRequest(
            name = name.trim(),
            accountId = account,
            strategy = plan,
            targetAmount = amount,
            frequency = frequency,
            dayOfMonth = if (frequency == SavingsFrequency.MONTHLY) day else null,
            startDate = range.start.toString(),
            endDate = range.end.toString(),
            ladderStep = if (usesLadderStep(plan)) shown.ladderStep.toWholePesos() else null,
            seed = if (plan == SavingsStrategy.LADDER_SHUFFLED) shown.seed else null,
        )
    }
}

class NewSavingsGoalViewModel(
    private val savingsGoalRepository: SavingsGoalRepository,
    private val accountRepository: AccountRepository,
    today: LocalDate = LocalDate.now(),
) : ViewModel() {

    var state by mutableStateOf(NewSavingsGoalState(today = today))
        private set

    /** null = cargando; las cuentas de ahorro activas (destinos posibles). */
    var savingsAccounts by mutableStateOf<List<Account>?>(null)
        private set

    var accountsError by mutableStateOf<String?>(null)
        private set

    private var previewJob: Job? = null

    fun loadAccounts(fallbackError: String) {
        accountsError = null
        viewModelScope.launch {
            try {
                val accounts = eligibleGoalAccounts(accountRepository.listAccounts(fallbackError))
                savingsAccounts = accounts
                if (state.accountId == null && accounts.size == 1) update { copy(accountId = accounts.single().id) }
            } catch (e: ApiException) {
                accountsError = e.message ?: fallbackError
            }
        }
    }

    private inline fun update(change: NewSavingsGoalState.() -> NewSavingsGoalState) {
        state = state.change()
    }

    // Paso 1. Cambiar el monto o el plazo invalida la vista previa ya pedida.
    fun onTargetChange(value: String) = update { copy(target = value.filter { it.isDigit() || it == ',' }, preview = null) }
    fun onTermChange(value: GoalTerm) = update { copy(term = value, preview = null) }
    fun onCustomStartChange(value: LocalDate) = update { copy(customStart = value, preview = null) }
    fun onCustomEndChange(value: LocalDate) = update { copy(customEnd = value, preview = null) }

    // Paso 2
    fun onAccountChange(id: String) = update { copy(accountId = id) }
    fun onFrequencyChange(value: SavingsFrequency) = update { copy(frequency = value, preview = null) }
    fun onDayChange(value: String) = update { copy(dayOfMonth = value.filter { it.isDigit() }.take(2), preview = null) }

    // Paso 3
    fun onStrategyChange(value: SavingsStrategy) = update { copy(strategy = value) }

    /** Vuelve a pedir la vista previa con otro incremento; se conserva el seed para que el orden sorpresa no salte. */
    fun onLadderStepChange(step: Long, fallbackError: String) {
        val current = state.preview ?: return
        val clamped = clampLadderStep(step, current.maxLadderStep.toWholePesos())
        if (clamped == current.ladderStep.toWholePesos()) return
        requestPreview(ladderStep = clamped, seed = current.seed, fallbackError = fallbackError)
    }

    // Paso 4
    fun onNameChange(value: String) = update { copy(name = value) }

    fun next(defaultName: String, fallbackError: String) {
        if (!state.canContinue) return
        when (state.step) {
            2 -> {
                update { copy(step = 3) }
                if (state.preview == null) requestPreview(ladderStep = null, seed = null, fallbackError = fallbackError)
            }
            3 -> update { copy(step = 4, name = name.ifBlank { defaultName }) }
            4 -> submit(fallbackError)
            else -> update { copy(step = step + 1) }
        }
    }

    fun back(): Boolean {
        if (state.step == 1 || state.isSaving) return false
        update { copy(step = step - 1, error = null) }
        return true
    }

    fun retryPreview(fallbackError: String) = requestPreview(
        ladderStep = state.preview?.ladderStep?.toWholePesos(),
        seed = state.preview?.seed,
        fallbackError = fallbackError,
    )

    private fun requestPreview(ladderStep: Long?, seed: Int?, fallbackError: String) {
        val request = state.previewRequest(ladderStep, seed) ?: return
        previewJob?.cancel()
        update { copy(previewLoading = true, previewError = null) }
        previewJob = viewModelScope.launch {
            try {
                val preview = savingsGoalRepository.preview(request, fallbackError)
                update { copy(preview = preview, previewLoading = false) }
            } catch (e: ApiException) {
                update { copy(previewLoading = false, previewError = e.message ?: fallbackError) }
            }
        }
    }

    private fun submit(fallbackError: String) {
        val request = state.createRequest() ?: return
        update { copy(isSaving = true, error = null) }
        viewModelScope.launch {
            try {
                val goal = savingsGoalRepository.create(request, fallbackError)
                update { copy(isSaving = false, createdGoalId = goal.id) }
            } catch (e: ApiException) {
                update { copy(isSaving = false, error = e.message ?: fallbackError) }
            }
        }
    }
}
