package com.nexora.android.data.push

import android.content.Context
import android.util.Log
import androidx.core.app.NotificationManagerCompat
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging
import com.nexora.android.data.notification.NotificationApi
import com.nexora.android.data.notification.PushDeviceRequest
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull

private const val UNREGISTER_TIMEOUT_MILLIS = 3_000L

/** Alta y baja de este teléfono para recibir push (A18). Es best-effort: sin push, los avisos siguen en la app. */
class PushManager(private val context: Context, private val notificationApi: NotificationApi) {

    /** false si la app se compiló sin google-services.json (ver app/build.gradle.kts). */
    val isAvailable: Boolean = FirebaseApp.getApps(context).isNotEmpty()

    /** Se llama en cada arranque con sesión: repetirlo no tiene efecto y recupera un registro perdido. */
    suspend fun register() = bestEffort("registrar") {
        notificationApi.registerDevice(PushDeviceRequest(currentToken()))
    }

    /** Hay que llamarlo antes de borrar la sesión, porque el backend pide el access token. */
    suspend fun unregister() {
        NotificationManagerCompat.from(context).cancelAll()
        // Con tope: cerrar sesión no puede quedarse esperando a la red.
        withTimeoutOrNull(UNREGISTER_TIMEOUT_MILLIS) {
            bestEffort("dar de baja") { notificationApi.unregisterDevice(PushDeviceRequest(currentToken())) }
        }
    }

    private suspend fun bestEffort(action: String, block: suspend () -> Unit) {
        if (!isAvailable) return
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("PushManager", "No se pudo $action el teléfono para push", e)
        }
    }

    private suspend fun currentToken(): String = suspendCancellableCoroutine { continuation ->
        FirebaseMessaging.getInstance().token
            .addOnSuccessListener { continuation.resume(it) }
            .addOnFailureListener { continuation.resumeWithException(it) }
            .addOnCanceledListener { continuation.cancel() }
    }
}
