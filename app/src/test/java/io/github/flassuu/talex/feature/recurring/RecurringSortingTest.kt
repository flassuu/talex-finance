package io.github.flassuu.talex.feature.recurring

import io.github.flassuu.talex.core.money.CurrencyCode
import io.github.flassuu.talex.core.money.Money
import io.github.flassuu.talex.domain.model.EntryType
import io.github.flassuu.talex.domain.model.Frequency
import io.github.flassuu.talex.domain.model.Rate
import io.github.flassuu.talex.domain.model.RecurringRule
import java.math.BigDecimal
import java.time.LocalDate
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class RecurringSortingTest {
    private val euro = CurrencyCode.EUR
    private val dollar = CurrencyCode.USD
    private val rates = listOf(
        Rate(dollar, euro, LocalDate.of(2026, 1, 1), BigDecimal("0.5"), "test"),
    )

    private fun rule(
        id: String,
        description: String = id,
        amount: Money = Money(-100, euro),
        active: Boolean = true,
        due: LocalDate = LocalDate.of(2026, 1, 10),
        type: EntryType = EntryType.EXPENSE,
    ) = RecurringRule(
        id = id,
        accountId = "acc",
        type = type,
        amount = amount,
        description = description,
        categoryId = null,
        frequency = Frequency.MONTHLY,
        anchorDate = LocalDate.of(2026, 1, 1),
        nextDueDate = due,
        active = active,
    )

    private fun sorted(key: String, rules: List<RecurringRule>, locale: Locale = Locale.ENGLISH) =
        sortRecurringRules(rules, key, euro, rates, locale).map { it.id }

    @Test
    fun amountSortUsesConvertedMagnitudeAndMissingLast() {
        val rules = listOf(
            rule("small-expense", amount = Money(-100, euro)),
            rule("big-expense", amount = Money(-500, euro)),
            rule("income", amount = Money(300, euro), type = EntryType.INCOME),
            rule("usd", amount = Money(-900, dollar)),
            rule("gbp", amount = Money(-9000, CurrencyCode.GBP)),
        )
        assertEquals(
            listOf("big-expense", "usd", "income", "small-expense", "gbp"),
            sorted(RecurringSort.AMOUNT_DESC.key, rules),
        )
    }

    @Test
    fun nextDuePutsActiveFirstThenDateAndName() {
        val rules = listOf(
            rule("paused", active = false, due = LocalDate.of(2025, 1, 1)),
            rule("late", due = LocalDate.of(2026, 2, 1)),
            rule("same-b", description = "Beta", due = LocalDate.of(2026, 1, 5)),
            rule("same-a", description = "Alpha", due = LocalDate.of(2026, 1, 5)),
        )
        assertEquals(
            listOf("same-a", "same-b", "late", "paused"),
            sorted(RecurringSort.NEXT_DUE_ASC.key, rules),
        )
    }

    @Test
    fun nameSortIsLocaleAware() {
        val rules = listOf(
            rule("z", description = "Zebra"),
            rule("a", description = "Äpfel"),
            rule("blank", description = ""),
        )
        assertEquals(
            listOf("a", "z", "blank"),
            sorted(RecurringSort.NAME_ASC.key, rules, Locale.GERMAN),
        )
    }
}
