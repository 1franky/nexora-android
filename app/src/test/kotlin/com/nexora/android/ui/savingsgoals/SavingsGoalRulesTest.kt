package com.nexora.android.ui.savingsgoals

import com.nexora.android.R
import com.nexora.android.data.account.Account
import com.nexora.android.data.account.AccountStatus
import com.nexora.android.data.account.AccountType
import com.nexora.android.data.savingsgoal.SavingsCell
import com.nexora.android.data.savingsgoal.SavingsFrequency
import com.nexora.android.data.savingsgoal.SavingsGoal
import com.nexora.android.data.savingsgoal.SavingsGoalStatus
import com.nexora.android.data.savingsgoal.SavingsPeriod
import com.nexora.android.data.savingsgoal.SavingsSlotStatus
import com.nexora.android.data.savingsgoal.SavingsStrategy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

private fun period(
    id: String,
    dueDate: String,
    status: SavingsSlotStatus = SavingsSlotStatus.PENDING,
    overdue: Boolean = false,
    cellId: String? = "c-$id",
    amount: Double? = 1000.0,
) = SavingsPeriod(id = id, number = id.removePrefix("p").toInt(), dueDate = dueDate, status = status, overdue = overdue, cellId = cellId, amount = amount)

private fun cell(id: String, amount: Double?, status: SavingsSlotStatus = SavingsSlotStatus.PENDING, periodId: String? = null) =
    SavingsCell(id = id, position = id.removePrefix("c").toIntOrNull() ?: 0, amount = amount, status = status, periodId = periodId)

private fun goal(
    strategy: SavingsStrategy = SavingsStrategy.FIXED,
    status: SavingsGoalStatus = SavingsGoalStatus.ACTIVE,
    periods: List<SavingsPeriod> = emptyList(),
    cells: List<SavingsCell> = emptyList(),
    remaining: Double = 3000.0,
) = SavingsGoal(
    id = "g1", name = "Viaje", accountId = "acc-s", accountName = "Ahorro", accountType = AccountType.SAVINGS, currency = "MXN",
    targetAmount = 4000.0, contributedAmount = 4000.0 - remaining, remainingAmount = remaining, percent = 25.0, status = status,
    strategy = strategy, frequency = SavingsFrequency.SEMIMONTHLY, startDate = "2027-01-01", endDate = "2027-02-28",
    periodCount = periods.size, paidPeriodCount = periods.count { it.status == SavingsSlotStatus.PAID },
    periods = periods, cells = cells, createdAt = "2026-12-11T00:00:00Z",
)

private fun account(id: String, type: AccountType, currency: String = "MXN", status: AccountStatus = AccountStatus.ACTIVE) = Account(
    id = id, name = id, type = type, currency = currency, balance = 0.0, includeInAvailableBalance = true, includeInNetWorth = true, status = status,
)

class SavingsGoalRulesTest {

    // --- Plazos ---

    @Test
    fun `en noviembre y diciembre se propone el año siguiente completo`() {
        val today = LocalDate.of(2026, 12, 11)
        assertTrue(proposesNextYear(today))
        assertTrue(proposesNextYear(LocalDate.of(2026, 11, 1)))
        assertEquals(2027, proposedGoalYear(today))
        assertEquals(TermRange(LocalDate.of(2027, 1, 1), LocalDate.of(2027, 12, 31)), annualTerm(today))
    }

    @Test
    fun `antes de noviembre el anual es lo que queda del año en curso`() {
        val today = LocalDate.of(2026, 10, 31)
        assertFalse(proposesNextYear(today))
        assertEquals(TermRange(today, LocalDate.of(2026, 12, 31)), annualTerm(today))
    }

    @Test
    fun `el semestral dura seis meses desde el inicio con fin inclusive`() {
        assertEquals(LocalDate.of(2027, 6, 30), semiannualTerm(LocalDate.of(2027, 1, 1)).end)
        // 31 ago + 6 meses = 28 feb (sin 31): el fin inclusive es el día anterior.
        assertEquals(LocalDate.of(2027, 2, 27), semiannualTerm(LocalDate.of(2026, 8, 31)).end)
        assertEquals(LocalDate.of(2027, 4, 14), semiannualTerm(LocalDate.of(2026, 10, 15)).end)
    }

    @Test
    fun `termRange elige segun el plazo y el personalizado puede quedar invalido`() {
        val today = LocalDate.of(2026, 12, 11)
        val start = LocalDate.of(2027, 3, 1)
        val end = LocalDate.of(2027, 2, 1)
        assertEquals(annualTerm(today), termRange(GoalTerm.ANNUAL, today, start, end))
        assertEquals(semiannualTerm(LocalDate.of(2027, 1, 1)), termRange(GoalTerm.SEMIANNUAL, today, start, end))
        val custom = termRange(GoalTerm.CUSTOM, today, start, end)
        assertEquals(TermRange(start, end), custom)
        assertFalse(custom.isValid)
        assertTrue(TermRange(start, start).isValid)
    }

