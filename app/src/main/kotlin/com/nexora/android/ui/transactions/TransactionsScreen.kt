package com.nexora.android.ui.transactions

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.nexora.android.R
import com.nexora.android.data.account.AccountRepository
import com.nexora.android.data.account.AccountStatus
import com.nexora.android.data.category.CategoryRepository
import com.nexora.android.data.transaction.Transaction
import com.nexora.android.data.transaction.TransactionRepository
import com.nexora.android.ui.common.formatAmount
import com.nexora.android.ui.common.groupByDay
import com.nexora.android.ui.components.AppCard
import com.nexora.android.ui.components.EmptyState
import com.nexora.android.ui.components.Fab
import com.nexora.android.ui.components.FilterChips
import com.nexora.android.ui.components.PageHeader
import com.nexora.android.ui.components.Segment
import com.nexora.android.ui.components.SegmentedControl
import com.nexora.android.ui.dashboard.ErrorState
import com.nexora.android.ui.dashboard.LoadingState
import com.nexora.android.ui.dashboard.dayLabel
import com.nexora.android.ui.dashboard.localDateOrNull
import com.nexora.android.ui.dashboard.relativeDay
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val esMx: Locale = Locale.forLanguageTag("es-MX")
private val dayTitleFormatter = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", esMx)

/**
 * Aire al final de la lista para que el FAB (56 dp + 16 dp de margen) no tape el
 * monto de la última fila; la barra inferior ya la descuenta el Scaffold de NexoraNavHost.
 */
private val FabClearance = 104.dp

private const val VIEW_CALENDAR = 0
private const val VIEW_DAY = 1

