package com.nexora.android.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.nexora.android.ui.theme.NexoraExtendedTheme

/** Opacidad de M3 para el borde de un botón contorneado deshabilitado. */
private const val DISABLED_BORDER_ALPHA = 0.12f

/**
 * Borde de OutlinedButton. M3 1.4 lo pinta con `outlineVariant`, que en este tema es
 * el `outline` decorativo del plan (#E6E8EF): sobre el fondo gris el botón casi no
 * se ve. Aquí se usa `outline` (= fieldOutline, ≥ 3:1), igual que el borde de los
 * campos. Uso: `OutlinedButton(border = nexoraOutlinedBorder(enabled), …)`.
 */
@Composable
fun nexoraOutlinedBorder(enabled: Boolean = true): BorderStroke {
    val color = MaterialTheme.colorScheme.outline
    return BorderStroke(1.dp, if (enabled) color else color.copy(alpha = DISABLED_BORDER_ALPHA))
}

enum class PillVariant { PRIMARY, TONAL, DANGER }

/**
 * Botón en píldora: primario violeta relleno, tonal (violeta muy claro con texto
 * violeta) o peligro (rojo de gasto). Es un Button de M3, así que conserva estados
 * deshabilitado/presionado y accesibilidad.
 */
@Composable
fun PillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: PillVariant = PillVariant.PRIMARY,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) {
    val extended = NexoraExtendedTheme.colors
    val (container, content) = when (variant) {
        PillVariant.PRIMARY -> MaterialTheme.colorScheme.primary to MaterialTheme.colorScheme.onPrimary
        PillVariant.TONAL -> extended.primarySoft to extended.onPrimarySoft
        PillVariant.DANGER -> extended.expense to Color.White
    }
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 52.dp),
        colors = ButtonDefaults.buttonColors(containerColor = container, contentColor = content),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
    ) {
        if (icon != null) Icon(icon, contentDescription = null, modifier = Modifier.padding(end = 8.dp).size(20.dp))
        Text(text, style = MaterialTheme.typography.titleSmall)
    }
}

/** FAB circular violeta "+" del rediseño; [contentDescription] dice qué crea. */
@Composable
fun Fab(onClick: () -> Unit, contentDescription: String, modifier: Modifier = Modifier, icon: ImageVector = Icons.Outlined.Add) {
    FloatingActionButton(
        onClick = onClick,
        modifier = modifier,
        shape = CircleShape,
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 6.dp, pressedElevation = 8.dp),
    ) {
        Icon(icon, contentDescription = contentDescription)
    }
}

@NexoraPreviews
@Composable
private fun ButtonsPreview() = PreviewSurface {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        PillButton("Registrar", onClick = {}, icon = Icons.Outlined.AddCircleOutline, modifier = Modifier.weight(1f))
        PillButton("Configurar", onClick = {}, variant = PillVariant.TONAL, icon = Icons.Outlined.Tune, modifier = Modifier.weight(1f))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 12.dp)) {
        PillButton("Borrar", onClick = {}, variant = PillVariant.DANGER, icon = Icons.Outlined.Delete)
        PillButton("Deshabilitado", onClick = {}, enabled = false)
        Fab(onClick = {}, contentDescription = "Nuevo")
    }
}