    // --- Lista ---

    @Test
    fun `el asistente se abre solo si no hay metas activas`() {
        assertTrue(shouldOpenWizard(emptyList()))
        assertTrue(shouldOpenWizard(listOf(goal(status = SavingsGoalStatus.COMPLETED), goal(status = SavingsGoalStatus.CANCELLED))))
        assertFalse(shouldOpenWizard(listOf(goal(status = SavingsGoalStatus.CANCELLED), goal())))
    }

    @Test
    fun `las metas activas van primero y las canceladas al final`() {
        val cancelled = goal(status = SavingsGoalStatus.CANCELLED)
        val completed = goal(status = SavingsGoalStatus.COMPLETED)
        val active = goal()
        assertEquals(listOf(active, completed, cancelled), sortGoals(listOf(cancelled, completed, active)))
    }

    // --- Etiquetas ---

    @Test
    fun `cada plan tiene su nombre`() {
        assertEquals(
            listOf(
                R.string.savings_goals_strategy_fixed,
                R.string.savings_goals_strategy_ladder_up,
                R.string.savings_goals_strategy_ladder_down,
                R.string.savings_goals_strategy_ladder_shuffled,
                R.string.savings_goals_strategy_board,
                R.string.savings_goals_strategy_roulette,
            ),
            STRATEGY_ORDER.map { strategyLabelRes(it) },
        )
        assertEquals(6, STRATEGY_ORDER.map { strategyDescriptionRes(it) }.distinct().size)
    }

    @Test
    fun `solo el plan fijo ignora el incremento de escalera`() {
        assertFalse(usesLadderStep(SavingsStrategy.FIXED))
        SavingsStrategy.entries.filter { it != SavingsStrategy.FIXED }.forEach { assertTrue(it.name, usesLadderStep(it)) }
    }

    @Test
    fun `descripcion de la frecuencia`() {
        assertEquals("Quincenal", savingsFrequencyDescription(SavingsFrequency.SEMIMONTHLY, null, "Quincenal", "Mensual, cada día %1\$d"))
        assertEquals("Mensual, cada día 31", savingsFrequencyDescription(SavingsFrequency.MONTHLY, 31, "Quincenal", "Mensual, cada día %1\$d"))
    }

    @Test
    fun `etiqueta de estado de meta y de periodo`() {
        assertEquals(R.string.savings_goals_status_completed, goalStatusLabelRes(SavingsGoalStatus.COMPLETED))
        assertEquals(R.string.savings_goals_period_overdue, periodStatusLabelRes(PeriodDisplayStatus.OVERDUE))
        assertEquals(R.string.savings_goals_period_covered, periodStatusLabelRes(PeriodDisplayStatus.COVERED))
    }

    // --- Periodos ---

    @Test
    fun `estado de periodo pendiente, atrasado, pagado y cubierto`() {
        val today = LocalDate.of(2027, 1, 20)
        assertEquals(PeriodDisplayStatus.PENDING, periodDisplayStatus(period("p1", "2027-01-31"), today))
        assertEquals(PeriodDisplayStatus.PENDING, periodDisplayStatus(period("p1", "2027-01-20"), today))
        assertEquals(PeriodDisplayStatus.OVERDUE, periodDisplayStatus(period("p1", "2027-01-15", overdue = true), today))
        // Desde el caché offline: el backend aún no lo marcaba atrasado, pero ya pasó la fecha.
        assertEquals(PeriodDisplayStatus.OVERDUE, periodDisplayStatus(period("p1", "2027-01-19"), today))
        assertEquals(PeriodDisplayStatus.PAID, periodDisplayStatus(period("p1", "2027-01-15", SavingsSlotStatus.PAID), today))
        assertEquals(PeriodDisplayStatus.COVERED, periodDisplayStatus(period("p1", "2027-01-15", SavingsSlotStatus.COVERED), today))
    }

    @Test
    fun `accion de un periodo segun el plan`() {
        val pending = period("p1", "2027-01-15", cellId = null, amount = null)
        assertEquals(PeriodAction.SPIN, periodAction(goal(SavingsStrategy.ROULETTE), pending))
        assertEquals(PeriodAction.PICK_CELL, periodAction(goal(SavingsStrategy.BOARD), pending))
        assertEquals(PeriodAction.CONTRIBUTE, periodAction(goal(SavingsStrategy.ROULETTE), period("p1", "2027-01-15")))
        assertEquals(PeriodAction.CONTRIBUTE, periodAction(goal(SavingsStrategy.LADDER_UP), period("p1", "2027-01-15")))
        assertEquals(PeriodAction.NONE, periodAction(goal(), period("p1", "2027-01-15", SavingsSlotStatus.PAID)))
        assertEquals(PeriodAction.NONE, periodAction(goal(status = SavingsGoalStatus.CANCELLED), period("p1", "2027-01-15")))
    }

