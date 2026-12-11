package com.nexora.android.ui.notifications

import com.nexora.android.data.notification.Notification
import com.nexora.android.data.notification.NotificationStatus
import com.nexora.android.data.notification.NotificationType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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

    @Test
    fun `los avisos de metas de ahorro llevan a Metas aunque ya esten leidos`() {
        assertTrue(opensSavingsGoals(NotificationType.SAVINGS_CONTRIBUTION_DUE_SOON))
        assertTrue(opensSavingsGoals(NotificationType.SAVINGS_CONTRIBUTION_DUE))
        assertTrue(opensSavingsGoals(NotificationType.SAVINGS_GOAL_COMPLETED))
        assertFalse(opensSavingsGoals(NotificationType.PAYMENT_DUE_SOON))
        assertFalse(opensSavingsGoals(NotificationType.SCHEDULED_CHARGE_POSTED))
        assertTrue(isActionable(notification(NotificationType.SAVINGS_GOAL_COMPLETED, NotificationStatus.READ)))
    }

    @Test
    fun `meta cumplida abre su detalle y los recordatorios van a la lista`() {
        val completed = notification(NotificationType.SAVINGS_GOAL_COMPLETED, NotificationStatus.UNREAD).copy(relatedEntityId = "g1")
        val reminder = notification(NotificationType.SAVINGS_CONTRIBUTION_DUE, NotificationStatus.UNREAD).copy(relatedEntityId = "p1")
        assertEquals("g1", savingsGoalIdToOpen(completed))
        assertNull(savingsGoalIdToOpen(reminder))
        assertNull(savingsGoalIdToOpen(notification(NotificationType.SAVINGS_GOAL_COMPLETED, NotificationStatus.READ)))
    }
}
