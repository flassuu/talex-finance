package io.github.flassuu.talex.feature.recurring

import io.github.flassuu.talex.core.money.CurrencyCode
import io.github.flassuu.talex.core.sort.collatorComparator
import io.github.flassuu.talex.core.sort.localeCollator
import io.github.flassuu.talex.core.sort.nullableLongComparator
import io.github.flassuu.talex.core.sort.thenComparing
import io.github.flassuu.talex.domain.model.RecurringRule
import io.github.flassuu.talex.domain.model.Rate
import io.github.flassuu.talex.domain.money.convertAtDate
import java.time.LocalDate
import java.util.Locale
import kotlin.math.abs

internal enum class RecurringSort(val key: String) {
    NEXT_DUE_ASC("next_due_asc"),
    AMOUNT_DESC("amount_desc"),
    NAME_ASC("name_asc"),
    ;

    companion object {
        fun fromKey(key: String?): RecurringSort? = entries.firstOrNull { it.key == key }
    }
}

internal fun sortRecurringRules(
    rules: List<RecurringRule>,
    sortKey: String,
    baseCurrency: CurrencyCode,
    rates: List<Rate>,
    locale: Locale = Locale.getDefault(),
): List<RecurringRule> {
    val collator = localeCollator(locale)
    val byName = collatorComparator<RecurringRule>(collator) { it.description }
    val comparator = when (sortKey) {
        RecurringSort.AMOUNT_DESC.key -> {
            val today = LocalDate.now()
            nullableLongComparator<RecurringRule>(descending = true) { rule ->
                convertAtDate(rule.amount, baseCurrency, rates, today)?.let { abs(it) }
            }
            .thenByDescending { it.active }
            .thenBy { it.nextDueDate }
            .thenComparing(byName)
            .thenBy { it.id }
        }

        RecurringSort.NAME_ASC.key -> byName.thenBy { it.id }

        else -> compareByDescending<RecurringRule> { it.active }
            .thenBy { it.nextDueDate }
            .thenComparing(byName)
            .thenBy { it.id }
    }
    return rules.sortedWith(comparator)
}
