package com.nexora.android.ui.accounts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.nexora.android.R
import com.nexora.android.data.account.Account
import com.nexora.android.data.account.AccountRepository
import com.nexora.android.data.account.AccountStatus
import com.nexora.android.data.account.AccountType
import com.nexora.android.ui.common.formatAmount
import com.nexora.android.ui.components.AppCard
import com.nexora.android.ui.components.CategoryIconTile
import com.nexora.android.ui.components.EmptyState
import com.nexora.android.ui.components.Fab
import com.nexora.android.ui.components.NexoraPreviews
import com.nexora.android.ui.components.PageHeader
import com.nexora.android.ui.components.PillBadge
import com.nexora.android.ui.components.PreviewSurface
import com.nexora.android.ui.dashboard.BackButton
import com.nexora.android.ui.dashboard.ErrorState
import com.nexora.android.ui.dashboard.LoadingState
import com.nexora.android.ui.theme.categoryHueFor

/** Aire al final para que el FAB (56 dp + 16 dp de margen) no tape la última cuenta. */
private val FabClearance = 104.dp

@Composable
fun AccountsScreen(
    accountRepository: AccountRepository,
    onNavigateBack: () -> Unit,
    /** Si no es null, solo se listan cuentas de este tipo — usado por el acceso "Disponible" del dashboard (solo débito). */
    filterType: AccountType? = null,
    /** A15: cargos programados de una cuenta (pantalla filtrada, alta con la cuenta preseleccionada). */
    onNavigateToScheduledCharges: (accountId: String) -> Unit = {},
) {
    val viewModel: AccountsViewModel = viewModel(
        factory = viewModelFactory { initializer { AccountsViewModel(accountRepository) } },
    )
    val fallbackError = stringResource(R.string.accounts_load_error)
    LaunchedEffect(Unit) { viewModel.load(fallbackError) }

    var showNewAccountSheet by remember { mutableStateOf(false) }
    var editingAccount by remember { mutableStateOf<Account?>(null) }
    var search by remember { mutableStateOf("") }
    val state = viewModel.uiState

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (state is AccountsUiState.Success) {
                Fab(onClick = { showNewAccountSheet = true }, contentDescription = stringResource(R.string.accounts_new))
            }
        },
    ) { innerPadding ->
        Box(Modifier.fillMaxSize().padding(innerPadding)) {
            Column(Modifier.fillMaxSize()) {
                PageHeader(
                    title = if (filterType != null) accountTypeLabel(filterType) else stringResource(R.string.accounts_title),
                    navigation = { BackButton(onClick = onNavigateBack) },
                )
                when (state) {
                    AccountsUiState.Loading -> LoadingState()
                    is AccountsUiState.Error -> ErrorState(state.message, onRetry = { viewModel.load(fallbackError) })
                    is AccountsUiState.Success -> AccountsContent(
                        accounts = state.accounts,
                        filterType = filterType,
                        search = search,
                        onSearchChange = { search = it },
                        onEditClick = { editingAccount = it },
                        onScheduledChargesClick = onNavigateToScheduledCharges,
                    )
                }
            }

            if (showNewAccountSheet && state is AccountsUiState.Success) {
                NewAccountSheet(
                    accountRepository = accountRepository,
                    onDismiss = { showNewAccountSheet = false },
                    onSaved = {
                        showNewAccountSheet = false
                        viewModel.refresh(fallbackError)
                    },
                )
            }

            editingAccount?.let { account ->
                EditAccountSheet(
                    account = account,
                    accountRepository = accountRepository,
                    onDismiss = { editingAccount = null },
                    onSaved = {
                        editingAccount = null
                        viewModel.refresh(fallbackError)
                    },
                )
            }
        }
    }
}

