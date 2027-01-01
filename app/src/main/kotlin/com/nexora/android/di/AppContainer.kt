package com.nexora.android.di

import android.content.Context
import com.nexora.android.BuildConfig
import com.nexora.android.data.auth.AuthApi
import com.nexora.android.data.auth.AuthAuthenticator
import com.nexora.android.data.auth.AuthInterceptor
import com.nexora.android.data.auth.AuthRepository
import com.nexora.android.data.auth.TokenStore
import com.nexora.android.data.account.AccountApi
import com.nexora.android.data.account.AccountRepository
import com.nexora.android.data.category.CategoryApi
import com.nexora.android.data.category.CategoryRepository
import com.nexora.android.data.creditcard.CreditCardApi
import com.nexora.android.data.creditcard.CreditCardRepository
import com.nexora.android.data.dashboard.DashboardApi
import com.nexora.android.data.dashboard.DashboardRepository
import com.nexora.android.data.installment.InstallmentApi
import com.nexora.android.data.installment.InstallmentRepository
import com.nexora.android.data.lock.AppLockManager
import com.nexora.android.data.notification.NotificationApi
import com.nexora.android.data.notification.NotificationRepository
import com.nexora.android.data.offline.ConnectivityObserver
import com.nexora.android.data.offline.OfflineCache
import com.nexora.android.data.offline.OfflineDatabase
import com.nexora.android.data.push.PushManager
import com.nexora.android.data.sat.SatApi
import com.nexora.android.data.sat.SatRepository
import com.nexora.android.data.savingsgoal.SavingsGoalApi
import com.nexora.android.data.savingsgoal.SavingsGoalRepository
import com.nexora.android.data.scheduledcharge.ScheduledChargeApi
import com.nexora.android.data.scheduledcharge.ScheduledChargeRepository
import com.nexora.android.data.transaction.TransactionApi
import com.nexora.android.data.transaction.TransactionRepository
import com.nexora.android.data.user.UserRepository
import com.nexora.android.data.user.UsersApi
import com.nexora.android.sync.SyncScheduler
import com.nexora.android.ui.theme.ThemePreference
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.create

/**
 * Contenedor de dependencias manual, sin Hilt: para el tamaño actual del
 * proyecto evita la sobrecarga de KSP/codegen (y el riesgo de una primera
 * compilación fallida por una dependencia beta) a cambio de un poco de
 * cableado explícito aquí. Migrar a Hilt más adelante es un cambio
 * localizado a este archivo si el proyecto lo justifica.
 *
 * (Room sí usa KSP desde A8, para el caché offline — la razón de arriba ya
 * no aplica a esa dependencia puntual porque Room no tiene alternativa
 * manual razonable; solo se evitó agregar Hilt encima.)
 */
class AppContainer(context: Context) {

    val tokenStore = TokenStore(context.applicationContext)
    val themePreference = ThemePreference(context.applicationContext)
    val appLockManager = AppLockManager(context.applicationContext)

    val json = Json { ignoreUnknownKeys = true }
    private val jsonConverterFactory = json.asConverterFactory("application/json".toMediaType())

    private fun loggingInterceptor() = HttpLoggingInterceptor().apply {
        level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BODY else HttpLoggingInterceptor.Level.NONE
    }

    // Cliente "pelado", sin AuthInterceptor ni AuthAuthenticator: lo usa únicamente
    // refreshApi, para que refrescar el token nunca pueda disparar una llamada circular.
    private val plainOkHttpClient = OkHttpClient.Builder()
        .addInterceptor(loggingInterceptor())
        .build()

    private val refreshRetrofit = Retrofit.Builder()
        .baseUrl(BuildConfig.API_BASE_URL)
        .client(plainOkHttpClient)
        .addConverterFactory(jsonConverterFactory)
        .build()

    private val refreshApi: AuthApi = refreshRetrofit.create()

    private val authenticatedOkHttpClient = OkHttpClient.Builder()
        .addInterceptor(AuthInterceptor(tokenStore))
        .addInterceptor(loggingInterceptor())
        .authenticator(AuthAuthenticator(tokenStore, refreshApi))
        .build()

