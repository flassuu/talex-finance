package io.github.flassuu.talex.domain.money

import io.github.flassuu.talex.core.money.CurrencyCode
import io.github.flassuu.talex.domain.model.Rate
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate

class AvailableCurrenciesTest {

    private val eur = CurrencyCode.EUR
    private val usd = CurrencyCode.USD
    private val gbp = CurrencyCode.GBP
    private val uah = CurrencyCode.UAH
    private val czk = CurrencyCode.of("CZK")
    private val date = LocalDate.of(2026, 3, 15)

    @Test
    fun baseCurrencyIsAlwaysPickableWithoutRates() {
        assertEquals(listOf(eur), pickableCurrencies(eur, emptyList()))
    }

    @Test
    fun directAndInversePairsAddCurrenciesAgainstTheBase() {
        val rates = listOf(
            rate(eur, usd),
            rate(gbp, eur),
            rate(uah, czk), // unrelated to EUR, must not be offered.
        )
        assertEquals(listOf(eur, usd, gbp), pickableCurrencies(eur, rates))
    }

    @Test
    fun commonCurrenciesComeFirstAndTheRestAreAlphabetical() {
        val rates = listOf(
            rate(eur, uah),
            rate(eur, usd),
            rate(eur, czk),
            rate(eur, gbp),
        )
        assertEquals(
            listOf(eur, usd, uah, gbp, czk),
            pickableCurrencies(eur, rates),
        )
    }

    @Test
    fun baseCurrencyIsNotDuplicatedWhenItAppearsInBothDirections() {
        val rates = listOf(rate(eur, usd), rate(usd, eur), rate(eur, usd))
        assertEquals(listOf(eur, usd), pickableCurrencies(eur, rates))
    }

    private fun rate(base: CurrencyCode, quote: CurrencyCode) =
        Rate(base, quote, date, BigDecimal("1.10"), "manual")
}
