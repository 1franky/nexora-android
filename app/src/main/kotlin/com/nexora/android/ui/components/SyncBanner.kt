package com.nexora.android.ui.components

import com.nexora.android.data.offline.PendingOperationStatus

/** Qué dice el banner de sincronización (A8). */
sealed interface SyncBanner {
    data object Offline : SyncBanner
    data class Failed(val count: Int) : SyncBanner
    data class Pending(val count: Int) : SyncBanner
}

/**
 * Sin conexión manda; con conexión, las operaciones fallidas antes que las
 * pendientes; sin nada en cola no hay banner. [statuses] son los `status` de la
 * cola offline (PendingOperationStatus por nombre, como los guarda Room).
 */
fun syncBanner(isOnline: Boolean, statuses: List<String>): SyncBanner? {
    val failed = statuses.count { it == PendingOperationStatus.FAILED.name }
    return when {
        !isOnline -> SyncBanner.Offline
        failed > 0 -> SyncBanner.Failed(failed)
        // Sin fallidas, todo lo que queda en la cola está pendiente.
        statuses.isNotEmpty() -> SyncBanner.Pending(statuses.size)
        else -> null
    }
}
