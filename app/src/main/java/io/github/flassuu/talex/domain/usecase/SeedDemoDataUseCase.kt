package io.github.flassuu.talex.domain.usecase

import io.github.flassuu.talex.core.money.CurrencyCode
import io.github.flassuu.talex.core.money.Money
import io.github.flassuu.talex.core.result.AppError
import io.github.flassuu.talex.core.result.Outcome
import io.github.flassuu.talex.domain.model.Account
import io.github.flassuu.talex.domain.model.AccountType
import io.github.flassuu.talex.domain.model.EntryType
import io.github.flassuu.talex.domain.model.GoalContributionInput
import io.github.flassuu.talex.domain.model.GoalInput
import io.github.flassuu.talex.domain.model.ValuationInput
import io.github.flassuu.talex.domain.repository.AccountRepository
import io.github.flassuu.talex.domain.repository.BudgetRepository
import io.github.flassuu.talex.domain.repository.CategoryRepository
import io.github.flassuu.talex.domain.model.Frequency
import io.github.flassuu.talex.domain.model.RecurringInput
import io.github.flassuu.talex.domain.repository.GoalRepository
import io.github.flassuu.talex.domain.repository.RecurringRepository
import io.github.flassuu.talex.domain.repository.ValuationRepository
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.first

/**
 * Seeds a browsable example profile (ADR-0031). The data is synthetic and stays
 * in the demo database; every rule goes through the normal use cases.
 */
