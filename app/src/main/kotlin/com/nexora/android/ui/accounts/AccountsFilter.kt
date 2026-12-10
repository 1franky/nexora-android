package com.nexora.android.ui.accounts

import com.nexora.android.data.account.Account
import com.nexora.android.data.account.AccountType

/**
 * Cuentas visibles en la lista: solo las de [filterType] si llega (el acceso "Disponible"
 * del dashboard abre solo débito) y, de ellas, las que contienen [query] en el nombre,
 * sin importar mayúsculas. Misma regla que antes vivía dentro del composable.
 */
fun filterAccounts(accounts: List<Account>, filterType: AccountType?, query: String): List<Account> = accounts
    .filter { filterType == null || it.type == filterType }
    .filter { it.name.contains(query, ignoreCase = true) }

/**
 * AFORE/PPR no admiten cargos programados (nexora-api, B14). Las archivadas tampoco aceptan
 * altas, pero se deja entrar si ya tienen cargos — para verlos (p. ej. pausados por el archivado).
 */
fun supportsScheduledCharges(account: Account): Boolean =
    account.type != AccountType.AFORE && account.type != AccountType.PPR
