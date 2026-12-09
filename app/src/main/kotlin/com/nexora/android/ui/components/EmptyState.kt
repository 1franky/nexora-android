package com.nexora.android.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.nexora.android.ui.theme.NexoraExtendedTheme

/** Estado vacío: cuadro de ícono violeta tenue, título, mensaje y una acción opcional. */
@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    message: String? = null,
    action: (@Composable () -> Unit)? = null,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        IconTile(
            icon = icon,
            background = NexoraExtendedTheme.colors.primarySoft,
            tint = NexoraExtendedTheme.colors.onPrimarySoft,
            size = 64.dp,
            modifier = Modifier.padding(bottom = 8.dp),
        )
        Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        if (message != null) {
            Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
        if (action != null) {
            Column(Modifier.padding(top = 8.dp)) { action() }
        }
    }
}

@NexoraPreviews
@Composable
private fun EmptyStatePreview() = PreviewSurface {
    AppCard(Modifier.fillMaxWidth()) {
        EmptyState(
            icon = Icons.Outlined.CreditCard,
            title = "Aún no tienes tarjetas",
            message = "Agrega una para ver su corte, pago y crédito disponible.",
            action = { PillButton("Agregar tarjeta", onClick = {}) },
        )
    }
}