class SeedDemoDataUseCase @Inject constructor(
    private val accounts: AccountRepository,
    private val categories: CategoryRepository,
    private val saveEntry: SaveEntryUseCase,
    private val budgets: BudgetRepository,
    private val goals: GoalRepository,
    private val valuations: ValuationRepository,
    private val recurring: RecurringRepository,
    private val saveTransfer: SaveTransferUseCase,
) {

    suspend operator fun invoke(today: LocalDate = LocalDate.now()): Outcome<Unit> {
        val currency = CurrencyCode.EUR
        categories.seedDefaults()

        val checking = createAccount("Checking", AccountType.CHECKING, currency, 245_000, today)
            ?: return Outcome.Failure(AppError.UNKNOWN)
        createAccount("Savings", AccountType.SAVINGS, currency, 600_000, today)
            ?: return Outcome.Failure(AppError.UNKNOWN)
        val cash = createAccount("Cash", AccountType.CASH, currency, 12_000, today)
            ?: return Outcome.Failure(AppError.UNKNOWN)
        createAccount("Investments", AccountType.INVESTMENT, currency, 1_200_000, today)
            ?: return Outcome.Failure(AppError.UNKNOWN)
        createAccount("Car loan", AccountType.LOAN, currency, -450_000, today)
            ?: return Outcome.Failure(AppError.UNKNOWN)
        // A second currency makes the cross-currency history and conversions real.
        val travel = createAccount(
            "Travel card",
            AccountType.CHECKING,
            CurrencyCode.USD,
            90_000,
            today,
        ) ?: return Outcome.Failure(AppError.UNKNOWN)

        val byKey = categories.observeCategories().first().associateBy { it.stableKey }

        fun expense(account: Account, amount: Long, date: LocalDate, key: String, title: String) =
            SaveEntryInput(
                accountId = account.id,
                type = EntryType.EXPENSE,
                amount = Money(-amount, currency),
                date = date,
                description = title,
                categoryId = byKey[key]?.id,
            )

        fun income(amount: Long, date: LocalDate) = SaveEntryInput(
            accountId = checking.id,
            type = EntryType.INCOME,
            amount = Money(amount, currency),
            date = date,
            description = "Salary",
            categoryId = byKey["salary"]?.id,
        )

        val entries = buildList {
            // Four completed months of regular activity, varied so the charts read
            // like real history instead of a single cluster.
            for (monthsAgo in 4L downTo 1L) {
                val monthStart = today.minusMonths(monthsAgo).withDayOfMonth(1)
                val variation = ((monthsAgo * 7) % 5) * 1_500
                add(income(280_000 + variation, monthStart))
                add(expense(checking, 95_000 + variation, monthStart, "housing", "Rent"))
                add(expense(checking, 1_299, monthStart.plusDays(14), "entertainment", "Streaming"))
                add(expense(checking, 22_000 + variation, monthStart.plusDays(6), "food_groceries", "Groceries"))
                add(expense(checking, 8_000 + variation, monthStart.plusDays(20), "food_restaurants", "Dinner"))
                add(expense(cash, 7_000 + variation, monthStart.plusDays(9), "transport", "Fuel"))
                add(expense(checking, 4_000, monthStart.plusDays(3), "health", "Pharmacy"))
            }
            // The current month, always dated before today.
            fun daysAgo(days: Long) = today.minusDays(days.coerceAtMost((today.dayOfMonth - 1).toLong()))
            add(expense(checking, 8_640, daysAgo(2), "food_groceries", "Groceries"))
            add(expense(checking, 11_230, daysAgo(9), "food_groceries", "Groceries"))
            add(expense(checking, 6_475, daysAgo(16), "food_groceries", "Groceries"))
            add(expense(checking, 9_810, daysAgo(23), "food_groceries", "Groceries"))
            add(expense(checking, 4_200, daysAgo(5), "food_restaurants", "Dinner"))
            add(expense(checking, 6_850, daysAgo(12), "food_restaurants", "Lunch"))
            add(expense(cash, 5_800, daysAgo(3), "transport", "Fuel"))
            add(expense(cash, 3_320, daysAgo(17), "transport", "Public transport"))
            add(expense(checking, 3_500, daysAgo(20), "health", "Pharmacy"))
        }
        for (entry in entries) {
            if (saveEntry(entry) is Outcome.Failure) {
                return Outcome.Failure(AppError.UNKNOWN)
            }
        }

        // A cross-currency transfer from the EUR checking account to the USD card
        // stores both amounts and the rate, so analytics has a real exchange path.
        saveTransfer(
            SaveTransferInput(
                sourceAccountId = checking.id,
                destinationAccountId = travel.id,
                sourceAmount = Money(50_000, currency),
                destinationAmount = Money(54_500, CurrencyCode.USD),
                date = today.minusMonths(2).plusDays(4),
                description = "Trip budget",
            ),
        )

        // Active subscriptions give the recurring overview and the lost metric a
        // believable base instead of one streamer.
        val subscriptions = listOf(
            Triple("housing", 95_000L, "Rent"),
            Triple("entertainment", 1_299L, "Streaming"),
            Triple("health", 2_400L, "Gym"),
        )
        subscriptions.forEach { (key, amount, title) ->
            recurring.create(
                RecurringInput(
                    accountId = checking.id,
                    type = EntryType.EXPENSE,
                    amount = Money(amount, currency),
                    description = title,
                    categoryId = byKey[key]?.id,
                    frequency = Frequency.MONTHLY,
                    anchorDate = today.minusMonths(1).withDayOfMonth(1),
                    active = true,
                ),
            )
        }

        byKey["food_groceries"]?.let { budgets.setLimit(it.id, Money(35_000, currency), today) }
        byKey["food_restaurants"]?.let { budgets.setLimit(it.id, Money(12_000, currency), today) }
        byKey["transport"]?.let { budgets.setLimit(it.id, Money(10_000, currency), today) }

        val goal = goals.create(
            GoalInput(
                name = "Holiday",
                targetAmount = Money(200_000, currency),
                targetDate = today.plusMonths(8),
            ),
        )
        if (goal is Outcome.Success) {
            goals.addContribution(
                goal.value.id,
                GoalContributionInput(Money(30_000, currency), today.minusMonths(2)),
            )
            goals.addContribution(
                goal.value.id,
                GoalContributionInput(Money(20_000, currency), today.minusMonths(1)),
            )
        }

        // A completed goal exercises the motivation feed.
        val emergency = goals.create(
            GoalInput(
                name = "Emergency fund",
                targetAmount = Money(50_000, currency),
                targetDate = today.plusMonths(3),
            ),
        )
        if (emergency is Outcome.Success) {
            goals.addContribution(
                emergency.value.id,
                GoalContributionInput(Money(30_000, currency), today.minusMonths(2)),
            )
            goals.addContribution(
                emergency.value.id,
                GoalContributionInput(Money(20_000, currency), today.minusMonths(1)),
            )
        }

        val property = createAccount("Apartment", AccountType.PROPERTY, currency, null, today)
            ?: return Outcome.Failure(AppError.UNKNOWN)
        valuations.add(property.id, ValuationInput(Money(17_400_000, currency), today.minusMonths(3)))
        valuations.add(property.id, ValuationInput(Money(17_900_000, currency), today.minusMonths(2)))
        valuations.add(property.id, ValuationInput(Money(18_000_000, currency), today.minusMonths(1)))
        valuations.add(property.id, ValuationInput(Money(18_200_000, currency), today))

        return Outcome.Success(Unit)
    }

    private suspend fun createAccount(
        name: String,
        type: AccountType,
        currency: CurrencyCode,
        startingBalanceMinor: Long?,
        today: LocalDate,
    ): Account? {
        val balance = startingBalanceMinor?.let { Money(it, currency) }
        return when (val result = accounts.createAccount(name, type, currency, balance, today)) {
            is Outcome.Success -> result.value
            is Outcome.Failure -> null
        }
    }
}
