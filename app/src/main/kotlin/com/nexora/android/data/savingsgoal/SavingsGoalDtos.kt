package com.nexora.android.data.savingsgoal

import com.nexora.android.data.account.AccountType
import kotlinx.serialization.Serializable

/**
 * Espejo de com.nexora.api.savingsgoal.web (nexora-api, B16): metas de ahorro.
 * Cada aportación es una transferencia manual a la cuenta de ahorro de la meta;
 * ver plan-metas-ahorro.md. Montos de meta y casillas en pesos enteros.
 */

/** SEMIMONTHLY = quincenal (días 15 y último del mes); MONTHLY = el [SavingsGoal.dayOfMonth] de cada mes. */
@Serializable
enum class SavingsFrequency { SEMIMONTHLY, MONTHLY }

@Serializable
enum class SavingsStrategy { FIXED, LADDER_UP, LADDER_DOWN, LADDER_SHUFFLED, BOARD, ROULETTE }

@Serializable
enum class SavingsGoalStatus { ACTIVE, COMPLETED, CANCELLED }

/** Estado de un periodo o casilla. COVERED = ya no hace falta para llegar a la meta. */
@Serializable
enum class SavingsSlotStatus { PENDING, PAID, COVERED }

@Serializable
data class SavingsPlanPreviewRequest(
    val targetAmount: Long,
    val frequency: SavingsFrequency,
    /** Solo para MONTHLY; el backend rechaza que venga en SEMIMONTHLY. */
    val dayOfMonth: Int? = null,
    val startDate: String,
    val endDate: String,
    /** Incremento de las escaleras; si se omite, el backend sugiere uno. */
    val ladderStep: Long? = null,
    /** Semilla del orden aleatorio; si se omite, el backend genera una. */
    val seed: Int? = null,
)

@Serializable
data class SavingsPlanOption(
    val strategy: SavingsStrategy,
    /** En el orden de los periodos (BOARD/ROULETTE: las casillas, de menor a mayor). */
    val amounts: List<Double>,
    val minAmount: Double,
    val maxAmount: Double,
)

@Serializable
data class SavingsPlanPreview(
    val periodCount: Int,
    val dates: List<String>,
    val ladderStep: Double,
    val maxLadderStep: Double,
    val seed: Int,
    val plans: List<SavingsPlanOption>,
)

@Serializable
data class SavingsGoalRequest(
    val name: String,
    val accountId: String,
    val strategy: SavingsStrategy,
    val targetAmount: Long,
    val frequency: SavingsFrequency,
    val dayOfMonth: Int? = null,
    val startDate: String,
    val endDate: String,
    val ladderStep: Long? = null,
    /** Para LADDER_SHUFFLED: la de la vista previa, para guardar el mismo orden que vio el usuario. */
    val seed: Int? = null,
)

/** Solo se editan nombre y meta: la cuenta destino y el plan son fijos. */
@Serializable
data class SavingsGoalUpdateRequest(val name: String, val targetAmount: Long)

@Serializable
data class ContributionRequest(
    val periodId: String,
    /** Cuenta DEBIT o SAVINGS activa, distinta de la de la meta y en su misma moneda. */
    val fromAccountId: String,
    /** null = el monto que toca; si es menor, lo que falta se reparte en lo pendiente; si es mayor, lo pendiente no cambia. */
    val amount: Double? = null,
    /** null = hoy. */
    val date: String? = null,
    /** Solo BOARD: la casilla que se tacha. */
    val cellId: String? = null,
)

@Serializable
data class SavingsContribution(
    val id: String,
    val fromAccountId: String,
    val amount: Double,
    val date: String,
    val transferGroupId: String,
)

@Serializable
data class SavingsPeriod(
    val id: String,
    val number: Int,
    val dueDate: String,
    val status: SavingsSlotStatus,
    /** Pendiente y con fecha anterior a hoy (lo calcula el backend). */
    val overdue: Boolean = false,
    val cellId: String? = null,
    /** Lo que toca (o lo aportado si está pagado). null en tablero sin elegir o ruleta sin girar. */
    val amount: Double? = null,
    val contributions: List<SavingsContribution> = emptyList(),
)

@Serializable
data class SavingsCell(
    val id: String,
    val position: Int,
    /** null en la ruleta mientras no se sortee. */
    val amount: Double? = null,
    val status: SavingsSlotStatus,
    val periodId: String? = null,
)

@Serializable
data class SavingsGoal(
    val id: String,
    val name: String,
    val accountId: String,
    val accountName: String,
    val accountType: AccountType,
    val currency: String,
    val targetAmount: Double,
    /** Suma de las aportaciones registradas (no el saldo de la cuenta). */
    val contributedAmount: Double,
    val remainingAmount: Double,
    val percent: Double,
    val status: SavingsGoalStatus,
    val strategy: SavingsStrategy,
    val frequency: SavingsFrequency,
    val dayOfMonth: Int? = null,
    val startDate: String,
    val endDate: String,
    val ladderStep: Double? = null,
    /** Periodos seguidos pagados a tiempo, hasta hoy. */
    val streak: Int = 0,
    val periodCount: Int,
    val paidPeriodCount: Int,
    /** El periodo pendiente más antiguo (puede estar atrasado); null si no queda ninguno. */
    val nextPeriod: SavingsPeriod? = null,
    val periods: List<SavingsPeriod> = emptyList(),
    val cells: List<SavingsCell> = emptyList(),
    val createdAt: String,
)
