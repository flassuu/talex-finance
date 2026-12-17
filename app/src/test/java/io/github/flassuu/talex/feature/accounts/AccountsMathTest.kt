package io.github.flassuu.talex.feature.accounts

import io.github.flassuu.talex.core.money.CurrencyCode
import io.github.flassuu.talex.core.money.Money
import io.github.flassuu.talex.domain.model.Account
import io.github.flassuu.talex.domain.model.AccountType
import io.github.flassuu.talex.domain.model.countsTowardAnalytics
import io.github.flassuu.talex.domain.model.countsTowardTotalBalance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AccountsMathTest {

    private val eur = CurrencyCode.EUR
    private val usd = CurrencyCode.USD

    @Test
    fun totalBalanceSumsOnlyIncludedActiveAccountsInBaseCurrency() {
        val accounts = listOf(
            account("chk", eur, 10_000),
            account("usd", usd, 10_000),
            account("excluded", eur, 50_000, includeInTotalBalance = false),
            account("archived", eur, 70_000, archived = true),
        )
        val total = computeTotalBalance(
            accounts = accounts,
            base = eur,
            rates = mapOf((usd.value to eur.value) to "0.5"),
        )
        assertEquals(15_000L, total.amountMinor)
        assertEquals(eur, total.currency)
    }

    @Test
    fun archivedAccountsNeverCountEvenWithTheFlagOn() {
        val account = account("old", eur, 5_000, archived = true)
        assertTrue(account.includeInTotalBalance)
        assertTrue(account.includeInAnalytics)
        assertFalse(account.countsTowardTotalBalance)
        assertFalse(account.countsTowardAnalytics)
    }

    @Test
    fun analyticsFlagIsIndependentFromTotalBalance() {
        val account = account(
            "inv",
            eur,
            5_000,
            includeInTotalBalance = true,
            includeInAnalytics = false,
        )
        assertTrue(account.countsTowardTotalBalance)
        assertFalse(account.countsTowardAnalytics)
    }

    private fun account(
        id: String,
        currency: CurrencyCode,
        minor: Long,
        archived: Boolean = false,
        includeInTotalBalance: Boolean = true,
        includeInAnalytics: Boolean = true,
    ) = Account(
        id = id,
        name = id,
        type = AccountType.CHECKING,
        currency = currency,
        archived = archived,
        balance = Money(minor, currency),
        includeInTotalBalance = includeInTotalBalance,
        includeInAnalytics = includeInAnalytics,
    )
}
