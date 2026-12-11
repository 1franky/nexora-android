package com.nexora.android.ui.notifications

import com.nexora.android.data.notification.Notification
import com.nexora.android.data.notification.NotificationStatus
import com.nexora.android.data.notification.NotificationType

/** Avisos sin leer, para el sobretítulo de la pantalla. */
fun unreadCount(notifications: List<Notification>): Int = notifications.count { it.status == NotificationStatus.UNREAD }

/** A15: los avisos de cargos programados llevan a esa pantalla (p. ej. para reanudar uno pausado). */
fun opensScheduledCharges(type: NotificationType): Boolean =
    type == NotificationType.SCHEDULED_CHARGE_POSTED || type == NotificationType.SCHEDULED_CHARGE_FAILED

/** A17: los recordatorios de aportación y la meta cumplida llevan a Metas de ahorro. */
fun opensSavingsGoals(type: NotificationType): Boolean =
    type == NotificationType.SAVINGS_CONTRIBUTION_DUE_SOON ||
        type == NotificationType.SAVINGS_CONTRIBUTION_DUE ||
        type == NotificationType.SAVINGS_GOAL_COMPLETED

/**
 * A dónde lleva un aviso de metas: la meta cumplida trae el id de la meta y abre su detalle;
 * los recordatorios traen el id del periodo (no de la meta), así que van a la lista.
 */
fun savingsGoalIdToOpen(notification: Notification): String? =
    notification.relatedEntityId.takeIf { notification.type == NotificationType.SAVINGS_GOAL_COMPLETED }

/** Tocar un aviso hace algo si está sin leer (se marca como leído) o si lleva a otra pantalla. */
fun isActionable(notification: Notification): Boolean =
    notification.status == NotificationStatus.UNREAD ||
        opensScheduledCharges(notification.type) ||
        opensSavingsGoals(notification.type)
