package com.nexora.android.ui.dashboard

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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.nexora.android.R
import com.nexora.android.data.account.AccountRepository
import com.nexora.android.data.category.CategoryRepository
import com.nexora.android.data.transaction.Transaction
import com.nexora.android.data.transaction.TransactionRepository
import com.nexora.android.ui.common.formatCurrency
import com.nexora.android.ui.common.groupByDay
import com.nexora.android.ui.common.movementSubtitle
import com.nexora.android.ui.components.AppCard
import com.nexora.android.ui.components.EmptyState
import com.nexora.android.ui.components.HeroSummaryCard
import com.nexora.android.ui.components.MovementRow
import com.nexora.android.ui.components.NexoraPreviews
import com.nexora.android.ui.components.PageHeader
import com.nexora.android.ui.components.PreviewSurface
import com.nexora.android.ui.theme.categoryHueFor
import com.nexora.android.ui.transactions.resolveRelatedLabel
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

/** Resumen de "gastos del mes" del dashboard: gastos y compras de tarjeta del mes en curso, por día. */
@Composable
fun MonthExpensesScreen(
    transactionRepository: TransactionRepository,
    accountRepository: AccountRepository,
    categoryRepository: CategoryRepository,
    onNavigateBack: () -> Unit,
) {
    val viewModel: MonthExpensesViewModel = viewModel(
        factory = viewModelFactory {
            initializer { MonthExpensesViewModel(transactionRepository, accountRepository, categoryRepository) }
        },
    )
    val fallbackError = stringResource(R.string.month_expenses_load_error)
    LaunchedEffect(Unit) { viewModel.load(fallbackError) }
    val today = remember { LocalDate.now() }

    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars)) {
        PageHeader(
            title = stringResource(R.string.month_expenses_title),
            navigation = { BackButton(onNavigateBack) },
        )
        when (val state = viewModel.uiState) {
            MonthExpensesUiState.Loading -> LoadingState()
            is MonthExpensesUiState.Error -> ErrorState(state.message, onRetry = { viewModel.load(fallbackError) })
            is MonthExpensesUiState.Success -> MonthExpensesContent(state.data, today)
        }
    }
}

@Composable
private fun MonthExpensesContent(data: MonthExpensesData, today: LocalDate) {
    val groups = remember(data.transactions) { groupByDay(data.transactions) { it.localDateOrNull() ?: LocalDate.MIN } }
    val locale = Locale.forLanguageTag("es-MX")
    LazyColumn(
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        item {
            HeroSummaryCard(
                label = stringResource(R.string.home_spent_in, today.month.getDisplayName(TextStyle.FULL_STANDALONE, locale).lowercase(locale)),
                amount = formatCurrency(data.transactions.sumOf { it.amount }),
                supporting = pluralStringResource(R.plurals.home_expense_count, data.transactions.size, data.transactions.size),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (groups.isEmpty()) {
            item {
                AppCard(Modifier.fillMaxWidth()) {
                    EmptyState(icon = Icons.AutoMirrored.Outlined.ReceiptLong, title = stringResource(R.string.month_expenses_empty))
                }
            }
        }
        items(groups, key = { it.date.toString() }) { group ->
            Column {
                SectionTitle(dayLabel(group.date, today), Modifier.padding(top = 10.dp))
                AppCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {
                    group.items.forEachIndexed { index, transaction ->
                        if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        ExpenseRow(transaction, data)
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpenseRow(transaction: Transaction, data: MonthExpensesData) {
    val title = resolveRelatedLabel(transaction, data.categoryNameById)
        ?: transaction.description
        ?: stringResource(R.string.dashboard_action_expense)
    MovementRow(
        icon = Icons.Outlined.ShoppingBag,
        // Mismo color para la misma categoría en toda la app; sin categoría, el del movimiento.
        hue = categoryHueFor(transaction.categoryId ?: transaction.id),
        title = title,
        subtitle = movementSubtitle(date = null, time = null, method = data.accountNameById[transaction.accountId]),
        amount = "-${formatCurrency(transaction.amount)}",
        badge = transaction.scheduledChargeId?.let { stringResource(R.string.scheduled_charges_badge) },
    )
}

@NexoraPreviews
@Composable
private fun MonthExpensesContentPreview() = PreviewSurface {
    val tx = { id: String, date: String, amount: Double, category: String? ->
        Transaction(
            id = id, accountId = "a", type = com.nexora.android.data.transaction.TransactionType.EXPENSE,
            amount = amount, balanceEffect = -amount, date = date, categoryId = category,
        )
    }
    MonthExpensesContent(
        data = MonthExpensesData(
            transactions = listOf(tx("1", "2026-12-09", 202.0, "super"), tx("2", "2026-12-09", 22.0, "transporte"), tx("3", "2026-12-07", 1200.0, null)),
            accountNameById = mapOf("a" to "Nómina"),
            categoryNameById = mapOf("super" to "Despensa", "transporte" to "Transporte"),
        ),
        today = LocalDate.of(2026, 12, 9),
    )
}