@Composable
fun TransactionsScreen(
    transactionRepository: TransactionRepository,
    accountRepository: AccountRepository,
    categoryRepository: CategoryRepository,
    initialKind: MovementKind? = null,
) {
    val viewModel: TransactionsViewModel = viewModel(
        factory = viewModelFactory {
            initializer { TransactionsViewModel(transactionRepository, accountRepository, categoryRepository) }
        },
    )
    val fallbackError = stringResource(R.string.transactions_load_error)
    LaunchedEffect(Unit) { viewModel.load(fallbackError) }

    // Si se llega desde una acción rápida del dashboard (ingreso/gasto/transferir), la
    // hoja de nuevo movimiento se abre sola con ese tipo ya preseleccionado.
    var showNewTransactionSheet by remember { mutableStateOf(initialKind != null) }
    var editingTransaction by remember { mutableStateOf<Transaction?>(null) }
    val state = viewModel.uiState

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (state is TransactionsUiState.Success) {
                Fab(onClick = { showNewTransactionSheet = true }, contentDescription = stringResource(R.string.transactions_new))
            }
        },
    ) { innerPadding ->
        Box(Modifier.fillMaxSize().padding(innerPadding)) {
            when (state) {
                TransactionsUiState.Loading -> LoadingState()
                is TransactionsUiState.Error -> ErrorState(state.message, onRetry = { viewModel.load(fallbackError) })
                is TransactionsUiState.Success -> TransactionsContent(
                    state = state,
                    onSelectAccount = { viewModel.selectAccount(it, fallbackError) },
                    onEdit = { editingTransaction = it },
                    onDelete = { viewModel.requestDelete(it) },
                )
            }

            if (showNewTransactionSheet && state is TransactionsUiState.Success) {
                NewTransactionSheet(
                    accounts = state.accounts.filter { it.status == AccountStatus.ACTIVE },
                    categories = state.categories,
                    defaultAccountId = state.selectedAccountId,
                    transactionRepository = transactionRepository,
                    categoryRepository = categoryRepository,
                    onDismiss = { showNewTransactionSheet = false },
                    onSaved = {
                        showNewTransactionSheet = false
                        viewModel.refresh(fallbackError)
                    },
                    initialKind = initialKind ?: MovementKind.EXPENSE,
                )
            }

            if (editingTransaction != null && state is TransactionsUiState.Success) {
                EditTransactionSheet(
                    transaction = editingTransaction!!,
                    transactionRepository = transactionRepository,
                    categoryRepository = categoryRepository,
                    categories = state.categories,
                    onDismiss = { editingTransaction = null },
                    onSaved = {
                        editingTransaction = null
                        viewModel.refresh(fallbackError)
                    },
                )
            }

            if (viewModel.pendingDelete != null) {
                AlertDialog(
                    onDismissRequest = { if (!viewModel.isDeleting) viewModel.cancelDelete() },
                    title = { Text(stringResource(R.string.transactions_delete_title)) },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (viewModel.deleteError != null) {
                                Text(viewModel.deleteError!!, color = MaterialTheme.colorScheme.error)
                            }
                            Text(stringResource(R.string.transactions_delete_message))
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { viewModel.confirmDelete(fallbackError) }, enabled = !viewModel.isDeleting) {
                            Text(stringResource(R.string.action_delete))
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { viewModel.cancelDelete() }, enabled = !viewModel.isDeleting) {
                            Text(stringResource(R.string.back))
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun TransactionsContent(
    state: TransactionsUiState.Success,
    onSelectAccount: (String?) -> Unit,
    onEdit: (Transaction) -> Unit,
    onDelete: (Transaction) -> Unit,
) {
    val today = remember { LocalDate.now() }
    var view by rememberSaveable { mutableStateOf(VIEW_CALENDAR) }
    var monthText by rememberSaveable { mutableStateOf(YearMonth.from(today).toString()) }
    val month = YearMonth.parse(monthText)
    var selectedDay by remember { mutableStateOf(initialSelectedDay(month, today)) }

    val names = remember(state.accounts, state.categories) {
        MovementNames(state.accounts.associate { it.id to it.name }, state.categories.associate { it.id to it.name })
    }
    val showAccount = state.selectedAccountId == null
    val row: @Composable (Transaction) -> Unit = { transaction ->
        val actions = movementActions(transaction.type)
        TransactionMovementRow(
            transaction = transaction,
            names = names,
            showAccount = showAccount,
            onEdit = if (MovementAction.EDIT in actions) ({ onEdit(transaction) }) else null,
            onDelete = if (MovementAction.DELETE in actions) ({ onDelete(transaction) }) else null,
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = FabClearance),
    ) {
        item { PageHeader(title = stringResource(R.string.transactions_title)) }
        item {
            Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SegmentedControl(
                    segments = listOf(
                        Segment(stringResource(R.string.transactions_view_calendar), Icons.Outlined.CalendarMonth),
                        Segment(stringResource(R.string.transactions_view_day), Icons.AutoMirrored.Outlined.ViewList),
                    ),
                    selectedIndex = view,
                    onSelect = { view = it },
                )
                // Filtro por cuenta (antes un menú escondido tras un ícono): "Todas" + cada cuenta.
                val accountIds = listOf<String?>(null) + state.accounts.map { it.id }
                FilterChips(
                    options = listOf(stringResource(R.string.transactions_all_accounts)) + state.accounts.map { it.name },
                    selectedIndex = accountIds.indexOf(state.selectedAccountId).coerceAtLeast(0),
                    onSelect = { onSelectAccount(accountIds[it]) },
                )
            }
        }

        if (view == VIEW_CALENDAR) {
            val totals = dailyExpenseTotals(state.transactions, month)
            item {
                Box(Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp)) {
                    MovementCalendarCard(
                        month = month,
                        totals = totals,
                        today = today,
                        selected = selectedDay,
                        onMonthChange = {
                            monthText = it.toString()
                            selectedDay = initialSelectedDay(it, today)
                        },
                        onDayClick = { selectedDay = toggleDay(selectedDay, it) },
                    )
                }
            }
            item {
                Box(Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp)) {
                    SelectedDayCard(selectedDay, totals, state.transactions, today, row)
                }
            }
        } else if (state.transactions.isEmpty()) {
            item {
                AppCard(Modifier.padding(20.dp).fillMaxWidth()) {
                    EmptyState(icon = Icons.AutoMirrored.Outlined.ReceiptLong, title = stringResource(R.string.transactions_empty))
                }
            }
        } else {
            val groups = groupByDay(state.transactions) { it.localDateOrNull() ?: LocalDate.MIN }
            item { Box(Modifier.padding(top = 6.dp)) }
            movementDayGroups(groups, today, Modifier.padding(horizontal = 20.dp), row)
        }
    }
}

@Composable
private fun SelectedDayCard(
    day: LocalDate?,
    totals: Map<LocalDate, Double>,
    transactions: List<Transaction>,
    today: LocalDate,
    row: @Composable (Transaction) -> Unit,
) {
    if (day == null) {
        AppCard(Modifier.fillMaxWidth()) {
            EmptyState(icon = Icons.Outlined.TouchApp, title = stringResource(R.string.transactions_pick_day))
        }
        return
    }
    val dayTransactions = transactionsOn(transactions, day)
    AppCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                // "Hoy" / "Ayer" / "Mañana" encima de la fecha; otro día ya lo dice el título.
                if (relativeDay(day, today) != null) {
                    Text(dayLabel(day, today), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(day.format(dayTitleFormatter).replaceFirstChar { it.titlecase(esMx) }, style = MaterialTheme.typography.titleMedium)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(stringResource(R.string.transactions_day_total), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(formatAmount(totals[day] ?: 0.0), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            }
        }
        Box(Modifier.padding(top = 8.dp))
        if (dayTransactions.isEmpty()) {
            Text(
                stringResource(R.string.transactions_day_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 12.dp),
            )
        }
        dayTransactions.forEachIndexed { index, transaction ->
            if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            row(transaction)
        }
    }
}

/** Categoría o comercio de un movimiento propio (INCOME/EXPENSE/CREDIT_CARD_PURCHASE); null en TRANSFER/CREDIT_CARD_PAYMENT, que usan la contraparte. */
internal fun resolveRelatedLabel(
    transaction: Transaction,
    categoryNameById: Map<String, String>,
): String? = transaction.categoryId?.let { categoryNameById[it] } ?: transaction.merchant
