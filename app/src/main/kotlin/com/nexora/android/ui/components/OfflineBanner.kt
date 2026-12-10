package com.nexora.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nexora.android.R
import com.nexora.android.data.offline.ConnectivityObserver
import com.nexora.android.data.offline.PendingOperationDao
import com.nexora.android.ui.theme.NexoraExtendedTheme
import com.nexora.android.ui.theme.NexoraShape
import kotlinx.coroutines.launch

/**
 * Estado de sincronización de A8, visible en toda la app autenticada (ver
 * NexoraNavHost): sin conexión, o con operaciones encoladas que no se
 * pudieron aplicar. Nada que mostrar cuando no hay nada pendiente y hay
 * conexión — no compite por atención el resto del tiempo.
 */
@Composable
fun OfflineBanner(connectivityObserver: ConnectivityObserver, pendingOperationDao: PendingOperationDao) {
    val isOnline by connectivityObserver.isOnline.collectAsStateWithLifecycle()
    val pending by pendingOperationDao.observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
    val scope = rememberCoroutineScope()
    val banner = syncBanner(isOnline, pending.map { it.status }) ?: return
    SyncBannerContent(banner, onDiscardFailed = { scope.launch { pendingOperationDao.deleteFailed() } })
}

/**
 * Píldora bajo la barra de estado: ícono y mensaje en gris (sin conexión), violeta tenue
 * (pendientes) o rojo tenue (fallidas, con "Descartar"). Mismos textos que antes.
 */
@Composable
private fun SyncBannerContent(banner: SyncBanner, onDiscardFailed: () -> Unit) {
    val extended = NexoraExtendedTheme.colors
    val (icon: ImageVector, message: String) = when (banner) {
        SyncBanner.Offline -> Icons.Outlined.CloudOff to stringResource(R.string.sync_offline_banner)
        is SyncBanner.Failed -> Icons.Outlined.ErrorOutline to stringResource(R.string.sync_failed_banner, banner.count)
        is SyncBanner.Pending -> Icons.Outlined.CloudSync to stringResource(R.string.sync_pending_banner, banner.count)
    }
    val (background: Color, content: Color) = when (banner) {
        SyncBanner.Offline -> extended.surfaceMuted to MaterialTheme.colorScheme.onSurfaceVariant
        is SyncBanner.Failed -> extended.expense.copy(alpha = 0.12f) to extended.expense
        is SyncBanner.Pending -> extended.primarySoft to extended.onPrimarySoft
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp)
            .background(background, NexoraShape.pill)
            .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(18.dp))
        Text(message, style = MaterialTheme.typography.labelLarge, color = content, modifier = Modifier.weight(1f).padding(vertical = 6.dp))
        if (banner is SyncBanner.Failed) {
            TextButton(onClick = onDiscardFailed) {
                Text(stringResource(R.string.sync_discard_failed), color = content)
            }
        }
    }
}

@NexoraPreviews
@Composable
private fun SyncBannerPreview() = PreviewSurface {
    Column {
        SyncBannerContent(SyncBanner.Offline, onDiscardFailed = {})
        SyncBannerContent(SyncBanner.Pending(2), onDiscardFailed = {})
        SyncBannerContent(SyncBanner.Failed(1), onDiscardFailed = {})
    }
}
