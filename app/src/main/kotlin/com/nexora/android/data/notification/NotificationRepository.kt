package com.nexora.android.data.notification

import com.nexora.android.data.common.apiCall

class NotificationRepository(private val notificationApi: NotificationApi) {
    suspend fun list(fallbackError: String): List<Notification> =
        apiCall(fallbackError) { notificationApi.list() }

    suspend fun markAsRead(id: String, fallbackError: String): Notification =
        apiCall(fallbackError) { notificationApi.markAsRead(id) }

    suspend fun markAllAsRead(fallbackError: String) =
        apiCall(fallbackError) { notificationApi.markAllAsRead() }

    suspend fun preferences(fallbackError: String): List<NotificationPreference> =
        apiCall(fallbackError) { notificationApi.preferences().preferences }

    suspend fun updatePreference(preference: NotificationPreference, fallbackError: String) {
        apiCall(fallbackError) { notificationApi.updatePreferences(NotificationPreferences(listOf(preference))) }
    }
}
