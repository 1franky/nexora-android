package com.nexora.android.ui.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nexora.android.R
import com.nexora.android.ui.common.formatCurrency
import com.nexora.android.ui.common.formatDateShort
import com.nexora.android.ui.common.movementSubtitle
import com.nexora.android.ui.components.AppCard
import com.nexora.android.ui.components.CategoryIconTile
import com.nexora.android.ui.components.CircleIconButton
import com.nexora.android.ui.components.EmptyState
import com.nexora.android.ui.components.IconTile
import com.nexora.android.ui.components.NexoraPreviews
import com.nexora.android.ui.components.PillButton
import com.nexora.android.ui.components.PreviewSurface
import com.nexora.android.ui.theme.cardGradientColors
import com.nexora.android.ui.theme.cardGradientFor
import com.nexora.android.ui.theme.categoryHueFor
import java.time.LocalDate

/* Piezas compartidas por el Inicio y sus pantallas de resumen (gastos del mes, próximos pagos, quincena). */

/** "Hoy", "Mañana", "Ayer" o la fecha corta ("11 dic"). */
@Composable
internal fun dayLabel(date: LocalDate, today: LocalDate): String = when (relativeDay(date, today)) {
    RelativeDay.TODAY -> stringResource(R.string.home_today)
    RelativeDay.TOMORROW -> stringResource(R.string.home_tomorrow)
    RelativeDay.YESTERDAY -> stringResource(R.string.home_yesterday)
    null -> formatDateShort(date.toString())
}

/** Título de sección fuera de tarjeta ("Acciones rápidas", "Hoy"...). */
@Composable
internal fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, style = MaterialTheme.typography.titleMedium, modifier = modifier.padding(top = 8.dp, bottom = 10.dp))
}

/** Botón "atrás" circular de las pantallas de resumen. */
@Composable
internal fun BackButton(onClick: () -> Unit) {
    CircleIconButton(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(R.string.back), onClick = onClick)
}

@Composable
internal fun LoadingState() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
}

@Composable
internal fun ErrorState(message: String, onRetry: () -> Unit) {
    Box(Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
        AppCard(Modifier.fillMaxWidth()) {
            EmptyState(
                icon = Icons.Outlined.ErrorOutline,
                title = message,
                action = { PillButton(stringResource(R.string.retry), onClick = onRetry) },
            )
        }
    }
}

/** Fondo del cuadro de ícono de un pago de tarjeta: el primer color del degradado de esa tarjeta. */
internal fun cardTileColor(creditCardId: String): Color = cardGradientColors(cardGradientFor(creditCardId)).first

/**
 * Fila de un pago por venir: cuadro de ícono (tarjeta con su color, cargo
 * programado con el color de su id), nombre, "día · tipo" y monto.
 */
@Composable
internal fun UpcomingItemRow(item: UpcomingItem, today: LocalDate, amount: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth().padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        when (item.kind) {
            UpcomingKind.CARD_PAYMENT -> IconTile(Icons.Outlined.CreditCard, cardTileColor(item.id), Color.White)
            UpcomingKind.SCHEDULED_CHARGE -> CategoryIconTile(Icons.Outlined.EventRepeat, categoryHueFor(item.id))
        }
        Column(Modifier.weight(1f)) {
            Text(item.title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val kind = stringResource(
                if (item.kind == UpcomingKind.CARD_PAYMENT) R.string.home_card_payment else R.string.scheduled_charges_badge,
            )
            Text(
                movementSubtitle(date = dayLabel(item.date, today), time = null, method = kind),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(amount, style = MaterialTheme.typography.titleSmall)
    }
}

@NexoraPreviews
@Composable
private fun UpcomingItemRowPreview() = PreviewSurface {
    val today = LocalDate.of(2026, 12, 9)
    AppCard(Modifier.fillMaxWidth()) {
        UpcomingItemRow(UpcomingItem("c1", UpcomingKind.CARD_PAYMENT, "BBVA Azul", today.plusDays(2), 4850.0), today, formatCurrency(4850.0))
        UpcomingItemRow(UpcomingItem("s1", UpcomingKind.SCHEDULED_CHARGE, "Clase de natación", today.plusDays(1), 180.0), today, formatCurrency(180.0))
    }
}
