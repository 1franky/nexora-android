package com.nexora.android.ui.savingsgoals

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.nexora.android.R
import com.nexora.android.data.savingsgoal.SavingsCell
import com.nexora.android.data.savingsgoal.SavingsGoal
import com.nexora.android.data.savingsgoal.SavingsGoalStatus
import com.nexora.android.data.savingsgoal.SavingsPeriod
import com.nexora.android.data.savingsgoal.SavingsSlotStatus
import com.nexora.android.ui.common.formatAmount
import com.nexora.android.ui.common.formatDateMedium
import com.nexora.android.ui.components.AppCard
import com.nexora.android.ui.components.PillButton
import com.nexora.android.ui.theme.NexoraExtendedTheme
import kotlinx.coroutines.isActive

private const val BOARD_COLUMNS = 4
private val CellShape = RoundedCornerShape(12.dp)

/**
 * Tablero (BOARD): una casilla por monto. Las pendientes se tocan para tacharlas con
 * la próxima aportación; las pagadas van tachadas en verde y las cubiertas, atenuadas.
 */
@Composable
fun SavingsBoard(goal: SavingsGoal, onPickCell: (SavingsCell) -> Unit) {
    val extended = NexoraExtendedTheme.colors
    val canPick = goal.status == SavingsGoalStatus.ACTIVE
    AppCard(Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.savings_goals_detail_board), style = MaterialTheme.typography.titleMedium)
        if (canPick) {
            Text(
                stringResource(R.string.savings_goals_detail_board_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            goal.cells.sortedBy { it.position }.chunked(BOARD_COLUMNS).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { cell ->
                        val amount = cell.amount?.let { goalMoney(it, goal.currency) }.orEmpty()
                        val done = cell.status != SavingsSlotStatus.PENDING
                        val (background, content) = when (cell.status) {
                            SavingsSlotStatus.PAID -> extended.income.copy(alpha = 0.14f) to extended.income
                            SavingsSlotStatus.COVERED -> extended.surfaceMuted to extended.textTertiary
                            SavingsSlotStatus.PENDING -> MaterialTheme.colorScheme.surface to MaterialTheme.colorScheme.onSurface
                        }
                        val description = stringResource(
                            if (done) R.string.savings_goals_board_cell_done else R.string.savings_goals_board_cell,
                            cell.position,
                            amount,
                        )
                        Box(
                            Modifier
                                .weight(1f)
                                .height(52.dp)
                                .clip(CellShape)
                                .background(background)
                                .then(if (done) Modifier else Modifier.border(1.dp, MaterialTheme.colorScheme.outline, CellShape))
                                .then(
                                    if (!done && canPick) Modifier.clickable(role = Role.Button) { onPickCell(cell) } else Modifier,
                                )
                                .semantics { contentDescription = description },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                amount,
                                style = MaterialTheme.typography.labelLarge,
                                color = content,
                                textAlign = TextAlign.Center,
                                textDecoration = if (done) TextDecoration.LineThrough else null,
                                maxLines = 1,
                            )
                        }
                    }
                    repeat(BOARD_COLUMNS - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

private enum class SpinPhase { IDLE, SPINNING, REVEALED }

/** Vueltas extra de la desaceleración final, para que el giro se sienta. */
private const val FINAL_TURNS = 3
private const val FULL_TURN = 360f
private const val MAX_WHEEL_SEGMENTS = 24
private const val MIN_WHEEL_SEGMENTS = 2

/**
 * Ruleta (ROULETTE) de un periodo: la rueda gira mientras el backend sortea la casilla
 * (POST /spin) y frena al llegar la respuesta, revelando el monto. Si [period] ya tiene
 * monto (se giró antes), se muestra directo con el botón de aportar.
 */
@Composable
fun RouletteCard(
    goal: SavingsGoal,
    period: SavingsPeriod,
    justSpun: Boolean,
    busy: Boolean,
    onSpin: () -> Unit,
    onContribute: () -> Unit,
) {
    val rotation = remember { Animatable(0f) }
    var phase by remember(period.id) { mutableStateOf(if (period.cellId != null) SpinPhase.REVEALED else SpinPhase.IDLE) }
    val segments = unspunCellCount(goal).coerceIn(MIN_WHEEL_SEGMENTS, MAX_WHEEL_SEGMENTS)

    // Mientras llega la respuesta: vueltas lineales. Al llegar: frenado suave y se revela.
    LaunchedEffect(phase, justSpun, busy) {
        when {
            phase == SpinPhase.SPINNING && justSpun -> {
                rotation.animateTo(
                    rotation.value + FULL_TURN * FINAL_TURNS + (period.number * 37 % 360),
                    tween(durationMillis = 1800, easing = FastOutSlowInEasing),
                )
                phase = SpinPhase.REVEALED
            }
            phase == SpinPhase.SPINNING && !busy -> phase = SpinPhase.IDLE // el giro falló: el error se muestra aparte
            phase == SpinPhase.SPINNING -> while (isActive) {
                rotation.animateTo(rotation.value + FULL_TURN, tween(durationMillis = 700, easing = LinearEasing))
            }
        }
    }

    val extended = NexoraExtendedTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    val soft = extended.primarySoft
    val pointer = extended.expense
    AppCard(Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.savings_goals_strategy_roulette), style = MaterialTheme.typography.titleMedium)
        Text(
            stringResource(R.string.savings_goals_detail_spin_hint, formatDateMedium(period.dueDate)),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp),
        )
        Box(Modifier.fillMaxWidth().padding(vertical = 16.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(200.dp).aspectRatio(1f).rotate(rotation.value)) {
                val sweep = FULL_TURN / segments
                repeat(segments) { index ->
                    drawArc(
                        color = if (index % 2 == 0) primary else soft,
                        startAngle = index * sweep,
                        sweepAngle = sweep,
                        useCenter = true,
                        size = Size(size.width, size.height),
                    )
                }
            }
            // Aguja fija arriba de la rueda.
            Canvas(Modifier.size(200.dp)) {
                val path = Path().apply {
                    moveTo(size.width / 2 - 12.dp.toPx(), 0f)
                    lineTo(size.width / 2 + 12.dp.toPx(), 0f)
                    lineTo(size.width / 2, 22.dp.toPx())
                    close()
                }
                drawPath(path, pointer)
                drawCircle(soft, radius = 34.dp.toPx(), center = Offset(size.width / 2, size.height / 2))
            }
            Text(
                if (phase == SpinPhase.REVEALED) period.amount?.let { formatAmount(it) } ?: "?" else "?",
                style = MaterialTheme.typography.titleMedium,
                color = extended.onPrimarySoft,
            )
        }
        when (phase) {
            SpinPhase.REVEALED -> {
                period.amount?.let {
                    Text(
                        stringResource(R.string.savings_goals_detail_spin_result, goalMoney(it, goal.currency)),
                        style = MaterialTheme.typography.titleLarge,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    )
                }
                PillButton(
                    stringResource(R.string.savings_goals_detail_contribute),
                    onClick = onContribute,
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            SpinPhase.SPINNING -> PillButton(
                stringResource(R.string.savings_goals_detail_spinning),
                onClick = {},
                enabled = false,
                modifier = Modifier.fillMaxWidth(),
            )
            SpinPhase.IDLE -> PillButton(
                stringResource(R.string.savings_goals_detail_spin),
                onClick = {
                    phase = SpinPhase.SPINNING
                    onSpin()
                },
                enabled = !busy && goal.status == SavingsGoalStatus.ACTIVE,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
