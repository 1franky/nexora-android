package com.nexora.android.ui.components

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.nexora.android.ui.theme.NexoraExtendedTheme
import com.nexora.android.ui.theme.NexoraShape
import com.nexora.android.ui.theme.NexoraTheme

/** Sombra del plan en claro (`0 8px 24px rgba(20,21,26,.06)`), aproximada con la sombra nativa. */
private val ShadowColor = Color(0xFF14151A)

/**
 * Elevación del sistema visual: en claro, sombra suave sin borde; en oscuro, sin
 * sombra (no se ve) y borde de 1 dp `outline`. Lo usan todas las superficies
 * "flotantes" (tarjetas, botones de ícono, barra inferior) para no repetir la regla.
 */
@Composable
fun Modifier.nexoraElevation(shape: Shape): Modifier =
    if (NexoraExtendedTheme.colors.isDark) {
        border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
    } else {
        shadow(elevation = 10.dp, shape = shape, ambientColor = ShadowColor.copy(alpha = 0.06f), spotColor = ShadowColor.copy(alpha = 0.10f))
    }

/** Tarjeta blanca (surface) muy redondeada: el contenedor base de casi todo el rediseño. */
@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .nexoraElevation(NexoraShape.card)
            .clip(NexoraShape.card)
            .background(MaterialTheme.colorScheme.surface)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(contentPadding),
        content = content,
    )
}

/**
 * Círculos translúcidos decorativos de la tarjeta hero y de las tarjetas de crédito:
 * uno grande arriba a la derecha y otro abajo a la izquierda, en blanco al 8 %.
 */
fun Modifier.decorativeCircles(): Modifier = drawBehind {
    val tint = Color.White.copy(alpha = 0.08f)
    drawCircle(tint, radius = size.height * 0.75f, center = Offset(size.width * 0.92f, size.height * 0.05f))
    drawCircle(tint, radius = size.height * 0.55f, center = Offset(size.width * 0.12f, size.height * 1.05f))
}

/** Claro y oscuro del mismo componente; NexoraTheme(SYSTEM) sigue el uiMode del preview. */
@Preview(name = "Claro", uiMode = Configuration.UI_MODE_NIGHT_NO, widthDp = 380)
@Preview(name = "Oscuro", uiMode = Configuration.UI_MODE_NIGHT_YES, widthDp = 380)
annotation class NexoraPreviews

/** Fondo de la app y margen, para que los previews se vean como en pantalla. */
@Composable
internal fun PreviewSurface(content: @Composable ColumnScope.() -> Unit) {
    NexoraTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(Modifier.padding(16.dp), content = content)
        }
    }
}

@NexoraPreviews
@Composable
private fun AppCardPreview() = PreviewSurface {
    AppCard(Modifier.fillMaxWidth()) {
        Text("Por pagar", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Box(Modifier.padding(top = 4.dp)) { Text("$4,850", style = MaterialTheme.typography.headlineMedium) }
    }
}
