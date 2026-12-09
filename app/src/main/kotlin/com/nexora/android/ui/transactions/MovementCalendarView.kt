package com.nexora.android.ui.transactions

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.nexora.android.R
import com.nexora.android.ui.common.calendarGrid
import com.nexora.android.ui.common.formatAmount
import com.nexora.android.ui.common.formatCompactAmount
import com.nexora.android.ui.components.AppCard
import com.nexora.android.ui.components.MonthSwitcher
import com.nexora.android.ui.components.NexoraPreviews
import com.nexora.android.ui.components.PreviewSurface
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

private val esMx: Locale = Locale.forLanguageTag("es-MX")
private val DayShape = RoundedCornerShape(14.dp)

/** Opacidad del violeta de fondo por nivel de [heatLevel] (0 = sin fondo). */
private val HeatAlpha = listOf(0f, 0.12f, 0.24f, 0.40f)

/**
 * Calendario del mes con el gasto de cada día: los días con gasto llevan fondo
 * violeta tenue (más intenso cuanto más se gastó), hoy va relleno y el día
 * seleccionado lleva contorno. Al pie, total del mes y días con gastos.
 */
@Composable
internal fun MovementCalendarCard(
    month: YearMonth,
    totals: Map<LocalDate, Double>,
    today: LocalDate,
    selected: LocalDate?,
    onMonthChange: (YearMonth) -> Unit,
    onDayClick: (LocalDate) -> Unit,
) {
    val max = totals.values.maxOrNull() ?: 0.0
    val summary = monthSummary(totals)
    AppCard(Modifier.fillMaxWidth()) {
        MonthSwitcher(month, onPrevious = { onMonthChange(month.minusMonths(1)) }, onNext = { onMonthChange(month.plusMonths(1)) })
        Row(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 4.dp)) {
            DayOfWeek.entries.forEach { day ->
                Text(
                    day.getDisplayName(TextStyle.NARROW, esMx).uppercase(esMx),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        calendarGrid(month).forEach { week ->
            Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                week.forEach { date ->
                    Box(Modifier.weight(1f)) {
                        if (date != null) {
                            DayCell(
                                date = date,
                                total = totals[date] ?: 0.0,
                                level = heatLevel(totals[date] ?: 0.0, max),
                                isToday = date == today,
                                isSelected = date == selected,
                                onClick = { onDayClick(date) },
                            )
                        }
                    }
                }
            }
        }
        HorizontalDivider(Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.outlineVariant)
        Row(Modifier.fillMaxWidth()) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.transactions_month_total), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(formatAmount(summary.total), style = MaterialTheme.typography.titleLarge)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(stringResource(R.string.transactions_days_with_expenses), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(summary.daysWithExpense.toString(), style = MaterialTheme.typography.titleLarge)
            }
        }
    }
}

@Composable
private fun DayCell(date: LocalDate, total: Double, level: Int, isToday: Boolean, isSelected: Boolean, onClick: () -> Unit) {
    val primary = MaterialTheme.colorScheme.primary
    val background = when {
        isToday -> primary
        else -> primary.copy(alpha = HeatAlpha[level])
    }
    val content = if (isToday) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    val amountColor = if (isToday) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.secondary
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(DayShape)
            .background(if (background.alpha == 0f) Color.Transparent else background)
            .then(if (isSelected && !isToday) Modifier.border(2.dp, primary, DayShape) else Modifier)
            .clickable(role = Role.Button, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(date.dayOfMonth.toString(), style = MaterialTheme.typography.titleSmall, color = content)
        if (total > 0) {
            Text(formatCompactAmount(total), style = MaterialTheme.typography.labelSmall, color = amountColor, maxLines = 1)
        }
    }
}

@NexoraPreviews
@Composable
private fun MovementCalendarCardPreview() = PreviewSurface {
    val month = YearMonth.of(2026, 12)
    MovementCalendarCard(
        month = month,
        totals = mapOf(month.atDay(1) to 512.0, month.atDay(2) to 1530.8, month.atDay(3) to 202.5, month.atDay(8) to 882.0),
        today = month.atDay(9),
        selected = month.atDay(3),
        onMonthChange = {},
        onDayClick = {},
    )
}
