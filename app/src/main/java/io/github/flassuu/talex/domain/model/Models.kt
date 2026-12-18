package io.github.flassuu.talex.domain.model

import io.github.flassuu.talex.core.money.CurrencyCode
import io.github.flassuu.talex.core.money.Money
import java.math.BigDecimal
import java.time.LocalDate

enum class AccountType {
    CHECKING,
    SAVINGS,
    CASH,
    CREDIT_CARD,
    INVESTMENT,
    LOAN,
    OTHER,
    PROPERTY,
    VEHICLE,
    ASSET,
    ;

    /**
     * A valuation-based account takes its balance from the latest dated valuation
     * instead of the sum of ledger entries (ADR-0023).
     */
    val isValuationBased: Boolean
        get() = this == PROPERTY || this == VEHICLE || this == ASSET
}

/** User-assigned role of a valuation asset on the capital dashboard (ADR-0035). */
enum class CapitalRole {
    INCOME,
    NEUTRAL,
    DRAIN,
}

/** User-assigned risk tier of an asset; cash is always low risk (ADR-0035). */
enum class RiskTier {
    LOW,
    MEDIUM,
    HIGH,
}

data class Account(
    val id: String,
    val name: String,
    val type: AccountType,
    val currency: CurrencyCode,
    val archived: Boolean,
    val balance: Money,
    /** Only valuation-based accounts carry a role; cash and ledger accounts have none. */
    val role: CapitalRole? = null,
    val risk: RiskTier = RiskTier.LOW,
    /** Optional reference monthly cash flow, display only; never a transaction (ADR-0035). */
    val referenceCashFlow: Money? = null,
    /** An assignable icon key (schema v7); null falls back to the account type. */
    val icon: String? = null,
    /** Counts toward the Accounts screen Total balance (schema v8, ADR-0060). */
    val includeInTotalBalance: Boolean = true,
    /** Counts in Analytics, reports, Insights and statistics (schema v8, ADR-0060). */
    val includeInAnalytics: Boolean = true,
)

/** Archived accounts never contribute to Total balance, whatever the stored flag says. */
val Account.countsTowardTotalBalance: Boolean
    get() = includeInTotalBalance && !archived

/** Archived accounts never contribute to analytics, reports or insights. */
val Account.countsTowardAnalytics: Boolean
    get() = includeInAnalytics && !archived

/** IDs of the non-archived accounts included in analytics and statistics. */
fun List<Account>.analyticsAccountIds(): Set<String> =
    filter { it.countsTowardAnalytics }.map { it.id }.toSet()

enum class EntryType {
    INCOME,
    EXPENSE,
    TRANSFER,
    OPENING,
    ADJUSTMENT,

    /** Reverses an earlier expense; linked through [Entry.refundedEntryId] (Q-042). */
    REFUND,
}

data class Entry(
    val id: String,
    val accountId: String,
    val type: EntryType,
    val amount: Money,
    val date: LocalDate,
    val description: String,
    val payee: String? = null,
    val notes: String? = null,
    val categoryId: String? = null,
    val transferGroupId: String? = null,
    val sourceRuleId: String? = null,
    val refundedEntryId: String? = null,
    val lines: List<EntryLine> = emptyList(),
    val deletedAt: Long? = null,
)

/** One category share of a split entry. */
data class EntryLine(
    val id: String,
    val categoryId: String,
    val amount: Money,
    val note: String? = null,
)

data class EntryLineInput(
    val categoryId: String,
    val amount: Money,
    val note: String? = null,
)

enum class Frequency {
    WEEKLY,
    MONTHLY,
    YEARLY,
}

data class RecurringRule(
    val id: String,
    val accountId: String,
    val type: EntryType,
    val amount: Money,
    val description: String,
    val categoryId: String?,
    val frequency: Frequency,
    val anchorDate: LocalDate,
    val nextDueDate: LocalDate,
    val active: Boolean,
)

data class RecurringInput(
    val accountId: String,
    val type: EntryType,
    val amount: Money,
    val description: String,
    val categoryId: String?,
    val frequency: Frequency,
    val anchorDate: LocalDate,
    val active: Boolean = true,
)

enum class CategoryKind {
    INCOME,
    EXPENSE,
}

data class Category(
    val id: String,
    val kind: CategoryKind,
    val name: String,
    val parentId: String?,
    val archived: Boolean,
    /** Non-null for seeded defaults; used for idempotent seeding and translation. */
    val stableKey: String? = null,
    /** When true, spending in this category counts as lost money (ADR-0024). */
    val unnecessary: Boolean = false,
    /** An assignable icon key (schema v6); null keeps the colour-only tile. */
    val icon: String? = null,
)

data class Label(
    val id: String,
    val name: String,
    /** An assignable icon key (schema v7). */
    val icon: String? = null,
)

/** A linked pair of entries that move money between two accounts (ADR-0013). */
data class Transfer(
    val id: String,
    val sourceAccountId: String,
    val destinationAccountId: String,
    val sourceAmount: Money,
    val destinationAmount: Money,
    val rate: BigDecimal,
    val date: LocalDate,
    val description: String,
)

data class TransferInput(
    val sourceAccountId: String,
    val destinationAccountId: String,
    val sourceAmount: Money,
    val destinationAmount: Money,
    val date: LocalDate,
    val description: String,
    val payee: String? = null,
    val labelNames: List<String> = emptyList(),
)

/** A validated, ready-to-write entry. The use case fills it after checking account and category. */
data class EntryInput(
    val accountId: String,
    val type: EntryType,
    val amount: Money,
    val date: LocalDate,
    val description: String,
    val payee: String? = null,
    val notes: String? = null,
    val categoryId: String? = null,
    val labelNames: List<String> = emptyList(),
    val lines: List<EntryLineInput> = emptyList(),
    val sourceRuleId: String? = null,
    val schedulePeriod: String? = null,
    val refundedEntryId: String? = null,
)

/** One dated value of a valuation-based account, in that account's currency (ADR-0023). */
data class Valuation(
    val id: String,
    val accountId: String,
    val amount: Money,
    val date: LocalDate,
)

data class ValuationInput(
    val amount: Money,
    val date: LocalDate,
)

/** A stored exchange rate for one pair and date (D-030). */
data class Rate(
    val base: CurrencyCode,
    val quote: CurrencyCode,
    val date: LocalDate,
    val rate: BigDecimal,
    val source: String,
)

/**
 * One effective-dated budget limit for an expense category (ADR-0010). The limit
 * is in the base currency. `closedAt` marks the day the budget was removed.
 */
data class Budget(
    val id: String,
    val categoryId: String,
    val amount: Money,
    val effectiveFrom: LocalDate,
    val closedAt: LocalDate? = null,
)

/** A savings goal; the current amount is the sum of its contributions (ADR-0017, ADR-0026). */
data class Goal(
    val id: String,
    val name: String,
    val targetAmount: Money,
    val targetDate: LocalDate?,
    val currency: CurrencyCode,
    val currentAmount: Money,
    val contributions: List<GoalContribution> = emptyList(),
)

data class GoalContribution(
    val id: String,
    val goalId: String,
    val amount: Money,
    val date: LocalDate,
    val note: String? = null,
)

data class GoalInput(
    val name: String,
    val targetAmount: Money,
    val targetDate: LocalDate?,
)

data class GoalContributionInput(
    val amount: Money,
    val date: LocalDate,
    val note: String? = null,
)
