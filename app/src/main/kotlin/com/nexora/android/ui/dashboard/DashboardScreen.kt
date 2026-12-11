package com.nexora.android.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.nexora.android.R
import com.nexora.android.data.account.AccountType
import com.nexora.android.data.auth.AuthRepository
import com.nexora.android.data.dashboard.DashboardRepository
import com.nexora.android.data.dashboard.UpcomingCardPayment
import com.nexora.android.data.scheduledcharge.ScheduledChargeRepository
import com.nexora.android.data.transaction.TransactionRepository
import com.nexora.android.ui.common.formatAmount
import com.nexora.android.ui.common.formatDateShort
import com.nexora.android.ui.components.AppCard
import com.nexora.android.ui.components.CircleIconButton
import com.nexora.android.ui.components.HeroStat
import com.nexora.android.ui.components.HeroSummaryCard
import com.nexora.android.ui.components.IconTile
import com.nexora.android.ui.components.NexoraPreviews
import com.nexora.android.ui.components.PageHeader
import com.nexora.android.ui.components.PreviewSurface
import com.nexora.android.ui.components.StatTile
import com.nexora.android.ui.theme.NexoraExtendedTheme
import com.nexora.android.ui.theme.NexoraShape
import com.nexora.android.ui.transactions.MovementKind
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val esMx: Locale = Locale.forLanguageTag("es-MX")
private val overlineFormatter = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", esMx)

/** Lo que se ve en lugar de un monto con "ocultar montos" activo. */
private const val HIDDEN_AMOUNT = "$ •••"

/** Máximo de filas de "Próximos pagos" en el Inicio; el resto está en la pantalla de próximos pagos. */
private const val UPCOMING_PREVIEW_ROWS = 3

@Composable
fun DashboardScreen(
    dashboardRepository: DashboardRepository,
    transactionRepository: TransactionRepository,
    scheduledChargeRepository: ScheduledChargeRepository,
    authRepository: AuthRepository,
    onNavigateToAccounts: (AccountType?) -> Unit,
    onNavigateToNewTransaction: (MovementKind) -> Unit,
    onNavigateToCards: () -> Unit,
    onNavigateToUpcomingPayments: () -> Unit,
    onNavigateToMonthExpenses: () -> Unit,
    onNavigateToQuincena: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToScheduledCharges: () -> Unit,
    onNavigateToSavingsGoals: () -> Unit,
) {
    val viewModel: DashboardViewModel = viewModel(
        factory = viewModelFactory {
            initializer { DashboardViewModel(dashboardRepository, transactionRepository, scheduledChargeRepository, authRepository) }
        },
    )
    val fallbackError = stringResource(R.string.dashboard_load_error)

    LaunchedEffect(Unit) { viewModel.load(fallbackError) }

    when (val state = viewModel.uiState) {
        DashboardUiState.Loading -> LoadingState()
        is DashboardUiState.Error -> ErrorState(state.message, onRetry = { viewModel.load(fallbackError) })
        is DashboardUiState.Success -> DashboardContent(
            data = state.data,
            today = remember { LocalDate.now() },
            actions = DashboardActions(
                onLogout = viewModel::logout,
                onNavigateToAccounts = onNavigateToAccounts,
                onNavigateToNewTransaction = onNavigateToNewTransaction,
                onNavigateToCards = onNavigateToCards,
                onNavigateToUpcomingPayments = onNavigateToUpcomingPayments,
                onNavigateToMonthExpenses = onNavigateToMonthExpenses,
                onNavigateToQuincena = onNavigateToQuincena,
                onNavigateToSettings = onNavigateToSettings,
                onNavigateToScheduledCharges = onNavigateToScheduledCharges,
                onNavigateToSavingsGoals = onNavigateToSavingsGoals,
            ),
        )
    }
}

/** Callbacks del Inicio agrupados, para no pasar diez parámetros por cada sección. */
private class DashboardActions(
    val onLogout: () -> Unit,
    val onNavigateToAccounts: (AccountType?) -> Unit,
    val onNavigateToNewTransaction: (MovementKind) -> Unit,
    val onNavigateToCards: () -> Unit,
    val onNavigateToUpcomingPayments: () -> Unit,
    val onNavigateToMonthExpenses: () -> Unit,
    val onNavigateToQuincena: () -> Unit,
    val onNavigateToSettings: () -> Unit,
    val onNavigateToScheduledCharges: () -> Unit,
    val onNavigateToSavingsGoals: () -> Unit,
)

