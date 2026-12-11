package com.nexora.android.ui.savingsgoals

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Casino
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material.icons.automirrored.outlined.TrendingDown
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nexora.android.R
import com.nexora.android.data.account.AccountType
import com.nexora.android.data.savingsgoal.SavingsFrequency
import com.nexora.android.data.savingsgoal.SavingsGoal
import com.nexora.android.data.savingsgoal.SavingsGoalStatus
import com.nexora.android.data.savingsgoal.SavingsPeriod
import com.nexora.android.data.savingsgoal.SavingsSlotStatus
import com.nexora.android.data.savingsgoal.SavingsStrategy
import com.nexora.android.ui.common.formatDateMedium
import com.nexora.android.ui.components.AppCard
import com.nexora.android.ui.components.IconTile
import com.nexora.android.ui.components.NexoraPreviews
import com.nexora.android.ui.components.PreviewSurface
import com.nexora.android.ui.components.ProgressBar
import com.nexora.android.ui.theme.NexoraExtendedTheme
import com.nexora.android.ui.theme.NexoraShape
import kotlin.math.roundToInt

fun strategyIcon(strategy: SavingsStrategy): ImageVector = when (strategy) {
    SavingsStrategy.FIXED -> Icons.Outlined.Savings
    SavingsStrategy.LADDER_UP -> Icons.AutoMirrored.Outlined.TrendingUp
    SavingsStrategy.LADDER_DOWN -> Icons.AutoMirrored.Outlined.TrendingDown
    SavingsStrategy.LADDER_SHUFFLED -> Icons.Outlined.Shuffle
    SavingsStrategy.BOARD -> Icons.Outlined.GridView
    SavingsStrategy.ROULETTE -> Icons.Outlined.Casino
}

@Composable
fun savingsFrequencyLabel(frequency: SavingsFrequency, dayOfMonth: Int?): String = savingsFrequencyDescription(
    frequency = frequency,
    dayOfMonth = dayOfMonth,
    semimonthlyLabel = stringResource(R.string.savings_goals_frequency_semimonthly_desc),
    monthlyTemplate = stringResource(R.string.savings_goals_frequency_monthly_desc),
)

