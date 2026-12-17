package io.github.flassuu.talex.feature.budgets

import io.github.flassuu.talex.core.money.CurrencyCode
import io.github.flassuu.talex.core.money.Money
import io.github.flassuu.talex.domain.model.Budget
import java.time.LocalDate
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class BudgetSortingTest {
    private val euro = CurrencyCode.EUR
    private val names = mapOf("a" to "Zebra", "b" to "Äpfel", "c" to "")

    private fun status(id: String, spent: Long, limit: Long) = BudgetStatus(
        budget = Budget(
            id = id,
            categoryId = id,
            amount = Money(limit, euro),
            effectiveFrom = LocalDate.of(2026, 1, 1),
        ),
        limit = Money(limit, euro),
        spent = Money(spent, euro),
        remaining = Money(limit - spent, euro),
        percent = if (limit == 0L) 0.0 else spent.toDouble() / limit,
        overBudget = spent > limit,
        incomplete = false,
    )

    private fun sorted(key: String, statuses: List<BudgetStatus>) =
        sortBudgetStatuses(statuses, key, { names[it.budget.categoryId] }, Locale.GERMAN).map { it.budget.id }

    @Test
    fun spentSortConvertsToStableOrderWithNameTieBreak() {
        val statuses = listOf(
            status("a", spent = 200, limit = 1000),
            status("b", spent = 200, limit = 1000),
            status("c", spent = 300, limit = 1000),
        )
        assertEquals(listOf("c", "b", "a"), sorted(BudgetSort.SPENT_DESC.key, statuses))
    }

    @Test
    fun remainingSortIsLowToHighWithNameTieBreak() {
        val statuses = listOf(
            status("a", spent = 100, limit = 500),
            status("b", spent = 100, limit = 500),
            status("c", spent = 400, limit = 500),
        )
        assertEquals(listOf("c", "b", "a"), sorted(BudgetSort.REMAINING_ASC.key, statuses))
    }

    @Test
    fun nameSortIsLocaleAwareAndBlankLast() {
        val statuses = listOf(
            status("a", 0, 100),
            status("b", 0, 100),
            status("c", 0, 100),
        )
        assertEquals(listOf("b", "a", "c"), sorted(BudgetSort.NAME_ASC.key, statuses))
    }
}
