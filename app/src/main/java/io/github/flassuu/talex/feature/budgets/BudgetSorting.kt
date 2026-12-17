package io.github.flassuu.talex.feature.budgets

import io.github.flassuu.talex.core.sort.collatorComparator
import io.github.flassuu.talex.core.sort.localeCollator
import io.github.flassuu.talex.core.sort.thenComparing
import java.util.Locale

internal enum class BudgetSort(val key: String) {
    NAME_ASC("name_asc"),
    SPENT_DESC("spent_desc"),
    PERCENT_DESC("percent_desc"),
    REMAINING_ASC("remaining_asc"),
    ;

    companion object {
        fun fromKey(key: String?): BudgetSort? = entries.firstOrNull { it.key == key }
    }
}

internal fun sortBudgetStatuses(
    statuses: List<BudgetStatus>,
    sortKey: String,
    name: (BudgetStatus) -> String?,
    locale: Locale = Locale.getDefault(),
): List<BudgetStatus> {
    val collator = localeCollator(locale)
    val byName = collatorComparator<BudgetStatus>(collator, selector = name)
    val id: (BudgetStatus) -> String = { it.budget.categoryId }
    val comparator = when (sortKey) {
        BudgetSort.SPENT_DESC.key -> compareByDescending<BudgetStatus> { it.spent.amountMinor }
            .thenComparing(byName)
            .thenBy(id)

        BudgetSort.PERCENT_DESC.key -> compareByDescending<BudgetStatus> { it.percent }
            .thenComparing(byName)
            .thenBy(id)

        BudgetSort.REMAINING_ASC.key -> compareBy<BudgetStatus> { it.remaining.amountMinor }
            .thenComparing(byName)
            .thenBy(id)

        else -> byName.thenBy(id)
    }
    return statuses.sortedWith(comparator)
}