@Composable
private fun DashboardContent(data: DashboardData, today: LocalDate, actions: DashboardActions) {
    val dashboard = data.dashboard
    var hidden by rememberSaveable { mutableStateOf(false) }
    val money: (Double) -> String = { if (hidden) HIDDEN_AMOUNT else formatAmount(it) }

    val summary = remember(data.transactions, today) { spendingSummary(data.transactions, today) }
    val week = remember(data.transactions, today) { lastSevenDays(data.transactions, today) }
    val upcoming = remember(dashboard.upcomingPayments, data.scheduledCharges, today) {
        upcomingWithin(dashboard.upcomingPayments, data.scheduledCharges, today)
    }
    val nextPayment = remember(dashboard.upcomingPayments) { nextCardPayment(dashboard.upcomingPayments) }
    val quincenaTotal = remember(dashboard.upcomingPayments, today) {
        dashboard.upcomingPayments.inQuincena(currentQuincena(today)).sumOf { it.expectedPayment }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        PageHeader(
            title = stringResource(greetingFor(LocalTime.now().hour)),
            overline = today.format(overlineFormatter).replaceFirstChar { it.titlecase(esMx) },
        ) {
            CircleIconButton(
                icon = if (hidden) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                contentDescription = stringResource(if (hidden) R.string.home_show_amounts else R.string.home_hide_amounts),
                onClick = { hidden = !hidden },
            )
            CircleIconButton(Icons.Outlined.Settings, stringResource(R.string.settings_title), onClick = actions.onNavigateToSettings)
            CircleIconButton(Icons.AutoMirrored.Outlined.Logout, stringResource(R.string.logout), onClick = actions.onLogout)
        }

        Column(
            // El fondo de 32 dp deja aire sobre la barra flotante al llegar al final.
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            HeroSummaryCard(
                label = stringResource(R.string.home_spent_in, today.month.getDisplayName(TextStyle.FULL_STANDALONE, esMx).lowercase(esMx)),
                amount = money(summary.monthTotal),
                supporting = pluralStringResource(R.plurals.home_expense_count, summary.monthCount, summary.monthCount),
                modifier = Modifier.clip(NexoraShape.card).clickable(onClick = actions.onNavigateToMonthExpenses),
            ) {
                HeroStat(stringResource(R.string.home_income_month), money(dashboard.incomeThisMonth))
                HeroStat(stringResource(R.string.home_balance_month), money(dashboard.monthlyBalance))
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile(Icons.Outlined.Today, stringResource(R.string.home_today), money(summary.today), Modifier.weight(1f), actions.onNavigateToMonthExpenses)
                StatTile(Icons.Outlined.CalendarMonth, stringResource(R.string.home_this_week), money(summary.thisWeek), Modifier.weight(1f), actions.onNavigateToMonthExpenses)
                StatTile(Icons.Outlined.Speed, stringResource(R.string.home_daily_average), money(summary.dailyAverage), Modifier.weight(1f), actions.onNavigateToMonthExpenses)
            }

            if (nextPayment != null) {
                NextCardPaymentCard(nextPayment, today, money(nextPayment.expectedPayment), actions.onNavigateToUpcomingPayments)
            }

            UpcomingCard(upcoming, today, money, actions.onNavigateToUpcomingPayments)

            LastSevenDaysCard(week, today, money)

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile(Icons.Outlined.AccountBalance, stringResource(R.string.dashboard_net_worth), money(dashboard.netWorth), Modifier.weight(1f)) {
                    actions.onNavigateToAccounts(null)
                }
                StatTile(Icons.Outlined.AccountBalanceWallet, stringResource(R.string.dashboard_available), money(dashboard.availableBalance), Modifier.weight(1f)) {
                    actions.onNavigateToAccounts(AccountType.DEBIT)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile(Icons.Outlined.CreditCard, stringResource(R.string.home_card_debt), money(dashboard.creditCardDebt), Modifier.weight(1f), actions.onNavigateToCards)
                StatTile(Icons.Outlined.DateRange, stringResource(R.string.dashboard_quincena), money(quincenaTotal), Modifier.weight(1f), actions.onNavigateToQuincena)
            }

            Column {
                SectionTitle(stringResource(R.string.dashboard_quick_actions))
                QuickActions(actions)
            }
        }
    }
}

