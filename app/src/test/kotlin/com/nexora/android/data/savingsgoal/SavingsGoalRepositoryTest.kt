package com.nexora.android.data.savingsgoal

import com.nexora.android.data.account.AccountType
import com.nexora.android.data.common.ApiException
import com.nexora.android.data.offline.FakeCachedResponseDao
import com.nexora.android.data.offline.OfflineCache
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.fail
import org.junit.Test
import java.io.IOException

internal fun sampleGoal(id: String = "g1", status: SavingsGoalStatus = SavingsGoalStatus.ACTIVE) = SavingsGoal(
    id = id, name = "Viaje", accountId = "acc-s", accountName = "Ahorro", accountType = AccountType.SAVINGS, currency = "MXN",
    targetAmount = 24000.0, contributedAmount = 0.0, remainingAmount = 24000.0, percent = 0.0, status = status,
    strategy = SavingsStrategy.FIXED, frequency = SavingsFrequency.SEMIMONTHLY, startDate = "2027-01-01", endDate = "2027-12-31",
    periodCount = 24, paidPeriodCount = 0, createdAt = "2026-12-11T00:00:00Z",
)

private class FakeSavingsGoalApi : SavingsGoalApi {
    var online = true
    val idempotencyKeys = mutableListOf<String>()

    private fun checkOnline() {
        if (!online) throw IOException("sin red")
    }

    override suspend fun preview(request: SavingsPlanPreviewRequest): SavingsPlanPreview = error("no usado")

    override suspend fun list(): List<SavingsGoal> {
        checkOnline()
        return listOf(sampleGoal("g1"), sampleGoal("g2"))
    }

    override suspend fun get(id: String): SavingsGoal {
        checkOnline()
        return sampleGoal(id)
    }

    override suspend fun create(idempotencyKey: String, request: SavingsGoalRequest): SavingsGoal {
        checkOnline()
        idempotencyKeys += idempotencyKey
        return sampleGoal("new")
    }

    override suspend fun update(id: String, request: SavingsGoalUpdateRequest): SavingsGoal = error("no usado")

    override suspend fun cancel(id: String) = checkOnline()

    override suspend fun contribute(id: String, idempotencyKey: String, request: ContributionRequest): SavingsGoal {
        checkOnline()
        idempotencyKeys += idempotencyKey
        return sampleGoal(id)
    }

    override suspend fun deleteContribution(id: String, contributionId: String): SavingsGoal = error("no usado")

    override suspend fun spin(id: String, periodId: String): SavingsGoal = error("no usado")
}

class SavingsGoalRepositoryTest {

    private val api = FakeSavingsGoalApi()
    private val repository = SavingsGoalRepository(api, OfflineCache(FakeCachedResponseDao(), Json { ignoreUnknownKeys = true }))

    @Test
    fun `sin conexion la lista y el detalle salen del cache`() = runTest {
        repository.list("error")
        repository.get("g7", "error")
        api.online = false

        assertEquals(listOf("g1", "g2"), repository.list("error").map { it.id })
        assertEquals("g7", repository.get("g7", "error").id)
    }

    @Test
    fun `las escrituras no se encolan sin conexion`() = runTest {
        api.online = false
        val contribution = ContributionRequest(periodId = "p1", fromAccountId = "acc-d")
        for (action in listOf<suspend () -> Unit>(
            { repository.contribute("g1", contribution, "sin conexión") },
            { repository.cancel("g1", "sin conexión") },
        )) {
            try {
                action()
                fail("debía fallar sin conexión")
            } catch (e: ApiException) {
                assertEquals("sin conexión", e.message)
            }
        }
    }

    @Test
    fun `cada alta y aportacion manda una Idempotency-Key nueva`() = runTest {
        val request = SavingsGoalRequest(
            name = "Viaje", accountId = "acc-s", strategy = SavingsStrategy.FIXED, targetAmount = 24000,
            frequency = SavingsFrequency.SEMIMONTHLY, startDate = "2027-01-01", endDate = "2027-12-31",
        )
        repository.create(request, "error")
        repository.contribute("g1", ContributionRequest(periodId = "p1", fromAccountId = "acc-d"), "error")

        assertEquals(2, api.idempotencyKeys.size)
        assertNotEquals(api.idempotencyKeys[0], api.idempotencyKeys[1])
    }
}
