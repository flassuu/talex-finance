package io.github.flassuu.talex.domain.repository

import io.github.flassuu.talex.core.money.CurrencyCode
import io.github.flassuu.talex.core.money.Money
import io.github.flassuu.talex.core.csv.CsvDataset
import io.github.flassuu.talex.core.result.AppError
import io.github.flassuu.talex.core.result.Outcome
import io.github.flassuu.talex.domain.model.Account
import io.github.flassuu.talex.domain.model.AccountType
import io.github.flassuu.talex.domain.model.Budget
import io.github.flassuu.talex.domain.model.CapitalRole
import io.github.flassuu.talex.domain.model.Category
import io.github.flassuu.talex.domain.model.CategoryKind
import io.github.flassuu.talex.domain.model.Entry
import io.github.flassuu.talex.domain.model.EntryInput
import io.github.flassuu.talex.domain.model.Goal
import io.github.flassuu.talex.domain.model.GoalContribution
import io.github.flassuu.talex.domain.model.GoalContributionInput
import io.github.flassuu.talex.domain.model.GoalInput
import io.github.flassuu.talex.domain.insights.InsightSettings
import io.github.flassuu.talex.domain.model.Rate
import io.github.flassuu.talex.domain.model.RateSyncSettings
import io.github.flassuu.talex.domain.model.RecurringInput
import io.github.flassuu.talex.domain.model.RecurringRule
import io.github.flassuu.talex.domain.model.RiskTier
import io.github.flassuu.talex.domain.model.Label
import io.github.flassuu.talex.domain.model.Transfer
import io.github.flassuu.talex.domain.model.TransferInput
import io.github.flassuu.talex.domain.model.Valuation
import io.github.flassuu.talex.domain.model.ValuationInput
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import java.math.BigDecimal
import java.time.LocalDate

interface AccountRepository {
    fun observeAccounts(): Flow<List<Account>>

    fun observeAccount(id: String): Flow<Account?>

    suspend fun get(id: String): Account?

    suspend fun createAccount(
        name: String,
        type: AccountType,
        currency: CurrencyCode,
        startingBalance: Money?,
        openingDate: LocalDate,
    ): Outcome<Account>

    suspend fun updateAccount(id: String, name: String, type: AccountType): Outcome<Unit>

    /** Assigns an account icon key; `null` falls back to the type glyph (schema v7). */
    suspend fun setIcon(id: String, icon: String?): Outcome<Unit> =
        Outcome.Failure(AppError.UNKNOWN)

    /** Sets the Total balance and analytics inclusion flags (ADR-0060). */
    suspend fun updateAccountInclusions(
        id: String,
        includeInTotalBalance: Boolean,
        includeInAnalytics: Boolean,
    ): Outcome<Unit> = Outcome.Failure(AppError.UNKNOWN)

    /** Sets the capital role, risk tier and reference cash flow (ADR-0035). */
    suspend fun updateCapitalProfile(
        id: String,
        role: CapitalRole?,
        risk: RiskTier,
        referenceCashFlow: Money?,
    ): Outcome<Unit> = Outcome.Failure(AppError.UNKNOWN)

    suspend fun setArchived(id: String, archived: Boolean): Outcome<Unit>

    /** Hard delete; the UI must confirm because it removes the account and its history. */
    suspend fun deleteAccount(id: String): Outcome<Unit>

    /** Restores the account removed by the last [deleteAccount] call (undo). */
    suspend fun undoDelete(): Outcome<Unit> = Outcome.Failure(AppError.UNKNOWN)

    /** Writes an adjustment entry so the account balance becomes [newBalance]. */
    suspend fun adjustBalance(id: String, newBalance: Money, date: LocalDate): Outcome<Unit> =
        Outcome.Failure(AppError.UNKNOWN)
}

interface EntryRepository {
    fun observeForAccount(accountId: String): Flow<List<Entry>>

    fun observeAll(): Flow<List<Entry>>

    /** Entries with their split lines, for reporting and the overview. */
    fun observeAllWithLines(): Flow<List<Entry>>

    /**
     * One keyset page of non-deleted entries for the transaction list, ordered
     * by date and id. `beforeDate`/`beforeId` are the last item of the previous
     * descending page; `afterDate`/`afterId` (passed as the same pair) continue
     * an ascending page.
     */
    suspend fun getTransactionPage(
        cursorDate: String?,
        cursorId: String?,
        limit: Int,
        ascending: Boolean,
    ): List<Entry> = emptyList()

    /** Label names keyed by entry id, fetched only for the loaded page ids. */
    suspend fun labelsForEntries(entryIds: List<String>): Map<String, List<String>> = emptyMap()

    /** Emits when entries or their label links change, to reset paged loading. */
    fun observeEntryVersion(): Flow<Long> = flowOf(0L)

    suspend fun get(id: String): Entry?

    suspend fun create(input: EntryInput): Outcome<Entry>

    suspend fun update(id: String, input: EntryInput): Outcome<Entry>

