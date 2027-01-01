package com.nexora.android.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.nexora.android.R
import com.nexora.android.data.lock.AppLockManager
import com.nexora.android.data.lock.canAuthenticateWithLock
import com.nexora.android.data.lock.launchBiometricPrompt
import com.nexora.android.ui.components.AppCard
import com.nexora.android.ui.components.IconTile
import com.nexora.android.ui.components.NexoraPreviews
import com.nexora.android.ui.components.PageHeader
import com.nexora.android.ui.components.PreviewSurface
import com.nexora.android.ui.dashboard.BackButton
import com.nexora.android.ui.theme.NexoraExtendedTheme

/**
 * Ajustes (A10, plan.md sección 13): pantalla nueva y mínima — por ahora solo
 * el toggle de bloqueo con huella, no una sección de Ajustes completa (fuera
 * de alcance de esta fase).
 */
@Composable
fun SettingsScreen(
    appLockManager: AppLockManager,
    onNavigateBack: () -> Unit,
    onNavigateToSat: () -> Unit,
    onNavigateToNotificationSettings: () -> Unit,
) {
    val context = LocalContext.current
    val viewModel: SettingsViewModel = viewModel(
        factory = viewModelFactory { initializer { SettingsViewModel(appLockManager) } },
    )
    // No cambia mientras la Activity vive: no hace falta re-evaluarlo en cada recomposición.
    val biometricAvailable = remember { canAuthenticateWithLock(context) }

    // A12: entrar a "Conexión SAT" exige un BiometricPrompt fresco, independiente de si
    // el bloqueo general de la app (A10, el switch de abajo) está activado — la
    // información fiscal es sensible de por sí. No usa AppLockManager.isUnlocked (eso es
    // el estado del bloqueo de TODA la app): es un gate local a esta navegación puntual.
    var satGateError by remember { mutableStateOf<String?>(null) }
    var showSatUnavailableDialog by remember { mutableStateOf(false) }
    val satPromptTitle = stringResource(R.string.sat_gate_prompt_title)
    val genericLockError = stringResource(R.string.lock_error_generic)

    fun requestSatAccess() {
        satGateError = null
        if (!canAuthenticateWithLock(context)) {
            showSatUnavailableDialog = true
            return
        }
        val activity = context as? FragmentActivity ?: return
        launchBiometricPrompt(
            activity = activity,
            title = satPromptTitle,
            onSuccess = onNavigateToSat,
            onError = { message -> satGateError = message.ifBlank { genericLockError } },
        )
    }

    Column(Modifier.fillMaxSize()) {
        PageHeader(title = stringResource(R.string.settings_title), navigation = { BackButton(onClick = onNavigateBack) })

        AppCard(Modifier.fillMaxWidth().padding(horizontal = 20.dp), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {
            SettingsRow(
                icon = Icons.Outlined.Fingerprint,
                title = stringResource(R.string.settings_lock_toggle),
                subtitle = stringResource(if (biometricAvailable) R.string.settings_lock_toggle_hint else R.string.settings_lock_unavailable),
            ) {
                Switch(
                    checked = viewModel.lockEnabled,
                    onCheckedChange = viewModel::onLockEnabledChange,
                    enabled = biometricAvailable,
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            SettingsRow(
                icon = Icons.Outlined.Notifications,
                title = stringResource(R.string.notification_settings_title),
                subtitle = stringResource(R.string.notification_settings_menu_subtitle),
                onClick = onNavigateToNotificationSettings,
            ) {
                Icon(
                    Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            SettingsRow(
                icon = Icons.AutoMirrored.Outlined.ReceiptLong,
                title = stringResource(R.string.sat_menu_title),
                subtitle = stringResource(R.string.sat_menu_subtitle),
                error = satGateError,
                onClick = ::requestSatAccess,
            ) {
                Icon(
                    Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    if (showSatUnavailableDialog) {
        AlertDialog(
            onDismissRequest = { showSatUnavailableDialog = false },
            title = { Text(stringResource(R.string.sat_gate_unavailable_title)) },
            text = { Text(stringResource(R.string.sat_gate_unavailable_message)) },
            confirmButton = {
                TextButton(onClick = { showSatUnavailableDialog = false }) {
                    Text(stringResource(R.string.sat_gate_unavailable_confirm))
                }
            },
        )
    }
}

/** Fila de ajustes: ícono en cuadro violeta tenue, título, explicación (y error) y el control a la derecha. */
@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    error: String? = null,
    onClick: (() -> Unit)? = null,
    trailing: @Composable () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        IconTile(icon = icon, background = NexoraExtendedTheme.colors.primarySoft, tint = NexoraExtendedTheme.colors.onPrimarySoft)
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (error != null) {
                Text(error, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
        }
        trailing()
    }
}

@NexoraPreviews
@Composable
private fun SettingsRowPreview() = PreviewSurface {
    AppCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {
        SettingsRow(Icons.Outlined.Fingerprint, "Bloquear con huella", "Pide tu huella al abrir la app.") {
            Switch(checked = true, onCheckedChange = {})
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        SettingsRow(Icons.AutoMirrored.Outlined.ReceiptLong, "Conexión SAT", "Descarga tus facturas.", error = "Huella cancelada.", onClick = {}) {
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null)
        }
    }
}
