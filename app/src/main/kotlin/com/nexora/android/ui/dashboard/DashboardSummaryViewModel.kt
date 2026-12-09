package com.nexora.android.ui.dashboard

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nexora.android.data.common.ApiException
import com.nexora.android.data.dashboard.DashboardRepository
import com.nexora.android.data.dashboard.DashboardResponse
import com.nexora.android.data.scheduledcharge.ScheduledCharge
import com.nexora.android.data.scheduledcharge.ScheduledChargeRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

sealed interface DashboardSummaryUiState {
    data object Loading : DashboardSummaryUiState
    data class Error(val message: String) : DashboardSummaryUiState
    data class Success(
        val dashboard: DashboardResponse,
        /** Vacío si la pantalla no pidió cargos programados (Quincena solo usa pagos de tarjeta). */
        val scheduledCharges: List<ScheduledCharge> = emptyList(),
    ) : DashboardSummaryUiState
}

/**
 * ViewModel liviano compartido por las pantallas de resumen que cuelgan del
 * dashboard (Próximos pagos, Quincena): releen el mismo DashboardResponse ya
 * cacheado (ver DashboardRepository/OfflineCache) y, si se le da
 * [scheduledChargeRepository], también los cargos programados.
 */
class DashboardSummaryViewModel(
    private val dashboardRepository: DashboardRepository,
    private val scheduledChargeRepository: ScheduledChargeRepository? = null,
) : ViewModel() {

    var uiState by mutableStateOf<DashboardSummaryUiState>(DashboardSummaryUiState.Loading)
        private set

    fun load(fallbackError: String) {
        viewModelScope.launch {
            uiState = DashboardSummaryUiState.Loading
            uiState = try {
                coroutineScope {
                    val dashboard = async { dashboardRepository.getDashboard(fallbackError) }
                    val charges = async { scheduledChargeRepository?.list(null, fallbackError).orEmpty() }
                    DashboardSummaryUiState.Success(dashboard.await(), charges.await())
                }
            } catch (e: ApiException) {
                DashboardSummaryUiState.Error(e.message ?: fallbackError)
            }
        }
    }
}
