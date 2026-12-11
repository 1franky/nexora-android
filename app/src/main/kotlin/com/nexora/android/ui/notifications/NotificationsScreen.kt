package com.nexora.android.ui.notifications

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.nexora.android.R
import com.nexora.android.data.notification.Notification
import com.nexora.android.data.notification.NotificationRepository
import com.nexora.android.data.notification.NotificationStatus
import com.nexora.android.data.notification.NotificationType
import com.nexora.android.ui.common.formatDateShort
import com.nexora.android.ui.components.AppCard
import com.nexora.android.ui.components.EmptyState
import com.nexora.android.ui.components.NexoraPreviews
import com.nexora.android.ui.components.PageHeader
import com.nexora.android.ui.components.PillBadge
import com.nexora.android.ui.components.PillButton
import com.nexora.android.ui.components.PillVariant
import com.nexora.android.ui.components.PreviewSurface
import com.nexora.android.ui.dashboard.ErrorState
import com.nexora.android.ui.dashboard.LoadingState
import com.nexora.android.ui.theme.NexoraExtendedTheme
import com.nexora.android.ui.theme.NexoraShape

@Composable
fun NotificationsScreen(
    notificationRepository: NotificationRepository,
    /** A15: tocar un aviso de cargo programado lleva a la pantalla de cargos (p. ej. para reanudar uno pausado). */
    onOpenScheduledCharges: () -> Unit = {},
    /** A17: un recordatorio de aportación lleva a la lista de metas (relatedEntityId es el periodo). */
    onOpenSavingsGoals: () -> Unit = {},
    /** A17: «meta cumplida» trae el id de la meta y abre su detalle. */
    onOpenSavingsGoal: (goalId: String) -> Unit = {},
) {
    val viewModel: NotificationsViewModel = viewModel(
        factory = viewModelFactory { initializer { NotificationsViewModel(notificationRepository) } },
    )
    val fallbackError = stringResource(R.string.notifications_load_error)
    LaunchedEffect(Unit) { viewModel.load(fallbackError) }

    val state = viewModel.uiState

    Column(Modifier.fillMaxSize()) {
        val unread = (state as? NotificationsUiState.Success)?.let { unreadCount(it.notifications) } ?: 0
        PageHeader(
            title = stringResource(R.string.notifications_title),
            overline = if (unread > 0) pluralStringResource(R.plurals.notifications_unread_count, unread, unread) else null,
        )
        // Debajo de la cabecera y no como acción: junto al título lo partía en dos líneas.
        if (unread > 0) {
            PillButton(
                text = stringResource(R.string.notifications_mark_all_read),
                onClick = { viewModel.markAllAsRead(fallbackError) },
                variant = PillVariant.TONAL,
                icon = Icons.Outlined.DoneAll,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 12.dp),
            )
        }

        when (state) {
            NotificationsUiState.Loading -> LoadingState()
            is NotificationsUiState.Error -> ErrorState(state.message, onRetry = { viewModel.load(fallbackError) })
            is NotificationsUiState.Success -> LazyColumn(
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (state.notifications.isEmpty()) {
                    item {
                        AppCard(Modifier.fillMaxWidth()) {
                            EmptyState(icon = Icons.Outlined.Notifications, title = stringResource(R.string.notifications_empty))
                        }
                    }
                }
                items(state.notifications, key = { it.id }) { notification ->
                    NotificationRow(
                        notification = notification,
                        onClick = {
                            if (notification.status == NotificationStatus.UNREAD) {
                                viewModel.markAsRead(notification.id, fallbackError)
                            }
                            if (opensScheduledCharges(notification.type)) onOpenScheduledCharges()
                            if (opensSavingsGoals(notification.type)) {
                                savingsGoalIdToOpen(notification)?.let(onOpenSavingsGoal) ?: onOpenSavingsGoals()
                            }
                        },
                    )
                }
            }
        }
    }
}