/** Píldora de estado: activa violeta tenue, cumplida verde, cancelada gris. */
@Composable
fun GoalStatusChip(status: SavingsGoalStatus) {
    val extended = NexoraExtendedTheme.colors
    val (background, content) = when (status) {
        SavingsGoalStatus.ACTIVE -> extended.primarySoft to extended.onPrimarySoft
        SavingsGoalStatus.COMPLETED -> extended.income.copy(alpha = 0.14f) to extended.income
        SavingsGoalStatus.CANCELLED -> extended.surfaceMuted to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Chip(stringResource(goalStatusLabelRes(status)), background, content)
}

/** Píldora de periodo: pendiente gris, atrasado rojo, pagado verde, cubierto violeta tenue. */
@Composable
fun PeriodStatusChip(status: PeriodDisplayStatus) {
    val extended = NexoraExtendedTheme.colors
    val (background, content) = when (status) {
        PeriodDisplayStatus.PENDING -> extended.surfaceMuted to MaterialTheme.colorScheme.onSurfaceVariant
        PeriodDisplayStatus.OVERDUE -> extended.expense.copy(alpha = 0.12f) to extended.expense
        PeriodDisplayStatus.PAID -> extended.income.copy(alpha = 0.14f) to extended.income
        PeriodDisplayStatus.COVERED -> extended.primarySoft to extended.onPrimarySoft
    }
    Chip(stringResource(periodStatusLabelRes(status)), background, content)
}

@Composable
private fun Chip(label: String, background: Color, content: Color) {
    Text(
        label,
        style = MaterialTheme.typography.labelMedium,
        color = content,
        maxLines = 1,
        modifier = Modifier.background(background, NexoraShape.pill).padding(horizontal = 8.dp, vertical = 2.dp),
    )
}

/** Barra de avance (verde: ahorrar nunca es "excedido") con lo aportado sobre la meta y el porcentaje. */
@Composable
fun GoalProgress(goal: SavingsGoal, modifier: Modifier = Modifier) {
    Column(modifier) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
            Text(
                stringResource(
                    R.string.savings_goals_progress,
                    goalMoney(goal.contributedAmount, goal.currency),
                    goalMoney(goal.targetAmount, goal.currency),
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            Text(
                stringResource(R.string.savings_goals_percent, goal.percent.roundToInt()),
                style = MaterialTheme.typography.titleSmall,
            )
        }
        ProgressBar(
            fraction = (goal.percent / 100).toFloat(),
            color = NexoraExtendedTheme.colors.income,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

@Composable
fun StreakLabel(streak: Int, modifier: Modifier = Modifier) {
    if (streak <= 0) return
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(Icons.Outlined.LocalFireDepartment, contentDescription = null, tint = NexoraExtendedTheme.colors.warning)
        Text(
            pluralStringResource(R.plurals.savings_goals_streak, streak, streak),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
fun nextPeriodLabel(goal: SavingsGoal, next: SavingsPeriod): String {
    val date = formatDateMedium(next.dueDate)
    return next.amount?.let { stringResource(R.string.savings_goals_next_period, goalMoney(it, goal.currency), date) }
        ?: stringResource(R.string.savings_goals_next_period_unknown, date)
}

/** Tarjeta de la lista: ícono del plan, nombre, estado, avance, racha y próxima aportación. */
@Composable
fun SavingsGoalCard(goal: SavingsGoal, onClick: () -> Unit) {
    val extended = NexoraExtendedTheme.colors
    AppCard(Modifier.fillMaxWidth(), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IconTile(icon = strategyIcon(goal.strategy), background = extended.primarySoft, tint = extended.onPrimarySoft)
            Column(Modifier.weight(1f)) {
                Text(goal.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    listOf(stringResource(strategyLabelRes(goal.strategy)), goal.accountName).joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            GoalStatusChip(goal.status)
        }
        GoalProgress(goal, Modifier.padding(top = 14.dp))
        if (goal.status == SavingsGoalStatus.ACTIVE) {
            Row(
                Modifier.fillMaxWidth().padding(top = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                goal.nextPeriod?.let { next ->
                    Text(
                        nextPeriodLabel(goal, next),
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (next.overdue) extended.expense else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                }
                StreakLabel(goal.streak)
            }
        }
    }
}

/**
 * Minigráfica de barras de un plan: una barra por aportación, alto relativo al monto
 * mayor. Solo visual; la descripción accesible dice el rango.
 */
@Composable
fun PlanBarChart(
    amounts: List<Double>,
    description: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    height: Dp = 56.dp,
) {
    val fractions = barFractions(amounts)
    val track = NexoraExtendedTheme.colors.surfaceMuted
    Canvas(
        modifier
            .fillMaxWidth()
            .height(height)
            .semantics { contentDescription = description },
    ) {
        if (fractions.isEmpty()) return@Canvas
        val gap = if (fractions.size > 40) 1.dp.toPx() else 2.dp.toPx()
        val barWidth = ((size.width - gap * (fractions.size - 1)) / fractions.size).coerceAtLeast(1f)
        val radius = CornerRadius(minOf(barWidth / 2, 3.dp.toPx()))
        fractions.forEachIndexed { index, fraction ->
            val x = index * (barWidth + gap)
            drawRoundRect(track, topLeft = Offset(x, 0f), size = Size(barWidth, size.height), cornerRadius = radius)
            val barHeight = (size.height * fraction).coerceAtLeast(2.dp.toPx())
            drawRoundRect(color, topLeft = Offset(x, size.height - barHeight), size = Size(barWidth, barHeight), cornerRadius = radius)
        }
    }
}

internal fun previewGoal(strategy: SavingsStrategy = SavingsStrategy.FIXED, status: SavingsGoalStatus = SavingsGoalStatus.ACTIVE): SavingsGoal {
    val periods = (1..6).map { n ->
        SavingsPeriod(
            id = "p$n", number = n, dueDate = "2027-0${(n + 1) / 2}-${if (n % 2 == 1) "15" else "28"}",
            status = if (n <= 2) SavingsSlotStatus.PAID else SavingsSlotStatus.PENDING,
            overdue = n == 3, cellId = "c$n", amount = 1000.0,
        )
    }
    return SavingsGoal(
        id = "g1", name = "Viaje a Oaxaca", accountId = "acc-s", accountName = "Ahorro Nu", accountType = AccountType.SAVINGS,
        currency = "MXN", targetAmount = 6000.0, contributedAmount = 2000.0, remainingAmount = 4000.0, percent = 33.33,
        status = status, strategy = strategy, frequency = SavingsFrequency.SEMIMONTHLY, startDate = "2027-01-01",
        endDate = "2027-03-31", streak = 2, periodCount = 6, paidPeriodCount = 2, nextPeriod = periods[2], periods = periods,
        createdAt = "2026-12-11T00:00:00Z",
    )
}

@NexoraPreviews
@Composable
private fun SavingsGoalCardPreview() = PreviewSurface {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SavingsGoalCard(previewGoal(), onClick = {})
        SavingsGoalCard(previewGoal(SavingsStrategy.ROULETTE, SavingsGoalStatus.COMPLETED), onClick = {})
        PlanBarChart(listOf(100.0, 200.0, 300.0, 400.0, 500.0, 600.0), description = "")
    }
}
