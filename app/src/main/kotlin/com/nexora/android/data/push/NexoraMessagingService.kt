package com.nexora.android.data.push

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.nexora.android.MainActivity
import com.nexora.android.NexoraApplication
import com.nexora.android.R

private const val CHANNEL_ID = "avisos"

/** Recibe los push de nexora-api (B17): mensajes de solo datos, la notificación se arma aquí. */
class NexoraMessagingService : FirebaseMessagingService() {

    private val container get() = (application as NexoraApplication).container

    override fun onNewToken(token: String) = container.onPushTokenChanged()

    override fun onMessageReceived(message: RemoteMessage) {
        // La sesión pudo cerrarse sin avisar al backend (sin red, refresh token vencido).
        if (container.tokenStore.getTokensBlocking() == null) return
        val content = PushContent.from(message.data) ?: return
        showNotification(content)
    }

    private fun showNotification(content: PushContent) {
        if (!canPostNotifications(this)) return
        val manager = NotificationManagerCompat.from(this)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, getString(R.string.push_channel_name), NotificationManager.IMPORTANCE_DEFAULT),
        )

        val openNotifications = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java)
                .putExtra(MainActivity.EXTRA_OPEN_NOTIFICATIONS, true)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        // Con la pantalla bloqueada no se ven montos ni nombres, igual que FLAG_SECURE en la app.
        val lockScreenVersion = baseBuilder(getString(R.string.push_lock_screen_title)).build()
        val notification = baseBuilder(content.title)
            .setContentText(content.message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(content.message))
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(lockScreenVersion)
            .setContentIntent(openNotifications)
            .setAutoCancel(true)
            .build()
        try {
            // El id del aviso como tag: si el mismo llega dos veces, se reemplaza en vez de duplicarse.
            manager.notify(content.notificationId, 0, notification)
        } catch (_: SecurityException) {
            // El permiso se revocó entre la comprobación y el aviso.
        }
    }

    private fun baseBuilder(title: String) = NotificationCompat.Builder(this, CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_notification)
        .setContentTitle(title)
}

data class PushContent(val notificationId: String, val title: String, val message: String) {
    companion object {
        /** null si falta algo: mejor no mostrar nada que una notificación vacía. */
        fun from(data: Map<String, String>): PushContent? {
            return PushContent(
                notificationId = data["notificationId"] ?: return null,
                title = data["title"] ?: return null,
                message = data["message"] ?: return null,
            )
        }
    }
}

/** Desde Android 13 hace falta permiso explícito; antes basta con que no estén apagadas en el sistema. */
fun canPostNotifications(context: Context): Boolean =
    NotificationManagerCompat.from(context).areNotificationsEnabled() &&
        (
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            )
