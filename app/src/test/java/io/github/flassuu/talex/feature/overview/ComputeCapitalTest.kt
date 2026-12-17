package io.github.flassuu.talex.feature.overview

import io.github.flassuu.talex.core.money.CurrencyCode
import io.github.flassuu.talex.core.money.Money
import io.github.flassuu.talex.domain.model.Account
import io.github.flassuu.talex.domain.model.AccountType
import io.github.flassuu.talex.domain.model.Category
import io.github.flassuu.talex.domain.model.CategoryKind
import io.github.flassuu.talex.domain.model.Entry
import io.github.flassuu.talex.domain.model.EntryLine
import io.github.flassuu.talex.domain.model.EntryType
import io.github.flassuu.talex.domain.model.Frequency
import io.github.flassuu.talex.domain.model.Goal
import io.github.flassuu.talex.domain.model.RecurringRule
import io.github.flassuu.talex.domain.model.Valuation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ComputeCapitalTest {

    private val eur = CurrencyCode.EUR
    private val usd = CurrencyCode.USD
    private val today = LocalDate.of(2026, 3, 15)

    @Test
    fun worksAndIdleFollowAccountTypes() {
        val accounts = listOf(
            account("inv", AccountType.INVESTMENT, eur, 10_000),
            account("chk", AccountType.CHECKING, eur, 5_000),
            account("sav", AccountType.SAVINGS, eur, 2_000),
            account("cash", AccountType.CASH, eur, 1_000),
            account("loan", AccountType.LOAN, eur, -3_000),
        )
        val state = computeCapital(accounts, emptyList(), emptyList(), emptyList(), eur, emptyMap(), today)
        assertEquals(10_000L, state.works.amountMinor)
        assertEquals(8_000L, state.idle.amountMinor)
    }

    @Test
    fun assetsCountAsWorksAndLiabilitiesReduceNetWorth() {
        val accounts = listOf(
            account("inv", AccountType.INVESTMENT, eur, 10_000),
            account("home", AccountType.PROPERTY, eur, 200_000),
            account("car", AccountType.VEHICLE, eur, 15_000),
            account("loan", AccountType.LOAN, eur, -50_000),
        )
        val state = computeCapital(accounts, emptyList(), emptyList(), emptyList(), eur, emptyMap(), today)
        assertEquals(225_000L, state.works.amountMinor)
        assertEquals(175_000L, state.netWorth.amountMinor)
    }

    @Test
    fun lostCountsRecurringAndUnnecessarySpending() {
        val leisure = Category("leisure", CategoryKind.EXPENSE, "Leisure", null, archived = false, unnecessary = true)
        val food = Category("food", CategoryKind.EXPENSE, "Food", null, archived = false)
        val accounts = listOf(account("chk", AccountType.CHECKING, eur, 0))
        val entries = listOf(
            entry("e1", "chk", EntryType.EXPENSE, -1_000, LocalDate.of(2026, 3, 2), sourceRuleId = "r1"),
            entry("e2", "chk", EntryType.EXPENSE, -500, LocalDate.of(2026, 3, 3), categoryId = "leisure"),
            entry("e3", "chk", EntryType.EXPENSE, -2_000, LocalDate.of(2026, 3, 4), categoryId = "food"),
            entry("e4", "chk", EntryType.EXPENSE, -2_000, LocalDate.of(2026, 2, 28), sourceRuleId = "r1"),
        )
        val state = computeCapital(
            accounts,
            entries,
            listOf(leisure, food),
            emptyList(),
            eur,
            emptyMap(),
            today,
        )
        assertEquals(1_500L, state.lost.amountMinor)
    }

    @Test
    fun savingsRateUsesThisMonthIncomeAndExpenses() {
        val accounts = listOf(account("chk", AccountType.CHECKING, eur, 0))
        val entries = listOf(
            entry("i1", "chk", EntryType.INCOME, 10_000, LocalDate.of(2026, 3, 1)),
            entry("e1", "chk", EntryType.EXPENSE, -4_000, LocalDate.of(2026, 3, 2)),
        )
        val state = computeCapital(accounts, entries, emptyList(), emptyList(), eur, emptyMap(), today)
        assertEquals(0.6, state.savingsRate ?: 0.0, 0.0001)
    }

    @Test
    fun convertsBalancesUsingTheLatestRate() {
        val accounts = listOf(account("usd", AccountType.CHECKING, usd, 10_000))
        val rates = mapOf((usd.value to eur.value) to "0.9")
        val state = computeCapital(accounts, emptyList(), emptyList(), emptyList(), eur, rates, today)
        assertEquals(9_000L, state.idle.amountMinor)
    }

    @Test
    fun categoryRollupIncludesChildrenAndSplits() {
        val food = Category("food", CategoryKind.EXPENSE, "Food", null, archived = false)
        val groceries = Category("groceries", CategoryKind.EXPENSE, "Groceries", "food", archived = false)
        val accounts = listOf(account("chk", AccountType.CHECKING, eur, 0))
        val entries = listOf(
            entry("e1", "chk", EntryType.EXPENSE, -1_000, LocalDate.of(2026, 3, 2), categoryId = "food"),
            splitEntry("e2", "chk", -1_000, LocalDate.of(2026, 3, 3), categoryId = "groceries"),
        )
        val state = computeCapital(
            accounts,
            entries,
            listOf(food, groceries),
            emptyList(),
            eur,
            emptyMap(),
            today,
        )
        assertEquals(1, state.topCategories.size)
        assertEquals("food", state.topCategories.single().category.id)
        assertEquals(2_000L, state.topCategories.single().amount.amountMinor)
    }

    @Test
    fun trendFillsEachDayFromEntriesUpToThatDay() {
        val accounts = listOf(account("chk", AccountType.CHECKING, eur, 0))
        val entries = listOf(
            entry("e1", "chk", EntryType.INCOME, 5_000, LocalDate.of(2026, 3, 1)),
            entry("e2", "chk", EntryType.EXPENSE, -2_000, LocalDate.of(2026, 3, 10)),
        )
        val state = computeCapital(accounts, entries, emptyList(), emptyList(), eur, emptyMap(), today)
        val days = state.netWorthTrends.getValue(NetWorthRange.DAYS)
        assertEquals(15, days.size)
        assertEquals(LocalDate.of(2026, 3, 1), days.first().date)
        assertEquals(5_000L, days.first().amountMinor)
        assertEquals(3_000L, days.last().amountMinor)
        val weeks = state.netWorthTrends.getValue(NetWorthRange.WEEKS)
        assertTrue(weeks.size >= 26)
        assertEquals(3_000L, weeks.last().amountMinor)
        val months = state.netWorthTrends.getValue(NetWorthRange.MONTHS)
        assertEquals(3, months.size)
        assertTrue(months.last().amountMinor <= 3_000L)
        assertEquals(3_000L, months.last().amountMinor)
    }

    @Test
    fun trendUsesTheLatestValuationOnOrBeforeEachDay() {
        val accounts = listOf(account("home", AccountType.PROPERTY, eur, 200_000))
        val valuations = listOf(
            Valuation("v1", "home", Money(100_000, eur), LocalDate.of(2026, 3, 1)),
            Valuation("v2", "home", Money(200_000, eur), LocalDate.of(2026, 3, 10)),
        )
        val state = computeCapital(accounts, emptyList(), emptyList(), valuations, eur, emptyMap(), today)
        val days = state.netWorthTrends.getValue(NetWorthRange.DAYS)
        assertEquals(200_000L, days.last().amountMinor)
        assertEquals(100_000L, days.first { it.date == LocalDate.of(2026, 3, 1) }.amountMinor)
    }

    @Test
    fun investmentPreviewsListAccountsByBalance() {
        val accounts = listOf(
            account("a", AccountType.INVESTMENT, eur, 50_000),
            account("b", AccountType.INVESTMENT, eur, 100_000),
            account("c", AccountType.CHECKING, eur, 999_000),
        )
        val state = computeCapital(accounts, emptyList(), emptyList(), emptyList(), eur, emptyMap(), today)
        assertEquals(2, state.investmentCount)
        assertEquals(listOf("b", "a"), state.investmentPreviews.map { it.name })
        assertEquals(100_000L, state.investmentPreviews.first().balance.amountMinor)
    }

    @Test
    fun subscriptionPreviewsListActiveExpensesByNextDue() {
        val accounts = listOf(account("chk", AccountType.CHECKING, eur, 0))
        val rules = listOf(
            RecurringRule(
                id = "r1",
                accountId = "chk",
                type = EntryType.EXPENSE,
                amount = Money(-500, eur),
                description = "Music",
                categoryId = null,
                frequency = Frequency.MONTHLY,
                anchorDate = LocalDate.of(2026, 1, 20),
                nextDueDate = LocalDate.of(2026, 3, 20),
                active = true,
            ),
            RecurringRule(
                id = "r2",
                accountId = "chk",
                type = EntryType.EXPENSE,
                amount = Money(-1_000, eur),
                description = "Cloud",
                categoryId = null,
                frequency = Frequency.MONTHLY,
                anchorDate = LocalDate.of(2026, 1, 5),
                nextDueDate = LocalDate.of(2026, 3, 18),
                active = true,
            ),
            RecurringRule(
                id = "r3",
                accountId = "chk",
                type = EntryType.EXPENSE,
                amount = Money(-900, eur),
                description = "Paused",
                categoryId = null,
                frequency = Frequency.MONTHLY,
                anchorDate = LocalDate.of(2026, 1, 9),
                nextDueDate = LocalDate.of(2026, 3, 9),
                active = false,
            ),
        )
        val state = computeCapital(
            accounts = accounts,
            entries = emptyList(),
            categories = emptyList(),
            valuations = emptyList(),
            base = eur,
            rates = emptyMap(),
            today = today,
            recurring = rules,
        )
        assertEquals(2, state.subscriptionCount)
        assertEquals(listOf("Cloud", "Music"), state.subscriptionPreviews.map { it.name })
        assertEquals(LocalDate.of(2026, 3, 18), state.subscriptionPreviews.first().nextDue)
        assertEquals(-1_500L, state.subscriptionsMonthly.amountMinor)
    }

    @Test
    fun netAssetsSubtractLiabilitiesFromAssets() {
        val accounts = listOf(
            account("home", AccountType.PROPERTY, eur, 200_000),
            account("loan", AccountType.LOAN, eur, -50_000),
        )
        val state = computeCapital(accounts, emptyList(), emptyList(), emptyList(), eur, emptyMap(), today)
        assertEquals(200_000L, state.assetsTotal.amountMinor)
        assertEquals(50_000L, state.liabilitiesTotal.amountMinor)
        assertEquals(150_000L, state.netAssets.amountMinor)
    }

    @Test
    fun goalTotalsConvertToBaseCurrency() {
        val accounts = listOf(account("chk", AccountType.CHECKING, eur, 0))
        val rates = mapOf((usd.value to eur.value) to "0.5")
        val goals = listOf(
            Goal(
                id = "g1",
                name = "Trip",
                targetAmount = Money(10_000, eur),
                targetDate = LocalDate.of(2026, 12, 1),
                currency = eur,
                currentAmount = Money(2_500, eur),
            ),
            Goal(
                id = "g2",
                name = "Laptop",
                targetAmount = Money(4_000, usd),
                targetDate = null,
                currency = usd,
                currentAmount = Money(1_000, usd),
            ),
        )
        val state = computeCapital(
            accounts = accounts,
            entries = emptyList(),
            categories = emptyList(),
            valuations = emptyList(),
            base = eur,
            rates = rates,
            today = today,
            goals = goals,
        )
        assertEquals(2, state.goalCount)
        assertEquals(3_000L, state.goalSaved.amountMinor)
        assertEquals(12_000L, state.goalTarget.amountMinor)
        val laptop = state.goals.first { it.name == "Laptop" }
        assertEquals(2_000L, laptop.target.amountMinor)
        assertEquals(LocalDate.of(2026, 12, 1), state.goals.first { it.name == "Trip" }.targetDate)
    }

    @Test
    fun analyticsFlagExcludesAccountFromEveryMetric() {
        val accounts = listOf(
            account("included", AccountType.CHECKING, eur, 10_000).copy(includeInTotalBalance = true),
            account("excluded", AccountType.CHECKING, eur, 20_000).copy(includeInAnalytics = false),
            account("archived", AccountType.CHECKING, eur, 30_000).copy(archived = true),
        )
        val entries = listOf(
            entry("i1", "included", EntryType.INCOME, 5_000, LocalDate.of(2026, 3, 1)),
            entry("i2", "excluded", EntryType.INCOME, 7_000, LocalDate.of(2026, 3, 2)),
            entry("i3", "archived", EntryType.INCOME, 9_000, LocalDate.of(2026, 3, 3)),
        )
        val state = computeCapital(accounts, entries, emptyList(), emptyList(), eur, emptyMap(), today)
        assertEquals(5_000L, state.monthIncome.amountMinor)
        assertEquals(10_000L, state.netWorth.amountMinor)
        assertEquals(10_000L, state.idle.amountMinor)
        // The trend is entry-based: only the included account's income is counted.
        assertEquals(5_000L, state.netWorthTrends.getValue(NetWorthRange.MONTHS).last().amountMinor)
    }

    @Test
    fun spendingUsesExpenseMagnitudeAndIncomeCategoriesRollUp() {
        val food = Category("food", CategoryKind.EXPENSE, "Food", null, archived = false)
        val housing = Category("housing", CategoryKind.EXPENSE, "Housing", null, archived = false)
        val salary = Category("salary", CategoryKind.INCOME, "Salary", null, archived = false)
        val accounts = listOf(account("chk", AccountType.CHECKING, eur, 0))
        val entries = listOf(
            entry("e1", "chk", EntryType.EXPENSE, -1_000, LocalDate.of(2026, 3, 2), categoryId = "food"),
            entry("e2", "chk", EntryType.EXPENSE, 2_000, LocalDate.of(2026, 3, 3), categoryId = "housing"),
            entry("i1", "chk", EntryType.INCOME, 5_000, LocalDate.of(2026, 3, 1), categoryId = "salary"),
        )
        val state = computeCapital(
            accounts = accounts,
            entries = entries,
            categories = listOf(food, housing, salary),
            valuations = emptyList(),
            base = eur,
            rates = emptyMap(),
            today = today,
        )
        assertEquals(3_000L, state.monthExpenses.amountMinor)
        assertEquals(3_000L, state.topCategories.sumOf { it.amount.amountMinor })
        assertEquals(5_000L, state.monthIncome.amountMinor)
        assertEquals("salary", state.incomeCategories.single().category.id)
        assertEquals(5_000L, state.incomeCategories.single().amount.amountMinor)
    }

    private fun account(id: String, type: AccountType, currency: CurrencyCode, minor: Long) =
        Account(id, id, type, currency, archived = false, balance = Money(minor, currency))

    private fun entry(
        id: String,
        accountId: String,
        type: EntryType,
        minor: Long,
        date: LocalDate,
        sourceRuleId: String? = null,
        categoryId: String? = null,
    ) = Entry(
        id = id,
        accountId = accountId,
        type = type,
        amount = Money(minor, eur),
        date = date,
        description = "e",
        categoryId = categoryId,
        sourceRuleId = sourceRuleId,
    )

    private fun splitEntry(
        id: String,
        accountId: String,
        minor: Long,
        date: LocalDate,
        categoryId: String,
    ) = Entry(
        id = id,
        accountId = accountId,
        type = EntryType.EXPENSE,
        amount = Money(minor, eur),
        date = date,
        description = "e",
        categoryId = null,
        lines = listOf(EntryLine(id = "l1", categoryId = categoryId, amount = Money(minor, eur))),
    )
}