    @Test
    fun `la ruleta cuenta solo las casillas sin sortear`() {
        val g = goal(
            SavingsStrategy.ROULETTE,
            cells = listOf(
                cell("c1", null),
                cell("c2", null),
                cell("c3", 500.0, periodId = "p1"),
                cell("c4", 700.0, SavingsSlotStatus.PAID, "p2"),
            ),
        )
        assertEquals(2, unspunCellCount(g))
    }

    // --- Aportación ---

    @Test
    fun `cuentas destino y de origen elegibles`() {
        val accounts = listOf(
            account("acc-s", AccountType.SAVINGS),
            account("otra-s", AccountType.SAVINGS),
            account("deb", AccountType.DEBIT),
            account("deb-usd", AccountType.DEBIT, currency = "USD"),
            account("deb-arch", AccountType.DEBIT, status = AccountStatus.ARCHIVED),
            account("tdc", AccountType.CREDIT_CARD),
            account("afore", AccountType.AFORE),
            account("s-arch", AccountType.SAVINGS, status = AccountStatus.ARCHIVED),
        )
        assertEquals(listOf("acc-s", "otra-s"), eligibleGoalAccounts(accounts).map { it.id })
        assertEquals(listOf("otra-s", "deb"), eligibleSourceAccounts(accounts, goal()).map { it.id })
    }

    @Test
    fun `monto sugerido del periodo o de la casilla del tablero`() {
        val board = goal(SavingsStrategy.BOARD, cells = listOf(cell("c1", 250.0), cell("c2", 750.0)))
        val open = period("p1", "2027-01-15", cellId = null, amount = null)
        assertEquals(750.0, suggestedContribution(board, open, "c2")!!, 0.0)
        assertNull(suggestedContribution(board, open, null))
        assertEquals(1000.0, suggestedContribution(goal(), period("p1", "2027-01-15"), null)!!, 0.0)
    }

    @Test
    fun `parseo de montos`() {
        assertEquals(1250.5, parseAmount(" 1,250.50 ")!!, 0.0)
        assertNull(parseAmount("0"))
        assertNull(parseAmount("1.234"))
        assertNull(parseAmount("abc"))
        assertEquals(24000L, parseWholeAmount("24,000"))
        assertEquals(24000L, parseWholeAmount("24000.00"))
        assertNull(parseWholeAmount("24000.5"))
        assertNull(parseWholeAmount("-5"))
    }

    @Test
    fun `aviso de reajuste al aportar de mas o de menos`() {
        val p1 = period("p1", "2027-01-15", cellId = "c1")
        val g = goal(
            periods = listOf(p1),
            cells = listOf(cell("c1", 1000.0), cell("c2", 1000.0), cell("c3", 1000.0), cell("c4", 1000.0, SavingsSlotStatus.PAID)),
            remaining = 3000.0,
        )
        assertNull(contributionNotice(g, p1, null, 1000.0))
        assertEquals(ContributionNotice.ExtraSavings(200.0), contributionNotice(g, p1, null, 1200.0))
        assertEquals(ContributionNotice.Redistributes(shortfall = 300.0, pendingSlots = 2, perSlot = 150.0), contributionNotice(g, p1, null, 700.0))
        // Cubrir lo que falta con periodos pendientes no cierra la meta: sigue siendo ahorro extra.
        assertEquals(ContributionNotice.ExtraSavings(2000.0), contributionNotice(g, p1, null, 3000.0))

        val last = goal(
            periods = listOf(p1),
            cells = listOf(cell("c1", 1000.0), cell("c2", 1000.0, SavingsSlotStatus.PAID)),
            remaining = 900.0,
        )
        assertEquals(ContributionNotice.CompletesGoal, contributionNotice(last, p1, null, 1000.0))
        assertEquals(ContributionNotice.CompletesGoal, contributionNotice(last, p1, null, 900.0))
        assertNull(contributionNotice(last, p1, null, 800.0))
    }

    // --- Asistente ---

    @Test
    fun `alturas de la minigrafica relativas al monto mayor`() {
        assertEquals(listOf(0.25f, 0.5f, 1f), barFractions(listOf(100.0, 200.0, 400.0)))
        assertEquals(listOf(0f, 0f), barFractions(listOf(0.0, 0.0)))
        assertEquals(emptyList<Float>(), barFractions(emptyList()))
    }

    @Test
    fun `el incremento queda entre cero y el maximo`() {
        assertEquals(0L, clampLadderStep(-5, 98))
        assertEquals(98L, clampLadderStep(150, 98))
        assertEquals(25L, clampLadderStep(25, 98))
        assertEquals(0L, clampLadderStep(25, 0))
    }

    @Test
    fun `montos de la meta con la moneda solo si no es MXN`() {
        assertEquals("$24,000", goalMoney(24000.0, "MXN"))
        assertEquals("$1,500.50 USD", goalMoney(1500.5, "USD"))
    }
}