    suspend fun delete(id: String): Outcome<Unit>

    /** Restores the entry removed by the last [delete] call (undo). */
    suspend fun undoDelete(): Outcome<Unit> = Outcome.Failure(AppError.UNKNOWN)

    suspend fun labelsForEntry(id: String): List<Label>

    /** Label names keyed by entry id, observed for list display and sorting. */
    fun observeLabelsByEntry(): Flow<Map<String, List<String>>>

    suspend fun existsForRulePeriod(ruleId: String, period: String): Boolean
}

interface RecurringRepository {
    fun observeRules(): Flow<List<RecurringRule>>

    suspend fun get(id: String): RecurringRule?

    suspend fun getAll(): List<RecurringRule>

    suspend fun create(input: RecurringInput): Outcome<RecurringRule>

    suspend fun update(id: String, input: RecurringInput): Outcome<RecurringRule>

    suspend fun delete(id: String): Outcome<Unit>

    /** Restores the rule removed by the last [delete] call (undo). */
    suspend fun undoDelete(): Outcome<Unit> = Outcome.Failure(AppError.UNKNOWN)

    /** Pausing advances the next due date; resuming does not backfill missed periods. */
    suspend fun setActive(id: String, active: Boolean, today: LocalDate): Outcome<Unit>

    suspend fun updateNextDueDate(id: String, nextDueDate: LocalDate)
}

interface RateRepository {
    /** Latest rate per (base, quote) pair, as decimal strings. */
    fun observeLatest(): Flow<Map<Pair<String, String>, String>>

    /** Every stored rate point, for date-aware conversion (budgets, ADR-0010). */
    fun observeAll(): Flow<List<Rate>>

    suspend fun latest(base: String, quote: String): String?

    /** Adds or overrides one dated rate point (ADR-0032). */
    suspend fun upsert(
        base: CurrencyCode,
        quote: CurrencyCode,
        date: LocalDate,
        rate: BigDecimal,
        source: String,
    ): Outcome<Unit>

    suspend fun delete(base: CurrencyCode, quote: CurrencyCode, date: LocalDate): Outcome<Unit>
}

/** Sources a rate can come from; stored in `rates.source`. */
object RateSource {
    const val MANUAL = "manual"
    const val FETCHED = "fetched"
}

/** Fetches rates for an explicit user action; the only network boundary (ADR-0032). */
interface RateProvider {
    /**
     * Returns rates from [base] to each of [targets] as decimal strings. Targets the
     * provider cannot serve are omitted from the result rather than failing the batch.
     */
    suspend fun fetch(base: CurrencyCode, targets: Set<CurrencyCode>): Result<Map<CurrencyCode, BigDecimal>>
}

interface ValuationRepository {
    fun observeAll(): Flow<List<Valuation>>

    fun observeForAccount(accountId: String): Flow<List<Valuation>>

    suspend fun get(id: String): Valuation?

    suspend fun latestForAccount(accountId: String): Valuation?

    suspend fun add(accountId: String, input: ValuationInput): Outcome<Valuation>

    suspend fun update(id: String, input: ValuationInput): Outcome<Valuation>

    suspend fun delete(id: String): Outcome<Unit>

    /** Restores the valuation removed by the last [delete] call (undo). */
    suspend fun undoDelete(): Outcome<Unit> = Outcome.Failure(AppError.UNKNOWN)
}

interface BudgetRepository {
    fun observeBudgets(): Flow<List<Budget>>

    /** Sets or changes the limit in force for the current month (ADR-0010). */
    suspend fun setLimit(categoryId: String, amount: Money, today: LocalDate): Outcome<Unit>

    /** Closes the current period; historical rows stay for past months. */
    suspend fun removeBudget(categoryId: String, today: LocalDate): Outcome<Unit>
}

interface GoalRepository {
    fun observeGoals(): Flow<List<Goal>>

    suspend fun get(id: String): Goal?

    suspend fun create(input: GoalInput): Outcome<Goal>

    suspend fun update(id: String, input: GoalInput): Outcome<Goal>

    suspend fun delete(id: String): Outcome<Unit>

    /** Restores the goal and its contributions removed by the last [delete] call. */
    suspend fun undoDelete(): Outcome<Unit> = Outcome.Failure(AppError.UNKNOWN)

    suspend fun addContribution(goalId: String, input: GoalContributionInput): Outcome<Unit>

    suspend fun removeContribution(contributionId: String): Outcome<Unit>

    fun observeContributions(goalId: String): Flow<List<GoalContribution>>

    /** Every contribution, so the insight feed can compute goal pace in one pass. */
    fun observeAllContributions(): Flow<List<GoalContribution>> = flowOf(emptyList())
}

interface TransferRepository {
    fun observeTransfers(): Flow<List<Transfer>>

    suspend fun get(id: String): Transfer?

    suspend fun create(input: TransferInput): Outcome<Transfer>

    suspend fun update(id: String, input: TransferInput): Outcome<Transfer>

