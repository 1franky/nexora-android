package com.nexora.android.data.savingsgoal

import com.nexora.android.data.account.AccountType
import com.nexora.android.data.notification.Notification
import com.nexora.android.data.notification.NotificationType
import com.nexora.android.data.transaction.Transaction
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Compatibilidad con el contrato B16 usando el mismo Json que Retrofit (AppContainer). */
class SavingsGoalSerializationTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `parsea un SavingsGoalResponse de ruleta con montos ocultos`() {
        val raw = """
            {"id":"g1","name":"Viaje","accountId":"acc-s","accountName":"Ahorro Nu","accountType":"SAVINGS","currency":"MXN",
             "targetAmount":24000,"contributedAmount":1000.00,"remainingAmount":23000.00,"percent":4.17,"status":"ACTIVE",
             "strategy":"ROULETTE","frequency":"SEMIMONTHLY","dayOfMonth":null,"startDate":"2027-01-01","endDate":"2027-12-31",
             "ladderStep":75,"streak":1,"periodCount":24,"paidPeriodCount":1,
             "nextPeriod":{"id":"p2","number":2,"dueDate":"2027-01-31","status":"PENDING","overdue":true,"cellId":null,"amount":null,"contributions":[]},
             "periods":[
               {"id":"p1","number":1,"dueDate":"2027-01-15","status":"PAID","overdue":false,"cellId":"c3","amount":1000.00,
                "contributions":[{"id":"k1","fromAccountId":"acc-d","amount":1000.00,"date":"2027-01-15","transferGroupId":"tg1"}]},
               {"id":"p2","number":2,"dueDate":"2027-01-31","status":"PENDING","overdue":true,"cellId":null,"amount":null,"contributions":[]}
             ],
             "cells":[
               {"id":"c1","position":1,"amount":null,"status":"PENDING","periodId":null},
               {"id":"c3","position":3,"amount":1000.00,"status":"PAID","periodId":"p1"}
             ],
             "createdAt":"2026-12-11T18:00:00.123Z","campoFuturo":1}
        """.trimIndent()

        val goal = json.decodeFromString<SavingsGoal>(raw)

        assertEquals(SavingsStrategy.ROULETTE, goal.strategy)
        assertEquals(SavingsFrequency.SEMIMONTHLY, goal.frequency)
        assertEquals(AccountType.SAVINGS, goal.accountType)
        assertEquals(24000.0, goal.targetAmount, 0.0)
        assertNull(goal.dayOfMonth)
        assertTrue(goal.nextPeriod!!.overdue)
        assertNull(goal.nextPeriod!!.amount)
        assertEquals(SavingsSlotStatus.PAID, goal.periods.first().status)
        assertEquals("tg1", goal.periods.first().contributions.single().transferGroupId)
        assertNull(goal.cells.first().amount)
        assertEquals("p1", goal.cells.last().periodId)
    }

    @Test
    fun `parsea la vista previa con sus seis planes`() {
        val raw = """
            {"periodCount":2,"dates":["2027-01-15","2027-01-31"],"ladderStep":25,"maxLadderStep":98,"seed":-1234,
             "plans":[
               {"strategy":"FIXED","amounts":[50,50],"minAmount":50,"maxAmount":50},
               {"strategy":"LADDER_UP","amounts":[38,62],"minAmount":38,"maxAmount":62},
               {"strategy":"LADDER_DOWN","amounts":[62,38],"minAmount":38,"maxAmount":62},
               {"strategy":"LADDER_SHUFFLED","amounts":[62,38],"minAmount":38,"maxAmount":62},
               {"strategy":"BOARD","amounts":[38,62],"minAmount":38,"maxAmount":62},
               {"strategy":"ROULETTE","amounts":[38,62],"minAmount":38,"maxAmount":62}
             ]}
        """.trimIndent()

        val preview = json.decodeFromString<SavingsPlanPreview>(raw)

        assertEquals(-1234, preview.seed)
        assertEquals(98.0, preview.maxLadderStep, 0.0)
        assertEquals(SavingsStrategy.entries, preview.plans.map { it.strategy })
        assertEquals(listOf(62.0, 38.0), preview.plans[2].amounts)
    }

    @Test
    fun `la peticion de alta manda pesos enteros y omite lo opcional`() {
        val request = SavingsGoalRequest(
            name = "Viaje", accountId = "acc-s", strategy = SavingsStrategy.FIXED, targetAmount = 24000,
            frequency = SavingsFrequency.SEMIMONTHLY, startDate = "2027-01-01", endDate = "2027-12-31",
        )
        val encoded = json.encodeToString(request)
        val obj = json.parseToJsonElement(encoded).jsonObject

        assertEquals("24000", obj["targetAmount"].toString())
        assertFalse("dayOfMonth" in obj)
        assertFalse("seed" in obj)
    }

    @Test
    fun `transaccion de aportacion trae savingsGoalId y una normal no`() {
        val contribution = """{"id":"t1","accountId":"a1","type":"TRANSFER","amount":1000,"balanceEffect":1000,
            "date":"2027-01-15","counterAccountId":"a2","savingsGoalId":"g1"}"""
        val plain = """{"id":"t2","accountId":"a1","type":"EXPENSE","amount":10,"balanceEffect":-10,"date":"2027-01-15"}"""

        assertEquals("g1", json.decodeFromString<Transaction>(contribution).savingsGoalId)
        assertNull(json.decodeFromString<Transaction>(plain).savingsGoalId)
    }

    @Test
    fun `los tipos de notificacion de metas se reconocen`() {
        val raw = """[
            {"id":"n1","type":"SAVINGS_CONTRIBUTION_DUE_SOON","title":"t","message":"m","relatedEntityId":"p1","status":"UNREAD","createdAt":"2027-01-12T08:00:00Z"},
            {"id":"n2","type":"SAVINGS_CONTRIBUTION_DUE","title":"t","message":"m","relatedEntityId":"p1","status":"UNREAD","createdAt":"2027-01-15T08:00:00Z"},
            {"id":"n3","type":"SAVINGS_GOAL_COMPLETED","title":"t","message":"m","relatedEntityId":"g1","status":"READ","createdAt":"2027-12-31T08:00:00Z"}
        ]"""
        val types = json.decodeFromString<List<Notification>>(raw).map { it.type }

        assertEquals(
            listOf(NotificationType.SAVINGS_CONTRIBUTION_DUE_SOON, NotificationType.SAVINGS_CONTRIBUTION_DUE, NotificationType.SAVINGS_GOAL_COMPLETED),
            types,
        )
    }
}
