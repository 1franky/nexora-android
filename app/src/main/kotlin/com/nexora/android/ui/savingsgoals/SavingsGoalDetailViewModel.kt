package com.nexora.android.ui.savingsgoals

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nexora.android.data.account.Account
import com.nexora.android.data.account.AccountRepository
import com.nexora.android.data.common.ApiException
import com.nexora.android.data.savingsgoal.ContributionRequest
import com.nexora.android.data.savingsgoal.SavingsGoal
import com.nexora.android.data.savingsgoal.SavingsGoalRepository
import com.nexora.android.data.savingsgoal.SavingsGoalUpdateRequest
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

sealed interface SavingsGoalDetailUiState {
    data object Loading : SavingsGoalDetailUiState
    data class Error(val message: String) : SavingsGoalDetailUiState
    data class Success(val goal: SavingsGoal, val accounts: List<Account>) : SavingsGoalDetailUiState
}

/**
 * Detalle de una meta. Cada acción (aportar, borrar aportación, girar, editar)
 * devuelve la meta actualizada desde el backend y reemplaza la que se muestra;
 * cancelar la da de baja y la pantalla vuelve a la lista.
 */
class SavingsGoalDetailViewModel(
    private val goalId: String,
    private val savingsGoalRepository: SavingsGoalRepository,
    private val accountRepository: AccountRepository,
) : ViewModel() {

    var uiState by mutableStateOf<SavingsGoalDetailUiState>(SavingsGoalDetailUiState.Loading)
        private set

    var busy by mutableStateOf(false)
        private set

    /** Error de una acción: se muestra sin perder la meta ya cargada. */
    var actionError by mutableStateOf<String?>(null)
        private set

    var cancelled by mutableStateOf(false)
        private set

    /** id del periodo que se acaba de girar, para que la ruleta revele su monto. */
    var spunPeriodId by mutableStateOf<String?>(null)
        private set

    fun load(fallbackError: String) {
        viewModelScope.launch {
            uiState = SavingsGoalDetailUiState.Loading
            uiState = try {
                coroutineScope {
                    val goal = async { savingsGoalRepository.get(goalId, fallbackError) }
                    val accounts = async { accountRepository.listAccounts(fallbackError) }
                    SavingsGoalDetailUiState.Success(goal.await(), accounts.await())
                }
            } catch (e: ApiException) {
                SavingsGoalDetailUiState.Error(e.message ?: fallbackError)
            }
        }
    }

    fun dismissError() {
        actionError = null
    }

    fun contribute(request: ContributionRequest, fallbackError: String, onDone: () -> Unit) =
        runAction(fallbackError, onDone) { savingsGoalRepository.contribute(goalId, request, fallbackError) }

    fun deleteContribution(contributionId: String, fallbackError: String) =
        runAction(fallbackError) { savingsGoalRepository.deleteContribution(goalId, contributionId, fallbackError) }

    fun update(name: String, targetAmount: Long, fallbackError: String, onDone: () -> Unit) =
        runAction(fallbackError, onDone) {
            savingsGoalRepository.update(goalId, SavingsGoalUpdateRequest(name.trim(), targetAmount), fallbackError)
        }

    fun spin(periodId: String, fallbackError: String) {
        spunPeriodId = null
        runAction(fallbackError, onDone = { spunPeriodId = periodId }) { savingsGoalRepository.spin(goalId, periodId, fallbackError) }
    }

    fun clearSpin() {
        spunPeriodId = null
    }

    fun cancel(fallbackError: String) {
        if (busy) return
        busy = true
        actionError = null
        viewModelScope.launch {
            try {
                savingsGoalRepository.cancel(goalId, fallbackError)
                cancelled = true
            } catch (e: ApiException) {
                actionError = e.message ?: fallbackError
            } finally {
                busy = false
            }
        }
    }

    private fun runAction(fallbackError: String, onDone: () -> Unit = {}, action: suspend () -> SavingsGoal) {
        val current = uiState as? SavingsGoalDetailUiState.Success ?: return
        if (busy) return
        busy = true
        actionError = null
        viewModelScope.launch {
            try {
                val goal = action()
                uiState = current.copy(goal = goal)
                onDone()
            } catch (e: ApiException) {
                actionError = e.message ?: fallbackError
            } finally {
                busy = false
            }
        }
    }
}
