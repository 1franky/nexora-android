package com.nexora.android.ui.cards

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.AddShoppingCart
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.nexora.android.data.account.AccountType
import com.nexora.android.data.category.CategoryRepository
import com.nexora.android.data.creditcard.CreditCard
import com.nexora.android.data.creditcard.CreditCardRepository
import com.nexora.android.data.creditcard.CreditCardStatus
import com.nexora.android.data.installment.InstallmentPlan
import com.nexora.android.data.installment.InstallmentRepository
import com.nexora.android.data.scheduledcharge.ScheduledCharge
import com.nexora.android.data.scheduledcharge.ScheduledChargeRepository
import com.nexora.android.data.transaction.Transaction
import com.nexora.android.data.transaction.TransactionRepository
import com.nexora.android.data.transaction.TransactionType
import com.nexora.android.ui.common.formatAmount
import com.nexora.android.ui.common.formatDateShort
import com.nexora.android.ui.common.movementSubtitle
import com.nexora.android.ui.components.AppCard
import com.nexora.android.ui.components.CreditCardVisual
import com.nexora.android.ui.components.EmptyState
import com.nexora.android.ui.components.MovementRow
import com.nexora.android.ui.components.NexoraPreviews
import com.nexora.android.ui.components.PillButton
import com.nexora.android.ui.components.PillVariant
import com.nexora.android.ui.components.PreviewSurface
import com.nexora.android.ui.components.ProgressBar
import com.nexora.android.ui.components.progressOf
import com.nexora.android.ui.dashboard.BackButton
import com.nexora.android.ui.dashboard.ErrorState
import com.nexora.android.ui.dashboard.LoadingState
import com.nexora.android.ui.dashboard.SectionTitle
import com.nexora.android.ui.scheduledcharges.CancelScheduledChargeDialog
import com.nexora.android.ui.scheduledcharges.ScheduledChargeFormSheet
import com.nexora.android.ui.scheduledcharges.ScheduledChargesSectionContent
import com.nexora.android.ui.scheduledcharges.ScheduledChargesUiState
import com.nexora.android.ui.scheduledcharges.ScheduledChargesViewModel
import com.nexora.android.ui.theme.NexoraExtendedTheme
import com.nexora.android.ui.theme.cardGradientFor
import com.nexora.android.ui.theme.categoryHueFor
import com.nexora.android.ui.transactions.MovementCard
import com.nexora.android.ui.transactions.hueKeyFor
import com.nexora.android.ui.transactions.movementIconFor
import com.nexora.android.ui.transactions.signedAmount
import com.nexora.android.ui.transactions.vector

