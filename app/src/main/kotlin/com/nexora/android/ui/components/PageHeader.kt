package com.nexora.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.nexora.android.ui.theme.NexoraExtendedTheme
import com.nexora.android.ui.theme.NexoraShape

/**
 * Cabecera de página: línea superior opcional (fecha), título grande en negrita y
 * botones circulares a la derecha. [navigation] va a la izquierda del título
 * (p. ej. un [CircleIconButton] de "atrás" en pantallas de detalle).
 */
@Composable
fun PageHeader(
    title: String,
    modifier: Modifier = Modifier,
    overline: String? = null,
    navigation: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        navigation?.invoke()
        Column(Modifier.weight(1f)) {
            if (overline != null) {
                Text(overline, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(title, style = MaterialTheme.typography.headlineLarge)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), content = actions)
    }
}

/** Botón de ícono circular blanco (surface, elevado) de las cabeceras. */
@Composable
fun CircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onSurface,
) {
    Box(
        modifier = modifier
            .size(48.dp)
            .nexoraElevation(NexoraShape.pill)
            .clip(NexoraShape.pill)
            .background(MaterialTheme.colorScheme.surface)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = contentDescription, tint = tint)
    }
}

@NexoraPreviews
@Composable
private fun PageHeaderPreview() = PreviewSurface {
    PageHeader(title = "Buenos días", overline = "Jueves 3 de diciembre") {
        CircleIconButton(Icons.Outlined.Visibility, "Ocultar montos", onClick = {})
        CircleIconButton(Icons.Outlined.Settings, "Ajustes", onClick = {})
    }
    PageHeader(
        title = "Detalle",
        navigation = { CircleIconButton(Icons.AutoMirrored.Outlined.ArrowBack, "Atrás", onClick = {}) },
    ) {
        CircleIconButton(Icons.Outlined.Edit, "Editar", onClick = {})
        CircleIconButton(Icons.Outlined.Delete, "Borrar", onClick = {}, tint = NexoraExtendedTheme.colors.expense)
    }
}
