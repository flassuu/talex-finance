package io.github.flassuu.talex.domain.insights

import io.github.flassuu.talex.core.money.CurrencyCode
import io.github.flassuu.talex.core.money.Money
import io.github.flassuu.talex.core.money.convertMinor
import io.github.flassuu.talex.domain.ledger.refundFactor
import io.github.flassuu.talex.domain.ledger.refundsByOriginal
import io.github.flassuu.talex.domain.model.Account
import io.github.flassuu.talex.domain.model.AccountType
import io.github.flassuu.talex.domain.model.Budget
import io.github.flassuu.talex.domain.model.Category
import io.github.flassuu.talex.domain.model.Entry
import io.github.flassuu.talex.domain.model.EntryType
import io.github.flassuu.talex.domain.model.Goal
import io.github.flassuu.talex.domain.model.RecurringRule
import io.github.flassuu.talex.domain.model.Valuation
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import kotlin.math.ceil
import kotlin.math.roundToLong

/** Configurable thresholds and per-section switches for local insights (ADR-0036). */
data class InsightSettings(
    val alertsEnabled: Boolean = true,
    val adviceEnabled: Boolean = true,
    val motivationEnabled: Boolean = true,
    val predictionsEnabled: Boolean = true,
    val negativeCashFlowMonths: Int = 2,
    val netWorthDeclineMonths: Int = 2,
    val riskyShareLimitPercent: Int = 20,
    val idleCashThresholdMajor: Long = 1000,
    val idleDays: Int = 30,
    val risingCategoryPercent: Int = 25,
    val savingsRatePoints: Int = 5,
    val disabledAlerts: Set<String> = emptySet(),
    val disabledAdvice: Set<String> = emptySet(),
) {
    companion object {
        fun normalizeMonths(value: Int) = value.coerceIn(1, 12)
        fun normalizePercent(value: Int) = value.coerceIn(1, 100)
        fun normalizeIdleDays(value: Int) = value.coerceIn(1, 365)
        fun normalizeAmount(value: Long) = value.coerceIn(0L, 1_000_000_000_000L)
    }
}

/** The four sections of the Insights feed, in display order. */
enum class InsightType {
    ALERT,
    ADVICE,
    MOTIVATION,
    PREDICTION,
}

enum class AlertKind {
    NEGATIVE_CASH_FLOW,
    NET_WORTH_DECLINE,
    BUDGET_EXCEEDED,
    RISKY_ALLOCATION,
    IDLE_CASH,
}

enum class AdviceKind {
    RISING_CATEGORY,
    UNBUDGETED_CATEGORY,
    SAVINGS_RATE_TREND,
}

enum class MotivationKind {
    GOAL_COMPLETED,
    GOAL_PROGRESS,
    BUDGET_STREAK,
    BUDGET_HEADROOM,
    SAVINGS_STREAK,
    NET_WORTH_GROWTH,
}

enum class PredictionKind {
    GOAL_ETA,
    BUDGET_FORECAST,
    RECURRING_DUE,
}

enum class AdviceTone {
    POSITIVE,
    NEUTRAL,
    WARNING,
}

data class Alert(
    val kind: AlertKind,
    val months: Int = 0,
    val budgetCount: Int = 0,
    val share: Double = 0.0,
    val amount: Money? = null,
    val accountName: String? = null,
)

data class Advice(
    val kind: AdviceKind,
    val tone: AdviceTone,
    val categoryName: String? = null,
    val percent: Double = 0.0,
    val amount: Money? = null,
    val points: Double = 0.0,
)

/** Positive reinforcement computed from the same ledger (8.10). */
data class Motivation(
    val kind: MotivationKind,
    val tone: AdviceTone = AdviceTone.POSITIVE,
    val goalName: String? = null,
    val categoryName: String? = null,
    val percent: Double = 0.0,
    val months: Int = 0,
    val amount: Money? = null,
    val completedAt: LocalDate? = null,
)