@Composable
fun CardDetailScreen(
    cardId: String,
    creditCardRepository: CreditCardRepository,
    transactionRepository: TransactionRepository,
    categoryRepository: CategoryRepository,
    accountRepository: AccountRepository,
    installmentRepository: InstallmentRepository,
    scheduledChargeRepository: ScheduledChargeRepository,
    onNavigateBack: () -> Unit,
) {
    val viewModel: CardDetailViewModel = viewModel(
        factory = viewModelFactory {
            initializer { CardDetailViewModel(cardId, creditCardRepository, transactionRepository, categoryRepository, accountRepository) }
        },
    )
    val installmentPlansViewModel: InstallmentPlansViewModel = viewModel(
        factory = viewModelFactory { initializer { InstallmentPlansViewModel(cardId, installmentRepository) } },
    )
    // Cargos programados (A15) de la cuenta de esta tarjeta — se cargan en cuanto se conoce card.accountId.
    val scheduledChargesViewModel: ScheduledChargesViewModel = viewModel(
        factory = viewModelFactory {
            initializer { ScheduledChargesViewModel(scheduledChargeRepository, accountRepository, categoryRepository) }
        },
    )
    val fallbackError = stringResource(R.string.cards_detail_not_found)
    val installmentsFallbackError = stringResource(R.string.installments_load_error)
    val scheduledFallbackError = stringResource(R.string.scheduled_charges_load_error)
    val scheduledActionFallbackError = stringResource(R.string.scheduled_charges_action_error)
    LaunchedEffect(Unit) {
        viewModel.load(fallbackError)
        installmentPlansViewModel.load(installmentsFallbackError)
    }

    var showPurchaseSheet by remember { mutableStateOf(false) }
    var showPaymentSheet by remember { mutableStateOf(false) }
    var showInstallmentPlanSheet by remember { mutableStateOf(false) }
    var editingPurchase by remember { mutableStateOf<Transaction?>(null) }
    var editingPlan by remember { mutableStateOf<InstallmentPlan?>(null) }
    var creatingScheduledCharge by remember { mutableStateOf(false) }
    var editingScheduledCharge by remember { mutableStateOf<ScheduledCharge?>(null) }
    var cancellingScheduledCharge by remember { mutableStateOf<ScheduledCharge?>(null) }
    val state = viewModel.uiState
    val cardAccountId = (state as? CardDetailUiState.Success)?.card?.accountId
    LaunchedEffect(cardAccountId) {
        if (cardAccountId != null) scheduledChargesViewModel.load(cardAccountId, scheduledFallbackError)
    }
    // Un cargo programado puede registrar compras al instante (atrasados al crearlo, o el de hoy al reanudarlo).
    val refreshAfterScheduledChange = {
        viewModel.refresh(fallbackError)
        scheduledChargesViewModel.refresh(scheduledFallbackError)
    }

    // Las compras de un plan MSI/MCI se editan desde su propio plan (montos/cuotas), no desde aquí.
    val planTransactionIds = (installmentPlansViewModel.uiState as? InstallmentPlansUiState.Success)
        ?.plans?.map { it.transactionId }?.toSet() ?: emptySet()

    Box(Modifier.fillMaxSize()) {
        // Sin windowInsetsPadding: el Scaffold de NexoraNavHost ya aplica las barras del sistema (antes quedaban dobles).
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp)) {
                BackButton(onClick = onNavigateBack)
            }

            when (state) {
                CardDetailUiState.Loading -> LoadingState()
                is CardDetailUiState.Error -> ErrorState(state.message, onRetry = { viewModel.load(fallbackError) })
                is CardDetailUiState.Success -> CardDetailContent(
                    state = state,
                    onRecordPurchase = { showPurchaseSheet = true },
                    onPayCard = { showPaymentSheet = true },
                    onNewInstallmentPlan = { showInstallmentPlanSheet = true },
                    installmentPlansState = installmentPlansViewModel.uiState,
                    payingInstallmentId = installmentPlansViewModel.payingInstallmentId,
                    payError = installmentPlansViewModel.payError,
                    onRetryInstallmentPlans = { installmentPlansViewModel.load(installmentsFallbackError) },
                    onPayInstallment = { planId, installmentId ->
                        installmentPlansViewModel.payInstallment(planId, installmentId, installmentsFallbackError)
                    },
                    onEditPlan = { plan -> editingPlan = plan },
                    editablePurchaseIds = state.transactions
                        .filter { it.type == TransactionType.CREDIT_CARD_PURCHASE && it.id !in planTransactionIds }
                        .map { it.id }
                        .toSet(),
                    onEditPurchase = { transaction -> editingPurchase = transaction },
                    scheduledChargesState = scheduledChargesViewModel.uiState,
                    busyScheduledChargeId = scheduledChargesViewModel.busyChargeId,
                    scheduledActionError = scheduledChargesViewModel.actionError,
                    onRetryScheduledCharges = { cardAccountId?.let { scheduledChargesViewModel.load(it, scheduledFallbackError) } },
                    onNewScheduledCharge = { creatingScheduledCharge = true },
                    onPauseScheduledCharge = { charge ->
                        scheduledChargesViewModel.pause(charge.id, scheduledActionFallbackError, scheduledFallbackError)
                    },
                    onResumeScheduledCharge = { charge ->
                        scheduledChargesViewModel.resume(charge.id, scheduledActionFallbackError, scheduledFallbackError) {
                            viewModel.refresh(fallbackError)
                        }
                    },
                    onEditScheduledCharge = { charge -> editingScheduledCharge = charge },
                    onCancelScheduledCharge = { charge -> cancellingScheduledCharge = charge },
                )
            }
        }

        if (showInstallmentPlanSheet && state is CardDetailUiState.Success) {
            CreateInstallmentPlanSheet(
                cardId = cardId,
                installmentRepository = installmentRepository,
                categoryRepository = categoryRepository,
                categories = state.categories,
                onDismiss = { showInstallmentPlanSheet = false },
                onSaved = {
                    showInstallmentPlanSheet = false
                    viewModel.refresh(fallbackError)
                    installmentPlansViewModel.refresh(installmentsFallbackError)
                },
            )
        }

        if (showPurchaseSheet && state is CardDetailUiState.Success) {
            CreditCardPurchaseSheet(
                cardId = cardId,
                creditCardRepository = creditCardRepository,
                categoryRepository = categoryRepository,
                categories = state.categories,
                onDismiss = { showPurchaseSheet = false },
                onSaved = {
                    showPurchaseSheet = false
                    viewModel.refresh(fallbackError)
                },
            )
        }

        if (showPaymentSheet && state is CardDetailUiState.Success) {
            CreditCardPaymentSheet(
                cardId = cardId,
                creditCardRepository = creditCardRepository,
                // No se puede pagar una tarjeta con otra tarjeta, ni con una cuenta de retiro
                // (AFORE/PPR) — regla de negocio en nexora-api (TransactionService.recordCreditCardPayment).
                accounts = state.accounts.filter {
                    it.status == AccountStatus.ACTIVE &&
                        it.type != AccountType.CREDIT_CARD &&
                        it.type != AccountType.AFORE &&
                        it.type != AccountType.PPR
                },
                onDismiss = { showPaymentSheet = false },
                onSaved = {
                    showPaymentSheet = false
                    viewModel.refresh(fallbackError)
                    // Un pago puede marcar cuotas MSI/MCI del mes corriente como pagadas (nexora-api).
                    installmentPlansViewModel.refresh(installmentsFallbackError)
                },
            )
        }

        val purchaseToEdit = editingPurchase
        if (purchaseToEdit != null && state is CardDetailUiState.Success) {
            EditCreditCardPurchaseSheet(
                cardId = cardId,
                purchase = purchaseToEdit,
                creditCardRepository = creditCardRepository,
                categoryRepository = categoryRepository,
                categories = state.categories,
                onDismiss = { editingPurchase = null },
                onSaved = {
                    editingPurchase = null
                    viewModel.refresh(fallbackError)
                },
            )
        }

        val scheduledState = scheduledChargesViewModel.uiState
        if (scheduledState is ScheduledChargesUiState.Success && state is CardDetailUiState.Success) {
            if (creatingScheduledCharge) {
                ScheduledChargeFormSheet(
                    existing = null,
                    initialAccountId = state.card.accountId,
                    accounts = scheduledState.accounts,
                    categories = scheduledState.categories,
                    scheduledChargeRepository = scheduledChargeRepository,
                    categoryRepository = categoryRepository,
                    onDismiss = { creatingScheduledCharge = false },
                    onSaved = {
                        creatingScheduledCharge = false
                        refreshAfterScheduledChange()
                    },
                )
            }
            editingScheduledCharge?.let { charge ->
                ScheduledChargeFormSheet(
                    existing = charge,
                    initialAccountId = null,
                    accounts = scheduledState.accounts,
                    categories = scheduledState.categories,
                    scheduledChargeRepository = scheduledChargeRepository,
                    categoryRepository = categoryRepository,
                    onDismiss = { editingScheduledCharge = null },
                    onSaved = {
                        editingScheduledCharge = null
                        refreshAfterScheduledChange()
                    },
                )
            }
        }

        cancellingScheduledCharge?.let { charge ->
            CancelScheduledChargeDialog(
                charge = charge,
                onConfirm = {
                    cancellingScheduledCharge = null
                    scheduledChargesViewModel.cancel(charge.id, scheduledActionFallbackError, scheduledFallbackError)
                },
                onDismiss = { cancellingScheduledCharge = null },
            )
        }

        val planToEdit = editingPlan
        if (planToEdit != null && state is CardDetailUiState.Success) {
            EditInstallmentPlanSheet(
                plan = planToEdit,
                installmentRepository = installmentRepository,
                categoryRepository = categoryRepository,
                categories = state.categories,
                onDismiss = { editingPlan = null },
                onSaved = {
                    editingPlan = null
                    viewModel.refresh(fallbackError)
                    installmentPlansViewModel.refresh(installmentsFallbackError)
                },
            )
        }
    }
}

