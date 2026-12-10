package com.nexora.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Contactless
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.nexora.android.R
import com.nexora.android.ui.theme.CardGradient
import com.nexora.android.ui.theme.NexoraShape
import com.nexora.android.ui.theme.cardGradientBrush
import com.nexora.android.ui.theme.cardGradientFor

private val OnCard = Color.White
private val OnCardMuted = Color.White.copy(alpha = 0.82f)
private val ChipGold = Brush.linearGradient(listOf(Color(0xFFF5D67B), Color(0xFFC9A13B)))

/**
 * Tarjeta de crédito "física": degradado por tarjeta (ver cardGradientFor), etiqueta
 * CRÉDITO, nombre, ícono contactless, chip dorado opcional (detalle), disponible,
 * usado / límite y barra blanca de uso. Los montos llegan ya formateados.
 * Opcionales: [subtitle] (banco · últimos 4), [badge] ("Archivada") y [onEdit], que
 * pone un botón de editar en lugar del ícono contactless.
 */
@Composable
fun CreditCardVisual(
    name: String,
    gradient: CardGradient,
    available: String,
    usedOfLimit: String,
    usage: Progress,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    badge: String? = null,
    showChip: Boolean = false,
    onEdit: (() -> Unit)? = null,
    onClick: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(NexoraShape.card)
            .background(cardGradientBrush(gradient))
            .decorativeCircles()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(20.dp),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.component_credit_label), style = MaterialTheme.typography.labelLarge, color = OnCardMuted)
                Text(name, style = MaterialTheme.typography.titleLarge, color = OnCard, modifier = Modifier.padding(top = 2.dp))
                if (subtitle != null) {
                    Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = OnCardMuted)
                }
            }
            if (badge != null) {
                Text(
                    badge,
                    style = MaterialTheme.typography.labelMedium,
                    color = OnCard,
                    modifier = Modifier
                        .padding(end = 8.dp)
                        .background(Color.White.copy(alpha = 0.22f), NexoraShape.pill)
                        .padding(horizontal = 10.dp, vertical = 3.dp),
                )
            }
            if (onEdit != null) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(NexoraShape.pill)
                        .background(Color.White.copy(alpha = 0.18f))
                        .clickable(role = Role.Button, onClickLabel = stringResource(R.string.action_edit), onClick = onEdit),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.action_edit), tint = OnCard, modifier = Modifier.size(18.dp))
                }
            } else {
                Icon(Icons.Outlined.Contactless, contentDescription = null, tint = OnCard)
            }
        }
        if (showChip) {
            Box(Modifier.padding(top = 16.dp).size(width = 40.dp, height = 30.dp).background(ChipGold, RoundedCornerShape(6.dp)))
        }
        Spacer(Modifier.height(if (showChip) 20.dp else 48.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.component_available), style = MaterialTheme.typography.bodyMedium, color = OnCardMuted)
                Text(available, style = MaterialTheme.typography.headlineSmall, color = OnCard)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(stringResource(R.string.component_used_percent, usage.percent), style = MaterialTheme.typography.bodyMedium, color = OnCardMuted)
                Text(usedOfLimit, style = MaterialTheme.typography.titleMedium, color = OnCard, textAlign = TextAlign.End)
            }
        }
        ProgressBar(
            fraction = usage.fraction,
            color = OnCard,
            trackColor = Color.White.copy(alpha = 0.25f),
            height = 8.dp,
            modifier = Modifier.padding(top = 14.dp),
        )
    }
}

@NexoraPreviews
@Composable
private fun CreditCardVisualPreview() = PreviewSurface {
    CreditCardVisual(
        name = "BBVA Azul",
        gradient = CardGradient.BLUE,
        available = "$17,680",
        usedOfLimit = "$7,320 / $25,000",
        usage = progressOf(7_320.0, 25_000.0),
        badge = "Archivada",
        onEdit = {},
    )
    CreditCardVisual(
        name = "Nu",
        gradient = cardGradientFor("tarjeta-nu"),
        available = "$8,550",
        usedOfLimit = "$3,450 / $12,000",
        usage = progressOf(3_450.0, 12_000.0),
        subtitle = "Nu México · •••• 9876",
        showChip = true,
        modifier = Modifier.padding(top = 16.dp),
    )
}