@Composable
private fun AccountsContent(
    accounts: List<Account>,
    filterType: AccountType?,
    search: String,
    onSearchChange: (String) -> Unit,
    onEditClick: (Account) -> Unit,
    onScheduledChargesClick: (accountId: String) -> Unit,
) {
    val typedAccounts = remember(accounts, filterType) { filterAccounts(accounts, filterType, query = "") }
    val filtered = remember(accounts, filterType, search) { filterAccounts(accounts, filterType, search) }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = FabClearance),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (typedAccounts.isEmpty()) {
            item {
                AppCard(Modifier.fillMaxWidth()) {
                    EmptyState(icon = Icons.Outlined.AccountBalance, title = stringResource(R.string.accounts_empty))
                }
            }
            return@LazyColumn
        }
        item {
            OutlinedTextField(
                value = search,
                onValueChange = onSearchChange,
                label = { Text(stringResource(R.string.accounts_search_label)) },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (filtered.isEmpty()) {
            item {
                Text(
                    stringResource(R.string.accounts_search_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 24.dp),
                )
            }
        }
        items(filtered, key = { it.id }) { account ->
            AccountCard(
                account,
                onEditClick = { onEditClick(account) },
                onScheduledChargesClick = if (supportsScheduledCharges(account)) {
                    { onScheduledChargesClick(account.id) }
                } else {
                    null
                },
            )
        }
    }
}

/**
 * Cuenta: ícono del tipo con el color de su id, nombre, "Tipo · moneda" y saldo; abajo,
 * las insignias (archivada, disponible, patrimonio) y las acciones de siempre (cargos
 * programados si el tipo los admite, editar).
 */
@Composable
private fun AccountCard(account: Account, onEditClick: () -> Unit, onScheduledChargesClick: (() -> Unit)?) {
    val archived = account.status == AccountStatus.ARCHIVED
    AppCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            CategoryIconTile(icon = accountTypeIcon(account.type), hue = categoryHueFor(account.id))
            Column(Modifier.weight(1f)) {
                Text(
                    account.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (archived) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "${accountTypeLabel(account.type)} · ${account.currency}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(formatAmount(account.balance), style = MaterialTheme.typography.titleLarge)
        }
        val badges = buildList {
            if (archived) add(stringResource(R.string.accounts_archived))
            if (account.includeInAvailableBalance) add(stringResource(R.string.accounts_included_available_balance))
            if (account.includeInNetWorth) add(stringResource(R.string.accounts_included_net_worth))
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                badges.forEach { PillBadge(it) }
            }
            if (onScheduledChargesClick != null) {
                IconButton(onClick = onScheduledChargesClick) {
                    Icon(Icons.Outlined.EventRepeat, contentDescription = stringResource(R.string.scheduled_charges_title))
                }
            }
            IconButton(onClick = onEditClick) {
                Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.action_edit))
            }
        }
    }
}

private fun accountTypeIcon(type: AccountType): ImageVector = when (type) {
    AccountType.DEBIT -> Icons.Outlined.AccountBalance
    AccountType.SAVINGS -> Icons.Outlined.Savings
    AccountType.CREDIT_CARD -> Icons.Outlined.CreditCard
    AccountType.AFORE, AccountType.PPR -> Icons.Outlined.ShowChart
}

@Composable
fun accountTypeLabel(type: AccountType): String = when (type) {
    AccountType.DEBIT -> stringResource(R.string.accounts_type_debit)
    AccountType.SAVINGS -> stringResource(R.string.accounts_type_savings)
    AccountType.CREDIT_CARD -> stringResource(R.string.accounts_type_credit_card)
    AccountType.AFORE -> stringResource(R.string.accounts_type_afore)
    AccountType.PPR -> stringResource(R.string.accounts_type_ppr)
}

@NexoraPreviews
@Composable
private fun AccountCardPreview() = PreviewSurface {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        AccountCard(
            Account("acc-1", "Nómina BBVA", AccountType.DEBIT, "MXN", 18_450.5, true, true, AccountStatus.ACTIVE),
            onEditClick = {},
            onScheduledChargesClick = {},
        )
        AccountCard(
            Account("acc-2", "AFORE Sura", AccountType.AFORE, "MXN", 120_000.0, false, true, AccountStatus.ARCHIVED),
            onEditClick = {},
            onScheduledChargesClick = null,
        )
    }
}