    suspend fun delete(id: String): Outcome<Unit>

    /** Restores the transfer removed by the last [delete] call (undo). */
    suspend fun undoDelete(): Outcome<Unit> = Outcome.Failure(AppError.UNKNOWN)
}

interface CategoryRepository {
    fun observeCategories(): Flow<List<Category>>

    suspend fun get(id: String): Category?

    suspend fun create(kind: CategoryKind, name: String, parentId: String? = null): Outcome<Category>

    suspend fun rename(id: String, name: String): Outcome<Unit>

    /** Moves a category between top-level and one level of subcategories. */
    suspend fun updateParent(id: String, parentId: String?): Outcome<Unit> =
        Outcome.Failure(AppError.UNKNOWN)

    suspend fun setArchived(id: String, archived: Boolean): Outcome<Unit>

    /** Marks spending in this category as lost money (ADR-0024). */
    suspend fun setUnnecessary(id: String, unnecessary: Boolean): Outcome<Unit>

    /** Assigns a category icon key; `null` clears it (schema v6). */
    suspend fun setIcon(id: String, icon: String?): Outcome<Unit> =
        Outcome.Failure(AppError.UNKNOWN)

    suspend fun delete(id: String): Outcome<Unit>

    /** Restores the category removed by the last [delete] call (undo). */
    suspend fun undoDelete(): Outcome<Unit> = Outcome.Failure(AppError.UNKNOWN)

    /** Idempotent seeding of the default categories, guarded by a settings flag. */
    suspend fun seedDefaults(): Outcome<Unit>
}

interface LabelRepository {
    fun observeLabels(): Flow<List<Label>>
    suspend fun findOrCreate(name: String): Outcome<Label>

    /** Renames a label in place; every entry that uses it sees the new name. */
    suspend fun rename(id: String, name: String): Outcome<Unit>

    /** Assigns a label icon key; `null` clears it (schema v7). */
    suspend fun setIcon(id: String, icon: String?): Outcome<Unit> =
        Outcome.Failure(AppError.UNKNOWN)

    /** Deletes the label and its entry links; the entries themselves stay. */
    suspend fun delete(id: String): Outcome<Unit>

    /** Restores the label and its entry links removed by the last [delete] call. */
    suspend fun undoDelete(): Outcome<Unit> = Outcome.Failure(AppError.UNKNOWN)
}

interface SettingsRepository {
    fun observeBaseCurrency(): Flow<CurrencyCode?>
    suspend fun getBaseCurrency(): CurrencyCode?
    suspend fun setBaseCurrency(code: CurrencyCode)

    /**
     * Changes the base currency atomically: open budget limits are converted to the
     * new base at [today] and the setting is written (ADR-0033). Fails with
     * `RATE_REQUIRED` when a needed rate is missing.
     */
    suspend fun changeBaseCurrency(newBase: CurrencyCode, today: LocalDate): Outcome<Unit>

    /** Privacy switch: every money value on screen is masked while true. */
    fun observeHideAmounts(): Flow<Boolean>
    suspend fun setHideAmounts(hidden: Boolean)

    /** Rate sync preferences: schedule, precision and per-currency switches (ADR-0037). */
    fun observeRateSync(): Flow<RateSyncSettings>
    suspend fun getRateSync(): RateSyncSettings
    suspend fun saveRateSync(settings: RateSyncSettings)

    /** Local insight thresholds and per-signal switches (ADR-0036). */
    fun observeInsights(): Flow<InsightSettings> = flowOf(InsightSettings())
    suspend fun getInsights(): InsightSettings = InsightSettings()
    suspend fun saveInsights(settings: InsightSettings) = Unit
}

/** One row the CSV import could not write, with a reason code for the UI. */
data class ImportSkip(val line: Int, val reason: AppError)

data class ImportReport(
    val imported: Int,
    val skipped: List<ImportSkip>,
)

/** Plaintext CSV export and import (ADR-0027). */
interface DataTransferRepository {
    suspend fun exportTransactionsCsv(): String
    suspend fun exportCategoriesCsv(): String

    /** Exports one dataset of the full-fidelity CSV set (Phase 9.6). */
    suspend fun exportDataset(dataset: CsvDataset): String =
        when (dataset) {
            CsvDataset.TRANSACTIONS -> exportTransactionsCsv()
            CsvDataset.CATEGORIES -> exportCategoriesCsv()
            else -> ""
        }

    /** Imports one dataset atomically, reporting skipped rows (Phase 9.6). */
    suspend fun importDataset(dataset: CsvDataset, text: String): Outcome<ImportReport> =
        when (dataset) {
            CsvDataset.TRANSACTIONS -> importTransactionsCsv(text)
            else -> Outcome.Failure(AppError.UNKNOWN)
        }

    /** Validates and writes the whole batch atomically, or rejects it. */
    suspend fun importTransactionsCsv(
        text: String,
        mapping: Map<String, String> = emptyMap(),
    ): Outcome<ImportReport>
}
