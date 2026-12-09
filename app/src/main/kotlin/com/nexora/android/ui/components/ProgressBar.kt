package com.nexora.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nexora.android.ui.theme.NexoraExtendedTheme
import com.nexora.android.ui.theme.NexoraShape

/** Barra gruesa y redondeada; el color sale del nivel (sano verde, alerta ámbar, excedido rojo). */
@Composable
fun ProgressBar(progress: Progress, modifier: Modifier = Modifier, height: Dp = 10.dp) {
    ProgressBar(fraction = progress.fraction, color = progress.level.color(), modifier = modifier, height = height)
}

/** Variante de color libre — p. ej. blanca sobre el degradado de una tarjeta. */
@Composable
fun ProgressBar(
    fraction: Float,
    color: Color,
    modifier: Modifier = Modifier,
    trackColor: Color = NexoraExtendedTheme.colors.surfaceMuted,
    height: Dp = 10.dp,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(NexoraShape.pill)
            .background(trackColor)
            .semantics { progressBarRangeInfo = ProgressBarRangeInfo(fraction, 0f..1f) },
    ) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(fraction.coerceIn(0f, 1f)).clip(NexoraShape.pill).background(color))
    }
}

@Composable
fun ProgressLevel.color(): Color = when (this) {
    ProgressLevel.HEALTHY -> NexoraExtendedTheme.colors.income
    ProgressLevel.WARNING -> NexoraExtendedTheme.colors.warning
    ProgressLevel.EXCEEDED -> NexoraExtendedTheme.colors.expense
}

@NexoraPreviews
@Composable
private fun ProgressBarPreview() = PreviewSurface {
    listOf(29.0, 85.0, 130.0).forEach { used ->
        val progress = progressOf(used = used, total = 100.0)
        Text("Crédito usado ${progress.percent}%", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 8.dp, bottom = 6.dp))
        ProgressBar(progress)
    }
}
