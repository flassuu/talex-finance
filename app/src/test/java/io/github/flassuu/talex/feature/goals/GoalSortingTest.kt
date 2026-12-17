package io.github.flassuu.talex.feature.goals

import io.github.flassuu.talex.core.money.CurrencyCode
import io.github.flassuu.talex.core.money.Money
import io.github.flassuu.talex.domain.model.Goal
import java.time.LocalDate
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class GoalSortingTest {
    private fun goal(
        id: String,
        name: String,
        current: Long = 0,
        target: Long = 100,
        targetDate: LocalDate? = null,
    ) = Goal(
        id = id,
        name = name,
        targetAmount = Money(target, CurrencyCode.EUR),
        targetDate = targetDate,
        currency = CurrencyCode.EUR,
        currentAmount = Money(current, CurrencyCode.EUR),
    )

    private fun sorted(key: String, goals: List<Goal>, locale: Locale = Locale.ENGLISH) =
        goals.sortedWith(goalComparator(key, locale)).map { it.id }

    @Test
    fun progressSortsByActualRatioIncludingOverfundedGoals() {
        val goals = listOf(
            goal("half", "Half", current = 50),
            goal("over", "Over", current = 150),
            goal("zero", "Zero", current = 0, target = 0),
        )
        assertEquals(listOf("over", "half", "zero"), sorted(GoalSort.PROGRESS_DESC.key, goals))
    }

    @Test
    fun targetDateSortPutsUndatedLastAndBreaksTiesByName() {
        val goals = listOf(
            goal("none-b", "Beta", targetDate = null),
            goal("soon-b", "Beta", targetDate = LocalDate.of(2026, 1, 2)),
            goal("none-a", "Alpha", targetDate = null),
            goal("soon-a", "Alpha", targetDate = LocalDate.of(2026, 1, 1)),
            goal("same-b", "Beta", targetDate = LocalDate.of(2026, 1, 1)),
            goal("same-a", "Alpha", targetDate = LocalDate.of(2026, 1, 1)),
        )
        assertEquals(
            listOf("same-a", "soon-a", "same-b", "soon-b", "none-a", "none-b"),
            sorted(GoalSort.TARGET_DATE_ASC.key, goals),
        )
    }
}
