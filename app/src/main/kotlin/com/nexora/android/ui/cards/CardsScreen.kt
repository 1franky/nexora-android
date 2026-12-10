package com.nexora.android.ui.cards

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.nexora.android.R
import com.nexora.android.data.creditcard.CreditCard
import com.nexora.android.data.creditcard.CreditCardRepository
import com.nexora.android.data.creditcard.CreditCardStatus
import com.nexora.android.ui.common.formatAmount
import com.nexora.android.ui.common.formatDateShort
import com.nexora.android.ui.components.AppCard
import com.nexora.android.ui.components.CreditCardVisual
import com.nexora.android.ui.components.EmptyState
import com.nexora.android.ui.components.Fab
import com.nexora.android.ui.components.NexoraPreviews
import com.nexora.android.ui.components.PageHeader
import com.nexora.android.ui.components.PreviewSurface
import com.nexora.android.ui.components.ProgressBar
import com.nexora.android.ui.components.progressOf
import com.nexora.android.ui.dashboard.ErrorState
import com.nexora.android.ui.dashboard.LoadingState
import com.nexora.android.ui.dashboard.dueLabel
import com.nexora.android.ui.theme.NexoraExtendedTheme
import com.nexora.android.ui.theme.NexoraShape
import com.nexora.android.ui.theme.cardGradientFor
import java.time.LocalDate

/** Aire al final para que el FAB (56 dp + 16 dp de margen) no tape la última tarjeta. */
private val FabClearance = 104.dp

@Composable
fun CardsScreen(
    creditCardRepository: CreditCardRepository,
    onCardClick: (String) -> Unit,
) {
    val viewModel: CardsViewModel = viewModel(
        factory = viewModelFactory { initializer { CardsViewModel(creditCardRepository) } },
    )
    val fallbackError = stringResource(R.string.cards_load_error)
    LaunchedEffect(Unit) { viewModel.load(fallbackError) }

    var showNewCardSheet by remember { mutableStateOf(false) }
    var editingCard by remember { mutableStateOf<CreditCard?>(null) }
    var search by remember { mutableStateOf("") }
    val state = viewModel.uiState

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (state is CardsUiState.Success) {
                Fab(onClick = { showNewCardSheet = true }, contentDescription = stringResource(R.string.cards_new))
            }
        },
    ) { innerPadding ->
        Box(Modifier.fillMaxSize().padding(innerPadding)) {
            Column(Modifier.fillMaxSize()) {
                PageHeader(title = stringResource(R.string.cards_title))
                when (state) {
                    CardsUiState.Loading -> LoadingState()
                    is CardsUiState.Error -> ErrorState(state.message, onRetry = { viewModel.load(fallbackError) })
                    is CardsUiState.Success -> CardsContent(
                        cards = state.cards,
                        search = search,
                        onSearchChange = { search = it },
                        onCardClick = onCardClick,
                        onEditClick = { editingCard = it },
                    )
                }
            }

            if (showNewCardSheet && state is CardsUiState.Success) {
                NewCreditCardSheet(
                    creditCardRepository = creditCardRepository,
                    onDismiss = { showNewCardSheet = false },
                    onSaved = {
                        showNewCardSheet = false
                        viewModel.refresh(fallbackError)
                    },
                )
            }

            editingCard?.let { card ->
                EditCreditCardSheet(
                    card = card,
                    creditCardRepository = creditCardRepository,
                    onDismiss = { editingCard = null },
                    onSaved = {
                        editingCard = null
                        viewModel.refresh(fallbackError)
                    },
                )
            }
        }
    }
}

