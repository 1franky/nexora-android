package com.nexora.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nexora.android.ui.theme.CategoryHue
import com.nexora.android.ui.theme.NexoraExtendedTheme
import com.nexora.android.ui.theme.NexoraShape
import com.nexora.android.ui.theme.categoryColors

/** Cuadro redondeado (14) con un ícono centrado sobre un fondo tenue. */
@Composable
fun IconTile(icon: ImageVector, background: Color, tint: Color, modifier: Modifier = Modifier, size: Dp = 44.dp) {
    Box(
        modifier = modifier.size(size).background(background, NexoraShape.iconTile),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(size * 0.5f))
    }
}

/** Ícono de una categoría con el fondo tenue de su color (ver categoryHueFor). */
@Composable
fun CategoryIconTile(icon: ImageVector, hue: CategoryHue, modifier: Modifier = Modifier, size: Dp = 44.dp) {
    val colors = categoryColors(hue)
    IconTile(icon = icon, background = colors.soft, tint = colors.icon, modifier = modifier, size = size)
}

/** Tile de estadística para filas de 3: ícono tenue violeta arriba, etiqueta y monto. */
@Composable
fun StatTile(icon: ImageVector, label: String, value: String, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    AppCard(modifier = modifier, onClick = onClick, contentPadding = PaddingValues(14.dp)) {
        IconTile(
            icon = icon,
            background = NexoraExtendedTheme.colors.primarySoft,
            tint = NexoraExtendedTheme.colors.onPrimarySoft,
            size = 36.dp,
        )
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 12.dp),
        )
        Text(value, style = MaterialTheme.typography.titleMedium, maxLines = 1, modifier = Modifier.padding(top = 2.dp))
    }
}

@NexoraPreviews
@Composable
private fun IconTilesPreview() = PreviewSurface {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        CategoryIconTile(Icons.Outlined.DirectionsCar, CategoryHue.BLUE)
        CategoryIconTile(Icons.Outlined.ShoppingCart, CategoryHue.GREEN)
        CategoryIconTile(Icons.Outlined.ShoppingCart, CategoryHue.PINK)
        CategoryIconTile(Icons.Outlined.ShoppingCart, CategoryHue.ORANGE)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 16.dp)) {
        StatTile(Icons.Outlined.Today, "Hoy", "$202", Modifier.weight(1f))
        StatTile(Icons.Outlined.CalendarMonth, "Esta semana", "$3,067", Modifier.weight(1f))
        StatTile(Icons.Outlined.Speed, "Prom. diario", "$748", Modifier.weight(1f))
    }
}