/** A forward-looking, still local forecast (8.10). Never a promise. */
data class Prediction(
    val kind: PredictionKind,
    val goalName: String? = null,
    val categoryName: String? = null,
    val months: Int = 0,
    val etaDate: LocalDate? = null,
    val amount: Money? = null,
    val count: Int = 0,
    val overBudget: Boolean = false,
)

data class Insights(
    val alerts: List<Alert> = emptyList(),
    val advice: List<Advice> = emptyList(),
    val motivation: List<Motivation> = emptyList(),
    val predictions: List<Prediction> = emptyList(),
) {
    val isEmpty: Boolean
        get() = alerts.isEmpty() && advice.isEmpty() &&
            motivation.isEmpty() && predictions.isEmpty()
}

/**
 * Computes the local insight feed from the ledger alone (ADR-0036, extended in
 * Phase 8). No background task, no network, no dependency; every signal is a
 * pure function of data the app already holds.
 */
fun computeInsights(
    accounts: List<Account>,
    entries: List<Entry>,
    categories: List<Category>,
    budgets: List<Budget>,
    valuations: List<Valuation>,
    base: CurrencyCode,
    rates: Map<Pair<String, String>, String>,
    today: LocalDate,
    settings: InsightSettings,
    goals: List<Goal> = emptyList(),
    recurring: List<RecurringRule> = emptyList(),
): Insights {
    fun convert(money: Money): Long =
        convertMinor(money.amountMinor, money.currency, base, rates)

    val refunds = refundsByOriginal(entries)
    val categoryById = categories.associateBy { it.id }
    fun topIdOf(categoryId: String): String =
        categoryById[categoryId]?.parentId ?: categoryId

    fun monthFlows(month: YearMonth): Pair<Long, Long> {
        var income = 0L
        var expenses = 0L
        val start = month.atDay(1)
        val end = month.atEndOfMonth()
        entries.forEach { entry ->
            if (entry.deletedAt != null) return@forEach
            if (entry.type != EntryType.INCOME && entry.type != EntryType.EXPENSE) return@forEach
            if (entry.date.isBefore(start) || entry.date.isAfter(end)) return@forEach
            val converted = convert(entry.amount)
            if (entry.type == EntryType.INCOME) {
                income += converted
            } else {
                expenses += (converted * -refundFactor(entry, refunds)).roundToLong()
            }
        }
        return income to expenses
    }

    /** Expense totals with split shares and refunds applied, rolled up to the top category. */
    fun expenseByTopCategory(month: YearMonth): Map<String, Long> {
        val start = month.atDay(1)
        val end = month.atEndOfMonth()
        val totals = mutableMapOf<String, Long>()
        entries.forEach { entry ->
            if (entry.deletedAt != null || entry.type != EntryType.EXPENSE) return@forEach
            if (entry.date.isBefore(start) || entry.date.isAfter(end)) return@forEach
            val factor = refundFactor(entry, refunds)
            if (factor <= 0.0) return@forEach
            val shares = if (entry.lines.isNotEmpty()) {
                entry.lines.map { it.categoryId to it.amount }
            } else {
                listOfNotNull(entry.categoryId?.let { it to entry.amount })
            }
            shares.forEach { (categoryId, amount) ->
                val id = topIdOf(categoryId)
                totals[id] = (totals[id] ?: 0L) + (-convert(amount) * factor).roundToLong()
            }
        }
        return totals
    }

    /** Expense totals per exact category (no roll-up), for budgets on any level. */
    fun expenseByExactCategory(month: YearMonth): Map<String, Long> {
        val start = month.atDay(1)
        val end = month.atEndOfMonth()
        val totals = mutableMapOf<String, Long>()
        entries.forEach { entry ->
            if (entry.deletedAt != null || entry.type != EntryType.EXPENSE) return@forEach
            if (entry.date.isBefore(start) || entry.date.isAfter(end)) return@forEach
            val factor = refundFactor(entry, refunds)
            if (factor <= 0.0) return@forEach
            val shares = if (entry.lines.isNotEmpty()) {
                entry.lines.map { it.categoryId to it.amount }
            } else {
                listOfNotNull(entry.categoryId?.let { it to entry.amount })
            }
            shares.forEach { (categoryId, amount) ->
                totals[categoryId] = (totals[categoryId] ?: 0L) + (-convert(amount) * factor).roundToLong()
            }
        }
        return totals
    }

    /** The limit in force for each budgeted category in [month] (latest effective row). */
    fun limitsFor(month: YearMonth): Map<String, Long> {
        val monthStart = month.atDay(1)
        val monthEnd = month.atEndOfMonth()
        return budgets
            .filter {
                !it.effectiveFrom.isAfter(monthEnd) &&
                    (it.closedAt == null || !it.closedAt.isBefore(monthStart))
            }
            .groupBy { it.categoryId }
            .mapValues { (_, rows) -> convert(rows.maxByOrNull { it.effectiveFrom }!!.amount) }
    }

    val exactCache = mutableMapOf<YearMonth, Map<String, Long>>()

    fun spentForBudget(month: YearMonth, categoryId: String): Long {
        val ids = (categories.filter { it.parentId == categoryId }.map { it.id } + categoryId).toSet()
        val exact = exactCache.getOrPut(month) { expenseByExactCategory(month) }
        return ids.sumOf { exact[it] ?: 0L }
    }

    val entriesByAccount = entries.groupBy { it.accountId }
    val valuationsByAccount = valuations.groupBy { it.accountId }

    fun netWorthAt(date: LocalDate): Long = accounts.sumOf { account ->
        if (account.type.isValuationBased) {
            valuationsByAccount[account.id].orEmpty()
                .filter { !it.date.isAfter(date) }
                .maxByOrNull { it.date }
                ?.let { convert(it.amount) }
                ?: 0L
        } else {
            entriesByAccount[account.id].orEmpty()
                .filter { it.deletedAt == null && !it.date.isAfter(date) }
                .sumOf { convert(it.amount) }
        }
    }

    // Thirteen months keep the 1-12 month thresholds reachable: the decline
    // signal compares each month-end with the previous one, so 12 declines need 13.
    val completedMonths = (1..13).map { YearMonth.from(today).minusMonths(it.toLong()) }
    val currentMonth = YearMonth.from(today)

    val alerts = mutableListOf<Alert>()
    if (settings.alertsEnabled) {
        // Negative cash-flow streak over completed months, newest first.
        var cashStreak = 0
        for (month in completedMonths) {
            val (income, expenses) = monthFlows(month)
            if (income - expenses < 0) cashStreak++ else break
        }
        if (cashStreak >= settings.negativeCashFlowMonths) {
            alerts += Alert(AlertKind.NEGATIVE_CASH_FLOW, months = cashStreak)
        }

        // Net-worth decline streak: month-end capital below the previous month.
        var declineStreak = 0
        for (index in 0 until completedMonths.size - 1) {
            val current = netWorthAt(completedMonths[index].atEndOfMonth())
            val previous = netWorthAt(completedMonths[index + 1].atEndOfMonth())
            if (current < previous) declineStreak++ else break
        }
        if (declineStreak >= settings.netWorthDeclineMonths) {
            alerts += Alert(AlertKind.NET_WORTH_DECLINE, months = declineStreak)
        }

        // Budget exceeded uses the current month so the user can react (ADR-0036).
        val monthEnd = currentMonth.atEndOfMonth()
        val activeBudgets = budgets.filter {
            it.closedAt == null && !it.effectiveFrom.isAfter(monthEnd)
        }
        val currentExact = expenseByExactCategory(currentMonth)
        val overBudget = activeBudgets.count { budget ->
            val ids = (categories.filter { it.parentId == budget.categoryId }.map { it.id } +
                budget.categoryId).toSet()
            ids.sumOf { currentExact[it] ?: 0L } > convert(budget.amount)
        }
        if (overBudget > 0) {
            alerts += Alert(AlertKind.BUDGET_EXCEEDED, budgetCount = overBudget)
        }

        // Risky allocation: medium and high share of capital (ADR-0035).
        val capitalAccounts = accounts.filter {
            it.type == AccountType.INVESTMENT || it.type.isValuationBased ||
                it.type == AccountType.CHECKING || it.type == AccountType.SAVINGS ||
                it.type == AccountType.CASH
        }
        fun riskOf(account: Account) = when {
            account.type.isValuationBased -> account.risk
            account.type == AccountType.INVESTMENT -> io.github.flassuu.talex.domain.model.RiskTier.MEDIUM
            else -> io.github.flassuu.talex.domain.model.RiskTier.LOW
        }
        val riskCapital = capitalAccounts.sumOf { convert(it.balance) }
        val risky = capitalAccounts
            .filter { riskOf(it) != io.github.flassuu.talex.domain.model.RiskTier.LOW }
            .sumOf { convert(it.balance) }
        val riskyShare = if (riskCapital > 0) risky.toDouble() / riskCapital else 0.0
        if (riskCapital > 0 && riskyShare > settings.riskyShareLimitPercent / 100.0) {
            alerts += Alert(AlertKind.RISKY_ALLOCATION, share = riskyShare)
        }

        // Idle cash: a cash balance with no activity for N days. The threshold is in
        // the base currency, so the account balance is converted before comparing.
        val thresholdFactor = pow10(base.fractionDigits)
        val thresholdMinor = if (settings.idleCashThresholdMajor >
            Long.MAX_VALUE / thresholdFactor
        ) {
            Long.MAX_VALUE
        } else {
            settings.idleCashThresholdMajor * thresholdFactor
        }
        val cutoff = today.minusDays(settings.idleDays.toLong())
        val idleAccount = accounts.firstOrNull { account ->
            val balanceBase = convert(account.balance)
            (account.type == AccountType.CHECKING ||
                account.type == AccountType.SAVINGS ||
                account.type == AccountType.CASH) &&
                !account.archived &&
                balanceBase > 0 &&
                balanceBase >= thresholdMinor &&
                entries.none {
                    it.accountId == account.id && it.deletedAt == null &&
                        !it.date.isBefore(cutoff) && !it.date.isAfter(today)
                }
        }
        if (idleAccount != null) {
            alerts += Alert(
                AlertKind.IDLE_CASH,
                amount = Money(idleAccount.balance.amountMinor, idleAccount.currency),
                accountName = idleAccount.name,
            )
        }
    }

    val advice = mutableListOf<Advice>()
    if (settings.adviceEnabled) {
        val previousMonths = (1..3).map { currentMonth.minusMonths(it.toLong()) }

        val current = expenseByTopCategory(currentMonth)
        val history = previousMonths.map { expenseByTopCategory(it) }

        // Rising category: at least 25% above its three-month average.
        val rising = current.mapNotNull { (id, amount) ->
            val average = history.mapNotNull { it[id] }.takeIf { it.isNotEmpty() }
                ?.average() ?: return@mapNotNull null
            if (average <= 0.0) return@mapNotNull null
            val change = (amount - average) / average
            if (change >= settings.risingCategoryPercent / 100.0) {
                Triple(categoryById[id]?.name, amount - average, change)
            } else {
                null
            }
        }.maxByOrNull { it.third }
        if (rising != null) {
            advice += Advice(
                kind = AdviceKind.RISING_CATEGORY,
                tone = AdviceTone.WARNING,
                categoryName = rising.first,
                percent = rising.third,
                amount = Money(rising.second.roundToLong(), base),
            )
        }

        // Top unbudgeted category in the current month. A budget on any child
        // counts as a budget for its top-level parent.
        val currentMonthEnd = currentMonth.atEndOfMonth()
        val budgetedIds = budgets
            .filter { it.closedAt == null && !it.effectiveFrom.isAfter(currentMonthEnd) }
            .map { topIdOf(it.categoryId) }
            .toSet()
        val topUnbudgeted = current
            .filterKeys { it !in budgetedIds }
            .maxByOrNull { it.value }
        if (topUnbudgeted != null) {
            advice += Advice(
                kind = AdviceKind.UNBUDGETED_CATEGORY,
                tone = AdviceTone.NEUTRAL,
                categoryName = categoryById[topUnbudgeted.key]?.name,
                amount = Money(topUnbudgeted.value, base),
            )
        }

        // Savings-rate trend versus the previous completed month.
        val (income, expenses) = monthFlows(currentMonth)
        val currentRate = if (income > 0) (income - expenses).toDouble() / income else null
        val (previousIncome, previousExpenses) = monthFlows(previousMonths.first())
        val previousRate = if (previousIncome > 0) {
            (previousIncome - previousExpenses).toDouble() / previousIncome
        } else {
            null
        }
        if (currentRate != null && previousRate != null) {
            val points = (currentRate - previousRate) * 100
            if (kotlin.math.abs(points) >= settings.savingsRatePoints) {
                advice += Advice(
                    kind = AdviceKind.SAVINGS_RATE_TREND,
                    tone = if (points >= 0) AdviceTone.POSITIVE else AdviceTone.WARNING,
                    points = points,
                )
            }
        }
    }

    val motivation = mutableListOf<Motivation>()
    val predictions = mutableListOf<Prediction>()

    if (settings.motivationEnabled) {
        // Goals: completed recently and the most advanced in-progress ones.
        val goalInfo = goals.mapNotNull { goal ->
            val target = convert(goal.targetAmount)
            if (target <= 0) return@mapNotNull null
            val current = convert(goal.currentAmount)
            Triple(goal, target, current)
        }
        goalInfo.filter { (_, target, current) -> current >= target }.forEach { (goal, target, current) ->
            var running = 0L
            var completedAt: LocalDate? = null
            goal.contributions.sortedBy { it.date }.forEach { contribution ->
                if (completedAt == null) {
                    running += convert(contribution.amount)
                    if (running >= target) completedAt = contribution.date
                }
            }
            val recent = completedAt == null || !completedAt.isBefore(today.minusMonths(3))
            if (recent) {
                motivation += Motivation(
                    kind = MotivationKind.GOAL_COMPLETED,
                    goalName = goal.name,
                    percent = current.toDouble() / target * 100,
                    completedAt = completedAt,
                )
            }
        }
        goalInfo
            .filter { (_, target, current) -> current in 1 until target }
            .sortedByDescending { (_, target, current) -> current.toDouble() / target }
            .take(2)
            .forEach { (goal, target, current) ->
                motivation += Motivation(
                    kind = MotivationKind.GOAL_PROGRESS,
                    goalName = goal.name,
                    percent = current.toDouble() / target * 100,
                )
            }

        // Budget streak: consecutive completed months with every limit respected.
        var budgetStreak = 0
        for (month in completedMonths) {
            val limits = limitsFor(month)
            if (limits.isEmpty()) break
            val clean = limits.all { (categoryId, limit) ->
                spentForBudget(month, categoryId) <= limit
            }
            if (clean) budgetStreak++ else break
        }
        if (budgetStreak >= 2) {
            motivation += Motivation(kind = MotivationKind.BUDGET_STREAK, months = budgetStreak)
        }

        // Current-month headroom across budgets that are still under the limit.
        val currentLimits = limitsFor(currentMonth)
        if (currentLimits.isNotEmpty()) {
            var headroom = 0L
            var exceeded = false
            currentLimits.forEach { (categoryId, limit) ->
                val remaining = limit - spentForBudget(currentMonth, categoryId)
                if (remaining < 0) exceeded = true else headroom += remaining
            }
            if (!exceeded && headroom > 0) {
                motivation += Motivation(
                    kind = MotivationKind.BUDGET_HEADROOM,
                    amount = Money(headroom, base),
                )
            }
        }

        // Positive savings streak over completed months.
        var savingsStreak = 0
        for (month in completedMonths) {
            val (income, expenses) = monthFlows(month)
            if (income > expenses) savingsStreak++ else break
        }
        if (savingsStreak >= 2) {
            motivation += Motivation(kind = MotivationKind.SAVINGS_STREAK, months = savingsStreak)
        }

        // Net-worth growth over the last three months.
        val now = netWorthAt(today)
        val before = netWorthAt(today.minusMonths(3))
        if (before > 0 && now > before) {
            val growth = (now - before).toDouble() / before
            if (growth >= 0.05) {
                motivation += Motivation(
                    kind = MotivationKind.NET_WORTH_GROWTH,
                    percent = growth * 100,
                    months = 3,
                )
            }
        }
    }

    if (settings.predictionsEnabled) {
        // Goal pace: average positive contributions since the goal was funded,
        // capped at three months so a brand-new goal is not projected too low.
        goals.forEach { goal ->
            val target = convert(goal.targetAmount)
            val current = convert(goal.currentAmount)
            if (target <= 0 || current >= target) return@forEach
            val since = today.minusMonths(3)
            val recentContributions = goal.contributions.filter {
                !it.date.isBefore(since) && !it.date.isAfter(today) && it.amount.amountMinor > 0
            }
            val firstContribution = goal.contributions
                .filter { !it.date.isAfter(today) }
                .minByOrNull { it.date }
            val monthsElapsed = firstContribution?.let {
                ChronoUnit.MONTHS.between(
                    it.date.withDayOfMonth(1),
                    today.withDayOfMonth(1),
                ).toInt().coerceIn(1, 3)
            } ?: 3
            val monthly = recentContributions.sumOf { convert(it.amount) } / monthsElapsed
            if (monthly <= 0) return@forEach
            val remaining = target - current
            val months = ceil(remaining.toDouble() / monthly).toInt().coerceIn(1, 600)
            predictions += Prediction(
                kind = PredictionKind.GOAL_ETA,
                goalName = goal.name,
                months = months,
                etaDate = today.plusMonths(months.toLong()),
            )
        }

        // Budget forecast: where the current month ends at today's pace.
        if (today.dayOfMonth >= 3) {
            val days = currentMonth.lengthOfMonth()
            val currentLimits = limitsFor(currentMonth)
            val forecasts = currentLimits.mapNotNull { (categoryId, limit) ->
                val spent = spentForBudget(currentMonth, categoryId)
                val projected = spent.toDouble() * days / today.dayOfMonth
                if (projected <= limit) return@mapNotNull null
                categoryById[categoryId]?.name to (projected.roundToLong() - limit)
            }
            forecasts.maxByOrNull { it.second }?.let { (name, overage) ->
                predictions += Prediction(
                    kind = PredictionKind.BUDGET_FORECAST,
                    categoryName = name,
                    amount = Money(overage, base),
                    overBudget = true,
                )
            }
        }

        // Recurring expenses due in the next seven days. Income and transfers are
        // not "payments", so only expenses contribute.
        val horizon = today.plusDays(7)
        val due = recurring.filter {
            it.active && it.type == EntryType.EXPENSE &&
                !it.nextDueDate.isBefore(today) && !it.nextDueDate.isAfter(horizon)
        }
        if (due.isNotEmpty()) {
            predictions += Prediction(
                kind = PredictionKind.RECURRING_DUE,
                count = due.size,
                amount = Money(due.sumOf { kotlin.math.abs(convert(it.amount)) }, base),
            )
        }
    }

    return Insights(
        alerts = alerts.filter { it.kind.name !in settings.disabledAlerts },
        advice = advice.filter { it.kind.name !in settings.disabledAdvice },
        motivation = motivation,
        predictions = predictions,
    )
}

private fun pow10(exponent: Int): Long {
    var result = 1L
    repeat(exponent.coerceIn(0, 4)) { result *= 10 }
    return result
}
