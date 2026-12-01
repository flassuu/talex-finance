package io.github.flassuu.talex.feature.recurring

import io.github.flassuu.talex.core.money.CurrencyCode
import io.github.flassuu.talex.core.money.Money
import io.github.flassuu.talex.domain.model.EntryType
import io.github.flassuu.talex.domain.model.Frequency
import io.github.flassuu.talex.domain.model.RecurringRule
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class RecurringMathTest {

    private val eur = CurrencyCode.EUR

    @Test
    fun keepsMonthlyAmountsUnchanged() {
        assertEquals(-10_000, monthlyAmount(rule(Frequency.MONTHLY, -10_000)))
    }

    @Test
    fun convertsWeeklyAmountsToAMonth() {
        assertEquals(-43_333, monthlyAmount(rule(Frequency.WEEKLY, -10_000)))
    }

    @Test
    fun convertsYearlyAmountsToAMonth() {
        assertEquals(-10_000, monthlyAmount(rule(Frequency.YEARLY, -120_000)))
    }

    private fun rule(frequency: Frequency, minor: Long) = RecurringRule(
        id = "rule",
        accountId = "account",
        type = EntryType.EXPENSE,
        amount = Money(minor, eur),
        description = "rule",
        categoryId = null,
        frequency = frequency,
        anchorDate = LocalDate.of(2026, 1, 1),
        nextDueDate = LocalDate.of(2027, 1, 1),
        active = true,
    )
}
