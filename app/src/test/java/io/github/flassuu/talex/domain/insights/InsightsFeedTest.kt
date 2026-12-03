package io.github.flassuu.talex.domain.insights

import io.github.flassuu.talex.core.money.CurrencyCode
import io.github.flassuu.talex.core.money.Money
import io.github.flassuu.talex.domain.model.Budget
import io.github.flassuu.talex.domain.model.Category
import io.github.flassuu.talex.domain.model.CategoryKind
import io.github.flassuu.talex.domain.model.Entry
import io.github.flassuu.talex.domain.model.EntryType
import io.github.flassuu.talex.domain.model.Frequency
import io.github.flassuu.talex.domain.model.Goal
import io.github.flassuu.talex.domain.model.GoalContribution
import io.github.flassuu.talex.domain.model.RecurringRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class InsightsFeedTest {

    private val eur = CurrencyCode.EUR
    private val today = LocalDate.of(2026, 6, 15)

    private val food = Category(
        id = "c1",
        kind = CategoryKind.EXPENSE,
        name = "Food",
        parentId = null,
        archived = false,
    )

    @Test
    fun aCompletedGoalBecomesMotivation() {
        val goal = Goal(
            id = "g1",
            name = "Holiday",
            targetAmount = Money(50_000, eur),
            targetDate = null,
            currency = eur,
            currentAmount = Money(50_000, eur),
            contributions = listOf(
                contribution("g1", 30_000, LocalDate.of(2026, 4, 10)),
                contribution("g1", 20_000, LocalDate.of(2026, 5, 10)),
            ),
        )
        val insights = compute(goals = listOf(goal))
        val completed = insights.motivation.firstOrNull {
            it.kind == MotivationKind.GOAL_COMPLETED
        }
        assertTrue(completed != null)
        assertEquals("Holiday", completed!!.goalName)
        assertEquals(100.0, completed.percent, 0.01)
    }

    @Test
    fun anInProgressGoalShowsProgressAndAnEta() {
        val goal = Goal(
            id = "g1",
            name = "Laptop",
            targetAmount = Money(120_000, eur),
            targetDate = null,
            currency = eur,
            currentAmount = Money(30_000, eur),
            contributions = listOf(
                contribution("g1", 10_000, LocalDate.of(2026, 4, 10)),
                contribution("g1", 10_000, LocalDate.of(2026, 5, 10)),
                contribution("g1", 10_000, LocalDate.of(2026, 6, 10)),
            ),
        )
        val insights = compute(goals = listOf(goal))
        assertTrue(insights.motivation.any { it.kind == MotivationKind.GOAL_PROGRESS })
        val eta = insights.predictions.firstOrNull { it.kind == PredictionKind.GOAL_ETA }
        assertTrue(eta != null)
        // The goal is two months old, so 30 000 / 2 = 15 000 per month.
        assertEquals(6, eta!!.months)
        assertEquals(LocalDate.of(2026, 12, 15), eta.etaDate)
    }

    @Test
    fun consecutiveCleanBudgetMonthsBecomeAMotivationStreak() {
        val budget = Budget(
            id = "b1",
            categoryId = food.id,
            amount = Money(10_000, eur),
            effectiveFrom = LocalDate.of(2025, 1, 1),
        )
        val insights = compute(
            budgets = listOf(budget),
            entries = listOf(
                expense(9_000, LocalDate.of(2026, 5, 10)),
                expense(9_000, LocalDate.of(2026, 4, 10)),
            ),
        )
        val streak = insights.motivation.firstOrNull {
            it.kind == MotivationKind.BUDGET_STREAK
        }
        assertTrue(streak != null)
        assertEquals(13, streak!!.months)
    }

    @Test
    fun theCurrentMonthShowsBudgetHeadroom() {
        val budget = Budget(
            id = "b1",
            categoryId = food.id,
            amount = Money(10_000, eur),
            effectiveFrom = LocalDate.of(2026, 1, 1),
        )
        val insights = compute(
            budgets = listOf(budget),
            entries = listOf(expense(4_000, LocalDate.of(2026, 6, 10))),
        )
        val headroom = insights.motivation.firstOrNull {
            it.kind == MotivationKind.BUDGET_HEADROOM
        }
        assertTrue(headroom != null)
        assertEquals(6_000L, headroom!!.amount?.amountMinor)
    }

    @Test
    fun anOverspendingPaceBecomesABudgetForecast() {
        val budget = Budget(
            id = "b1",
            categoryId = food.id,
            amount = Money(10_000, eur),
            effectiveFrom = LocalDate.of(2026, 1, 1),
        )
        val insights = compute(
            budgets = listOf(budget),
            entries = listOf(expense(8_000, LocalDate.of(2026, 6, 10))),
        )
        val forecast = insights.predictions.firstOrNull {
            it.kind == PredictionKind.BUDGET_FORECAST
        }
        assertTrue(forecast != null)
        assertEquals("Food", forecast!!.categoryName)
        assertEquals(6_000L, forecast.amount?.amountMinor)
    }

    @Test
    fun recurringPaymentsDueSoonBecomeAPrediction() {
        val rule = RecurringRule(
            id = "r1",
            accountId = "a",
            type = EntryType.EXPENSE,
            amount = Money(-1_299, eur),
            description = "Streaming",
            categoryId = null,
            frequency = Frequency.MONTHLY,
            anchorDate = LocalDate.of(2026, 1, 20),
            nextDueDate = LocalDate.of(2026, 6, 20),
            active = true,
        )
        val insights = compute(recurring = listOf(rule))
        val due = insights.predictions.firstOrNull { it.kind == PredictionKind.RECURRING_DUE }
        assertTrue(due != null)
        assertEquals(1, due!!.count)
        assertEquals(1_299L, due.amount?.amountMinor)
    }

    @Test
    fun disablingPredictionsRemovesThem() {
        val goal = Goal(
            id = "g1",
            name = "Laptop",
            targetAmount = Money(120_000, eur),
            targetDate = null,
            currency = eur,
            currentAmount = Money(30_000, eur),
            contributions = listOf(contribution("g1", 30_000, LocalDate.of(2026, 5, 10))),
        )
        val insights = compute(
            goals = listOf(goal),
            settings = InsightSettings(predictionsEnabled = false),
        )
        assertTrue(insights.predictions.isEmpty())
    }

    @Test
    fun recurringIncomeIsNotForecastAsAPayment() {
        val rule = RecurringRule(
            id = "r1",
            accountId = "a",
            type = EntryType.INCOME,
            amount = Money(280_000, eur),
            description = "Salary",
            categoryId = null,
            frequency = Frequency.MONTHLY,
            anchorDate = LocalDate.of(2026, 1, 20),
            nextDueDate = LocalDate.of(2026, 6, 20),
            active = true,
        )
        val insights = compute(recurring = listOf(rule))
        assertTrue(insights.predictions.none { it.kind == PredictionKind.RECURRING_DUE })
    }

    @Test
    fun aBudgetOnAChildCategoryCoversItsParent() {
        val child = Category(
            id = "c2",
            kind = CategoryKind.EXPENSE,
            name = "Coffee",
            parentId = food.id,
            archived = false,
        )
        val budget = Budget(
            id = "b1",
            categoryId = child.id,
            amount = Money(10_000, eur),
            effectiveFrom = LocalDate.of(2026, 1, 1),
        )
        val insights = compute(
            categories = listOf(food, child),
            budgets = listOf(budget),
            entries = listOf(
                Entry(
                    id = "e1",
                    accountId = "a",
                    type = EntryType.EXPENSE,
                    amount = Money(-5_000, eur),
                    date = LocalDate.of(2026, 6, 10),
                    description = "coffee",
                    categoryId = child.id,
                ),
            ),
        )
        assertTrue(insights.advice.none { it.kind == AdviceKind.UNBUDGETED_CATEGORY })
    }

    private fun compute(
        entries: List<Entry> = emptyList(),
        budgets: List<Budget> = emptyList(),
        goals: List<Goal> = emptyList(),
        recurring: List<RecurringRule> = emptyList(),
        settings: InsightSettings = InsightSettings(),
        categories: List<Category> = listOf(food),
    ): Insights = computeInsights(
        accounts = emptyList(),
        entries = entries,
        categories = categories,
        budgets = budgets,
        valuations = emptyList(),
        base = eur,
        rates = emptyMap(),
        today = today,
        settings = settings,
        goals = goals,
        recurring = recurring,
    )

    private fun contribution(goalId: String, amount: Long, date: LocalDate) = GoalContribution(
        id = "c-$amount-$date",
        goalId = goalId,
        amount = Money(amount, eur),
        date = date,
    )

    private fun expense(amount: Long, date: LocalDate) = Entry(
        id = "e-$amount-$date",
        accountId = "a",
        type = EntryType.EXPENSE,
        amount = Money(-amount, eur),
        date = date,
        description = "expense",
        categoryId = food.id,
    )
}
