package com.nexora.android.ui.dashboard

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nexora.android.data.auth.AuthRepository
import com.nexora.android.data.common.ApiException
import com.nexora.android.data.dashboard.DashboardRepository
import com.nexora.android.data.dashboard.DashboardResponse
import com.nexora.android.data.scheduledcharge.ScheduledCharge
import com.nexora.android.data.scheduledcharge.ScheduledChargeRepository
import com.nexora.android.data.transaction.Transaction
import com.nexora.android.data.transaction.TransactionRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/**
 * Lo que necesita el Inicio: el resumen del dashboard más los movimientos (para
 * Hoy / Esta semana / Prom. diario y los últimos 7 días) y los cargos programados
 * (para los próximos pagos a 30 días). Todo sale de endpoints que ya existen y
 * pasan por la caché offline.
 */
data class DashboardData(
    val dashboard: DashboardResponse,
    val transactions: List<Transaction>,
    val scheduledCharges: List<ScheduledCharge>,
)

sealed interface DashboardUiState {
    data object Loading : DashboardUiState
    data class Error(val message: String) : DashboardUiState
    data class Success(val data: DashboardData) : DashboardUiState
}

class DashboardViewModel(
    private val dashboardRepository: DashboardRepository,
    private val transactionRepository: TransactionRepository,
    private val scheduledChargeRepository: ScheduledChargeRepository,
    private val authRepository: AuthRepository,
) : ViewModel() {

    var uiState by mutableStateOf<DashboardUiState>(DashboardUiState.Loading)
        private set

    fun load(fallbackError: String) {
        viewModelScope.launch {
            uiState = DashboardUiState.Loading
            uiState = try {
                coroutineScope {
                    val dashboard = async { dashboardRepository.getDashboard(fallbackError) }
                    val transactions = async { transactionRepository.listTransactions(null, fallbackError) }
                    val charges = async { scheduledChargeRepository.list(null, fallbackError) }
                    DashboardUiState.Success(DashboardData(dashboard.await(), transactions.await(), charges.await()))
                }
            } catch (e: ApiException) {
                DashboardUiState.Error(e.message ?: fallbackError)
            }
        }
    }

    fun logout() {
        viewModelScope.launch { authRepository.logout() }
    }
}
