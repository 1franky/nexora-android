package com.nexora.android.data.notification

import kotlinx.serialization.Serializable

/** Espejo de NotificationPreferencesResponse (nexora-api, B17). */
@Serializable
data class NotificationPreferences(val preferences: List<NotificationPreference>)

/**
 * Canales activos de una categoría. [category] es texto y no un enum: una categoría nueva del
 * backend no debe tumbar la pantalla (mismo motivo que [NotificationType.UNKNOWN]).
 */
@Serializable
data class NotificationPreference(val category: String, val pushEnabled: Boolean, val emailEnabled: Boolean)

@Serializable
data class PushDeviceRequest(val token: String)

fun List<NotificationPreference>.replacing(changed: NotificationPreference): List<NotificationPreference> =
    map { if (it.category == changed.category) changed else it }