    private val retrofit = Retrofit.Builder()
        .baseUrl(BuildConfig.API_BASE_URL)
        .client(authenticatedOkHttpClient)
        .addConverterFactory(jsonConverterFactory)
        .build()

    private val authApi: AuthApi = retrofit.create()
    private val usersApi: UsersApi = retrofit.create()
    private val dashboardApi: DashboardApi = retrofit.create()
    private val categoryApi: CategoryApi = retrofit.create()
    private val notificationApi: NotificationApi = retrofit.create()

    // Sin escrituras encoladas (ver ScheduledChargeRepository y SavingsGoalRepository): SyncWorker no las necesita.
    private val scheduledChargeApi: ScheduledChargeApi = retrofit.create()
    private val savingsGoalApi: SavingsGoalApi = retrofit.create()

    // Públicas (no solo `private val`): SyncWorker las necesita para reintentar
    // escrituras encoladas fuera de cualquier repositorio (ver NexoraWorkerFactory).
    val accountApi: AccountApi = retrofit.create()
    val transactionApi: TransactionApi = retrofit.create()
    val creditCardApi: CreditCardApi = retrofit.create()
    val installmentApi: InstallmentApi = retrofit.create()
    val satApi: SatApi = retrofit.create()

    // --- Offline (A8): caché de lecturas + cola de escrituras pendientes ---

    private val offlineDatabase = OfflineDatabase.build(context)
    val pendingOperationDao = offlineDatabase.pendingOperationDao()
    private val offlineCache = OfflineCache(offlineDatabase.cachedResponseDao(), json)

    val connectivityObserver = ConnectivityObserver(context)
    val syncScheduler = SyncScheduler(context.applicationContext)

    /** Vive mientras viva el proceso: solo reacciona a conectividad y dispara sync, nada que cancelar. */
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /**
     * NexoraApplication la llama justo después de `WorkManager.initialize(...)` —
     * antes de eso, cualquier llamada a WorkManager.getInstance() (lo que hacen
     * syncScheduler y, indirectamente, el collector de conectividad) revienta
     * con "WorkManager is not initialized properly".
     */
    fun startSync() {
        connectivityObserver.start()
        syncScheduler.schedulePeriodicSync()
        applicationScope.launch {
            connectivityObserver.isOnline.collect { online -> if (online) syncScheduler.requestSync() }
        }
        // A18: registra el teléfono al iniciar sesión y en cada arranque, en cuanto haya red.
        applicationScope.launch {
            combine(authRepository.isAuthenticated, connectivityObserver.isOnline) { session, online -> session && online }
                .distinctUntilChanged()
                .collect { ready -> if (ready) pushManager.register() }
        }
    }

    /** Firebase cambió el token de esta instalación; sin sesión se registrará al iniciarla. */
    fun onPushTokenChanged() {
        applicationScope.launch { if (authRepository.isAuthenticated.first()) pushManager.register() }
    }

    val pushManager = PushManager(context.applicationContext, notificationApi)

    val authRepository = AuthRepository(authApi, usersApi, tokenStore, onBeforeLogout = pushManager::unregister)
    val userRepository = UserRepository(usersApi)
    val dashboardRepository = DashboardRepository(dashboardApi, offlineCache)
    val accountRepository = AccountRepository(accountApi, offlineCache, pendingOperationDao, syncScheduler, json)
    val categoryRepository = CategoryRepository(categoryApi, offlineCache)
    val transactionRepository = TransactionRepository(transactionApi, offlineCache, pendingOperationDao, syncScheduler, json)
    val creditCardRepository = CreditCardRepository(creditCardApi, offlineCache, pendingOperationDao, syncScheduler, json)
    val installmentRepository = InstallmentRepository(installmentApi, offlineCache, pendingOperationDao, syncScheduler, json)
    val notificationRepository = NotificationRepository(notificationApi)
    val satRepository = SatRepository(satApi, offlineCache, pendingOperationDao, syncScheduler, json)
    val scheduledChargeRepository = ScheduledChargeRepository(scheduledChargeApi, offlineCache)
    val savingsGoalRepository = SavingsGoalRepository(savingsGoalApi, offlineCache)
}