@Composable
private fun CardDetailContent(
    state: CardDetailUiState.Success,
    onRecordPurchase: () -> Unit,
    onPayCard: () -> Unit,
    onNewInstallmentPlan: () -> Unit,
    installmentPlansState: InstallmentPlansUiState,
    payingInstallmentId: String?,
    payError: String?,
    onRetryInstallmentPlans: () -> Unit,
    onPayInstallment: (planId: String, installmentId: String) -> Unit,
    onEditPlan: (InstallmentPlan) -> Unit,
    editablePurchaseIds: Set<String>,
    onEditPurchase: (Transaction) -> Unit,
    scheduledChargesState: ScheduledChargesUiState,
    busyScheduledChargeId: String?,
    scheduledActionError: String?,
    onRetryScheduledCharges: () -> Unit,
    onNewScheduledCharge: () -> Unit,
    onPauseScheduledCharge: (ScheduledCharge) -> Unit,
    onResumeScheduledCharge: (ScheduledCharge) -> Unit,
    onEditScheduledCharge: (ScheduledCharge) -> Unit,
    onCancelScheduledCharge: (ScheduledCharge) -> Unit,
) {
    val card = state.card
    val usage = progressOf(card.currentDebt, card.creditLimit)
    val categoryNameById = remember(state.categories) { state.categories.associate { it.id to it.name } }

    LazyColumn(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 32.dp)) {
        item {
            CreditCardVisual(
                name = card.name,
                subtitle = "${card.bank} · •••• ${card.last4}",
                gradient = cardGradientFor(card.id),
                available = formatAmount(card.availableCredit),
                usedOfLimit = "${formatAmount(card.currentDebt)} / ${formatAmount(card.creditLimit)}",
                usage = usage,
                showChip = true,
            )
        }

        // Pago: fecha límite, corte y monto, con las acciones en píldora (las mismas tres de antes).
        item {
            AppCard(Modifier.fillMaxWidth().padding(top = 14.dp)) {
                Row(verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.cards_next_payment), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(formatDateShort(card.nextPaymentDueDate), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 2.dp))
                        Text(
                            stringResource(R.string.cards_next_closing, formatDateShort(card.nextClosingDate)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(stringResource(R.string.cards_debt), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(formatAmount(card.currentDebt), style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(top = 2.dp))
                    }
                }
                PillButton(
                    text = stringResource(R.string.cards_detail_pay_card),
                    onClick = onPayCard,
                    icon = Icons.Outlined.Payments,
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                )
                Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PillButton(
                        text = stringResource(R.string.cards_detail_record_purchase),
                        onClick = onRecordPurchase,
                        variant = PillVariant.TONAL,
                        icon = Icons.Outlined.AddShoppingCart,
                        modifier = Modifier.weight(1f),
                    )
                    PillButton(
                        text = stringResource(R.string.installments_new_plan),
                        onClick = onNewInstallmentPlan,
                        variant = PillVariant.TONAL,
                        icon = Icons.Outlined.EventRepeat,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Crédito usado / disponible con la barra del sistema (verde, ámbar desde 80 %, rojo si se pasa).
        item {
            AppCard(Modifier.fillMaxWidth().padding(top = 14.dp)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.cards_credit_used), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(formatAmount(card.currentDebt), style = MaterialTheme.typography.titleLarge)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(stringResource(R.string.cards_available), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(formatAmount(card.availableCredit), style = MaterialTheme.typography.titleLarge, color = NexoraExtendedTheme.colors.income)
                    }
                }
                ProgressBar(usage, modifier = Modifier.padding(vertical = 12.dp))
                Text(
                    stringResource(R.string.cards_used_of_limit, usage.percent, formatAmount(card.creditLimit)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item {
            SectionTitle(stringResource(R.string.installments_heading), Modifier.padding(top = 18.dp))
            InstallmentPlansSection(
                state = installmentPlansState,
                payingInstallmentId = payingInstallmentId,
                payError = payError,
                onRetry = onRetryInstallmentPlans,
                onPayInstallment = onPayInstallment,
                onEditPlan = onEditPlan,
            )

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SectionTitle(stringResource(R.string.scheduled_charges_title), Modifier.weight(1f))
                if (scheduledChargesState is ScheduledChargesUiState.Success) {
                    TextButton(onClick = onNewScheduledCharge) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.height(18.dp))
                        Text(stringResource(R.string.scheduled_charges_new_short), modifier = Modifier.padding(start = 4.dp))
                    }
                }
            }
            ScheduledChargesSectionContent(
                state = scheduledChargesState,
                busyChargeId = busyScheduledChargeId,
                actionError = scheduledActionError,
                onRetry = onRetryScheduledCharges,
                onPause = onPauseScheduledCharge,
                onResume = onResumeScheduledCharge,
                onEdit = onEditScheduledCharge,
                onCancel = onCancelScheduledCharge,
            )

            SectionTitle(stringResource(R.string.cards_detail_movements), Modifier.padding(top = 18.dp))
            if (state.transactions.isEmpty()) {
                AppCard(Modifier.fillMaxWidth()) {
                    EmptyState(icon = Icons.AutoMirrored.Outlined.ReceiptLong, title = stringResource(R.string.cards_detail_empty))
                }
            } else {
                MovementCard(state.transactions) { transaction ->
                    CardMovementRow(
                        transaction = transaction,
                        categoryNameById = categoryNameById,
                        onEditClick = if (transaction.id in editablePurchaseIds) ({ onEditPurchase(transaction) }) else null,
                    )
                }
            }
        }
    }
}

/**
 * Compra o pago de la tarjeta con el lenguaje del rediseño. Título: comercio (o
 * "Compra"/"Pago"); subtítulo: fecha · categoría. Si la compra se puede editar
 * (no es de un plan MSI/MCI), tocar la fila abre un menú con "Editar", como en Movimientos.
 */
@Composable
private fun CardMovementRow(transaction: Transaction, categoryNameById: Map<String, String>, onEditClick: (() -> Unit)?) {
    val typeLabel = when (transaction.type) {
        TransactionType.CREDIT_CARD_PAYMENT -> stringResource(R.string.cards_type_payment)
        else -> stringResource(R.string.cards_type_purchase)
    }
    var menuOpen by remember { mutableStateOf(false) }
    Box {
        MovementRow(
            icon = movementIconFor(transaction.type).vector(),
            hue = categoryHueFor(hueKeyFor(transaction)),
            title = transaction.merchant ?: typeLabel,
            subtitle = movementSubtitle(
                date = formatDateShort(transaction.date),
                time = null,
                method = transaction.categoryId?.let { categoryNameById[it] },
            ),
            amount = signedAmount(transaction.balanceEffect),
            amountColor = if (transaction.balanceEffect > 0) NexoraExtendedTheme.colors.income else MaterialTheme.colorScheme.onSurface,
            badge = transaction.scheduledChargeId?.let { stringResource(R.string.scheduled_charges_badge) },
            onClick = if (onEditClick != null) ({ menuOpen = true }) else null,
        )
        if (onEditClick != null) {
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.action_edit)) },
                    leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                    onClick = { menuOpen = false; onEditClick() },
                )
            }
        }
    }
}

