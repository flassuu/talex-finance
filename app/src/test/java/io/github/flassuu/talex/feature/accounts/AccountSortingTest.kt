package io.github.flassuu.talex.feature.accounts

import io.github.flassuu.talex.core.money.CurrencyCode
import io.github.flassuu.talex.core.money.Money
import io.github.flassuu.talex.domain.model.Account
import io.github.flassuu.talex.domain.model.AccountType
import io.github.flassuu.talex.domain.model.Rate
import java.math.BigDecimal
import java.time.LocalDate
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class AccountSortingTest {
    private val euro = CurrencyCode.EUR
    private val dollar = CurrencyCode.USD
    private val rates = listOf(
        Rate(dollar, euro, LocalDate.of(2026, 1, 1), BigDecimal("0.5"), "test"),
    )

    private fun account(id: String, name: String, balance: Money) = Account(
        id = id,
        name = name,
        type = AccountType.CHECKING,
        currency = balance.currency,
        archived = false,
        balance = balance,
    )

    private fun sorted(key: String, accounts: List<Account>, locale: Locale = Locale.ENGLISH) =
        accounts.sortedWith(accountComparator(key, euro, rates, locale)).map { it.id }

    @Test
    fun balanceSortConvertsCurrenciesAndPutsMissingRatesLast() {
        val accounts = listOf(
            account("eur", "Euro account", Money(1000, euro)),
            account("usd", "Dollar account", Money(3000, dollar)),
            account("gbp", "Pound account", Money(9000, CurrencyCode.GBP)),
        )
        assertEquals(listOf("usd", "eur", "gbp"), sorted(AccountSort.BALANCE_DESC.key, accounts))
        assertEquals(listOf("eur", "usd", "gbp"), sorted(AccountSort.BALANCE_ASC.key, accounts))
    }

    @Test
    fun nameSortIsLocaleAwareAndTieBreaksById() {
        val accounts = listOf(
            account("z", "Zebra", Money(0, euro)),
            account("a", "Äpfel", Money(0, euro)),
            account("a2", "äpfel", Money(0, euro)),
            account("blank", "", Money(0, euro)),
        )
        assertEquals(
            listOf("a", "a2", "z", "blank"),
            sorted(AccountSort.NAME_ASC.key, accounts, Locale.GERMAN),
        )
        assertEquals(
            listOf("z", "a", "a2", "blank"),
            sorted(AccountSort.NAME_DESC.key, accounts, Locale.GERMAN),
        )
    }
}
