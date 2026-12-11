package com.nexora.android.ui.savingsgoals

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.nexora.android.R
import com.nexora.android.data.savingsgoal.SavingsGoalRepository
import com.nexora.android.ui.components.AppCard
import com.nexora.android.ui.components.EmptyState
import com.nexora.android.ui.components.Fab
import com.nexora.android.ui.components.PageHeader
import com.nexora.android.ui.components.PillButton
import com.nexora.android.ui.dashboard.BackButton
import com.nexora.android.ui.dashboard.ErrorState
import com.nexora.android.ui.dashboard.LoadingState

/** Aire al final para que el FAB no tape la última meta. */
private val FabClearance = 104.dp

/**
 * «Metas de ahorro» (A17): todas las metas del usuario. Si no hay ninguna activa,
 * el asistente de nueva meta se abre solo (una vez por visita a la pantalla).
 */
@Composable
fun SavingsGoalsScreen(
    savingsGoalRepository: SavingsGoalRepository,
    onNavigateBack: () -> Unit,
    onNewGoal: () -> Unit,
    onOpenGoal: (goalId: String) -> Unit,
) {
    val viewModel: SavingsGoalsViewModel = viewModel(
        factory = viewModelFactory { initializer { SavingsGoalsViewModel(savingsGoalRepository) } },
    )
    val fallbackError = stringResource(R.string.savings_goals_load_error)
    // Se recarga al volver del asistente o del detalle (la entrada vuelve a componerse).
    LaunchedEffect(Unit) { viewModel.load(fallbackError) }

    val state = viewModel.uiState
    LaunchedEffect(state) {
        if (state is SavingsGoalsUiState.Success && viewModel.consumeAutoOpenWizard()) onNewGoal()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (state is SavingsGoalsUiState.Success) {
                Fab(onClick = onNewGoal, contentDescription = stringResource(R.string.savings_goals_new))
            }
        },
    ) { innerPadding ->
        Box(Modifier.fillMaxSize().padding(innerPadding)) {
            Column(Modifier.fillMaxSize()) {
                PageHeader(
                    title = stringResource(R.string.savings_goals_title),
                    navigation = { BackButton(onClick = onNavigateBack) },
                )
                when (state) {
                    SavingsGoalsUiState.Loading -> LoadingState()
                    is SavingsGoalsUiState.Error -> ErrorState(state.message, onRetry = { viewModel.load(fallbackError) })
                    is SavingsGoalsUiState.Success -> LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = FabClearance),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (state.goals.isEmpty()) {
                            item(key = "empty") {
                                AppCard(Modifier.fillMaxWidth()) {
                                    EmptyState(
                                        icon = Icons.Outlined.Savings,
                                        title = stringResource(R.string.savings_goals_empty_title),
                                        message = stringResource(R.string.savings_goals_empty_message),
                                        action = { PillButton(stringResource(R.string.savings_goals_new), onClick = onNewGoal) },
                                    )
                                }
                            }
                        }
                        items(state.goals, key = { it.id }) { goal ->
                            SavingsGoalCard(goal, onClick = { onOpenGoal(goal.id) })
                        }
                    }
                }
            }
        }
    }
}
