package com.nexora.android.ui.savingsgoals

import com.nexora.android.data.savingsgoal.SavingsFrequency
import com.nexora.android.data.savingsgoal.SavingsPlanOption
import com.nexora.android.data.savingsgoal.SavingsPlanPreview
import com.nexora.android.data.savingsgoal.SavingsStrategy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class NewSavingsGoalStateTest {

    private val today = LocalDate.of(2026, 12, 11)
    private val preview = SavingsPlanPreview(
        periodCount = 2, dates = listOf("2027-01-15", "2027-01-31"), ladderStep = 25.0, maxLadderStep = 98.0, seed = 42,
        plans = SavingsStrategy.entries.map { SavingsPlanOption(it, listOf(50.0, 50.0), 50.0, 50.0) },
    )

    @Test
    fun `paso 1 pide meta en pesos enteros y un plazo valido`() {
        val base = NewSavingsGoalState(today)
        assertFalse(base.step1Valid)
        assertTrue(base.copy(target = "24,000").step1Valid)
        assertFalse(base.copy(target = "24000.50").step1Valid)
        val badCustom = base.copy(target = "1000", term = GoalTerm.CUSTOM, customStart = LocalDate.of(2027, 5, 1), customEnd = LocalDate.of(2027, 4, 1))
        assertFalse(badCustom.step1Valid)
    }

    @Test
    fun `paso 2 pide cuenta y, si es mensual, un dia de 1 a 31`() {
        val base = NewSavingsGoalState(today, step = 2, target = "1000")
        assertFalse(base.step2Valid)
        assertTrue(base.copy(accountId = "acc-s").step2Valid)
        val monthly = base.copy(accountId = "acc-s", frequency = SavingsFrequency.MONTHLY)
        assertFalse(monthly.step2Valid)
        assertFalse(monthly.copy(dayOfMonth = "32").step2Valid)
        assertTrue(monthly.copy(dayOfMonth = "31").step2Valid)
    }

    @Test
    fun `la vista previa solo lleva el dia en mensual`() {
        val semimonthly = NewSavingsGoalState(today, target = "24000", dayOfMonth = "10").previewRequest(ladderStep = null, seed = null)!!
        assertNull(semimonthly.dayOfMonth)
        assertEquals("2027-01-01", semimonthly.startDate)
        assertEquals("2027-12-31", semimonthly.endDate)

        val monthly = NewSavingsGoalState(today, target = "6000", term = GoalTerm.SEMIANNUAL, frequency = SavingsFrequency.MONTHLY, dayOfMonth = "10")
            .previewRequest(ladderStep = 25, seed = 7)!!
        assertEquals(10, monthly.dayOfMonth)
        assertEquals("2027-06-30", monthly.endDate)
        assertEquals(25L, monthly.ladderStep)
        assertEquals(7, monthly.seed)
    }

    @Test
    fun `el alta manda el seed solo en escalera sorpresa y el incremento salvo en fijo`() {
        val ready = NewSavingsGoalState(today, step = 4, target = "24000", accountId = "acc-s", preview = preview, name = "  Viaje  ")

        val shuffled = ready.copy(strategy = SavingsStrategy.LADDER_SHUFFLED).createRequest()!!
        assertEquals(42, shuffled.seed)
        assertEquals(25L, shuffled.ladderStep)
        assertEquals("Viaje", shuffled.name)

        val board = ready.copy(strategy = SavingsStrategy.BOARD).createRequest()!!
        assertNull(board.seed)
        assertEquals(25L, board.ladderStep)

        val fixed = ready.copy(strategy = SavingsStrategy.FIXED).createRequest()!!
        assertNull(fixed.seed)
        assertNull(fixed.ladderStep)
    }

    @Test
    fun `pasos 3 y 4 piden plan elegido y nombre`() {
        val step3 = NewSavingsGoalState(today, step = 3, preview = preview)
        assertFalse(step3.canContinue)
        assertTrue(step3.copy(strategy = SavingsStrategy.ROULETTE).canContinue)
        assertFalse(step3.copy(strategy = SavingsStrategy.ROULETTE, previewLoading = true).canContinue)

        val step4 = NewSavingsGoalState(today, step = 4, name = " ")
        assertFalse(step4.canContinue)
        assertTrue(step4.copy(name = "Viaje").canContinue)
        assertFalse(step4.copy(name = "x".repeat(SAVINGS_GOAL_NAME_MAX + 1)).canContinue)
        assertFalse(step4.copy(name = "Viaje", isSaving = true).canContinue)
    }
}
