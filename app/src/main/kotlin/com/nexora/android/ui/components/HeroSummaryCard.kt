package com.nexora.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.nexora.android.ui.theme.NexoraExtendedTheme
import com.nexora.android.ui.theme.NexoraShape

/** Texto sobre el degradado: blanco, y blanco atenuado para etiquetas. */
private val OnHero = Color.White
private val OnHeroMuted = Color.White.copy(alpha = 0.82f)

/**
 * Tarjeta hero con degradado violeta y círculos translúcidos (resumen del mes):
 * etiqueta, monto grande y, opcionalmente, una línea de apoyo y un pie con
 * cifras secundarias ([HeroStat]) separado por un divisor tenue.
 */
@Composable
fun HeroSummaryCard(
    label: String,
    amount: String,
    modifier: Modifier = Modifier,
    supporting: String? = null,
    footer: (@Composable RowScope.() -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(NexoraShape.card)
            .background(NexoraExtendedTheme.colors.heroGradient)
            .decorativeCircles()
            .padding(20.dp),
    ) {
        Text(label, style = MaterialTheme.typography.titleSmall, color = OnHeroMuted)
        Text(amount, style = MaterialTheme.typography.displaySmall, color = OnHero, modifier = Modifier.padding(top = 6.dp))
        if (supporting != null) {
            Text(supporting, style = MaterialTheme.typography.bodyMedium, color = OnHeroMuted, modifier = Modifier.padding(top = 4.dp))
        }
        if (footer != null) {
            HorizontalDivider(Modifier.padding(vertical = 16.dp), color = Color.White.copy(alpha = 0.2f))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp), content = footer)
        }
    }
}

/** Cifra secundaria del pie de [HeroSummaryCard] (p. ej. "Proyección del mes"). */
@Composable
fun RowScope.HeroStat(label: String, value: String) {
    Column(Modifier.weight(1f)) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = OnHeroMuted)
        Spacer(Modifier.height(2.dp))
        Text(value, style = MaterialTheme.typography.titleMedium, color = OnHero)
    }
}

@NexoraPreviews
@Composable
private fun HeroSummaryCardPreview() = PreviewSurface {
    HeroSummaryCard(label = "Gastado en diciembre", amount = "$2,245", supporting = "8 gastos") {
        HeroStat(label = "Proyección del mes", value = "$23,201")
        HeroStat(label = "Fijos por venir", value = "$2,967")
    }
}