private fun iconFor(type: NotificationType): ImageVector = when (type) {
    NotificationType.INSTALLMENT_DUE -> Icons.Outlined.CalendarMonth
    NotificationType.PAYMENT_DUE, NotificationType.PAYMENT_DUE_SOON, NotificationType.PAYMENT_OVERDUE -> Icons.Outlined.CreditCard
    NotificationType.BUDGET_EXCEEDED, NotificationType.UNUSUAL_EXPENSE, NotificationType.UNKNOWN -> Icons.Outlined.Notifications
    NotificationType.SAT_SYNC_COMPLETED, NotificationType.SAT_SYNC_FAILED -> Icons.Outlined.Description
    NotificationType.SCHEDULED_CHARGE_POSTED -> Icons.Outlined.EventRepeat
    NotificationType.SCHEDULED_CHARGE_FAILED -> Icons.Outlined.EventBusy
    NotificationType.SAVINGS_CONTRIBUTION_DUE_SOON, NotificationType.SAVINGS_CONTRIBUTION_DUE -> Icons.Outlined.Savings
    NotificationType.SAVINGS_GOAL_COMPLETED -> Icons.Outlined.EmojiEvents
}

/** Descripción accesible del ícono — el título/mensaje ya vienen redactados del backend. */
@Composable
private fun iconDescriptionFor(type: NotificationType): String? = when (type) {
    NotificationType.SCHEDULED_CHARGE_POSTED -> stringResource(R.string.notifications_type_scheduled_charge_posted)
    NotificationType.SCHEDULED_CHARGE_FAILED -> stringResource(R.string.notifications_type_scheduled_charge_failed)
    NotificationType.SAVINGS_CONTRIBUTION_DUE_SOON -> stringResource(R.string.notifications_type_savings_due_soon)
    NotificationType.SAVINGS_CONTRIBUTION_DUE -> stringResource(R.string.notifications_type_savings_due)
    NotificationType.SAVINGS_GOAL_COMPLETED -> stringResource(R.string.notifications_type_savings_completed)
    else -> null
}

/**
 * Aviso en una AppCard: ícono en cuadro (violeta tenue si está sin leer, rojo si un cargo
 * programado se pausó por error, gris si ya se leyó), título con la insignia "No leída",
 * mensaje y fecha. Sin leer lleva además un borde violeta suave.
 */
@Composable
private fun NotificationRow(notification: Notification, onClick: () -> Unit) {
    val unread = notification.status == NotificationStatus.UNREAD
    val failed = notification.type == NotificationType.SCHEDULED_CHARGE_FAILED
    val extended = NexoraExtendedTheme.colors
    val contentColor = if (unread) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
    val (tileBackground, tileTint) = when {
        failed && unread -> extended.expense.copy(alpha = 0.12f) to extended.expense
        unread -> extended.primarySoft to extended.onPrimarySoft
        else -> extended.surfaceMuted to MaterialTheme.colorScheme.onSurfaceVariant
    }

    AppCard(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (unread) Modifier.border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f), NexoraShape.card) else Modifier),
        onClick = if (isActionable(notification)) onClick else null,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(44.dp).background(tileBackground, NexoraShape.iconTile), contentAlignment = Alignment.Center) {
                Icon(
                    iconFor(notification.type),
                    contentDescription = iconDescriptionFor(notification.type),
                    tint = tileTint,
                    modifier = Modifier.size(22.dp),
                )
            }
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        notification.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = contentColor,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (unread) PillBadge(stringResource(R.string.notifications_unread))
                }
                Text(
                    notification.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
                Text(
                    formatDateShort(notification.createdAt.take(10)),
                    style = MaterialTheme.typography.labelMedium,
                    color = extended.textTertiary,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }
    }
}

@NexoraPreviews
@Composable
private fun NotificationRowPreview() = PreviewSurface {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        NotificationRow(
            Notification("n1", NotificationType.PAYMENT_DUE_SOON, "Tu pago de Nu vence pronto", "Paga $3,450 antes del 28 dic.", status = NotificationStatus.UNREAD, createdAt = "2026-12-10T09:00:00Z"),
            onClick = {},
        )
        NotificationRow(
            Notification("n2", NotificationType.SCHEDULED_CHARGE_FAILED, "Netflix se pausó", "La categoría se archivó.", status = NotificationStatus.UNREAD, createdAt = "2026-12-09T09:00:00Z"),
            onClick = {},
        )
        NotificationRow(
            Notification("n4", NotificationType.SAVINGS_CONTRIBUTION_DUE_SOON, "Aportación a «Viaje» en 3 días", "Te toca aportar $1,000 el 15 ene.", status = NotificationStatus.UNREAD, createdAt = "2026-12-12T08:00:00Z"),
            onClick = {},
        )
        NotificationRow(
            Notification("n3", NotificationType.SAT_SYNC_COMPLETED, "Facturas al día", "Se descargaron 12 facturas.", status = NotificationStatus.READ, createdAt = "2026-12-01T09:00:00Z"),
            onClick = {},
        )
    }
}