@Composable
private fun CardsContent(
    cards: List<CreditCard>,
    search: String,
    onSearchChange: (String) -> Unit,
    onCardClick: (String) -> Unit,
    onEditClick: (CreditCard) -> Unit,
) {
    val today = remember { LocalDate.now() }
    val summary = remember(cards) { payableSummary(cards) }
    val filtered = remember(cards, search) { filterCards(cards, search) }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = FabClearance),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (cards.isEmpty()) {
            item {
                AppCard(Modifier.fillMaxWidth()) {
                    EmptyState(icon = Icons.Outlined.CreditCard, title = stringResource(R.string.cards_empty))
                }
            }
            return@LazyColumn
        }
        item { PayableSummaryCard(summary) }
        item {
            OutlinedTextField(
                value = search,
                onValueChange = onSearchChange,
                label = { Text(stringResource(R.string.cards_search_label)) },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (filtered.isEmpty()) {
            item {
                Text(
                    stringResource(R.string.cards_search_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 24.dp),
                )
            }
        }
        items(filtered, key = { it.id }) { card ->
            CardListItem(card, today, onClick = { onCardClick(card.id) }, onEditClick = { onEditClick(card) })
        }
    }
}

/** "Por pagar": deuda total, próximo pago y crédito usado de todas las tarjetas activas. */
@Composable
private fun PayableSummaryCard(summary: PayableSummary) {
    val usage = progressOf(summary.total, summary.creditLimit)
    AppCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.cards_payable), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(formatAmount(summary.total), style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(top = 2.dp))
                Text(
                    pluralStringResource(R.plurals.cards_with_debt, summary.cardsWithDebt, summary.cardsWithDebt),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            summary.nextDue?.let { next ->
                Column(horizontalAlignment = Alignment.End) {
                    Text(stringResource(R.string.cards_next_payment), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(next.cardName, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 2.dp))
                    Text(formatDateShort(next.date.toString()), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 8.dp)) {
            Text(
                stringResource(R.string.cards_credit_used_percent, usage.percent),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            Text(
                stringResource(R.string.cards_amount_of_limit, formatAmount(summary.total), formatAmount(summary.creditLimit)),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        ProgressBar(usage)
        Text(
            stringResource(R.string.cards_total_available, formatAmount(summary.available)),
            style = MaterialTheme.typography.bodySmall,
            color = NexoraExtendedTheme.colors.textTertiary,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

/** Tarjeta física y, debajo, corte/pago y lo que hay que pagar (como antes: deuda, disponible y límite). */
@Composable
private fun CardListItem(card: CreditCard, today: LocalDate, onClick: () -> Unit, onEditClick: () -> Unit) {
    val archived = card.status == CreditCardStatus.ARCHIVED
    Column {
        CreditCardVisual(
            name = card.name,
            subtitle = "${card.bank} · •••• ${card.last4}",
            gradient = cardGradientFor(card.id),
            available = formatAmount(card.availableCredit),
            usedOfLimit = "${formatAmount(card.currentDebt)} / ${formatAmount(card.creditLimit)}",
            usage = progressOf(card.currentDebt, card.creditLimit),
            badge = if (archived) stringResource(R.string.cards_archived) else null,
            onEdit = onEditClick,
            onClick = onClick,
        )
        Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                paymentDueInDays(card, today)?.let { days -> DueChip(dueLabel(today.plusDays(days), today)) }
                Text(
                    stringResource(R.string.cards_closing_and_due, card.closingDay, formatDateShort(card.nextPaymentDueDate)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(stringResource(R.string.cards_debt), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(formatAmount(card.currentDebt), style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

/** Chip "Vence en N días" con reloj, como en web; solo lo lleva una tarjeta activa con deuda. */
@Composable
private fun DueChip(text: String) {
    Row(
        modifier = Modifier
            .background(NexoraExtendedTheme.colors.primarySoft, NexoraShape.pill)
            .padding(start = 8.dp, end = 10.dp, top = 3.dp, bottom = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(Icons.Outlined.Schedule, contentDescription = null, tint = NexoraExtendedTheme.colors.onPrimarySoft, modifier = Modifier.size(14.dp))
        Text(text, style = MaterialTheme.typography.labelMedium, color = NexoraExtendedTheme.colors.onPrimarySoft, maxLines = 1)
    }
}

@NexoraPreviews
@Composable
private fun PayableSummaryCardPreview() = PreviewSurface {
    PayableSummaryCard(
        PayableSummary(
            total = 10_770.0,
            cardsWithDebt = 2,
            nextDue = NextDue("BBVA Azul", java.time.LocalDate.of(2026, 12, 11)),
            creditLimit = 37_000.0,
            available = 26_230.0,
        ),
    )
}