@NexoraPreviews
@Composable
private fun CardDetailContentPreview() = PreviewSurface {
    val card = CreditCard(
        id = "card-bbva", accountId = "acc-1", name = "BBVA Azul", bank = "BBVA", last4 = "1234", currency = "MXN",
        creditLimit = 25_000.0, currentDebt = 7_320.0, availableCredit = 17_680.0, closingDay = 21, paymentDueDay = 11,
        nextClosingDate = "2026-12-21", nextPaymentDueDate = "2026-12-11", status = CreditCardStatus.ACTIVE,
    )
    val transactions = listOf(
        Transaction("t1", "acc-1", TransactionType.CREDIT_CARD_PURCHASE, 450.0, -450.0, "2026-12-08", merchant = "Superama"),
        Transaction("t2", "acc-1", TransactionType.CREDIT_CARD_PAYMENT, 2_000.0, 2_000.0, "2026-12-05"),
    )
    CardDetailContent(
        state = CardDetailUiState.Success(card, transactions, emptyList(), emptyList()),
        onRecordPurchase = {}, onPayCard = {}, onNewInstallmentPlan = {},
        installmentPlansState = InstallmentPlansUiState.Success(emptyList()),
        payingInstallmentId = null, payError = null, onRetryInstallmentPlans = {}, onPayInstallment = { _, _ -> },
        onEditPlan = {}, editablePurchaseIds = setOf("t1"), onEditPurchase = {},
        scheduledChargesState = ScheduledChargesUiState.Loading, busyScheduledChargeId = null, scheduledActionError = null,
        onRetryScheduledCharges = {}, onNewScheduledCharge = {}, onPauseScheduledCharge = {}, onResumeScheduledCharge = {},
        onEditScheduledCharge = {}, onCancelScheduledCharge = {},
    )
}
