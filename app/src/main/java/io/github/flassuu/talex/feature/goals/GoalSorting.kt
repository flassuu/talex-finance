package io.github.flassuu.talex.feature.goals

import io.github.flassuu.talex.core.sort.collatorComparator
import io.github.flassuu.talex.core.sort.localeCollator
import io.github.flassuu.talex.core.sort.nullableDateComparator
import io.github.flassuu.talex.core.sort.thenComparing
import io.github.flassuu.talex.domain.model.Goal
import java.math.BigDecimal
import java.math.MathContext
import java.util.Locale

internal enum class GoalSort(val key: String) {
    NAME_ASC("name_asc"),
    NAME_DESC("name_desc"),
    PROGRESS_DESC("progress_desc"),
    TARGET_DATE_ASC("target_date_asc"),
    ;

    companion object {
        fun fromKey(key: String?): GoalSort? = entries.firstOrNull { it.key == key }
    }
}

/** Fraction of the target reached; a zero/invalid target counts as no progress. */
internal fun goalProgress(goal: Goal): BigDecimal {
    val target = goal.targetAmount.amountMinor
    if (target <= 0L) return BigDecimal.ZERO
    return BigDecimal(goal.currentAmount.amountMinor)
        .divide(BigDecimal(target), MathContext.DECIMAL128)
}

internal fun goalComparator(
    sortKey: String,
    locale: Locale = Locale.getDefault(),
): Comparator<Goal> {
    val collator = localeCollator(locale)
    val byName = collatorComparator<Goal>(collator) { it.name }
    return when (sortKey) {
        GoalSort.PROGRESS_DESC.key -> compareByDescending<Goal> { goalProgress(it) }
            .thenComparing(byName)
            .thenBy { it.id }

        GoalSort.TARGET_DATE_ASC.key -> nullableDateComparator<Goal> { it.targetDate }
            .thenComparing(byName)
            .thenBy { it.id }

        GoalSort.NAME_DESC.key -> collatorComparator<Goal>(
            collator = collator,
            descending = true,
            selector = { it.name },
        ).thenBy { it.id }

        else -> byName.thenBy { it.id }
    }
}
