package com.nexora.android.ui.dashboard

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.nexora.android.R
import com.nexora.android.data.dashboard.DashboardRepository
import com.nexora.android.data.scheduledcharge.ScheduledChargeRepository
import com.nexora.android.ui.common.formatCurrency
import com.nexora.android.ui.components.AppCard
import com.nexora.android.ui.components.EmptyState
import com.nexora.android.ui.components.NexoraPreviews
import com.nexora.android.ui.components.PageHeader
import com.nexora.android.ui.components.PreviewSurface
import java.time.LocalDate

/**
 * Próximos pagos de los siguientes 30 días: pagos de tarjeta (dashboard.upcomingPayments)
 * y cargos programados activos de cuentas que no son tarjeta — ver [upcomingWithin].
 */
@Composable
fun UpcomingPaymentsScreen(
    dashboardRepository: DashboardRepository,
    scheduledChargeRepository: ScheduledChargeRepository,
    onNavigateBack: () -> Unit,
    onCardClick: (String) -> Unit,
) {
    val viewModel: DashboardSummaryViewModel = viewModel(
        factory = viewModelFactory { initializer { DashboardSummaryViewModel(dashboardRepository, scheduledChargeRepository) } },
    )
    val fallbackError = stringResource(R.string.dashboard_load_error)
    LaunchedEffect(Unit) { viewModel.load(fallbackError) }
    val today = remember { LocalDate.now() }

    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars)) {
        PageHeader(
            title = stringResource(R.string.upcoming_payments_title),
            overline = stringResource(R.string.upcoming_payments_subtitle),
            navigation = { BackButton(onNavigateBack) },
        )
        when (val state = viewModel.uiState) {
            DashboardSummaryUiState.Loading -> LoadingState()
            is DashboardSummaryUiState.Error -> ErrorState(state.message, onRetry = { viewModel.load(fallbackError) })
            is DashboardSummaryUiState.Success -> {
                val items = remember(state, today) { upcomingWithin(state.dashboard.upcomingPayments, state.scheduledCharges, today) }
                UpcomingList(
                    items = items,
                    today = today,
                    totalLabel = stringResource(R.string.upcoming_payments_window_total),
                    emptyMessage = stringResource(R.string.upcoming_payments_empty),
                    onCardClick = onCardClick,
                )
            }
        }
    }
}

/**
 * Total arriba y, debajo, una tarjeta con las filas. Lo comparten Próximos pagos y Quincena.
 * Solo los pagos de tarjeta abren algo (el detalle de la tarjeta).
 */
@Composable
internal fun UpcomingList(
    items: List<UpcomingItem>,
    today: LocalDate,
    totalLabel: String,
    emptyMessage: String,
    onCardClick: (String) -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            AppCard(Modifier.fillMaxWidth()) {
                Text(totalLabel, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    formatCurrency(items.sumOf { it.amount }),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
        item {
            AppCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)) {
                if (items.isEmpty()) {
                    EmptyState(icon = Icons.Outlined.EventAvailable, title = emptyMessage)
                }
                items.forEachIndexed { index, item ->
                    if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    val clickable = item.kind == UpcomingKind.CARD_PAYMENT
                    UpcomingItemRow(
                        item = item,
                        today = today,
                        amount = formatCurrency(item.amount),
                        modifier = if (clickable) Modifier.clickable { onCardClick(item.id) } else Modifier,
                    )
                }
            }
        }
    }
}

@NexoraPreviews
@Composable
private fun UpcomingListPreview() = PreviewSurface {
    val today = LocalDate.of(2026, 12, 9)
    UpcomingList(
        items = listOf(
            UpcomingItem("s1", UpcomingKind.SCHEDULED_CHARGE, "Metro / camión", today, 22.0),
            UpcomingItem("s2", UpcomingKind.SCHEDULED_CHARGE, "Clase de natación", today.plusDays(1), 180.0),
            UpcomingItem("c1", UpcomingKind.CARD_PAYMENT, "BBVA Azul", today.plusDays(2), 4850.0),
        ),
        today = today,
        totalLabel = "Próximos 30 días",
        emptyMessage = "No tienes pagos en los próximos 30 días.",
        onCardClick = {},
    )
}
