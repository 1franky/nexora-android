package com.nexora.android.data.savingsgoal

import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

interface SavingsGoalApi {
    /** Los 6 planes para una meta y plazo, sin guardar nada. */
    @POST("savings-goals/preview")
    suspend fun preview(@Body request: SavingsPlanPreviewRequest): SavingsPlanPreview

    @GET("savings-goals")
    suspend fun list(): List<SavingsGoal>

    @GET("savings-goals/{id}")
    suspend fun get(@Path("id") id: String): SavingsGoal

    @POST("savings-goals")
    suspend fun create(
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body request: SavingsGoalRequest,
    ): SavingsGoal

    @PUT("savings-goals/{id}")
    suspend fun update(@Path("id") id: String, @Body request: SavingsGoalUpdateRequest): SavingsGoal

    /** 204: baja lógica — las transferencias ya hechas se conservan. */
    @DELETE("savings-goals/{id}")
    suspend fun cancel(@Path("id") id: String)

    /** 201 con la meta actualizada; crea la transferencia de la cuenta de origen a la de la meta. */
    @POST("savings-goals/{id}/contributions")
    suspend fun contribute(
        @Path("id") id: String,
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body request: ContributionRequest,
    ): SavingsGoal

    /** Borra también la transferencia; el periodo vuelve a quedar pendiente. */
    @DELETE("savings-goals/{id}/contributions/{contributionId}")
    suspend fun deleteContribution(@Path("id") id: String, @Path("contributionId") contributionId: String): SavingsGoal

    /** Solo ROULETTE: sortea el monto del periodo entre los que quedan. */
    @POST("savings-goals/{id}/periods/{periodId}/spin")
    suspend fun spin(@Path("id") id: String, @Path("periodId") periodId: String): SavingsGoal
}
