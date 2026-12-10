package com.nexora.android.ui.notifications

import com.nexora.android.data.notification.Notification
import com.nexora.android.data.notification.NotificationStatus
import com.nexora.android.data.notification.NotificationType

/** Avisos sin leer, para el sobretítulo de la pantalla. */
fun unreadCount(notifications: List<Notification>): Int = notifications.count { it.status == NotificationStatus.UNREAD }

/** A15: los avisos de cargos programados llevan a esa pantalla (p. ej. para reanudar uno pausado). */
fun opensScheduledCharges(type: NotificationType): Boolean =
    type == NotificationType.SCHEDULED_CHARGE_POSTED || type == NotificationType.SCHEDULED_CHARGE_FAILED

/** Tocar un aviso hace algo si está sin leer (se marca como leído) o si lleva a cargos programados. */
fun isActionable(notification: Notification): Boolean =
    notification.status == NotificationStatus.UNREAD || opensScheduledCharges(notification.type)
