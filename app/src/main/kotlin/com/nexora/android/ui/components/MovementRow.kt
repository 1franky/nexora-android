package com.nexora.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nexora.android.ui.common.movementSubtitle
import com.nexora.android.ui.theme.CategoryHue
import com.nexora.android.ui.theme.NexoraExtendedTheme
import com.nexora.android.ui.theme.NexoraShape

/**
 * Fila de movimiento: cuadro de ícono de la categoría · título (+ insignia opcional,
 * p. ej. «Programado») · subtítulo `fecha · hora · método` (ver movementSubtitle) ·
 * monto a la derecha. [amountColor] lo decide la pantalla (ingreso en verde, gasto
 * neutro o rojo según el contexto, como pide el plan).
 */
@Composable
fun MovementRow(
    icon: ImageVector,
    hue: CategoryHue,
    title: String,
    subtitle: String,
    amount: String,
    modifier: Modifier = Modifier,
    amountColor: Color = MaterialTheme.colorScheme.onSurface,
    badge: String? = null,
    onClick: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CategoryIconTile(icon = icon, hue = hue)
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (badge != null) PillBadge(badge)
            }
            if (subtitle.isNotEmpty()) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Text(amount, style = MaterialTheme.typography.titleMedium, color = amountColor)
    }
}

/** Insignia en píldora tonal violeta («Diario», «Programado»…). */
@Composable
fun PillBadge(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        color = NexoraExtendedTheme.colors.onPrimarySoft,
        maxLines = 1,
        modifier = modifier
            .background(NexoraExtendedTheme.colors.primarySoft, NexoraShape.pill)
            .padding(horizontal = 8.dp, vertical = 2.dp),
    )
}

@NexoraPreviews
@Composable
private fun MovementRowPreview() = PreviewSurface {
    AppCard(Modifier.fillMaxWidth()) {
        MovementRow(
            icon = Icons.Outlined.DirectionsCar,
            hue = CategoryHue.BLUE,
            title = "Metro / camión",
            subtitle = movementSubtitle(date = "3 dic", time = null, method = "Efectivo"),
            amount = "-$22",
            badge = "Programado",
        )
        MovementRow(
            icon = Icons.Outlined.ShoppingCart,
            hue = CategoryHue.GREEN,
            title = "Café y pan",
            subtitle = movementSubtitle(date = "3 dic", time = "8:40", method = "TDC Nu"),
            amount = "-$68",
        )
        MovementRow(
            icon = Icons.Outlined.Payments,
            hue = CategoryHue.TEAL,
            title = "Quincena",
            subtitle = movementSubtitle(date = "1 dic", time = null, method = "Débito BBVA"),
            amount = "+$12,500",
            amountColor = NexoraExtendedTheme.colors.income,
        )
    }
}
