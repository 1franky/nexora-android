package com.nexora.android.ui.notifications

import com.nexora.android.data.notification.Notification
import com.nexora.android.data.notification.NotificationStatus
import com.nexora.android.data.notification.NotificationType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationRulesTest {

    private fun notification(type: NotificationType, status: NotificationStatus) =
        Notification(id = "n", type = type, title = "t", message = "m", status = status, createdAt = "2026-12-10T09:00:00Z")

    @Test
    fun `cuenta solo las no leidas`() {
        val list = listOf(
            notification(NotificationType.PAYMENT_DUE, NotificationStatus.UNREAD),
            notification(NotificationType.PAYMENT_DUE, NotificationStatus.READ),
            notification(NotificationType.SAT_SYNC_COMPLETED, NotificationStatus.UNREAD),
        )
        assertEquals(2, unreadCount(list))
        assertEquals(0, unreadCount(emptyList()))
    }

    @Test
    fun `solo los avisos de cargos programados llevan a esa pantalla`() {
        assertTrue(opensScheduledCharges(NotificationType.SCHEDULED_CHARGE_POSTED))
        assertTrue(opensScheduledCharges(NotificationType.SCHEDULED_CHARGE_FAILED))
        assertFalse(opensScheduledCharges(NotificationType.PAYMENT_DUE))
        assertFalse(opensScheduledCharges(NotificationType.SAT_SYNC_FAILED))
    }

    @Test
    fun `se puede tocar si esta sin leer o si lleva a cargos programados`() {
        assertTrue(isActionable(notification(NotificationType.PAYMENT_DUE, NotificationStatus.UNREAD)))
        assertTrue(isActionable(notification(NotificationType.SCHEDULED_CHARGE_POSTED, NotificationStatus.READ)))
        assertFalse(isActionable(notification(NotificationType.PAYMENT_DUE, NotificationStatus.READ)))
    }
}
