package com.nexora.android.ui.dashboard

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.nexora.android.R
import com.nexora.android.data.dashboard.DashboardRepository
import com.nexora.android.ui.components.PageHeader
import java.time.LocalDate

/**
 * Resumen de la quincena en curso (1-15 o 16-fin de mes, según hoy): suma y
 * desglosa por tarjeta los pagos próximos (dashboard.upcomingPayments) cuya
 * fecha límite cae dentro de esa mitad del mes — ver [currentQuincena].
 */
@Composable
fun QuincenaScreen(
    dashboardRepository: DashboardRepository,
    onNavigateBack: () -> Unit,
    onCardClick: (String) -> Unit,
) {
    val viewModel: DashboardSummaryViewModel = viewModel(
        factory = viewModelFactory { initializer { DashboardSummaryViewModel(dashboardRepository) } },
    )
    val fallbackError = stringResource(R.string.dashboard_load_error)
    LaunchedEffect(Unit) { viewModel.load(fallbackError) }

    val today = remember { LocalDate.now() }
    val quincena = remember(today) { currentQuincena(today) }
    val isFirstHalf = today.dayOfMonth <= 15

    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars)) {
        PageHeader(
            title = stringResource(R.string.quincena_title),
            overline = stringResource(if (isFirstHalf) R.string.quincena_subtitle_first_half else R.string.quincena_subtitle_second_half),
            navigation = { BackButton(onNavigateBack) },
        )
        when (val state = viewModel.uiState) {
            DashboardSummaryUiState.Loading -> LoadingState()
            is DashboardSummaryUiState.Error -> ErrorState(state.message, onRetry = { viewModel.load(fallbackError) })
            is DashboardSummaryUiState.Success -> {
                val items = remember(state.dashboard.upcomingPayments, quincena) {
                    state.dashboard.upcomingPayments.inQuincena(quincena).mapNotNull { it.toUpcomingItem() }.sortedBy { it.date }
                }
                UpcomingList(
                    items = items,
                    today = today,
                    totalLabel = stringResource(R.string.dashboard_quincena),
                    emptyMessage = stringResource(R.string.quincena_empty),
                    onCardClick = onCardClick,
                )
            }
        }
    }
}
