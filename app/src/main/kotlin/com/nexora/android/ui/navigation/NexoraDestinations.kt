package com.nexora.android.ui.navigation

import com.nexora.android.data.account.AccountType
import com.nexora.android.ui.transactions.MovementKind

/** Rutas de navegación (plan.md, sección 9: A1 "Navegación"). */
sealed class NexoraDestination(val route: String) {
    data object Login : NexoraDestination("login")
    data object Register : NexoraDestination("register")
    data object Dashboard : NexoraDestination("dashboard")

    /** Recuperación de contraseña (A11): solo pide el email, ver plan-recuperacion-password.md sección 9.1. */
    data object ForgotPassword : NexoraDestination("forgot-password")

    /**
     * Segundo paso de A11: código + contraseña nueva. `email` es opcional (mismo patrón que
     * [Accounts]) — llega prellenado desde [ForgotPassword], pero la pantalla también permite
     * llegar sin argumento y escribirlo a mano.
     */
    data object ResetPassword : NexoraDestination("reset-password?email={email}") {
        fun routeFor(email: String) = "reset-password?email=$email"
    }

    /**
     * Lista de cuentas, opcionalmente filtrada por tipo — usada por los accesos
     * "Patrimonio neto" (sin filtro, todas) y "Disponible" (solo débito) del
     * dashboard. `type` es el nombre de un [AccountType] o "all".
     */
    data object Accounts : NexoraDestination("accounts?type={type}") {
        fun routeFor(type: AccountType? = null) = "accounts?type=${type?.name ?: "all"}"
    }
    data object Transactions : NexoraDestination("transactions")
    data object Cards : NexoraDestination("cards")
    data object Notifications : NexoraDestination("notifications")

    /** Ajustes (A10): por ahora solo el toggle de bloqueo con huella digital. */
    data object Settings : NexoraDestination("settings")

    /** Ajustes › Avisos (A18): push y email por categoría. */
    data object NotificationSettings : NexoraDestination("settings/notifications")

    /**
     * Conexión SAT (A12): alta de la e.firma o panel de estado. La entrada
     * (desde Ajustes) exige un `BiometricPrompt` fresco antes de navegar
     * aquí — ver SettingsScreen — por lo sensible de la información fiscal,
     * más allá de si el bloqueo general de la app (A10) está activado.
     */
    data object SatConnection : NexoraDestination("sat")

    /** Listado de facturas SAT — dentro de la misma sección protegida que [SatConnection]. */
    data object SatInvoices : NexoraDestination("sat/invoices")

    /** Resumen de "próximo pago" del dashboard: todas las tarjetas con pago próximo, como en la web. */
    data object UpcomingPayments : NexoraDestination("upcoming-payments")

    /** Resumen de "gastos del mes" del dashboard: las compras/gastos del mes en curso. */
    data object MonthExpenses : NexoraDestination("month-expenses")

    /** Resumen de "quincena" del dashboard: pagos próximos que caen en la quincena actual. */
    data object Quincena : NexoraDestination("quincena")

    /**
     * Cargos programados (A15). `accountId` opcional (mismo patrón que [Accounts]): vacío =
     * todos los del usuario (acceso desde el dashboard o un aviso), con id = solo los de esa
     * cuenta (acceso desde Cuentas), y el alta llega con esa cuenta preseleccionada.
     */
    data object ScheduledCharges : NexoraDestination("scheduled-charges?accountId={accountId}") {
        fun routeFor(accountId: String? = null) = "scheduled-charges?accountId=${accountId.orEmpty()}"
    }

    /** Metas de ahorro (A17): lista; el asistente se abre solo si no hay metas activas. */
    data object SavingsGoals : NexoraDestination("savings-goals")

    /** Asistente de nueva meta de ahorro (4 pasos). */
    data object NewSavingsGoal : NexoraDestination("savings-goals/new")

    /** Detalle de una meta: segmento "detail" para no chocar con [NewSavingsGoal]. */
    data object SavingsGoalDetail : NexoraDestination("savings-goals/detail/{goalId}") {
        fun routeFor(goalId: String) = "savings-goals/detail/$goalId"
    }

    /** Detalle de una tarjeta — no es un destino fijo, se arma con el id. */
    data object CardDetail : NexoraDestination("cards/{cardId}") {
        fun routeFor(cardId: String) = "cards/$cardId"
    }

    /**
     * Movimientos, pero abriendo directo la hoja de "nuevo movimiento" con un tipo
     * preseleccionado — usado por las acciones rápidas del dashboard (ingreso/gasto/
     * transferir). No es el mismo destino que [Transactions] a propósito: mantiene el
     * comparado de ruta exacta que usa el bottom nav (BOTTOM_NAV_DESTINATIONS) simple,
     * sin argumentos opcionales.
     */
    data object NewTransaction : NexoraDestination("transactions/new/{kind}") {
        fun routeFor(kind: MovementKind) = "transactions/new/${kind.name}"
    }
}

/** Los 4 destinos del bottom nav (mismo orden que en los mockups: Dashboard, Movimientos, Tarjetas, Avisos). */
val BOTTOM_NAV_DESTINATIONS = listOf(
    NexoraDestination.Dashboard,
    NexoraDestination.Transactions,
    NexoraDestination.Cards,
    NexoraDestination.Notifications,
)
