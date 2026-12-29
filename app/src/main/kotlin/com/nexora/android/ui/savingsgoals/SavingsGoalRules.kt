package com.nexora.android.ui.savingsgoals

import androidx.annotation.StringRes
import com.nexora.android.R
import com.nexora.android.data.account.Account
import com.nexora.android.data.account.AccountStatus
import com.nexora.android.data.account.AccountType
import com.nexora.android.data.savingsgoal.SavingsFrequency
import com.nexora.android.data.savingsgoal.SavingsGoal
import com.nexora.android.data.savingsgoal.SavingsGoalStatus
import com.nexora.android.data.savingsgoal.SavingsPeriod
import com.nexora.android.data.savingsgoal.SavingsSlotStatus
import com.nexora.android.data.savingsgoal.SavingsStrategy
import com.nexora.android.ui.common.formatAmount
import java.math.BigDecimal
import java.time.LocalDate
import java.util.Locale
import kotlin.math.abs

/**
 * Lógica pura de Metas de ahorro (A17), sin Compose ni Context para poder
 * probarla en JVM. Las reglas de negocio reales (periodos, montos, reajuste)
 * viven en nexora-api (B16); aquí solo lo necesario para armar la vista.
 */

/** Plazo del asistente: anual (año calendario), semestral (6 meses desde el inicio) o con fechas a mano. */
enum class GoalTerm { ANNUAL, SEMIANNUAL, CUSTOM }

data class TermRange(val start: LocalDate, val end: LocalDate) {
    val isValid: Boolean get() = !end.isBefore(start)
}

/** Desde noviembre el asistente propone el año siguiente («¿Cuánto quieres ahorrar en 2027?»). */
private const val PROPOSE_NEXT_YEAR_FROM_MONTH = 11

fun proposesNextYear(today: LocalDate): Boolean = today.monthValue >= PROPOSE_NEXT_YEAR_FROM_MONTH

/** Año del plazo anual: el siguiente en noviembre y diciembre, si no el actual. */
fun proposedGoalYear(today: LocalDate): Int = if (proposesNextYear(today)) today.year + 1 else today.year

/**
 * Plazo anual: el año calendario propuesto. Si es el año en curso empieza hoy y no el
 * 1 de enero, para no arrancar la meta con aportaciones ya atrasadas.
 */
fun annualTerm(today: LocalDate): TermRange {
    val year = proposedGoalYear(today)
    val firstDay = LocalDate.of(year, 1, 1)
    return TermRange(start = maxOf(firstDay, today), end = LocalDate.of(year, 12, 31))
}

/** Semestral: 6 meses desde el inicio, con el fin inclusive (1 ene → 30 jun). */
fun semiannualTerm(start: LocalDate): TermRange = TermRange(start, start.plusMonths(6).minusDays(1))

/** Fecha de inicio por omisión de cualquier plazo: la del anual (1 de enero del año propuesto, u hoy). */
fun defaultTermStart(today: LocalDate): LocalDate = annualTerm(today).start

fun termRange(term: GoalTerm, today: LocalDate, customStart: LocalDate, customEnd: LocalDate): TermRange = when (term) {
    GoalTerm.ANNUAL -> annualTerm(today)
    GoalTerm.SEMIANNUAL -> semiannualTerm(defaultTermStart(today))
    GoalTerm.CUSTOM -> TermRange(customStart, customEnd)
}

/** El asistente se abre solo si el usuario no tiene ninguna meta activa. */
fun shouldOpenWizard(goals: List<SavingsGoal>): Boolean = goals.none { it.status == SavingsGoalStatus.ACTIVE }

/** Activas primero, luego cumplidas y al final canceladas; dentro de cada grupo, el orden del backend. */
fun sortGoals(goals: List<SavingsGoal>): List<SavingsGoal> = goals.sortedBy { it.status.ordinal }

// --- Etiquetas ---

/** Orden en que se comparan los planes en el asistente (el mismo del enum y del backend). */
val STRATEGY_ORDER: List<SavingsStrategy> = SavingsStrategy.entries

@StringRes
fun strategyLabelRes(strategy: SavingsStrategy): Int = when (strategy) {
    SavingsStrategy.FIXED -> R.string.savings_goals_strategy_fixed
    SavingsStrategy.LADDER_UP -> R.string.savings_goals_strategy_ladder_up
    SavingsStrategy.LADDER_DOWN -> R.string.savings_goals_strategy_ladder_down
    SavingsStrategy.LADDER_SHUFFLED -> R.string.savings_goals_strategy_ladder_shuffled
    SavingsStrategy.BOARD -> R.string.savings_goals_strategy_board
    SavingsStrategy.ROULETTE -> R.string.savings_goals_strategy_roulette
}

