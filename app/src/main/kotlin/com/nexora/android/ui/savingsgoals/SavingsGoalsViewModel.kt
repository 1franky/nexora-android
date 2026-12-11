package com.nexora.android.ui.savingsgoals

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nexora.android.data.common.ApiException
import com.nexora.android.data.savingsgoal.SavingsGoal
import com.nexora.android.data.savingsgoal.SavingsGoalRepository
import kotlinx.coroutines.launch

sealed interface SavingsGoalsUiState {
    data object Loading : SavingsGoalsUiState
    data class Error(val message: String) : SavingsGoalsUiState
    data class Success(val goals: List<SavingsGoal>) : SavingsGoalsUiState
}

/** Lista de metas. El asistente se abre solo la primera vez que se carga sin metas activas. */
class SavingsGoalsViewModel(private val savingsGoalRepository: SavingsGoalRepository) : ViewModel() {

    var uiState by mutableStateOf<SavingsGoalsUiState>(SavingsGoalsUiState.Loading)
        private set

    /**
     * Vive en el ViewModel (que queda en el back stack mientras el asistente está encima):
     * si el usuario cierra el asistente sin crear nada, volver a la lista no lo reabre.
     */
    private var wizardOffered = false

    fun load(fallbackError: String) {
        viewModelScope.launch {
            if (uiState !is SavingsGoalsUiState.Success) uiState = SavingsGoalsUiState.Loading
            uiState = try {
                SavingsGoalsUiState.Success(sortGoals(savingsGoalRepository.list(fallbackError)))
            } catch (e: ApiException) {
                if (uiState is SavingsGoalsUiState.Success) return@launch
                SavingsGoalsUiState.Error(e.message ?: fallbackError)
            }
        }
    }

    /** true una sola vez, si no hay metas activas. */
    fun consumeAutoOpenWizard(): Boolean {
        val success = uiState as? SavingsGoalsUiState.Success ?: return false
        if (wizardOffered) return false
        wizardOffered = true
        return shouldOpenWizard(success.goals)
    }
}
