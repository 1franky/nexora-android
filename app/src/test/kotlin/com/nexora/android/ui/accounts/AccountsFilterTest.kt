package com.nexora.android.ui.accounts

import com.nexora.android.data.account.Account
import com.nexora.android.data.account.AccountStatus
import com.nexora.android.data.account.AccountType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AccountsFilterTest {

    private fun account(id: String, name: String, type: AccountType = AccountType.DEBIT) =
        Account(id, name, type, "MXN", 100.0, includeInAvailableBalance = true, includeInNetWorth = true, status = AccountStatus.ACTIVE)

    private val accounts = listOf(
        account("1", "Nómina BBVA"),
        account("2", "Ahorro Nu", AccountType.SAVINGS),
        account("3", "AFORE Sura", AccountType.AFORE),
        account("4", "Efectivo"),
    )

    @Test
    fun `sin tipo ni busqueda se ven todas`() {
        assertEquals(listOf("1", "2", "3", "4"), filterAccounts(accounts, filterType = null, query = "").map { it.id })
    }

    @Test
    fun `el tipo deja solo las cuentas de ese tipo`() {
        assertEquals(listOf("1", "4"), filterAccounts(accounts, AccountType.DEBIT, "").map { it.id })
    }

    @Test
    fun `la busqueda mira el nombre sin importar mayusculas y se combina con el tipo`() {
        assertEquals(listOf("2"), filterAccounts(accounts, null, "nu").map { it.id })
        assertEquals(listOf("1"), filterAccounts(accounts, AccountType.DEBIT, "BBVA").map { it.id })
        assertEquals(emptyList<String>(), filterAccounts(accounts, AccountType.SAVINGS, "bbva").map { it.id })
    }

    @Test
    fun `AFORE y PPR no admiten cargos programados`() {
        assertTrue(supportsScheduledCharges(account("a", "x", AccountType.DEBIT)))
        assertTrue(supportsScheduledCharges(account("a", "x", AccountType.SAVINGS)))
        assertTrue(supportsScheduledCharges(account("a", "x", AccountType.CREDIT_CARD)))
        assertFalse(supportsScheduledCharges(account("a", "x", AccountType.AFORE)))
        assertFalse(supportsScheduledCharges(account("a", "x", AccountType.PPR)))
    }
}