@StringRes
fun strategyDescriptionRes(strategy: SavingsStrategy): Int = when (strategy) {
    SavingsStrategy.FIXED -> R.string.savings_goals_strategy_fixed_desc
    SavingsStrategy.LADDER_UP -> R.string.savings_goals_strategy_ladder_up_desc
    SavingsStrategy.LADDER_DOWN -> R.string.savings_goals_strategy_ladder_down_desc
    SavingsStrategy.LADDER_SHUFFLED -> R.string.savings_goals_strategy_ladder_shuffled_desc
    SavingsStrategy.BOARD -> R.string.savings_goals_strategy_board_desc
    SavingsStrategy.ROULETTE -> R.string.savings_goals_strategy_roulette_desc
}

/** Todas menos el fijo usan el incremento de escalera (tablero y ruleta reparten los montos de la escalera). */
fun usesLadderStep(strategy: SavingsStrategy): Boolean = strategy != SavingsStrategy.FIXED

@StringRes
fun goalStatusLabelRes(status: SavingsGoalStatus): Int = when (status) {
    SavingsGoalStatus.ACTIVE -> R.string.savings_goals_status_active
    SavingsGoalStatus.COMPLETED -> R.string.savings_goals_status_completed
    SavingsGoalStatus.CANCELLED -> R.string.savings_goals_status_cancelled
}

/**
 * «Quincenal (15 y fin de mes)» / «Mensual, día 10». Las plantillas llegan resueltas de
 * strings.xml para poder probarlo sin Context (mismo patrón que frequencyDescription).
 */
fun savingsFrequencyDescription(
    frequency: SavingsFrequency,
    dayOfMonth: Int?,
    semimonthlyLabel: String,
    monthlyTemplate: String,
): String = when (frequency) {
    SavingsFrequency.SEMIMONTHLY -> semimonthlyLabel
    SavingsFrequency.MONTHLY -> String.format(Locale.ROOT, monthlyTemplate, dayOfMonth ?: 1)
}

// --- Periodos ---

/** Cómo se pinta un periodo. «Atrasado» no se guarda: es pendiente con fecha anterior a hoy. */
enum class PeriodDisplayStatus { PENDING, OVERDUE, PAID, COVERED }

/**
 * Además del `overdue` del backend se compara con [today]: la meta puede venir del caché
 * offline de hace días, y un periodo que vencía ayer ya está atrasado aunque el JSON diga que no.
 */
fun periodDisplayStatus(period: SavingsPeriod, today: LocalDate): PeriodDisplayStatus = when (period.status) {
    SavingsSlotStatus.PAID -> PeriodDisplayStatus.PAID
    SavingsSlotStatus.COVERED -> PeriodDisplayStatus.COVERED
    SavingsSlotStatus.PENDING ->
        if (period.overdue || LocalDate.parse(period.dueDate).isBefore(today)) PeriodDisplayStatus.OVERDUE else PeriodDisplayStatus.PENDING
}

@StringRes
fun periodStatusLabelRes(status: PeriodDisplayStatus): Int = when (status) {
    PeriodDisplayStatus.PENDING -> R.string.savings_goals_period_pending
    PeriodDisplayStatus.OVERDUE -> R.string.savings_goals_period_overdue
    PeriodDisplayStatus.PAID -> R.string.savings_goals_period_paid
    PeriodDisplayStatus.COVERED -> R.string.savings_goals_period_covered
}

/** Lo que falta antes de poder aportar a un periodo pendiente. */
enum class PeriodAction { CONTRIBUTE, SPIN, PICK_CELL, NONE }

fun periodAction(goal: SavingsGoal, period: SavingsPeriod): PeriodAction = when {
    goal.status != SavingsGoalStatus.ACTIVE || period.status != SavingsSlotStatus.PENDING -> PeriodAction.NONE
    goal.strategy == SavingsStrategy.ROULETTE && period.cellId == null -> PeriodAction.SPIN
    goal.strategy == SavingsStrategy.BOARD && period.cellId == null -> PeriodAction.PICK_CELL
    else -> PeriodAction.CONTRIBUTE
}

fun pendingPeriods(goal: SavingsGoal): List<SavingsPeriod> = goal.periods.filter { it.status == SavingsSlotStatus.PENDING }

