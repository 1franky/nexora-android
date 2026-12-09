package com.nexora.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nexora.android.R
import com.nexora.android.ui.navigation.BOTTOM_NAV_DESTINATIONS
import com.nexora.android.ui.navigation.NexoraDestination
import com.nexora.android.ui.theme.NexoraExtendedTheme
import com.nexora.android.ui.theme.NexoraShape

private fun iconFor(destination: NexoraDestination): ImageVector = when (destination) {
    NexoraDestination.Dashboard -> Icons.Outlined.Dashboard
    NexoraDestination.Transactions -> Icons.AutoMirrored.Outlined.List
    NexoraDestination.Cards -> Icons.Outlined.CreditCard
    else -> Icons.Outlined.Notifications
}

private fun labelResFor(destination: NexoraDestination): Int = when (destination) {
    NexoraDestination.Dashboard -> R.string.nav_dashboard
    NexoraDestination.Transactions -> R.string.nav_transactions
    NexoraDestination.Cards -> R.string.nav_cards
    else -> R.string.nav_notifications
}

private val BarShape = RoundedCornerShape(24.dp)

/**
 * Barra inferior flotante del rediseño: píldora ancha `surfaceRaised` separada de los
 * bordes (sombra suave en claro, borde en oscuro), ítem activo en violeta con una raya
 * debajo. Mismos destinos y mismo callback que la NavigationBar de M3 que reemplaza.
 */
@Composable
fun NexoraBottomBar(currentRoute: String?, onSelect: (NexoraDestination) -> Unit) {
    Row(
        modifier = Modifier
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 12.dp)
            .fillMaxWidth()
            .nexoraElevation(BarShape)
            .clip(BarShape)
            .background(NexoraExtendedTheme.colors.surfaceRaised)
            .padding(horizontal = 4.dp, vertical = 8.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.SpaceAround,
    ) {
        BOTTOM_NAV_DESTINATIONS.forEach { destination ->
            BottomBarItem(
                icon = iconFor(destination),
                label = stringResource(labelResFor(destination)),
                selected = currentRoute == destination.route,
                onClick = { onSelect(destination) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun BottomBarItem(icon: ImageVector, label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        modifier = modifier
            .clip(NexoraShape.iconTile)
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .padding(top = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // El ícono es decorativo: la etiqueta ya da el nombre accesible del ítem.
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(24.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 4.dp),
        )
        Box(
            Modifier
                .padding(top = 4.dp)
                .width(20.dp)
                .height(3.dp)
                .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent, NexoraShape.pill),
        )
    }
}

@NexoraPreviews
@Composable
private fun NexoraBottomBarPreview() = PreviewSurface {
    NexoraBottomBar(currentRoute = NexoraDestination.Cards.route, onSelect = {})
}
