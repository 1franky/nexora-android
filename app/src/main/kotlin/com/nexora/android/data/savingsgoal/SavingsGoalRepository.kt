package com.nexora.android.data.savingsgoal

import com.nexora.android.data.common.apiCall
import com.nexora.android.data.offline.OfflineCache
import com.nexora.android.data.offline.cachedApiCall
import java.util.UUID

private const val CACHE_KEY_LIST = "savings-goals"
private fun cacheKeyGoal(id: String) = "savings-goals:$id"

/**
 * Metas de ahorro (A17). Offline (A8): la lista y el detalle se leen del caché
 * sin conexión; las escrituras NO se encolan — igual que los cargos programados:
 * una aportación mueve dinero entre cuentas y reparte diferencias en lo
 * pendiente, así que el usuario tiene que ver el resultado real del backend.
 */
class SavingsGoalRepository(
    private val savingsGoalApi: SavingsGoalApi,
    private val offlineCache: OfflineCache,
) {
    suspend fun list(fallbackError: String): List<SavingsGoal> =
        cachedApiCall(offlineCache, CACHE_KEY_LIST, fallbackError) { savingsGoalApi.list() }

    suspend fun get(id: String, fallbackError: String): SavingsGoal =
        cachedApiCall(offlineCache, cacheKeyGoal(id), fallbackError) { savingsGoalApi.get(id) }

    suspend fun preview(request: SavingsPlanPreviewRequest, fallbackError: String): SavingsPlanPreview =
        apiCall(fallbackError) { savingsGoalApi.preview(request) }

    /** Idempotency-Key nueva por intento (IdempotencyFilter en nexora-api): un doble toque no crea dos metas. */
    suspend fun create(request: SavingsGoalRequest, fallbackError: String): SavingsGoal =
        apiCall(fallbackError) { savingsGoalApi.create(UUID.randomUUID().toString(), request) }

    suspend fun update(id: String, request: SavingsGoalUpdateRequest, fallbackError: String): SavingsGoal =
        apiCall(fallbackError) { savingsGoalApi.update(id, request) }

    suspend fun cancel(id: String, fallbackError: String) {
        apiCall(fallbackError) { savingsGoalApi.cancel(id) }
    }

    /** Idempotency-Key: un reintento tras una respuesta perdida no debe duplicar la transferencia. */
    suspend fun contribute(id: String, request: ContributionRequest, fallbackError: String): SavingsGoal =
        apiCall(fallbackError) { savingsGoalApi.contribute(id, UUID.randomUUID().toString(), request) }

    suspend fun deleteContribution(id: String, contributionId: String, fallbackError: String): SavingsGoal =
        apiCall(fallbackError) { savingsGoalApi.deleteContribution(id, contributionId) }

    suspend fun spin(id: String, periodId: String, fallbackError: String): SavingsGoal =
        apiCall(fallbackError) { savingsGoalApi.spin(id, periodId) }
}