private fun greetingFor(hour: Int): Int = when (dayPartOf(hour)) {
    DayPart.MORNING -> R.string.home_greeting_morning
    DayPart.AFTERNOON -> R.string.home_greeting_afternoon
    DayPart.NIGHT -> R.string.home_greeting_night
}

/** "Vence hoy" / "Vence mañana" / "Vence en N días" / "Venció hace N días" (Inicio y lista de tarjetas). */
@Composable
internal fun dueLabel(dueDate: LocalDate, today: LocalDate): String {
    val days = daysUntil(dueDate, today).toInt()
    return when {
        days < 0 -> pluralStringResource(R.plurals.home_overdue_days, -days, -days)
        days == 0 -> stringResource(R.string.home_due_today)
        days == 1 -> stringResource(R.string.home_due_tomorrow)
        else -> pluralStringResource(R.plurals.home_due_in_days, days, days)
    }
}

@Composable
private fun NextCardPaymentCard(payment: UpcomingCardPayment, today: LocalDate, amount: String, onClick: () -> Unit) {
    val dueDate = payment.dueDateOrNull() ?: return
    AppCard(Modifier.fillMaxWidth(), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            IconTile(Icons.Outlined.CreditCard, cardTileColor(payment.creditCardId), Color.White, size = 48.dp)
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.home_next_card_payment), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(payment.creditCardName, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val overdue = dueDate.isBefore(today)
                Text(
                    "${dueLabel(dueDate, today)} · ${formatDateShort(payment.dueDate)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (overdue) NexoraExtendedTheme.colors.expense else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(amount, style = MaterialTheme.typography.titleMedium)
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun UpcomingCard(items: List<UpcomingItem>, today: LocalDate, money: (Double) -> String, onClick: () -> Unit) {
    AppCard(Modifier.fillMaxWidth(), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(Icons.Outlined.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(stringResource(R.string.upcoming_payments_title), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Text(
                stringResource(R.string.home_upcoming_window, money(items.sumOf { it.amount })),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (items.isEmpty()) {
            Text(
                stringResource(R.string.upcoming_payments_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 12.dp),
            )
        }
        items.take(UPCOMING_PREVIEW_ROWS).forEach { item ->
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    dayLabel(item.date, today),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(76.dp),
                )
                Text(item.title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Text(money(item.amount), style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(start = 12.dp))
            }
        }
    }
}

private val ChartHeight = 120.dp
private val MinBarHeight = 4.dp

@Composable
private fun LastSevenDaysCard(days: List<DayTotal>, today: LocalDate, money: (Double) -> String) {
    val fractions = remember(days) { barFractions(days.map { it.amount }) }
    val todayAmount = days.lastOrNull()?.amount ?: 0.0
    AppCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.home_last_7_days), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Text(
                stringResource(R.string.home_chart_today, money(todayAmount)),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Text(
            stringResource(R.string.home_chart_max, money(days.maxOfOrNull { it.amount } ?: 0.0)),
            style = MaterialTheme.typography.bodySmall,
            color = NexoraExtendedTheme.colors.textTertiary,
            modifier = Modifier.padding(top = 2.dp, bottom = 12.dp),
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            days.forEachIndexed { index, day ->
                val isToday = day.date == today
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.height(ChartHeight).fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
                        val barColor = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(maxOf(MinBarHeight, ChartHeight * fractions[index]))
                                .background(barColor, RoundedCornerShape(10.dp)),
                        )
                    }
                    Text(
                        day.date.dayOfWeek.getDisplayName(TextStyle.SHORT, esMx).removeSuffix(".").replaceFirstChar { it.titlecase(esMx) },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isToday) FontWeight.Bold else null,
                        color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }
        }
    }
}

private class QuickAction(val icon: ImageVector, val label: Int, val primary: Boolean = false, val onClick: () -> Unit)

/**
 * Rejilla fija de 3 columnas (3 + 3 + 1): todas las acciones a la vista, sin desplazamiento
 * horizontal, y etiquetas de una sola línea.
 */
@Composable
private fun QuickActions(actions: DashboardActions) {
    val all = listOf(
        QuickAction(Icons.Outlined.ArrowDownward, R.string.dashboard_action_income, primary = true) {
            actions.onNavigateToNewTransaction(MovementKind.INCOME)
        },
        QuickAction(Icons.Outlined.ArrowUpward, R.string.dashboard_action_expense) { actions.onNavigateToNewTransaction(MovementKind.EXPENSE) },
        QuickAction(Icons.Outlined.SwapHoriz, R.string.dashboard_action_transfer) { actions.onNavigateToNewTransaction(MovementKind.TRANSFER) },
        // Compra y pago necesitan elegir una tarjeta primero: llevan al listado, donde
        // cada tarjeta ya tiene sus propios botones de "Registrar compra" y "Pagar".
        QuickAction(Icons.Outlined.ShoppingCart, R.string.dashboard_action_purchase, onClick = actions.onNavigateToCards),
        QuickAction(Icons.Outlined.Payments, R.string.dashboard_action_pay, onClick = actions.onNavigateToCards),
        // A15: suscripciones/domiciliaciones que se registran solas cada mes/año.
        QuickAction(Icons.Outlined.EventRepeat, R.string.dashboard_action_scheduled_charges, onClick = actions.onNavigateToScheduledCharges),
        // A17: metas de ahorro con aportaciones manuales y recordatorios.
        QuickAction(Icons.Outlined.Savings, R.string.savings_goals_dashboard_action, onClick = actions.onNavigateToSavingsGoals),
    )
    AppCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 8.dp, horizontal = 8.dp)) {
        all.chunked(QUICK_ACTION_COLUMNS).forEach { row ->
            Row(Modifier.fillMaxWidth()) {
                row.forEach { action -> QuickActionCell(action, Modifier.weight(1f)) }
                // La última fila puede quedar incompleta: huecos para que las celdas sigan alineadas por columna.
                repeat(QUICK_ACTION_COLUMNS - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

private const val QUICK_ACTION_COLUMNS = 3

@Composable
private fun QuickActionCell(action: QuickAction, modifier: Modifier = Modifier) {
    val label = stringResource(action.label)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = action.onClick)
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val colors = NexoraExtendedTheme.colors
        IconTile(
            icon = action.icon,
            background = if (action.primary) MaterialTheme.colorScheme.primary else colors.primarySoft,
            tint = if (action.primary) MaterialTheme.colorScheme.onPrimary else colors.onPrimarySoft,
        )
        Spacer(Modifier.height(8.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@NexoraPreviews
@Composable
private fun DashboardContentPreview() = PreviewSurface {
    val today = LocalDate.of(2026, 12, 9)
    val tx = { id: String, date: String, amount: Double ->
        com.nexora.android.data.transaction.Transaction(
            id = id, accountId = "a", type = com.nexora.android.data.transaction.TransactionType.EXPENSE,
            amount = amount, balanceEffect = -amount, date = date,
        )
    }
    val dashboard = com.nexora.android.data.dashboard.DashboardResponse(
        month = "2026-12", availableBalance = 18_250.0, netWorth = 96_400.0, incomeThisMonth = 32_000.0,
        expenseThisMonth = 2_245.0, monthlyBalance = 29_755.0, expensesByCategory = emptyList(), incomeByCategory = emptyList(),
        creditCardDebt = 7_180.0, availableCredit = 52_000.0,
        upcomingPayments = listOf(UpcomingCardPayment("c1", "BBVA Azul", "2026-12-11", 4_850.0)),
        activeMsiPlansCount = 0, monthlyInstallmentCommitment = 0.0, netWorthEvolution = emptyList(),
        expenseEvolution = emptyList(), recentTransactions = emptyList(),
    )
    Box(Modifier.size(width = 380.dp, height = 1700.dp)) {
        DashboardContent(
            data = DashboardData(
                dashboard = dashboard,
                transactions = listOf(tx("1", "2026-12-03", 1200.0), tx("2", "2026-12-04", 520.0), tx("3", "2026-12-07", 300.0), tx("4", "2026-12-09", 202.0)),
                scheduledCharges = emptyList(),
            ),
            today = today,
            actions = DashboardActions({}, {}, {}, {}, {}, {}, {}, {}, {}, {}),
        )
    }
}