/** Casillas de la ruleta que aún no se sortean: las que pinta la rueda. */
fun unspunCellCount(goal: SavingsGoal): Int = goal.cells.count { it.status == SavingsSlotStatus.PENDING && it.periodId == null }

// --- Aportación ---

/** Destino de una meta: cuentas de ahorro activas. */
fun eligibleGoalAccounts(accounts: List<Account>): List<Account> =
    accounts.filter { it.type == AccountType.SAVINGS && it.status == AccountStatus.ACTIVE }

/** Origen de una aportación: débito o ahorro activa, distinta de la de la meta y en su moneda. */
fun eligibleSourceAccounts(accounts: List<Account>, goal: SavingsGoal): List<Account> = accounts.filter {
    it.status == AccountStatus.ACTIVE &&
        (it.type == AccountType.DEBIT || it.type == AccountType.SAVINGS) &&
        it.id != goal.accountId &&
        it.currency == goal.currency
}

/** Monto sugerido: lo que toca en el periodo o, en tablero, lo de la casilla elegida. */
fun suggestedContribution(goal: SavingsGoal, period: SavingsPeriod, cellId: String?): Double? =
    period.amount ?: cellId?.let { id -> goal.cells.firstOrNull { it.id == id }?.amount }

private const val MAX_AMOUNT_DECIMALS = 2

/** "1,250.5" → 1250.5; null si no es un número positivo con máximo dos decimales. */
fun parseAmount(text: String): Double? {
    val value = text.trim().replace(",", "").toBigDecimalOrNull() ?: return null
    if (value.signum() <= 0 || value.stripTrailingZeros().scale() > MAX_AMOUNT_DECIMALS) return null
    return value.toDouble()
}

/** La meta es en pesos enteros: "24,000" → 24000; null si trae centavos o no es positiva. */
fun parseWholeAmount(text: String): Long? {
    val value = text.trim().replace(",", "").toBigDecimalOrNull() ?: return null
    if (value.signum() <= 0 || value.stripTrailingZeros().scale() > 0) return null
    return value.toLong()
}

/** Aviso al cambiar el monto sugerido: lo que falte se reparte en lo pendiente; lo de más es ahorro extra (regla 5 de B16). */
sealed interface ContributionNotice {
    /** Es la última aportación pendiente y cubre lo que falta: la meta queda cumplida. */
    data object CompletesGoal : ContributionNotice

    /** Aporta [extra] de más: las aportaciones pendientes no cambian. */
    data class ExtraSavings(val extra: Double) : ContributionNotice

    /** Aporta [shortfall] de menos. [perSlot] es aproximado: el backend reparte en pesos enteros y el residuo va a una casilla. */
    data class Redistributes(val shortfall: Double, val pendingSlots: Int, val perSlot: Double) : ContributionNotice
}

private const val CENT = 0.005

fun contributionNotice(goal: SavingsGoal, period: SavingsPeriod, cellId: String?, amount: Double): ContributionNotice? {
    val suggested = suggestedContribution(goal, period, cellId) ?: return null
    val chosenCell = period.cellId ?: cellId
    val others = goal.cells.count { it.status == SavingsSlotStatus.PENDING && it.id != chosenCell }
    val delta = amount - suggested
    return when {
        others == 0 -> ContributionNotice.CompletesGoal.takeIf { delta > -CENT || amount >= goal.remainingAmount - CENT }
        abs(delta) < CENT -> null
        delta > 0 -> ContributionNotice.ExtraSavings(delta)
        else -> ContributionNotice.Redistributes(shortfall = -delta, pendingSlots = others, perSlot = -delta / others)
    }
}

// --- Asistente ---

/** Alturas relativas de la minigráfica: cada monto sobre el mayor (0..1). */
fun barFractions(amounts: List<Double>): List<Float> {
    val max = amounts.maxOrNull()?.takeIf { it > 0 } ?: return amounts.map { 0f }
    return amounts.map { (it / max).toFloat() }
}

/** El incremento elegido, dentro de 0..máximo (el backend rechaza uno mayor). */
fun clampLadderStep(step: Long, maxStep: Long): Long = step.coerceIn(0, maxOf(0, maxStep))

fun Double.toWholePesos(): Long = BigDecimal.valueOf(this).toLong()

/** "$24,000" o "$1,500 USD": el código solo cuando no es la moneda de siempre. */
fun goalMoney(amount: Double, currency: String): String =
    if (currency == "MXN") formatAmount(amount) else "${formatAmount(amount)} $currency"
