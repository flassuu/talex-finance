package io.github.flassuu.talex.data.repository

import android.content.Context
import androidx.room.withTransaction
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.flassuu.talex.core.csv.AccountCsvCodec
import io.github.flassuu.talex.core.csv.BudgetCsvCodec
import io.github.flassuu.talex.core.csv.CategoryCsvCodec
import io.github.flassuu.talex.core.csv.Csv
import io.github.flassuu.talex.core.csv.CsvDataset
import io.github.flassuu.talex.core.csv.GoalBundleCsvCodec
import io.github.flassuu.talex.core.csv.GoalContributionCsvCodec
import io.github.flassuu.talex.core.csv.GoalCsvCodec
import io.github.flassuu.talex.core.csv.LabelCsvCodec
import io.github.flassuu.talex.core.csv.SettingCsvCodec
import io.github.flassuu.talex.core.csv.CsvParseException
import io.github.flassuu.talex.core.csv.TransactionCsvCodec
import io.github.flassuu.talex.core.id.UuidV7
import io.github.flassuu.talex.core.locale.AppLanguage
import io.github.flassuu.talex.core.locale.LanguagePreferences
import io.github.flassuu.talex.core.money.CurrencyCode
import io.github.flassuu.talex.core.money.Money
import io.github.flassuu.talex.core.result.AppError
import io.github.flassuu.talex.core.result.Outcome
import io.github.flassuu.talex.data.db.AccountEntity
import io.github.flassuu.talex.data.db.BudgetEntity
import io.github.flassuu.talex.data.db.CategoryEntity
import io.github.flassuu.talex.data.db.DatabaseProvider
import io.github.flassuu.talex.data.db.EntryEntity
import io.github.flassuu.talex.data.db.EntryLineEntity
import io.github.flassuu.talex.data.db.EntryLabelEntity
import io.github.flassuu.talex.data.db.EntryWithLines
import io.github.flassuu.talex.data.db.GoalContributionEntity
import io.github.flassuu.talex.data.db.GoalEntity
import io.github.flassuu.talex.data.db.GoalWithTotal
import io.github.flassuu.talex.data.db.RateEntity
import io.github.flassuu.talex.data.db.RecurringRuleEntity
import io.github.flassuu.talex.data.db.SettingEntity
import io.github.flassuu.talex.data.db.LabelEntity
import io.github.flassuu.talex.data.db.TalexDatabase
import io.github.flassuu.talex.data.db.TransferGroupEntity
import io.github.flassuu.talex.data.db.ValuationEntity
import io.github.flassuu.talex.domain.insights.InsightSettings
import io.github.flassuu.talex.domain.model.Account
import io.github.flassuu.talex.domain.model.AccountType
import io.github.flassuu.talex.domain.model.Budget
import io.github.flassuu.talex.domain.model.CapitalRole
import io.github.flassuu.talex.domain.model.Category
import io.github.flassuu.talex.domain.model.CategoryKind
import io.github.flassuu.talex.domain.model.Entry
import io.github.flassuu.talex.domain.model.EntryInput
import io.github.flassuu.talex.domain.model.EntryLine
import io.github.flassuu.talex.domain.model.EntryLineInput
import io.github.flassuu.talex.domain.model.EntryType
import io.github.flassuu.talex.domain.model.Frequency
import io.github.flassuu.talex.domain.model.Goal
import io.github.flassuu.talex.domain.model.GoalContribution
import io.github.flassuu.talex.domain.model.GoalContributionInput
import io.github.flassuu.talex.domain.model.GoalInput
import io.github.flassuu.talex.domain.model.Rate
import io.github.flassuu.talex.domain.model.RateSyncSettings
import io.github.flassuu.talex.domain.model.RecurringInput
import io.github.flassuu.talex.domain.model.RecurringRule
import io.github.flassuu.talex.domain.model.RecurringSchedule
import io.github.flassuu.talex.domain.model.RiskTier
import io.github.flassuu.talex.domain.model.Label
import io.github.flassuu.talex.domain.model.Transfer
import io.github.flassuu.talex.domain.model.TransferInput
import io.github.flassuu.talex.domain.model.Valuation
import io.github.flassuu.talex.domain.model.ValuationInput
import io.github.flassuu.talex.domain.money.planBaseCurrencyConversion
import io.github.flassuu.talex.domain.repository.AccountRepository
import io.github.flassuu.talex.domain.repository.BudgetRepository
import io.github.flassuu.talex.domain.repository.CategoryRepository
import io.github.flassuu.talex.domain.repository.DataTransferRepository
import io.github.flassuu.talex.domain.repository.EntryRepository
import io.github.flassuu.talex.domain.repository.GoalRepository
import io.github.flassuu.talex.domain.repository.ImportReport
import io.github.flassuu.talex.domain.repository.ImportSkip
import io.github.flassuu.talex.domain.repository.RateRepository
import io.github.flassuu.talex.domain.repository.RecurringRepository
import io.github.flassuu.talex.domain.repository.SettingsRepository
import io.github.flassuu.talex.domain.repository.LabelRepository
import io.github.flassuu.talex.domain.repository.TransferRepository
import io.github.flassuu.talex.domain.repository.ValuationRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

private fun AccountEntity.toDomain(balanceMinor: Long) = Account(
    id = id,
    name = name,
    type = AccountType.valueOf(type),
    currency = CurrencyCode.of(currency),
    archived = archived,
    balance = Money(balanceMinor, CurrencyCode.of(currency)),
    role = role?.let { CapitalRole.valueOf(it) },
    risk = risk?.let { RiskTier.valueOf(it) } ?: RiskTier.LOW,
    referenceCashFlow = referenceCashFlowMinor?.let {
        Money(it, CurrencyCode.of(currency))
    },
    icon = icon,
    includeInTotalBalance = includeInTotalBalance,
    includeInAnalytics = includeInAnalytics,
)

private fun CategoryEntity.toDomain() = Category(
    id = id,
    kind = CategoryKind.valueOf(kind),
    name = name,
    parentId = parentId,
    archived = archived,
    stableKey = stableKey,
    unnecessary = unnecessary,
    icon = icon,
)

private fun LabelEntity.toDomain() = Label(id = id, name = name, icon = icon)

private fun ValuationEntity.toDomain() = Valuation(
    id = id,
    accountId = accountId,
    amount = Money(amountMinor, CurrencyCode.of(currency)),
    date = LocalDate.parse(date),
)

private fun BudgetEntity.toDomain() = Budget(
    id = id,
    categoryId = categoryId,
    amount = Money(amountMinor, CurrencyCode.of(currency)),
    effectiveFrom = LocalDate.parse(effectiveFrom),
    closedAt = closedAt?.let { LocalDate.parse(it) },
)

private fun GoalEntity.toDomain(currentMinor: Long) = Goal(
    id = id,
    name = name,
    targetAmount = Money(targetMinor, CurrencyCode.of(currency)),
    targetDate = targetDate?.let { LocalDate.parse(it) },
    currency = CurrencyCode.of(currency),
    currentAmount = Money(currentMinor, CurrencyCode.of(currency)),
)

private fun GoalContributionEntity.toDomain() = GoalContribution(
    id = id,
    goalId = goalId,
    amount = Money(amountMinor, CurrencyCode.of(currency)),
    date = LocalDate.parse(date),
    note = note,
)

private fun GoalWithTotal.toDomain() = goal.toDomain(currentMinor)

private fun RateEntity.toDomain() = Rate(
    base = CurrencyCode.of(baseCurrency),
    quote = CurrencyCode.of(quoteCurrency),
    date = LocalDate.parse(date),
    rate = rate.toBigDecimalOrNull() ?: BigDecimal.ONE,
    source = source,
)

private fun EntryEntity.toDomain() = Entry(
    id = id,
    accountId = accountId,
    type = EntryType.valueOf(type),
    amount = Money(amountMinor, CurrencyCode.of(currency)),
    date = LocalDate.parse(date),
    description = description,
    payee = payee,
    notes = notes,
    categoryId = categoryId,
    transferGroupId = transferGroupId,
    sourceRuleId = sourceRuleId,
    refundedEntryId = refundedEntryId,
    deletedAt = deletedAt,
)

private fun EntryLineEntity.toDomain(currency: CurrencyCode) = EntryLine(
    id = id,
    categoryId = categoryId,
    amount = Money(amountMinor, currency),
    note = note,
)

private fun EntryWithLines.toDomain(): Entry {
    val currency = CurrencyCode.of(entry.currency)
    return entry.toDomain().copy(lines = lines.map { it.toDomain(currency) })
}

private fun RecurringRuleEntity.toDomain() = RecurringRule(
    id = id,
    accountId = accountId,
    type = EntryType.valueOf(type),
    amount = Money(amountMinor, CurrencyCode.of(currency)),
    description = description,
    categoryId = categoryId,
    frequency = Frequency.valueOf(frequency),
    anchorDate = LocalDate.parse(anchorDate),
    nextDueDate = LocalDate.parse(nextDueDate),
    active = active,
)

private fun TransferGroupEntity.toDomain() = Transfer(
    id = id,
    sourceAccountId = sourceAccountId,
    destinationAccountId = destinationAccountId,
    sourceAmount = Money(sourceAmountMinor, CurrencyCode.of(sourceCurrency)),
    destinationAmount = Money(destinationAmountMinor, CurrencyCode.of(destinationCurrency)),
    rate = rate.toBigDecimalOrNull() ?: BigDecimal.ONE,
    date = LocalDate.parse(date),
    description = description,
)

@Singleton
class AccountRepositoryImpl @Inject constructor(
    private val provider: DatabaseProvider,
) : AccountRepository {

    private data class AccountSnapshot(
        val account: AccountEntity,
        val entries: List<EntryEntity>,
        val lines: List<EntryLineEntity>,
        val labels: List<EntryLabelEntity>,
        val valuations: List<ValuationEntity>,
        val groups: List<TransferGroupEntity>,
    )

    /** Kept only so the undo snackbar can restore the last removed account. */
    private var lastDeleted: AccountSnapshot? = null

    override fun observeAccounts(): Flow<List<Account>> {
        val database = provider.get() ?: return flowOf(emptyList())
        return database.accountDao().observeAllWithBalance()
            .map { rows -> rows.map { it.account.toDomain(it.balanceMinor) } }
            .catch { emit(emptyList()) }
    }

    override fun observeAccount(id: String): Flow<Account?> {
        val database = provider.get() ?: return flowOf(null)
        return database.accountDao().observeByIdWithBalance(id)
            .map { row -> row?.let { it.account.toDomain(it.balanceMinor) } }
            .catch { emit(null) }
    }

    override suspend fun get(id: String): Account? {
        val entity = provider.get()?.accountDao()?.getById(id) ?: return null
        val currency = CurrencyCode.of(entity.currency)
        return Account(
            id = entity.id,
            name = entity.name,
            type = AccountType.valueOf(entity.type),
            currency = currency,
            archived = entity.archived,
            balance = Money.zero(currency),
            role = entity.role?.let { CapitalRole.valueOf(it) },
            risk = entity.risk?.let { RiskTier.valueOf(it) } ?: RiskTier.LOW,
            referenceCashFlow = entity.referenceCashFlowMinor?.let { Money(it, currency) },
            icon = entity.icon,
            includeInTotalBalance = entity.includeInTotalBalance,
            includeInAnalytics = entity.includeInAnalytics,
        )
    }

    override suspend fun createAccount(
        name: String,
        type: AccountType,
        currency: CurrencyCode,
        startingBalance: Money?,
        openingDate: LocalDate,
    ): Outcome<Account> {
        val database = provider.get() ?: return Outcome.Failure(AppError.DATABASE_LOCKED)
        return try {
            val accountId = UuidV7.generate()
            val now = System.currentTimeMillis()
            database.withTransaction {
                database.accountDao().insert(
                    AccountEntity(
                        id = accountId,
                        name = name,
                        type = type.name,
                        currency = currency.value,
                        createdAt = now,
                        updatedAt = now,
                    ),
                )
                if (startingBalance != null && !startingBalance.isZero) {
                    if (type.isValuationBased) {
                        // An asset starts with its first valuation, not an opening entry.
                        database.valuationDao().insert(
                            ValuationEntity(
                                id = UuidV7.generate(),
                                accountId = accountId,
                                amountMinor = startingBalance.amountMinor,
                                currency = currency.value,
                                date = openingDate.toString(),
                                createdAt = now,
                            ),
                        )
                    } else {
                        database.entryDao().insert(
                            EntryEntity(
                                id = UuidV7.generate(),
                                accountId = accountId,
                                type = EntryType.OPENING.name,
                                amountMinor = startingBalance.amountMinor,
                                currency = currency.value,
                                date = openingDate.toString(),
                                description = OPENING_DESCRIPTION,
                                createdAt = now,
                                updatedAt = now,
                            ),
                        )
                    }
                }
            }
            Outcome.Success(
                Account(
                    id = accountId,
                    name = name,
                    type = type,
                    currency = currency,
                    archived = false,
                    balance = startingBalance ?: Money.zero(currency),
                ),
            )
        } catch (t: Throwable) {
            Outcome.Failure(AppError.UNKNOWN)
        }
    }

    override suspend fun updateAccount(id: String, name: String, type: AccountType): Outcome<Unit> {
        val database = provider.get() ?: return Outcome.Failure(AppError.DATABASE_LOCKED)
        return try {
            database.accountDao().getById(id)
                ?: return Outcome.Failure(AppError.ACCOUNT_NOT_FOUND)
            database.accountDao().updateNameAndType(id, name, type.name, System.currentTimeMillis())
            Outcome.Success(Unit)
        } catch (t: Throwable) {
            Outcome.Failure(AppError.UNKNOWN)
        }
    }

    override suspend fun setIcon(id: String, icon: String?): Outcome<Unit> {
        val database = provider.get() ?: return Outcome.Failure(AppError.DATABASE_LOCKED)
        return try {
            database.accountDao().setIcon(id, icon, System.currentTimeMillis())
            Outcome.Success(Unit)
        } catch (t: Throwable) {
            Outcome.Failure(AppError.UNKNOWN)
        }
    }

    override suspend fun updateAccountInclusions(
        id: String,
        includeInTotalBalance: Boolean,
        includeInAnalytics: Boolean,
    ): Outcome<Unit> {
        val database = provider.get() ?: return Outcome.Failure(AppError.DATABASE_LOCKED)
        return try {
            database.accountDao().updateInclusions(
                id = id,
                includeInTotalBalance = includeInTotalBalance,
                includeInAnalytics = includeInAnalytics,
                updatedAt = System.currentTimeMillis(),
            )
            Outcome.Success(Unit)
        } catch (t: Throwable) {
            Outcome.Failure(AppError.UNKNOWN)
        }
    }

    override suspend fun updateCapitalProfile(
        id: String,
        role: CapitalRole?,
        risk: RiskTier,
        referenceCashFlow: Money?,
    ): Outcome<Unit> {
        val database = provider.get() ?: return Outcome.Failure(AppError.DATABASE_LOCKED)
        return try {
            val entity = database.accountDao().getById(id)
                ?: return Outcome.Failure(AppError.ACCOUNT_NOT_FOUND)
            // Only valuation-based accounts carry a role; cash stays role-less and
            // low risk (ADR-0035).
            val storedRole = if (AccountType.valueOf(entity.type).isValuationBased) role else null
            database.accountDao().updateCapitalProfile(
                id = id,
                role = storedRole?.name,
                risk = risk.name,
                referenceCashFlowMinor = referenceCashFlow?.amountMinor,
                updatedAt = System.currentTimeMillis(),
            )
            Outcome.Success(Unit)
        } catch (t: Throwable) {
            Outcome.Failure(AppError.UNKNOWN)
        }
    }

    override suspend fun setArchived(id: String, archived: Boolean): Outcome<Unit> {
        val database = provider.get() ?: return Outcome.Failure(AppError.DATABASE_LOCKED)
        return try {
            database.accountDao().setArchived(id, archived, System.currentTimeMillis())
            Outcome.Success(Unit)
        } catch (t: Throwable) {
            Outcome.Failure(AppError.UNKNOWN)
        }
    }

    override suspend fun deleteAccount(id: String): Outcome<Unit> {
        val database = provider.get() ?: return Outcome.Failure(AppError.DATABASE_LOCKED)
        return try {
            val account = database.accountDao().getById(id)
                ?: return Outcome.Failure(AppError.ACCOUNT_NOT_FOUND)
            val snapshot = database.withTransaction {
                val groups = database.transferDao().getGroupsForAccount(id)
                val ownEntries = database.entryDao().allForAccount(id)
                val partnerEntries = groups
                    .flatMap { listOfNotNull(it.sourceEntryId, it.destinationEntryId) }
                    .distinct()
                    .filter { entryId -> ownEntries.none { it.id == entryId } }
                    .mapNotNull { database.entryDao().getById(it) }
                val entries = (ownEntries + partnerEntries).distinctBy { it.id }
                val captured = AccountSnapshot(
                    account = account,
                    entries = entries,
                    lines = entries.flatMap { database.entryLineDao().getForEntry(it.id) },
                    labels = entries.flatMap { database.labelDao().linksForEntry(it.id) },
                    valuations = database.valuationDao().forAccount(id),
                    groups = groups,
                )
                // Remove both sides of every transfer that touches this account, so
                // no half-transfer or dangling group remains.
                groups.forEach { group ->
                    listOf(group.sourceEntryId, group.destinationEntryId).forEach { entryId ->
                        database.labelDao().deleteLabelsForEntry(entryId)
                        database.entryLineDao().deleteForEntry(entryId)
                        database.entryDao().deleteById(entryId)
                    }
                    database.transferDao().deleteGroup(group.id)
                }
                database.entryDao().deleteLabelsForAccount(id)
                database.entryDao().deleteLinesForAccount(id)
                database.entryDao().deleteForAccount(id)
                database.valuationDao().deleteForAccount(id)
                database.accountDao().deleteById(id)
                captured
            }
            lastDeleted = snapshot
            Outcome.Success(Unit)
        } catch (t: Throwable) {
            Outcome.Failure(AppError.UNKNOWN)
        }
    }

    override suspend fun undoDelete(): Outcome<Unit> {
        val snapshot = lastDeleted ?: return Outcome.Failure(AppError.ACCOUNT_NOT_FOUND)
        val database = provider.get() ?: return Outcome.Failure(AppError.DATABASE_LOCKED)
        return try {
            database.withTransaction {
                database.accountDao().insert(snapshot.account)
                if (snapshot.entries.isNotEmpty()) {
                    database.entryDao().insertAll(snapshot.entries)
                    database.entryLineDao().insertAll(snapshot.lines)
                    snapshot.labels.forEach { database.labelDao().insertEntryLabel(it) }
                }
                snapshot.valuations.forEach { database.valuationDao().insert(it) }
                snapshot.groups.forEach { database.transferDao().insertGroup(it) }
            }
            lastDeleted = null
            Outcome.Success(Unit)
        } catch (t: Throwable) {
            Outcome.Failure(AppError.UNKNOWN)
        }
    }

    override suspend fun adjustBalance(id: String, newBalance: Money, date: LocalDate): Outcome<Unit> {
        val database = provider.get() ?: return Outcome.Failure(AppError.DATABASE_LOCKED)
        val account = database.accountDao().getById(id)
            ?: return Outcome.Failure(AppError.ACCOUNT_NOT_FOUND)
        if (CurrencyCode.of(account.currency) != newBalance.currency) {
            return Outcome.Failure(AppError.CURRENCY_MISMATCH)
        }
        return try {
            database.withTransaction {
                val current = database.entryDao().sumForAccount(id)
                val delta = newBalance.amountMinor - current
                if (delta != 0L) {
                    val now = System.currentTimeMillis()
                    database.entryDao().insert(
                        EntryEntity(
                            id = UuidV7.generate(),
                            accountId = id,
                            type = EntryType.ADJUSTMENT.name,
                            amountMinor = delta,
                            currency = account.currency,
                            date = date.toString(),
                            description = ADJUSTMENT_DESCRIPTION,
                            createdAt = now,
                            updatedAt = now,
                        ),
                    )
                }
            }
            Outcome.Success(Unit)
        } catch (t: Throwable) {
            Outcome.Failure(AppError.UNKNOWN)
        }
    }

    companion object {
        const val OPENING_DESCRIPTION = "sys:opening"
        const val ADJUSTMENT_DESCRIPTION = "sys:adjustment"
    }
}

@Singleton
class CategoryRepositoryImpl @Inject constructor(
    private val provider: DatabaseProvider,
    @ApplicationContext private val context: Context,
) : CategoryRepository {

    /** Kept only so the undo snackbar can restore the last removed category. */
    private var lastDeleted: CategoryEntity? = null

    override fun observeCategories(): Flow<List<Category>> {
        val database = provider.get() ?: return flowOf(emptyList())
        return database.categoryDao().observeAll()
            .map { rows -> rows.map { it.toDomain() } }
            .catch { emit(emptyList()) }
    }

    override suspend fun get(id: String): Category? =
        provider.get()?.categoryDao()?.getById(id)?.toDomain()

    override suspend fun create(kind: CategoryKind, name: String, parentId: String?): Outcome<Category> {
        val database = provider.get() ?: return Outcome.Failure(AppError.DATABASE_LOCKED)
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return Outcome.Failure(AppError.NAME_REQUIRED)
        if (trimmed.length > MAX_NAME_LENGTH) return Outcome.Failure(AppError.NAME_TOO_LONG)
        if (parentId != null) {
            val parent = database.categoryDao().getById(parentId)
                ?: return Outcome.Failure(AppError.CATEGORY_NOT_FOUND)
            if (parent.kind != kind.name) return Outcome.Failure(AppError.CATEGORY_KIND_MISMATCH)
            if (parent.parentId != null) return Outcome.Failure(AppError.CATEGORY_PARENT_INVALID)
        }
        val now = System.currentTimeMillis()
        val entity = CategoryEntity(
            id = UuidV7.generate(),
            kind = kind.name,
            name = trimmed,
            parentId = parentId,
            createdAt = now,
            updatedAt = now,
        )
        return runCatching {
            database.categoryDao().insert(entity)
            Outcome.Success(entity.toDomain())
        }.getOrElse { Outcome.Failure(AppError.UNKNOWN) }
    }

    override suspend fun rename(id: String, name: String): Outcome<Unit> {
        val database = provider.get() ?: return Outcome.Failure(AppError.DATABASE_LOCKED)
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return Outcome.Failure(AppError.NAME_REQUIRED)
        if (trimmed.length > MAX_NAME_LENGTH) return Outcome.Failure(AppError.NAME_TOO_LONG)
        return try {
            database.categoryDao().getById(id) ?: return Outcome.Failure(AppError.CATEGORY_NOT_FOUND)
            database.categoryDao().updateName(id, trimmed, System.currentTimeMillis())
            Outcome.Success(Unit)
        } catch (t: Throwable) {
            Outcome.Failure(AppError.UNKNOWN)
        }
    }

    override suspend fun updateParent(id: String, parentId: String?): Outcome<Unit> {
        val database = provider.get() ?: return Outcome.Failure(AppError.DATABASE_LOCKED)
        val category = database.categoryDao().getById(id)
            ?: return Outcome.Failure(AppError.CATEGORY_NOT_FOUND)
        if (parentId != null) {
            if (parentId == id) return Outcome.Failure(AppError.CATEGORY_PARENT_INVALID)
            val parent = database.categoryDao().getById(parentId)
                ?: return Outcome.Failure(AppError.CATEGORY_NOT_FOUND)
            if (parent.kind != category.kind) {
                return Outcome.Failure(AppError.CATEGORY_KIND_MISMATCH)
            }
            if (parent.parentId != null) {
                return Outcome.Failure(AppError.CATEGORY_PARENT_INVALID)
            }
            if (category.parentId == null && database.categoryDao().countChildren(id) > 0) {
                return Outcome.Failure(AppError.CATEGORY_HAS_CHILDREN)
            }
        }
        return try {
            database.categoryDao().setParent(id, parentId, System.currentTimeMillis())
            Outcome.Success(Unit)
        } catch (t: Throwable) {
            Outcome.Failure(AppError.UNKNOWN)
        }
    }

    override suspend fun setArchived(id: String, archived: Boolean): Outcome<Unit> {
        val database = provider.get() ?: return Outcome.Failure(AppError.DATABASE_LOCKED)
        return try {
            database.categoryDao().setArchived(id, archived, System.currentTimeMillis())
            Outcome.Success(Unit)
        } catch (t: Throwable) {
            Outcome.Failure(AppError.UNKNOWN)
        }
    }

    override suspend fun setUnnecessary(id: String, unnecessary: Boolean): Outcome<Unit> {
        val database = provider.get() ?: return Outcome.Failure(AppError.DATABASE_LOCKED)
        return try {
            database.categoryDao().setUnnecessary(id, unnecessary, System.currentTimeMillis())
            Outcome.Success(Unit)
        } catch (t: Throwable) {
            Outcome.Failure(AppError.UNKNOWN)
        }
    }

    override suspend fun setIcon(id: String, icon: String?): Outcome<Unit> {
        val database = provider.get() ?: return Outcome.Failure(AppError.DATABASE_LOCKED)
        return try {
            database.categoryDao().setIcon(id, icon, System.currentTimeMillis())
            Outcome.Success(Unit)
        } catch (t: Throwable) {
            Outcome.Failure(AppError.UNKNOWN)
        }
    }

    override suspend fun delete(id: String): Outcome<Unit> {
        val database = provider.get() ?: return Outcome.Failure(AppError.DATABASE_LOCKED)
        return try {
            if (database.categoryDao().countChildren(id) > 0) {
                return Outcome.Failure(AppError.CATEGORY_HAS_CHILDREN)
            }
            if (database.categoryDao().countEntries(id) > 0) {
                return Outcome.Failure(AppError.CATEGORY_IN_USE)
            }
            val removed = database.categoryDao().getById(id)
                ?: return Outcome.Failure(AppError.CATEGORY_NOT_FOUND)
            database.categoryDao().deleteById(id)
            lastDeleted = removed
            Outcome.Success(Unit)
        } catch (t: Throwable) {
            Outcome.Failure(AppError.UNKNOWN)
        }
    }

    override suspend fun undoDelete(): Outcome<Unit> {
        val removed = lastDeleted ?: return Outcome.Failure(AppError.CATEGORY_NOT_FOUND)
        val database = provider.get() ?: return Outcome.Failure(AppError.DATABASE_LOCKED)
        return try {
            database.categoryDao().insert(removed)
            lastDeleted = null
            Outcome.Success(Unit)
        } catch (t: Throwable) {
            Outcome.Failure(AppError.UNKNOWN)
        }
    }

    override suspend fun seedDefaults(): Outcome<Unit> {
        val database = provider.get() ?: return Outcome.Failure(AppError.DATABASE_LOCKED)
        return try {
            if (database.settingsDao().get(KEY_SEEDED) == "1") return Outcome.Success(Unit)
            val now = System.currentTimeMillis()
            database.withTransaction {
                defaultCategories().forEach { def ->
                    if (database.categoryDao().findByStableKey(def.stableKey) == null) {
                        val parentId = def.parentKey?.let { key ->
                            database.categoryDao().findByStableKey(key)?.id
                        }
                        database.categoryDao().insert(
                            CategoryEntity(
                                id = UuidV7.generate(),
                                kind = def.kind.name,
                                name = def.name,
                                parentId = parentId,
                                stableKey = def.stableKey,
                                createdAt = now,
                                updatedAt = now,
                            ),
                        )
                    }
                }
                database.settingsDao().put(SettingEntity(KEY_SEEDED, "1"))
            }
            Outcome.Success(Unit)
        } catch (t: Throwable) {
            Outcome.Failure(AppError.UNKNOWN)
        }
    }

    private data class DefaultCategory(
        val kind: CategoryKind,
        val stableKey: String,
        val name: String,
        val parentKey: String? = null,
    )

    private fun defaultCategories(): List<DefaultCategory> {
        val language = LanguagePreferences.get(context)
        val ukrainian = language == AppLanguage.UKRAINIAN ||
            (language == AppLanguage.SYSTEM && java.util.Locale.getDefault().language == "uk")
        return if (ukrainian) {
            listOf(
                DefaultCategory(CategoryKind.EXPENSE, "food", "Їжа"),
                DefaultCategory(CategoryKind.EXPENSE, "food_groceries", "Продукти", "food"),
                DefaultCategory(CategoryKind.EXPENSE, "food_restaurants", "Ресторани", "food"),
                DefaultCategory(CategoryKind.EXPENSE, "transport", "Транспорт"),
                DefaultCategory(CategoryKind.EXPENSE, "housing", "Житло"),
                DefaultCategory(CategoryKind.EXPENSE, "health", "Здоров’я"),
                DefaultCategory(CategoryKind.EXPENSE, "shopping", "Покупки"),
                DefaultCategory(CategoryKind.EXPENSE, "entertainment", "Розваги"),
                DefaultCategory(CategoryKind.EXPENSE, "other_expense", "Інше"),
                DefaultCategory(CategoryKind.INCOME, "salary", "Зарплата"),
                DefaultCategory(CategoryKind.INCOME, "bonus", "Бонус"),
                DefaultCategory(CategoryKind.INCOME, "gift", "Подарунок"),
                DefaultCategory(CategoryKind.INCOME, "other_income", "Інше"),
            )
        } else {
            listOf(
                DefaultCategory(CategoryKind.EXPENSE, "food", "Food"),
                DefaultCategory(CategoryKind.EXPENSE, "food_groceries", "Groceries", "food"),
                DefaultCategory(CategoryKind.EXPENSE, "food_restaurants", "Restaurants", "food"),
                DefaultCategory(CategoryKind.EXPENSE, "transport", "Transport"),
                DefaultCategory(CategoryKind.EXPENSE, "housing", "Housing"),
                DefaultCategory(CategoryKind.EXPENSE, "health", "Health"),
                DefaultCategory(CategoryKind.EXPENSE, "shopping", "Shopping"),
                DefaultCategory(CategoryKind.EXPENSE, "entertainment", "Entertainment"),
                DefaultCategory(CategoryKind.EXPENSE, "other_expense", "Other"),
                DefaultCategory(CategoryKind.INCOME, "salary", "Salary"),
                DefaultCategory(CategoryKind.INCOME, "bonus", "Bonus"),
                DefaultCategory(CategoryKind.INCOME, "gift", "Gift"),
                DefaultCategory(CategoryKind.INCOME, "other_income", "Other"),
            )
        }
    }

    companion object {
        const val MAX_NAME_LENGTH = 60
        const val KEY_SEEDED = "categories.seeded.v1"
    }
}

@Singleton
class LabelRepositoryImpl @Inject constructor(
    private val provider: DatabaseProvider,
) : LabelRepository {

    private data class LabelSnapshot(val label: LabelEntity, val entryIds: List<String>)

    /** Kept only so the undo snackbar can restore the last removed label. */
    private var lastDeleted: LabelSnapshot? = null

    override fun observeLabels(): Flow<List<Label>> {
        val database = provider.get() ?: return flowOf(emptyList())
        return database.labelDao().observeAll()
            .map { rows -> rows.map { it.toDomain() } }
            .catch { emit(emptyList()) }
    }

    override suspend fun findOrCreate(name: String): Outcome<Label> {
        val database = provider.get() ?: return Outcome.Failure(AppError.DATABASE_LOCKED)
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return Outcome.Failure(AppError.NAME_REQUIRED)
        val normalized = trimmed.lowercase(Locale.ROOT)

        database.labelDao().findByNormalizedName(normalized)?.let { return Outcome.Success(it.toDomain()) }

        val entity = LabelEntity(
            id = UuidV7.generate(),
            name = trimmed,
            nameNormalized = normalized,
            createdAt = System.currentTimeMillis(),
        )
        database.labelDao().insert(entity)
        val stored = database.labelDao().findByNormalizedName(normalized)
            ?: return Outcome.Failure(AppError.UNKNOWN)
        return Outcome.Success(stored.toDomain())
    }

    override suspend fun rename(id: String, name: String): Outcome<Unit> {
        val database = provider.get() ?: return Outcome.Failure(AppError.DATABASE_LOCKED)
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return Outcome.Failure(AppError.NAME_REQUIRED)
        val normalized = trimmed.lowercase(Locale.ROOT)
        if (database.labelDao().getById(id) == null) return Outcome.Failure(AppError.LABEL_NOT_FOUND)
        val existing = database.labelDao().findByNormalizedName(normalized)
        if (existing != null && existing.id != id) return Outcome.Failure(AppError.LABEL_EXISTS)
        return runCatching {
            database.labelDao().updateName(id, trimmed, normalized)
            Outcome.Success(Unit)
        }.getOrElse { Outcome.Failure(AppError.UNKNOWN) }
    }

    override suspend fun setIcon(id: String, icon: String?): Outcome<Unit> {
        val database = provider.get() ?: return Outcome.Failure(AppError.DATABASE_LOCKED)
        return try {
            database.labelDao().setIcon(id, icon)
            Outcome.Success(Unit)
        } catch (t: Throwable) {
            Outcome.Failure(AppError.UNKNOWN)
        }
    }

    override suspend fun delete(id: String): Outcome<Unit> {
        val database = provider.get() ?: return Outcome.Failure(AppError.DATABASE_LOCKED)
        return runCatching {
            val label = database.labelDao().getById(id)
                ?: return Outcome.Failure(AppError.LABEL_NOT_FOUND)
            val entryIds = database.labelDao().entryIdsForLabel(id)
            // entry_labels rows are removed by the foreign-key cascade; entries stay.
            database.labelDao().deleteById(id)
            lastDeleted = LabelSnapshot(label, entryIds)
            Outcome.Success(Unit)
        }.getOrElse { Outcome.Failure(AppError.UNKNOWN) }
    }

    override suspend fun undoDelete(): Outcome<Unit> {
        val snapshot = lastDeleted ?: return Outcome.Failure(AppError.LABEL_NOT_FOUND)
        val database = provider.get() ?: return Outcome.Failure(AppError.DATABASE_LOCKED)
        return runCatching {
            database.labelDao().insert(snapshot.label)
            snapshot.entryIds.forEach { entryId ->
                database.labelDao().insertEntryLabel(EntryLabelEntity(entryId, snapshot.label.id))
            }
            lastDeleted = null
            Outcome.Success(Unit)
        }.getOrElse { Outcome.Failure(AppError.UNKNOWN) }
    }
}

private class RateRequiredException : Exception()

@Singleton
class SettingsRepositoryImpl @Inject constructor(
    private val provider: DatabaseProvider,
) : SettingsRepository {

    override fun observeBaseCurrency(): Flow<CurrencyCode?> {
        val database = provider.get() ?: return flowOf(null)
        return database.settingsDao().observe(KEY_BASE_CURRENCY)
            .map { value -> value?.let { runCatching { CurrencyCode.of(it) }.getOrNull() } }
            .catch { emit(null) }
    }

    override suspend fun getBaseCurrency(): CurrencyCode? {
        val database = provider.get() ?: return null
        return database.settingsDao().get(KEY_BASE_CURRENCY)
            ?.let { runCatching { CurrencyCode.of(it) }.getOrNull() }
    }

    override suspend fun setBaseCurrency(code: CurrencyCode) {
        provider.get()?.settingsDao()?.put(SettingEntity(KEY_BASE_CURRENCY, code.value))
    }

    override suspend fun changeBaseCurrency(newBase: CurrencyCode, today: LocalDate): Outcome<Unit> {
        val database = provider.get() ?: return Outcome.Failure(AppError.DATABASE_LOCKED)
        return try {
            database.withTransaction {
                val budgets = database.budgetDao().activeAll().map { it.toDomain() }
                val rates = database.rateDao().getAll().map { it.toDomain() }
                val plan = planBaseCurrencyConversion(budgets, newBase, rates, today)
                if (plan.blocked) throw RateRequiredException()
                val now = System.currentTimeMillis()
                plan.budgets.forEach { row ->
                    val converted = row.converted ?: throw RateRequiredException()
                    database.budgetDao().updateAmountAndCurrency(
                        id = row.budget.id,
                        amountMinor = converted.amountMinor,
                        currency = newBase.value,
                        updatedAt = now,
                    )
                }
                database.settingsDao().put(SettingEntity(KEY_BASE_CURRENCY, newBase.value))
            }
            Outcome.Success(Unit)
        } catch (e: RateRequiredException) {
            Outcome.Failure(AppError.RATE_REQUIRED)
        } catch (t: Throwable) {
            Outcome.Failure(AppError.UNKNOWN)
        }
    }

    override fun observeHideAmounts(): Flow<Boolean> {
        val database = provider.get() ?: return flowOf(false)
        return database.settingsDao().observe(KEY_HIDE_AMOUNTS)
            .map { value -> value == VALUE_TRUE }
            .catch { emit(false) }
    }

    override suspend fun setHideAmounts(hidden: Boolean) {
        provider.get()?.settingsDao()
            ?.put(SettingEntity(KEY_HIDE_AMOUNTS, if (hidden) VALUE_TRUE else VALUE_FALSE))
    }

    override fun observeRateSync(): Flow<RateSyncSettings> {
        val database = provider.get() ?: return flowOf(RateSyncSettings())
        val dao = database.settingsDao()
        val flows = listOf(
            dao.observe(KEY_RATE_SCHEDULE),
            dao.observe(KEY_RATE_CUSTOM_DAYS),
            dao.observe(KEY_RATE_PRECISION),
            dao.observe(KEY_RATE_DISABLED),
            dao.observe(KEY_RATE_INTRO),
            dao.observe(KEY_RATE_LAST_FETCH),
        )
        return combine(flows) { values -> decodeRateSync(values) }
            .catch { emit(RateSyncSettings()) }
    }

    override suspend fun getRateSync(): RateSyncSettings {
        val dao = provider.get()?.settingsDao() ?: return RateSyncSettings()
        return decodeRateSync(
            arrayOf(
                dao.get(KEY_RATE_SCHEDULE),
                dao.get(KEY_RATE_CUSTOM_DAYS),
                dao.get(KEY_RATE_PRECISION),
                dao.get(KEY_RATE_DISABLED),
                dao.get(KEY_RATE_INTRO),
                dao.get(KEY_RATE_LAST_FETCH),
            ),
        )
    }

    override suspend fun saveRateSync(settings: RateSyncSettings) {
        val database = provider.get() ?: return
        database.withTransaction {
            val dao = database.settingsDao()
            dao.put(SettingEntity(KEY_RATE_SCHEDULE, settings.schedule.name))
            dao.put(SettingEntity(KEY_RATE_CUSTOM_DAYS, settings.customDays.toString()))
            dao.put(SettingEntity(KEY_RATE_PRECISION, settings.precision.toString()))
            dao.put(SettingEntity(KEY_RATE_DISABLED, settings.disabledCurrencies.sorted().joinToString(",")))
            dao.put(SettingEntity(KEY_RATE_INTRO, if (settings.introSeen) VALUE_TRUE else VALUE_FALSE))
            dao.put(SettingEntity(KEY_RATE_LAST_FETCH, settings.lastFetchAt.toString()))
        }
    }

    override fun observeInsights(): Flow<InsightSettings> {
        val database = provider.get() ?: return flowOf(InsightSettings())
        val dao = database.settingsDao()
        val flows = listOf(
            dao.observe(KEY_INS_ALERTS),
            dao.observe(KEY_INS_ADVICE),
            dao.observe(KEY_INS_CASH_MONTHS),
            dao.observe(KEY_INS_NW_MONTHS),
            dao.observe(KEY_INS_RISKY_PERCENT),
            dao.observe(KEY_INS_IDLE_AMOUNT),
            dao.observe(KEY_INS_IDLE_DAYS),
            dao.observe(KEY_INS_RISING_PERCENT),
            dao.observe(KEY_INS_SAVINGS_POINTS),
            dao.observe(KEY_INS_DISABLED_ALERTS),
            dao.observe(KEY_INS_DISABLED_ADVICE),
            dao.observe(KEY_INS_MOTIVATION),
            dao.observe(KEY_INS_PREDICTIONS),
        )
        return combine(flows) { values -> decodeInsights(values) }
            .catch { emit(InsightSettings()) }
    }

    override suspend fun getInsights(): InsightSettings {
        val dao = provider.get()?.settingsDao() ?: return InsightSettings()
        return decodeInsights(
            arrayOf(
                dao.get(KEY_INS_ALERTS),
                dao.get(KEY_INS_ADVICE),
                dao.get(KEY_INS_CASH_MONTHS),
                dao.get(KEY_INS_NW_MONTHS),
                dao.get(KEY_INS_RISKY_PERCENT),
                dao.get(KEY_INS_IDLE_AMOUNT),
                dao.get(KEY_INS_IDLE_DAYS),
                dao.get(KEY_INS_RISING_PERCENT),
                dao.get(KEY_INS_SAVINGS_POINTS),
                dao.get(KEY_INS_DISABLED_ALERTS),
                dao.get(KEY_INS_DISABLED_ADVICE),
                dao.get(KEY_INS_MOTIVATION),
                dao.get(KEY_INS_PREDICTIONS),
            ),
        )
    }

    override suspend fun saveInsights(settings: InsightSettings) {
        val database = provider.get() ?: return
        database.withTransaction {
            val dao = database.settingsDao()
            dao.put(SettingEntity(KEY_INS_ALERTS, if (settings.alertsEnabled) VALUE_TRUE else VALUE_FALSE))
            dao.put(SettingEntity(KEY_INS_ADVICE, if (settings.adviceEnabled) VALUE_TRUE else VALUE_FALSE))
            dao.put(SettingEntity(KEY_INS_CASH_MONTHS, settings.negativeCashFlowMonths.toString()))
            dao.put(SettingEntity(KEY_INS_NW_MONTHS, settings.netWorthDeclineMonths.toString()))
            dao.put(SettingEntity(KEY_INS_RISKY_PERCENT, settings.riskyShareLimitPercent.toString()))
            dao.put(SettingEntity(KEY_INS_IDLE_AMOUNT, settings.idleCashThresholdMajor.toString()))
            dao.put(SettingEntity(KEY_INS_IDLE_DAYS, settings.idleDays.toString()))
            dao.put(SettingEntity(KEY_INS_RISING_PERCENT, settings.risingCategoryPercent.toString()))
            dao.put(SettingEntity(KEY_INS_SAVINGS_POINTS, settings.savingsRatePoints.toString()))
            dao.put(SettingEntity(KEY_INS_DISABLED_ALERTS, settings.disabledAlerts.sorted().joinToString(",")))
            dao.put(SettingEntity(KEY_INS_DISABLED_ADVICE, settings.disabledAdvice.sorted().joinToString(",")))
            dao.put(SettingEntity(KEY_INS_MOTIVATION, if (settings.motivationEnabled) VALUE_TRUE else VALUE_FALSE))
            dao.put(SettingEntity(KEY_INS_PREDICTIONS, if (settings.predictionsEnabled) VALUE_TRUE else VALUE_FALSE))
        }
    }

    private fun decodeInsights(values: Array<String?>): InsightSettings {
        fun csv(index: Int): Set<String> = values.getOrNull(index)
            ?.split(',')
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?.toSet()
            ?: emptySet()
        return InsightSettings(
            alertsEnabled = values.getOrNull(0) != VALUE_FALSE,
            adviceEnabled = values.getOrNull(1) != VALUE_FALSE,
            negativeCashFlowMonths = InsightSettings.normalizeMonths(
                values.getOrNull(2)?.toIntOrNull() ?: 2,
            ),
            netWorthDeclineMonths = InsightSettings.normalizeMonths(
                values.getOrNull(3)?.toIntOrNull() ?: 2,
            ),
            riskyShareLimitPercent = InsightSettings.normalizePercent(
                values.getOrNull(4)?.toIntOrNull() ?: 20,
            ),
            idleCashThresholdMajor = InsightSettings.normalizeAmount(
                values.getOrNull(5)?.toLongOrNull() ?: 1000,
            ),
            idleDays = InsightSettings.normalizeIdleDays(values.getOrNull(6)?.toIntOrNull() ?: 30),
            risingCategoryPercent = InsightSettings.normalizePercent(
                values.getOrNull(7)?.toIntOrNull() ?: 25,
            ),
            savingsRatePoints = InsightSettings.normalizePercent(
                values.getOrNull(8)?.toIntOrNull() ?: 5,
            ),
            disabledAlerts = csv(9),
            disabledAdvice = csv(10),
            motivationEnabled = values.getOrNull(11) != VALUE_FALSE,
            predictionsEnabled = values.getOrNull(12) != VALUE_FALSE,
        )
    }

    private fun decodeRateSync(values: Array<String?>): RateSyncSettings = RateSyncSettings(
        schedule = RateSyncSettings.scheduleOf(values.getOrNull(0)),
        customDays = RateSyncSettings.normalizeCustomDays(
            values.getOrNull(1)?.toIntOrNull() ?: RateSyncSettings.DEFAULT_CUSTOM_DAYS,
        ),
        precision = RateSyncSettings.normalizePrecision(
            values.getOrNull(2)?.toIntOrNull() ?: RateSyncSettings.DEFAULT_PRECISION,
        ),
        disabledCurrencies = values.getOrNull(3)
            ?.split(',')
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?.toSet()
            ?: emptySet(),
        introSeen = values.getOrNull(4) == VALUE_TRUE,
        lastFetchAt = values.getOrNull(5)?.toLongOrNull() ?: 0L,
    )

    companion object {
        const val KEY_BASE_CURRENCY = "base_currency"
        const val KEY_HIDE_AMOUNTS = "hide_amounts"
        const val KEY_RATE_SCHEDULE = "rate_schedule"
        const val KEY_RATE_CUSTOM_DAYS = "rate_custom_days"
        const val KEY_RATE_PRECISION = "rate_precision"
        const val KEY_RATE_DISABLED = "rate_disabled_currencies"
        const val KEY_RATE_INTRO = "rate_sync_intro_seen"
        const val KEY_RATE_LAST_FETCH = "rate_last_fetch"
        const val KEY_INS_ALERTS = "insights_alerts_enabled"
        const val KEY_INS_ADVICE = "insights_advice_enabled"
        const val KEY_INS_CASH_MONTHS = "insights_cash_flow_months"
        const val KEY_INS_NW_MONTHS = "insights_net_worth_months"
        const val KEY_INS_RISKY_PERCENT = "insights_risky_percent"
        const val KEY_INS_IDLE_AMOUNT = "insights_idle_amount"
        const val KEY_INS_IDLE_DAYS = "insights_idle_days"
        const val KEY_INS_RISING_PERCENT = "insights_rising_percent"
        const val KEY_INS_SAVINGS_POINTS = "insights_savings_points"
        const val KEY_INS_DISABLED_ALERTS = "insights_disabled_alerts"
        const val KEY_INS_DISABLED_ADVICE = "insights_disabled_advice"
        const val KEY_INS_MOTIVATION = "insights_motivation_enabled"
        const val KEY_INS_PREDICTIONS = "insights_predictions_enabled"
        private const val VALUE_TRUE = "1"
        private const val VALUE_FALSE = "0"
    }
}

@Singleton
class EntryRepositoryImpl @Inject constructor(
    private val provider: DatabaseProvider,
) : EntryRepository {

    /** The id of the entry soft-deleted last, so the undo snackbar can restore it. */
    private var lastDeletedEntryId: String? = null

    override fun observeForAccount(accountId: String): Flow<List<Entry>> {
        val database = provider.get() ?: return flowOf(emptyList())
        return database.entryDao().observeForAccount(accountId)
            .map { rows -> rows.map { it.toDomain() } }
            .catch { emit(emptyList()) }
    }

    override fun observeAll(): Flow<List<Entry>> {
        val database = provider.get() ?: return flowOf(emptyList())
        return database.entryDao().observeAll()
            .map { rows -> rows.map { it.toDomain() } }
            .catch { emit(emptyList()) }
    }

    override fun observeAllWithLines(): Flow<List<Entry>> {
        val database = provider.get() ?: return flowOf(emptyList())
        return database.entryDao().observeAllWithLines()
            .map { rows -> rows.map { it.toDomain() } }
            .catch { emit(emptyList()) }
    }

    override suspend fun getTransactionPage(
        cursorDate: String?,
        cursorId: String?,
        limit: Int,
        ascending: Boolean,
    ): List<Entry> {
        val database = provider.get() ?: return emptyList()
        val rows = if (ascending) {
            database.entryDao().getPageWithLinesAsc(cursorDate, cursorId, limit)
        } else {
            database.entryDao().getPageWithLinesDesc(cursorDate, cursorId, limit)
        }
        return rows.map { it.toDomain() }
    }

    override suspend fun labelsForEntries(entryIds: List<String>): Map<String, List<String>> {
        if (entryIds.isEmpty()) return emptyMap()
        val database = provider.get() ?: return emptyMap()
        return database.labelDao().entryLabelsFor(entryIds)
            .groupBy({ it.entryId }, { it.name })
    }

    override fun observeEntryVersion(): Flow<Long> {
        val database = provider.get() ?: return flowOf(0L)
        return database.entryDao().observeVersion()
            .map { version ->
                version.updatedAt * 31 + version.count * 7 + version.labelLinkCount.toLong()
            }
            .catch { emit(0L) }
    }

    override suspend fun get(id: String): Entry? {
        val database = provider.get() ?: return null
        val entity = database.entryDao().getById(id) ?: return null
        val currency = CurrencyCode.of(entity.currency)
        val lines = database.entryLineDao().getForEntry(id).map { it.toDomain(currency) }
        return entity.toDomain().copy(lines = lines)
    }

    override suspend fun create(input: EntryInput): Outcome<Entry> {
        val database = provider.get() ?: return Outcome.Failure(AppError.DATABASE_LOCKED)
        return try {
            val now = System.currentTimeMillis()
            val entity = EntryEntity(
                id = UuidV7.generate(),
                accountId = input.accountId,
                type = input.type.name,
                amountMinor = input.amount.amountMinor,
                currency = input.amount.currency.value,
                date = input.date.toString(),
                description = input.description,
                payee = input.payee,
                notes = input.notes,
                categoryId = input.categoryId,
                sourceRuleId = input.sourceRuleId,
                schedulePeriod = input.schedulePeriod,
                refundedEntryId = input.refundedEntryId,
                createdAt = now,
                updatedAt = now,
            )
            database.withTransaction {
                database.entryDao().insert(entity)
                linkLabels(database, entity.id, input.labelNames, now)
                writeLines(database, entity.id, input.lines)
            }
            Outcome.Success(entity.toDomain())
        } catch (t: Throwable) {
            Outcome.Failure(AppError.UNKNOWN)
        }
    }

    override suspend fun update(id: String, input: EntryInput): Outcome<Entry> {
        val database = provider.get() ?: return Outcome.Failure(AppError.DATABASE_LOCKED)
        val existing = database.entryDao().getById(id)
        if (existing == null || existing.deletedAt != null || existing.type == EntryType.OPENING.name) {
            return Outcome.Failure(AppError.ENTRY_NOT_FOUND)
        }
        return try {
            val now = System.currentTimeMillis()
            val updated = existing.copy(
                accountId = input.accountId,
                type = input.type.name,
                amountMinor = input.amount.amountMinor,
                currency = input.amount.currency.value,
                date = input.date.toString(),
                description = input.description,
                payee = input.payee,
                notes = input.notes,
                categoryId = input.categoryId,
                refundedEntryId = input.refundedEntryId,
                updatedAt = now,
            )
            database.withTransaction {
                database.entryDao().update(updated)
                database.labelDao().deleteLabelsForEntry(id)
                linkLabels(database, id, input.labelNames, now)
                database.entryLineDao().deleteForEntry(id)
                writeLines(database, id, input.lines)
            }
            Outcome.Success(updated.toDomain())
        } catch (t: Throwable) {
            Outcome.Failure(AppError.UNKNOWN)
        }
    }

    override suspend fun delete(id: String): Outcome<Unit> {
        val database = provider.get() ?: return Outcome.Failure(AppError.DATABASE_LOCKED)
        val existing = database.entryDao().getById(id)
        if (existing == null || existing.deletedAt != null || existing.type == EntryType.OPENING.name) {
            return Outcome.Failure(AppError.ENTRY_NOT_FOUND)
        }
        return try {
            database.entryDao().softDelete(id, System.currentTimeMillis())
            lastDeletedEntryId = id
            Outcome.Success(Unit)
        } catch (t: Throwable) {
            Outcome.Failure(AppError.UNKNOWN)
        }
    }

    override suspend fun undoDelete(): Outcome<Unit> {
        val id = lastDeletedEntryId ?: return Outcome.Failure(AppError.ENTRY_NOT_FOUND)
        val database = provider.get() ?: return Outcome.Failure(AppError.DATABASE_LOCKED)
        return try {
            database.entryDao().restore(id, System.currentTimeMillis())
            lastDeletedEntryId = null
            Outcome.Success(Unit)
        } catch (t: Throwable) {
            Outcome.Failure(AppError.UNKNOWN)
        }
    }

    override suspend fun labelsForEntry(id: String): List<Label> =
        provider.get()?.labelDao()?.getForEntry(id)?.map { it.toDomain() } ?: emptyList()

    override fun observeLabelsByEntry(): Flow<Map<String, List<String>>> {
        val database = provider.get() ?: return flowOf(emptyMap())
        return database.labelDao().observeAllEntryLabels()
            .map { rows -> rows.groupBy({ it.entryId }, { it.name }) }
            .catch { emit(emptyMap()) }
    }

    override suspend fun existsForRulePeriod(ruleId: String, period: String): Boolean =
        (provider.get()?.entryDao()?.countForRulePeriod(ruleId, period) ?: 0) > 0
}

private suspend fun writeLines(
    database: TalexDatabase,
    entryId: String,
    lines: List<EntryLineInput>,
) {
    if (lines.isEmpty()) return
    database.entryLineDao().insertAll(
        lines.mapIndexed { index, line ->
            EntryLineEntity(
                id = UuidV7.generate(),
                entryId = entryId,
                categoryId = line.categoryId,
                amountMinor = line.amount.amountMinor,
                note = line.note,
                position = index,
            )
        },
    )
}

private suspend fun linkLabels(
    database: TalexDatabase,
    entryId: String,
    labelNames: List<String>,
    now: Long,
) {
    labelNames
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .distinctBy { it.lowercase(Locale.ROOT) }
        .forEach { name ->
            val normalized = name.lowercase(Locale.ROOT)
            val existing = database.labelDao().findByNormalizedName(normalized)
            val labelId = existing?.id ?: run {
                database.labelDao().insert(
                    LabelEntity(
                        id = UuidV7.generate(),
                        name = name,
                        nameNormalized = normalized,
                        createdAt = now,
                    ),
                )
                database.labelDao().findByNormalizedName(normalized)?.id
            }
            if (labelId != null) {
                database.labelDao().insertEntryLabel(EntryLabelEntity(entryId = entryId, labelId = labelId))
            }
        }
}

@Singleton
class TransferRepositoryImpl @Inject constructor(
    private val provider: DatabaseProvider,
) : TransferRepository {

    /** The group id of the transfer soft-deleted last, for the undo snackbar. */
    private var lastDeletedGroupId: String? = null

    override fun observeTransfers(): Flow<List<Transfer>> {
        val database = provider.get() ?: return flowOf(emptyList())
        return database.transferDao().observeGroups()
            .map { rows -> rows.map { it.toDomain() } }
            .catch { emit(emptyList()) }
    }

    override suspend fun get(id: String): Transfer? =
        provider.get()?.transferDao()?.getGroup(id)?.toDomain()

    override suspend fun create(input: TransferInput): Outcome<Transfer> {
        val database = provider.get() ?: return Outcome.Failure(AppError.DATABASE_LOCKED)
        val now = System.currentTimeMillis()
        val groupId = UuidV7.generate()
        val sourceEntryId = UuidV7.generate()
        val destinationEntryId = UuidV7.generate()
        val rate = transferRate(input)
        val rateText = rate.toPlainString()
        val description = input.description.trim().ifEmpty { DEFAULT_DESCRIPTION }
        return try {
            database.withTransaction {
                val payee = input.payee?.trim()?.takeIf { it.isNotEmpty() }
                database.entryDao().insert(
                    transferEntry(
                        id = sourceEntryId,
                        accountId = input.sourceAccountId,
                        amountMinor = -input.sourceAmount.amountMinor,
                        currency = input.sourceAmount.currency.value,
                        date = input.date.toString(),
                        description = description,
                        groupId = groupId,
                        now = now,
                        payee = payee,
                    ),
                )
                database.entryDao().insert(
                    transferEntry(
                        id = destinationEntryId,
                        accountId = input.destinationAccountId,
                        amountMinor = input.destinationAmount.amountMinor,
                        currency = input.destinationAmount.currency.value,
                        date = input.date.toString(),
                        description = description,
                        groupId = groupId,
                        now = now,
                        payee = payee,
                    ),
                )
                linkLabels(database, sourceEntryId, input.labelNames, now)
                linkLabels(database, destinationEntryId, input.labelNames, now)
                database.transferDao().insertGroup(
                    transferGroup(
                        id = groupId,
                        sourceEntryId = sourceEntryId,
                        destinationEntryId = destinationEntryId,
                        input = input,
                        rateText = rateText,
                        description = description,
                        now = now,
                    ),
                )
                database.rateDao().upsert(
                    RateEntity(
                        baseCurrency = input.sourceAmount.currency.value,
                        quoteCurrency = input.destinationAmount.currency.value,
                        date = input.date.toString(),
                        rate = rateText,
                        source = RATE_SOURCE_MANUAL,
                        updatedAt = now,
                    ),
                )
            }
            Outcome.Success(toTransfer(groupId, input, description, rate))
        } catch (t: Throwable) {
            Outcome.Failure(AppError.UNKNOWN)
        }
    }

    override suspend fun update(id: String, input: TransferInput): Outcome<Transfer> {
        val database = provider.get() ?: return Outcome.Failure(AppError.DATABASE_LOCKED)
        val group = database.transferDao().getGroup(id) ?: return Outcome.Failure(AppError.ENTRY_NOT_FOUND)
        val source = database.entryDao().getById(group.sourceEntryId)
        val destination = database.entryDao().getById(group.destinationEntryId)
        if (source == null || destination == null || source.deletedAt != null || destination.deletedAt != null) {
            return Outcome.Failure(AppError.ENTRY_NOT_FOUND)
        }
        val now = System.currentTimeMillis()
        val rate = transferRate(input)
        val rateText = rate.toPlainString()
        val description = input.description.trim().ifEmpty { DEFAULT_DESCRIPTION }
        return try {
            database.withTransaction {
                val payee = input.payee?.trim()?.takeIf { it.isNotEmpty() }
                database.entryDao().update(
                    source.copy(
                        accountId = input.sourceAccountId,
                        amountMinor = -input.sourceAmount.amountMinor,
                        currency = input.sourceAmount.currency.value,
                        date = input.date.toString(),
                        description = description,
                        payee = payee,
                        updatedAt = now,
                    ),
                )
                database.entryDao().update(
                    destination.copy(
                        accountId = input.destinationAccountId,
                        amountMinor = input.destinationAmount.amountMinor,
                        currency = input.destinationAmount.currency.value,
                        date = input.date.toString(),
                        description = description,
                        payee = payee,
                        updatedAt = now,
                    ),
                )
                database.labelDao().deleteLabelsForEntry(source.id)
                database.labelDao().deleteLabelsForEntry(destination.id)
                linkLabels(database, source.id, input.labelNames, now)
                linkLabels(database, destination.id, input.labelNames, now)
                database.transferDao().updateGroup(
                    transferGroup(
                        id = group.id,
                        sourceEntryId = group.sourceEntryId,
                        destinationEntryId = group.destinationEntryId,
                        input = input,
                        rateText = rateText,
                        description = description,
                        now = group.createdAt,
                    ),
                )
            }
            Outcome.Success(toTransfer(id, input, description, rate))
        } catch (t: Throwable) {
            Outcome.Failure(AppError.UNKNOWN)
        }
    }

    override suspend fun delete(id: String): Outcome<Unit> {
        val database = provider.get() ?: return Outcome.Failure(AppError.DATABASE_LOCKED)
        val group = database.transferDao().getGroup(id) ?: return Outcome.Failure(AppError.ENTRY_NOT_FOUND)
        return try {
            val now = System.currentTimeMillis()
            database.withTransaction {
                database.entryDao().softDelete(group.sourceEntryId, now)
                database.entryDao().softDelete(group.destinationEntryId, now)
            }
            lastDeletedGroupId = id
            Outcome.Success(Unit)
        } catch (t: Throwable) {
            Outcome.Failure(AppError.UNKNOWN)
        }
    }

    override suspend fun undoDelete(): Outcome<Unit> {
        val id = lastDeletedGroupId ?: return Outcome.Failure(AppError.ENTRY_NOT_FOUND)
        val database = provider.get() ?: return Outcome.Failure(AppError.DATABASE_LOCKED)
        val group = database.transferDao().getGroup(id)
            ?: return Outcome.Failure(AppError.ENTRY_NOT_FOUND)
        return try {
            val now = System.currentTimeMillis()
            database.withTransaction {
                database.entryDao().restore(group.sourceEntryId, now)
                database.entryDao().restore(group.destinationEntryId, now)
            }
            lastDeletedGroupId = null
            Outcome.Success(Unit)
        } catch (t: Throwable) {
            Outcome.Failure(AppError.UNKNOWN)
        }
    }

    private fun transferRate(input: TransferInput): BigDecimal {
        if (input.sourceAmount.isZero) return BigDecimal.ONE
        val sourceMajor = BigDecimal(input.sourceAmount.amountMinor)
            .movePointLeft(input.sourceAmount.currency.fractionDigits)
        val destinationMajor = BigDecimal(input.destinationAmount.amountMinor)
            .movePointLeft(input.destinationAmount.currency.fractionDigits)
        return destinationMajor.divide(sourceMajor, 8, RoundingMode.HALF_UP).stripTrailingZeros()
    }

    private fun toTransfer(
        id: String,
        input: TransferInput,
        description: String,
        rate: BigDecimal,
    ) = Transfer(
        id = id,
        sourceAccountId = input.sourceAccountId,
        destinationAccountId = input.destinationAccountId,
        sourceAmount = input.sourceAmount,
        destinationAmount = input.destinationAmount,
        rate = rate,
        date = input.date,
        description = description,
    )

    private fun transferEntry(
        id: String,
        accountId: String,
        amountMinor: Long,
        currency: String,
        date: String,
        description: String,
        groupId: String,
        now: Long,
        payee: String? = null,
    ) = EntryEntity(
        id = id,
        accountId = accountId,
        type = EntryType.TRANSFER.name,
        amountMinor = amountMinor,
        currency = currency,
        date = date,
        description = description,
        payee = payee,
        transferGroupId = groupId,
        createdAt = now,
        updatedAt = now,
    )

    private fun transferGroup(
        id: String,
        sourceEntryId: String,
        destinationEntryId: String,
        input: TransferInput,
        rateText: String,
        description: String,
        now: Long,
    ) = TransferGroupEntity(
        id = id,
        sourceEntryId = sourceEntryId,
        destinationEntryId = destinationEntryId,
        sourceAccountId = input.sourceAccountId,
        destinationAccountId = input.destinationAccountId,
        sourceAmountMinor = input.sourceAmount.amountMinor,
        destinationAmountMinor = input.destinationAmount.amountMinor,
        sourceCurrency = input.sourceAmount.currency.value,
        destinationCurrency = input.destinationAmount.currency.value,
        rate = rateText,
        date = input.date.toString(),
        rateDate = input.date.toString(),
        rateSource = RATE_SOURCE_MANUAL,
        description = description,
        createdAt = now,
    )

    companion object {
        const val DEFAULT_DESCRIPTION = "Transfer"
        const val RATE_SOURCE_MANUAL = "manual"
    }
}

@Singleton
class RecurringRepositoryImpl @Inject constructor(
    private val provider: DatabaseProvider,
) : RecurringRepository {

    /** Kept only so the undo snackbar can restore the last removed rule. */
    private var lastDeleted: RecurringRuleEntity? = null

    override fun observeRules(): Flow<List<RecurringRule>> {
        val database = provider.get() ?: return flowOf(emptyList())
        return database.recurringDao().observeAll()
            .map { rows -> rows.map { it.toDomain() } }
            .catch { emit(emptyList()) }
    }

    override suspend fun get(id: String): RecurringRule? =
        provider.get()?.recurringDao()?.getById(id)?.toDomain()

    override suspend fun getAll(): List<RecurringRule> =
        provider.get()?.recurringDao()?.getAll()?.map { it.toDomain() } ?: emptyList()

    override suspend fun create(input: RecurringInput): Outcome<RecurringRule> {
        val database = provider.get() ?: return Outcome.Failure(AppError.DATABASE_LOCKED)
        val now = System.currentTimeMillis()
        val entity = RecurringRuleEntity(
            id = UuidV7.generate(),
            accountId = input.accountId,
            type = input.type.name,
            amountMinor = input.amount.amountMinor,
            currency = input.amount.currency.value,
            description = input.description,
            categoryId = input.categoryId,
            frequency = input.frequency.name,
            anchorDate = input.anchorDate.toString(),
            nextDueDate = input.anchorDate.toString(),
            active = input.active,
            createdAt = now,
            updatedAt = now,
        )
        return try {
            database.recurringDao().insert(entity)
            Outcome.Success(entity.toDomain())
        } catch (t: Throwable) {
            Outcome.Failure(AppError.UNKNOWN)
        }
    }

    override suspend fun update(id: String, input: RecurringInput): Outcome<RecurringRule> {
        val database = provider.get() ?: return Outcome.Failure(AppError.DATABASE_LOCKED)
        val existing = database.recurringDao().getById(id)
            ?: return Outcome.Failure(AppError.ENTRY_NOT_FOUND)
        val updated = existing.copy(
            accountId = input.accountId,
            type = input.type.name,
            amountMinor = input.amount.amountMinor,
            currency = input.amount.currency.value,
            description = input.description,
            categoryId = input.categoryId,
            frequency = input.frequency.name,
            anchorDate = input.anchorDate.toString(),
            active = input.active,
            updatedAt = System.currentTimeMillis(),
        )
        return try {
            database.recurringDao().update(updated)
            Outcome.Success(updated.toDomain())
        } catch (t: Throwable) {
            Outcome.Failure(AppError.UNKNOWN)
        }
    }

    override suspend fun delete(id: String): Outcome<Unit> {
        val database = provider.get() ?: return Outcome.Failure(AppError.DATABASE_LOCKED)
        return try {
            val removed = database.recurringDao().getById(id)
                ?: return Outcome.Failure(AppError.ENTRY_NOT_FOUND)
            database.recurringDao().deleteById(id)
            lastDeleted = removed
            Outcome.Success(Unit)
        } catch (t: Throwable) {
            Outcome.Failure(AppError.UNKNOWN)
        }
    }

    override suspend fun undoDelete(): Outcome<Unit> {
        val removed = lastDeleted ?: return Outcome.Failure(AppError.ENTRY_NOT_FOUND)
        val database = provider.get() ?: return Outcome.Failure(AppError.DATABASE_LOCKED)
        return try {
            database.recurringDao().insert(removed)
            lastDeleted = null
            Outcome.Success(Unit)
        } catch (t: Throwable) {
            Outcome.Failure(AppError.UNKNOWN)
        }
    }

    override suspend fun setActive(id: String, active: Boolean, today: LocalDate): Outcome<Unit> {
        val database = provider.get() ?: return Outcome.Failure(AppError.DATABASE_LOCKED)
        val existing = database.recurringDao().getById(id)
            ?: return Outcome.Failure(AppError.ENTRY_NOT_FOUND)
        val rule = existing.toDomain()
        val nextDue = if (active) {
            RecurringSchedule.firstOnOrAfter(rule.anchorDate, rule.frequency, today)
        } else {
            rule.nextDueDate
        }
        return try {
            database.recurringDao().setActive(id, active, nextDue.toString(), System.currentTimeMillis())
            Outcome.Success(Unit)
        } catch (t: Throwable) {
            Outcome.Failure(AppError.UNKNOWN)
        }
    }

    override suspend fun updateNextDueDate(id: String, nextDueDate: LocalDate) {
        provider.get()?.recurringDao()?.updateNextDueDate(
            id,
            nextDueDate.toString(),
            System.currentTimeMillis(),
        )
    }
}

@Singleton
class RateRepositoryImpl @Inject constructor(
    private val provider: DatabaseProvider,
) : RateRepository {

    override fun observeLatest(): Flow<Map<Pair<String, String>, String>> {
        val database = provider.get() ?: return flowOf(emptyMap<Pair<String, String>, String>())
        return database.rateDao().observeAll()
            .map { rows ->
                val result = mutableMapOf<Pair<String, String>, String>()
                rows.forEach { row ->
                    result.getOrPut(row.baseCurrency to row.quoteCurrency) { row.rate }
                }
                result.toMap()
            }
            .catch { emit(emptyMap<Pair<String, String>, String>()) }
    }

    override fun observeAll(): Flow<List<Rate>> {
        val database = provider.get() ?: return flowOf(emptyList())
        return database.rateDao().observeAll()
            .map { rows -> rows.map { it.toDomain() } }
            .catch { emit(emptyList()) }
    }

    override suspend fun latest(base: String, quote: String): String? =
        provider.get()?.rateDao()?.latest(base, quote)?.rate

    override suspend fun upsert(
        base: CurrencyCode,
        quote: CurrencyCode,
        date: LocalDate,
        rate: BigDecimal,
        source: String,
    ): Outcome<Unit> {
        if (rate.signum() <= 0) return Outcome.Failure(AppError.RATE_INVALID)
        val database = provider.get() ?: return Outcome.Failure(AppError.DATABASE_LOCKED)
        return try {
            database.rateDao().upsert(
                RateEntity(
                    baseCurrency = base.value,
                    quoteCurrency = quote.value,
                    date = date.toString(),
                    rate = rate.stripTrailingZeros().toPlainString(),
                    source = source,
                    updatedAt = System.currentTimeMillis(),
                ),
            )
            Outcome.Success(Unit)
        } catch (t: Throwable) {
            Outcome.Failure(AppError.UNKNOWN)
        }
    }

    override suspend fun delete(base: CurrencyCode, quote: CurrencyCode, date: LocalDate): Outcome<Unit> {
        val database = provider.get() ?: return Outcome.Failure(AppError.DATABASE_LOCKED)
        return try {
            database.rateDao().delete(base.value, quote.value, date.toString())
            Outcome.Success(Unit)
        } catch (t: Throwable) {
            Outcome.Failure(AppError.UNKNOWN)
        }
    }
}

@Singleton
class ValuationRepositoryImpl @Inject constructor(
    private val provider: DatabaseProvider,
) : ValuationRepository {

    /** Kept only so the undo snackbar can restore the last removed valuation. */
    private var lastDeleted: ValuationEntity? = null

    override fun observeAll(): Flow<List<Valuation>> {
        val database = provider.get() ?: return flowOf(emptyList())
        return database.valuationDao().observeAll()
            .map { rows -> rows.map { it.toDomain() } }
            .catch { emit(emptyList()) }
    }

    override fun observeForAccount(accountId: String): Flow<List<Valuation>> {
        val database = provider.get() ?: return flowOf(emptyList())
        return database.valuationDao().observeForAccount(accountId)
            .map { rows -> rows.map { it.toDomain() } }
            .catch { emit(emptyList()) }
    }

    override suspend fun get(id: String): Valuation? =
        provider.get()?.valuationDao()?.getById(id)?.toDomain()

    override suspend fun latestForAccount(accountId: String): Valuation? =
        provider.get()?.valuationDao()?.latestForAccount(accountId)?.toDomain()

    override suspend fun add(accountId: String, input: ValuationInput): Outcome<Valuation> {
        val database = provider.get() ?: return Outcome.Failure(AppError.DATABASE_LOCKED)
        val account = database.accountDao().getById(accountId)
            ?: return Outcome.Failure(AppError.ACCOUNT_NOT_FOUND)
        if (!AccountType.valueOf(account.type).isValuationBased) {
            return Outcome.Failure(AppError.ACCOUNT_TYPE_INVALID)
        }
        if (CurrencyCode.of(account.currency) != input.amount.currency) {
            return Outcome.Failure(AppError.CURRENCY_MISMATCH)
        }
        if (input.amount.isNegative) return Outcome.Failure(AppError.AMOUNT_INVALID)
        val entity = ValuationEntity(
            id = UuidV7.generate(),
            accountId = accountId,
            amountMinor = input.amount.amountMinor,
            currency = input.amount.currency.value,
            date = input.date.toString(),
            createdAt = System.currentTimeMillis(),
        )
        return runCatching {
            database.valuationDao().insert(entity)
            Outcome.Success(entity.toDomain())
        }.getOrElse { Outcome.Failure(AppError.UNKNOWN) }
    }

    override suspend fun update(id: String, input: ValuationInput): Outcome<Valuation> {
        val database = provider.get() ?: return Outcome.Failure(AppError.DATABASE_LOCKED)
        val existing = database.valuationDao().getById(id)
            ?: return Outcome.Failure(AppError.VALUATION_NOT_FOUND)
        val account = database.accountDao().getById(existing.accountId)
            ?: return Outcome.Failure(AppError.ACCOUNT_NOT_FOUND)
        if (CurrencyCode.of(account.currency) != input.amount.currency) {
            return Outcome.Failure(AppError.CURRENCY_MISMATCH)
        }
        if (input.amount.isNegative) return Outcome.Failure(AppError.AMOUNT_INVALID)
        val updated = existing.copy(
            amountMinor = input.amount.amountMinor,
            currency = input.amount.currency.value,
            date = input.date.toString(),
        )
        return runCatching {
            database.valuationDao().update(updated)
            Outcome.Success(updated.toDomain())
        }.getOrElse { Outcome.Failure(AppError.UNKNOWN) }
    }

    override suspend fun delete(id: String): Outcome<Unit> {
        val database = provider.get() ?: return Outcome.Failure(AppError.DATABASE_LOCKED)
        return runCatching {
            val removed = database.valuationDao().getById(id)
                ?: return Outcome.Failure(AppError.VALUATION_NOT_FOUND)
            database.valuationDao().deleteById(id)
            lastDeleted = removed
            Outcome.Success(Unit)
        }.getOrElse { Outcome.Failure(AppError.UNKNOWN) }
    }

    override suspend fun undoDelete(): Outcome<Unit> {
        val removed = lastDeleted ?: return Outcome.Failure(AppError.VALUATION_NOT_FOUND)
        val database = provider.get() ?: return Outcome.Failure(AppError.DATABASE_LOCKED)
        return runCatching {
            database.valuationDao().insert(removed)
            lastDeleted = null
            Outcome.Success(Unit)
        }.getOrElse { Outcome.Failure(AppError.UNKNOWN) }
    }
}

@Singleton
class BudgetRepositoryImpl @Inject constructor(
    private val provider: DatabaseProvider,
) : BudgetRepository {

    override fun observeBudgets(): Flow<List<Budget>> {
        val database = provider.get() ?: return flowOf(emptyList())
        return database.budgetDao().observeAll()
            .map { rows -> rows.map { it.toDomain() } }
            .catch { emit(emptyList()) }
    }

    override suspend fun setLimit(categoryId: String, amount: Money, today: LocalDate): Outcome<Unit> {
        val database = provider.get() ?: return Outcome.Failure(AppError.DATABASE_LOCKED)
        val category = database.categoryDao().getById(categoryId)
            ?: return Outcome.Failure(AppError.CATEGORY_NOT_FOUND)
        if (category.kind != CategoryKind.EXPENSE.name) {
            return Outcome.Failure(AppError.CATEGORY_KIND_MISMATCH)
        }
        if (amount.isZero || amount.isNegative) return Outcome.Failure(AppError.AMOUNT_INVALID)
        val now = System.currentTimeMillis()
        val monthStart = today.withDayOfMonth(1)
        val monthEnd = today.withDayOfMonth(today.lengthOfMonth())
        return try {
            database.withTransaction {
                val active = database.budgetDao().activeForCategory(categoryId)
                val activeFrom = active?.effectiveFrom?.let { LocalDate.parse(it) }
                if (active != null && activeFrom != null &&
                    !activeFrom.isBefore(monthStart) && !activeFrom.isAfter(monthEnd)
                ) {
                    // A limit for this month already exists; change it in place.
                    database.budgetDao().updateAmountAndCurrency(
                        id = active.id,
                        amountMinor = amount.amountMinor,
                        currency = amount.currency.value,
                        updatedAt = now,
                    )
                } else {
                    // Close the previous limit and append one effective this month.
                    if (active != null) {
                        database.budgetDao().close(active.id, today.toString(), now)
                    }
                    database.budgetDao().insert(
                        BudgetEntity(
                            id = UuidV7.generate(),
                            categoryId = categoryId,
                            amountMinor = amount.amountMinor,
                            currency = amount.currency.value,
                            effectiveFrom = monthStart.toString(),
                            closedAt = null,
                            createdAt = now,
                            updatedAt = now,
                        ),
                    )
                }
            }
            Outcome.Success(Unit)
        } catch (t: Throwable) {
            Outcome.Failure(AppError.UNKNOWN)
        }
    }

    override suspend fun removeBudget(categoryId: String, today: LocalDate): Outcome<Unit> {
        val database = provider.get() ?: return Outcome.Failure(AppError.DATABASE_LOCKED)
        return try {
            val active = database.budgetDao().activeForCategory(categoryId)
                ?: return Outcome.Success(Unit)
            database.budgetDao().close(active.id, today.toString(), System.currentTimeMillis())
            Outcome.Success(Unit)
        } catch (t: Throwable) {
            Outcome.Failure(AppError.UNKNOWN)
        }
    }
}

@Singleton
class GoalRepositoryImpl @Inject constructor(
    private val provider: DatabaseProvider,
) : GoalRepository {

    private data class GoalSnapshot(
        val goal: GoalEntity,
        val contributions: List<GoalContributionEntity>,
    )

    /** Kept only so the undo snackbar can restore the last removed goal. */
    private var lastDeleted: GoalSnapshot? = null

    override fun observeGoals(): Flow<List<Goal>> {
        val database = provider.get() ?: return flowOf(emptyList())
        return database.goalDao().observeAllWithTotal()
            .map { rows -> rows.map { it.toDomain() } }
            .catch { emit(emptyList()) }
    }

    override suspend fun get(id: String): Goal? {
        val database = provider.get() ?: return null
        val row = database.goalDao().getByIdWithTotal(id) ?: return null
        val contributions = database.goalDao().contributionsFor(id).map { it.toDomain() }
        return row.toDomain().copy(contributions = contributions)
    }

    override suspend fun create(input: GoalInput): Outcome<Goal> {
        val database = provider.get() ?: return Outcome.Failure(AppError.DATABASE_LOCKED)
        val name = input.name.trim()
        if (name.isEmpty()) return Outcome.Failure(AppError.NAME_REQUIRED)
        if (name.length > MAX_NAME_LENGTH) return Outcome.Failure(AppError.NAME_TOO_LONG)
        if (input.targetAmount.isZero || input.targetAmount.isNegative) {
            return Outcome.Failure(AppError.AMOUNT_INVALID)
        }
        val now = System.currentTimeMillis()
        val entity = GoalEntity(
            id = UuidV7.generate(),
            name = name,
            targetMinor = input.targetAmount.amountMinor,
            currency = input.targetAmount.currency.value,
            targetDate = input.targetDate?.toString(),
            createdAt = now,
            updatedAt = now,
        )
        return runCatching {
            database.goalDao().insert(entity)
            Outcome.Success(entity.toDomain(0L))
        }.getOrElse { Outcome.Failure(AppError.UNKNOWN) }
    }

    override suspend fun update(id: String, input: GoalInput): Outcome<Goal> {
        val database = provider.get() ?: return Outcome.Failure(AppError.DATABASE_LOCKED)
        val existing = database.goalDao().getByIdWithTotal(id)
            ?: return Outcome.Failure(AppError.GOAL_NOT_FOUND)
        val name = input.name.trim()
        if (name.isEmpty()) return Outcome.Failure(AppError.NAME_REQUIRED)
        if (name.length > MAX_NAME_LENGTH) return Outcome.Failure(AppError.NAME_TOO_LONG)
        if (input.targetAmount.isZero || input.targetAmount.isNegative) {
            return Outcome.Failure(AppError.AMOUNT_INVALID)
        }
        if (CurrencyCode.of(existing.goal.currency) != input.targetAmount.currency) {
            return Outcome.Failure(AppError.CURRENCY_MISMATCH)
        }
        val updated = existing.goal.copy(
            name = name,
            targetMinor = input.targetAmount.amountMinor,
            targetDate = input.targetDate?.toString(),
            updatedAt = System.currentTimeMillis(),
        )
        return runCatching {
            database.goalDao().update(updated)
            Outcome.Success(GoalWithTotal(updated, existing.currentMinor).toDomain())
        }.getOrElse { Outcome.Failure(AppError.UNKNOWN) }
    }

    override suspend fun delete(id: String): Outcome<Unit> {
        val database = provider.get() ?: return Outcome.Failure(AppError.DATABASE_LOCKED)
        return runCatching {
            val row = database.goalDao().getByIdWithTotal(id)
                ?: return Outcome.Failure(AppError.GOAL_NOT_FOUND)
            val contributions = database.goalDao().contributionsFor(id)
            // Contributions are removed by the foreign-key cascade.
            database.goalDao().deleteById(id)
            lastDeleted = GoalSnapshot(row.goal, contributions)
            Outcome.Success(Unit)
        }.getOrElse { Outcome.Failure(AppError.UNKNOWN) }
    }

    override suspend fun undoDelete(): Outcome<Unit> {
        val snapshot = lastDeleted ?: return Outcome.Failure(AppError.GOAL_NOT_FOUND)
        val database = provider.get() ?: return Outcome.Failure(AppError.DATABASE_LOCKED)
        return runCatching {
            database.goalDao().insert(snapshot.goal)
            snapshot.contributions.forEach { database.goalDao().insertContribution(it) }
            lastDeleted = null
            Outcome.Success(Unit)
        }.getOrElse { Outcome.Failure(AppError.UNKNOWN) }
    }

    override suspend fun addContribution(goalId: String, input: GoalContributionInput): Outcome<Unit> {
        val database = provider.get() ?: return Outcome.Failure(AppError.DATABASE_LOCKED)
        val goal = database.goalDao().getByIdWithTotal(goalId)?.goal
            ?: return Outcome.Failure(AppError.GOAL_NOT_FOUND)
        if (input.amount.isZero) return Outcome.Failure(AppError.AMOUNT_INVALID)
        if (CurrencyCode.of(goal.currency) != input.amount.currency) {
            return Outcome.Failure(AppError.CURRENCY_MISMATCH)
        }
        val entity = GoalContributionEntity(
            id = UuidV7.generate(),
            goalId = goalId,
            amountMinor = input.amount.amountMinor,
            currency = input.amount.currency.value,
            date = input.date.toString(),
            note = input.note?.trim()?.takeIf { it.isNotEmpty() },
            createdAt = System.currentTimeMillis(),
        )
        return runCatching {
            database.goalDao().insertContribution(entity)
            Outcome.Success(Unit)
        }.getOrElse { Outcome.Failure(AppError.UNKNOWN) }
    }

    override suspend fun removeContribution(contributionId: String): Outcome<Unit> {
        val database = provider.get() ?: return Outcome.Failure(AppError.DATABASE_LOCKED)
        return runCatching {
            database.goalDao().deleteContribution(contributionId)
            Outcome.Success(Unit)
        }.getOrElse { Outcome.Failure(AppError.UNKNOWN) }
    }

    override fun observeAllContributions(): Flow<List<GoalContribution>> {
        val database = provider.get() ?: return flowOf(emptyList())
        return database.goalDao().observeAllContributions()
            .map { rows -> rows.map { it.toDomain() } }
            .catch { emit(emptyList()) }
    }

    override fun observeContributions(goalId: String): Flow<List<GoalContribution>> {
        val database = provider.get() ?: return flowOf(emptyList())
        return database.goalDao().observeContributions(goalId)
            .map { rows -> rows.map { it.toDomain() } }
            .catch { emit(emptyList()) }
    }

    companion object {
        const val MAX_NAME_LENGTH = 60
    }
}

@Singleton
class DataTransferRepositoryImpl @Inject constructor(
    private val provider: DatabaseProvider,
) : DataTransferRepository {

    override suspend fun exportTransactionsCsv(): String {
        val database = provider.get() ?: return ""
        val accounts = database.accountDao().getAll()
        val accountName = accounts.associate { it.id to it.name }
        val categories = database.categoryDao().getAll()
        val pathById = categoryPaths(categories)
        val labelsByEntry = database.labelDao().allEntryLabels().groupBy({ it.entryId }, { it.name })

        val rows = mutableListOf<TransactionCsvCodec.Row>()
        database.transferDao().getAllGroups().forEach { group ->
            val sourceCurrency = CurrencyCode.of(group.sourceCurrency)
            val destinationCurrency = CurrencyCode.of(group.destinationCurrency)
            rows += TransactionCsvCodec.Row(
                line = 0,
                id = group.sourceEntryId,
                type = EntryType.TRANSFER,
                date = LocalDate.parse(group.date),
                amount = majorAmount(-group.sourceAmountMinor, sourceCurrency),
                currency = sourceCurrency,
                account = accountName[group.sourceAccountId] ?: group.sourceAccountId,
                description = group.description,
                payee = "",
                category = "",
                labels = emptyList(),
                groupId = group.id,
                externalId = "",
            )
            rows += TransactionCsvCodec.Row(
                line = 0,
                id = group.destinationEntryId,
                type = EntryType.TRANSFER,
                date = LocalDate.parse(group.date),
                amount = majorAmount(group.destinationAmountMinor, destinationCurrency),
                currency = destinationCurrency,
                account = accountName[group.destinationAccountId] ?: group.destinationAccountId,
                description = group.description,
                payee = "",
                category = "",
                labels = emptyList(),
                groupId = group.id,
                externalId = "",
            )
        }

        database.entryDao().getAllWithLines().forEach { row ->
            val entry = row.entry
            val type = runCatching { EntryType.valueOf(entry.type) }.getOrNull() ?: return@forEach
            if (type != EntryType.INCOME && type != EntryType.EXPENSE) return@forEach
            val currency = CurrencyCode.of(entry.currency)
            val account = accountName[entry.accountId] ?: entry.accountId
            val labels = labelsByEntry[entry.id].orEmpty().sorted()
            if (row.lines.isNotEmpty()) {
                row.lines.sortedBy { it.position }.forEach { line ->
                    rows += TransactionCsvCodec.Row(
                        line = 0,
                        id = entry.id,
                        type = type,
                        date = LocalDate.parse(entry.date),
                        amount = majorAmount(line.amountMinor, currency),
                        currency = currency,
                        account = account,
                        description = entry.description,
                        payee = entry.payee.orEmpty(),
                        category = pathById[line.categoryId].orEmpty(),
                        labels = labels,
                        groupId = entry.id,
                        externalId = "",
                    )
                }
            } else {
                rows += TransactionCsvCodec.Row(
                    line = 0,
                    id = entry.id,
                    type = type,
                    date = LocalDate.parse(entry.date),
                    amount = majorAmount(entry.amountMinor, currency),
                    currency = currency,
                    account = account,
                    description = entry.description,
                    payee = entry.payee.orEmpty(),
                    category = pathById[entry.categoryId].orEmpty(),
                    labels = labels,
                    groupId = "",
                    externalId = "",
                )
            }
        }

        rows.sortWith(compareBy({ it.date }, { it.type.name }, { it.account }, { it.groupId }))
        return TransactionCsvCodec.encode(rows)
    }

    override suspend fun exportCategoriesCsv(): String {
        val database = provider.get() ?: return ""
        val categories = database.categoryDao().getAll()
        val pathById = categoryPaths(categories)
        val rows = mutableListOf(listOf("path", "kind", "stable_key", "unnecessary", "icon"))
        categories.sortedWith(compareBy({ it.kind }, { pathById[it.id] ?: it.name })).forEach { category ->
            rows += listOf(
                pathById[category.id] ?: category.name,
                category.kind.lowercase(Locale.ROOT),
                category.stableKey.orEmpty(),
                if (category.unnecessary) "true" else "false",
                category.icon.orEmpty(),
            )
        }
        return Csv.encode(rows)
    }

    override suspend fun exportDataset(dataset: CsvDataset): String {
        val database = provider.get() ?: return ""
        return when (dataset) {
            CsvDataset.TRANSACTIONS -> exportTransactionsCsv()
            CsvDataset.CATEGORIES -> exportCategoriesCsv()
            CsvDataset.ACCOUNTS -> AccountCsvCodec.encode(
                database.accountDao().getAll().map { account ->
                    AccountCsvCodec.Source(
                        id = account.id,
                        name = account.name,
                        type = runCatching { AccountType.valueOf(account.type) }
                            .getOrDefault(AccountType.OTHER),
                        currency = CurrencyCode.of(account.currency),
                        archived = account.archived,
                        role = account.role?.let { runCatching { CapitalRole.valueOf(it) }.getOrNull() },
                        risk = account.risk?.let { runCatching { RiskTier.valueOf(it) }.getOrNull() },
                        referenceCashFlowMinor = account.referenceCashFlowMinor,
                        includeInTotalBalance = account.includeInTotalBalance,
                        includeInAnalytics = account.includeInAnalytics,
                    )
                },
            )

            CsvDataset.BUDGETS -> {
                val paths = categoryPaths(database.categoryDao().getAll())
                BudgetCsvCodec.encode(
                    database.budgetDao().getAll().map { budget ->
                        BudgetCsvCodec.Source(
                            id = budget.id,
                            categoryPath = paths[budget.categoryId] ?: "",
                            amountMinor = budget.amountMinor,
                            currency = CurrencyCode.of(budget.currency),
                            effectiveFrom = budget.effectiveFrom,
                            closedAt = budget.closedAt,
                        )
                    },
                )
            }

            CsvDataset.GOALS -> GoalBundleCsvCodec.encode(
                goals = database.goalDao().getAll().map { goal ->
                    GoalBundleCsvCodec.GoalSource(
                        id = goal.id,
                        name = goal.name,
                        targetMinor = goal.targetMinor,
                        currency = CurrencyCode.of(goal.currency),
                        targetDate = goal.targetDate,
                    )
                },
                contributions = database.goalDao().getAllContributions().map { contribution ->
                    GoalBundleCsvCodec.ContributionSource(
                        id = contribution.id,
                        goalId = contribution.goalId,
                        amountMinor = contribution.amountMinor,
                        currency = CurrencyCode.of(contribution.currency),
                        date = contribution.date,
                        note = contribution.note.orEmpty(),
                    )
                },
            )

            CsvDataset.GOAL_CONTRIBUTIONS -> GoalContributionCsvCodec.encode(
                database.goalDao().getAllContributions().map { contribution ->
                    GoalContributionCsvCodec.Source(
                        id = contribution.id,
                        goalId = contribution.goalId,
                        amountMinor = contribution.amountMinor,
                        currency = CurrencyCode.of(contribution.currency),
                        date = contribution.date,
                        note = contribution.note.orEmpty(),
                    )
                },
            )

            CsvDataset.LABELS -> LabelCsvCodec.encode(
                database.labelDao().getAll().map { label ->
                    LabelCsvCodec.Source(label.id, label.name, label.icon.orEmpty())
                },
            )

            CsvDataset.SETTINGS -> SettingCsvCodec.encode(
                database.settingsDao().getAll().map { it.key to it.value },
            )

            CsvDataset.PREFERENCES -> ""
        }
    }

    override suspend fun importDataset(dataset: CsvDataset, text: String): Outcome<ImportReport> =
        when (dataset) {
            CsvDataset.TRANSACTIONS -> importTransactionsCsv(text)
            CsvDataset.ACCOUNTS -> importAccountsCsv(text)
            CsvDataset.CATEGORIES -> importCategoriesCsv(text)
            CsvDataset.BUDGETS -> importBudgetsCsv(text)
            CsvDataset.GOALS -> importGoalsCsv(text)
            CsvDataset.GOAL_CONTRIBUTIONS -> importGoalContributionsCsv(text)
            CsvDataset.LABELS -> importLabelsCsv(text)
            CsvDataset.SETTINGS -> importSettingsCsv(text)
            CsvDataset.PREFERENCES -> Outcome.Failure(AppError.UNKNOWN)
        }

    private suspend fun importAccountsCsv(text: String): Outcome<ImportReport> {
        val database = provider.get() ?: return Outcome.Failure(AppError.DATABASE_LOCKED)
        val rows = try {
            AccountCsvCodec.decode(text)
        } catch (e: CsvParseException) {
            return Outcome.Failure(AppError.IMPORT_INVALID_ROW)
        }
        if (rows.isEmpty()) return Outcome.Failure(AppError.IMPORT_EMPTY)
        val skipped = mutableListOf<ImportSkip>()
        var imported = 0
        return try {
            database.withTransaction {
                val now = System.currentTimeMillis()
                val existing = database.accountDao().getAll().associateBy { it.id }
                rows.forEach { row ->
                    val current = existing[row.id]
                    // Changing the type or currency of an account that already has
                    // entries would rewrite history, so the row is skipped instead.
                    if (current != null &&
                        (current.type != row.type.name || current.currency != row.currency.value)
                    ) {
                        skipped += ImportSkip(row.line, AppError.IMPORT_INVALID_ROW)
                        return@forEach
                    }
                    database.accountDao().upsert(
                        AccountEntity(
                            id = row.id,
                            name = row.name,
                            type = row.type.name,
                            currency = row.currency.value,
                            archived = row.archived,
                            role = row.role?.name,
                            risk = row.risk?.name,
                            referenceCashFlowMinor = row.referenceCashFlowMinor,
                            includeInTotalBalance = row.includeInTotalBalance,
                            includeInAnalytics = row.includeInAnalytics,
                            createdAt = current?.createdAt ?: now,
                            updatedAt = now,
                        ),
                    )
                    imported += 1
                }
            }
            Outcome.Success(ImportReport(imported, skipped))
        } catch (t: Throwable) {
            Outcome.Failure(AppError.UNKNOWN)
        }
    }

    private suspend fun importCategoriesCsv(text: String): Outcome<ImportReport> {
        val database = provider.get() ?: return Outcome.Failure(AppError.DATABASE_LOCKED)
        val rows = try {
            CategoryCsvCodec.decode(text)
        } catch (e: CsvParseException) {
            return Outcome.Failure(AppError.IMPORT_INVALID_ROW)
        }
        if (rows.isEmpty()) return Outcome.Failure(AppError.IMPORT_EMPTY)
        val skipped = mutableListOf<ImportSkip>()
        var imported = 0
        return try {
            database.withTransaction {
                val now = System.currentTimeMillis()
                val existing = database.categoryDao().getAll()
                val byId = existing.associateBy { it.id }
                val idByPath = categoryPaths(existing)
                    .entries.associate { (id, path) -> path to id }
                    .toMutableMap()
                // Parents must resolve before their children, so shallower paths go first.
                rows.sortedBy { it.path.count { ch -> ch == '/' } }.forEach { row ->
                    val parentId = if (row.parentPath.isEmpty()) {
                        null
                    } else {
                        idByPath[row.parentPath]
                    }
                    if (row.parentPath.isNotEmpty() && parentId == null) {
                        skipped += ImportSkip(row.line, AppError.IMPORT_UNKNOWN_CATEGORY)
                        return@forEach
                    }
                    val kind = if (row.kind == "income") CategoryKind.INCOME else CategoryKind.EXPENSE
                    val current = byId[row.id]
                    if (current != null && current.kind != kind.name) {
                        skipped += ImportSkip(row.line, AppError.CATEGORY_KIND_MISMATCH)
                        return@forEach
                    }
                    database.categoryDao().upsert(
                        CategoryEntity(
                            id = row.id,
                            kind = kind.name,
                            name = row.name,
                            parentId = parentId,
                            stableKey = row.stableKey.takeIf { it.isNotEmpty() },
                            archived = row.archived,
                            unnecessary = row.unnecessary,
                            icon = row.icon.takeIf { it.isNotEmpty() },
                            createdAt = current?.createdAt ?: now,
                            updatedAt = now,
                        ),
                    )
                    idByPath[row.path] = row.id
                    imported += 1
                }
            }
            Outcome.Success(ImportReport(imported, skipped))
        } catch (t: Throwable) {
            Outcome.Failure(AppError.UNKNOWN)
        }
    }

    private suspend fun importBudgetsCsv(text: String): Outcome<ImportReport> {
        val database = provider.get() ?: return Outcome.Failure(AppError.DATABASE_LOCKED)
        val rows = try {
            BudgetCsvCodec.decode(text)
        } catch (e: CsvParseException) {
            return Outcome.Failure(AppError.IMPORT_INVALID_ROW)
        }
        if (rows.isEmpty()) return Outcome.Failure(AppError.IMPORT_EMPTY)
        val skipped = mutableListOf<ImportSkip>()
        var imported = 0
        return try {
            database.withTransaction {
                val now = System.currentTimeMillis()
                val categories = database.categoryDao().getAll()
                val idByPath = categoryPaths(categories).entries.associate { (id, path) -> path to id }
                val existing = database.budgetDao().getAll().associateBy { it.id }
                rows.forEach { row ->
                    val categoryId = idByPath[row.categoryPath]
                    if (categoryId == null) {
                        skipped += ImportSkip(row.line, AppError.IMPORT_UNKNOWN_CATEGORY)
                        return@forEach
                    }
                    val current = existing[row.id]
                    database.budgetDao().upsert(
                        BudgetEntity(
                            id = row.id,
                            categoryId = categoryId,
                            amountMinor = row.amountMinor,
                            currency = row.currency.value,
                            effectiveFrom = row.effectiveFrom.toString(),
                            closedAt = row.closedAt?.toString(),
                            createdAt = current?.createdAt ?: now,
                            updatedAt = now,
                        ),
                    )
                    imported += 1
                }
            }
            Outcome.Success(ImportReport(imported, skipped))
        } catch (t: Throwable) {
            Outcome.Failure(AppError.UNKNOWN)
        }
    }

    private suspend fun importGoalsCsv(text: String): Outcome<ImportReport> {
        val database = provider.get() ?: return Outcome.Failure(AppError.DATABASE_LOCKED)
        if (GoalBundleCsvCodec.isBundle(text)) {
            val rows = try {
                GoalBundleCsvCodec.decode(text)
            } catch (e: CsvParseException) {
                return Outcome.Failure(AppError.IMPORT_INVALID_ROW)
            }
            if (rows.isEmpty()) return Outcome.Failure(AppError.IMPORT_EMPTY)
            val goalRows = rows.filterIsInstance<GoalBundleCsvCodec.Goal>()
            val contributionRows = rows.filterIsInstance<GoalBundleCsvCodec.Contribution>()
            val skipped = mutableListOf<ImportSkip>()
            var imported = 0
            return try {
                database.withTransaction {
                    val now = System.currentTimeMillis()
                    val existingGoals = database.goalDao().getAll().associateBy { it.id }
                    goalRows.forEach { row ->
                        val current = existingGoals[row.id]
                        database.goalDao().upsert(
                            GoalEntity(
                                id = row.id,
                                name = row.name,
                                targetMinor = row.targetMinor,
                                currency = row.currency.value,
                                targetDate = row.targetDate?.toString(),
                                createdAt = current?.createdAt ?: now,
                                updatedAt = now,
                            ),
                        )
                        imported += 1
                    }
                    val goalIds = database.goalDao().getAll().mapTo(mutableSetOf()) { it.id }
                    val existingContributions = database.goalDao()
                        .getAllContributions()
                        .associateBy { it.id }
                    contributionRows.forEach { row ->
                        if (row.goalId !in goalIds) {
                            skipped += ImportSkip(row.line, AppError.GOAL_NOT_FOUND)
                            return@forEach
                        }
                        database.goalDao().upsertContribution(
                            GoalContributionEntity(
                                id = row.id,
                                goalId = row.goalId,
                                amountMinor = row.amountMinor,
                                currency = row.currency.value,
                                date = row.date.toString(),
                                note = row.note.takeIf { it.isNotEmpty() },
                                createdAt = existingContributions[row.id]?.createdAt ?: now,
                            ),
                        )
                        imported += 1
                    }
                }
                Outcome.Success(ImportReport(imported, skipped))
            } catch (t: Throwable) {
                Outcome.Failure(AppError.UNKNOWN)
            }
        }
        val rows = try {
            GoalCsvCodec.decode(text)
        } catch (e: CsvParseException) {
            return Outcome.Failure(AppError.IMPORT_INVALID_ROW)
        }
        if (rows.isEmpty()) return Outcome.Failure(AppError.IMPORT_EMPTY)
        val skipped = mutableListOf<ImportSkip>()
        var imported = 0
        return try {
            database.withTransaction {
                val now = System.currentTimeMillis()
                val existing = database.goalDao().getAll().associateBy { it.id }
                rows.forEach { row ->
                    val current = existing[row.id]
                    database.goalDao().upsert(
                        GoalEntity(
                            id = row.id,
                            name = row.name,
                            targetMinor = row.targetMinor,
                            currency = row.currency.value,
                            targetDate = row.targetDate?.toString(),
                            createdAt = current?.createdAt ?: now,
                            updatedAt = now,
                        ),
                    )
                    imported += 1
                }
            }
            Outcome.Success(ImportReport(imported, skipped))
        } catch (t: Throwable) {
            Outcome.Failure(AppError.UNKNOWN)
        }
    }

    private suspend fun importGoalContributionsCsv(text: String): Outcome<ImportReport> {
        val database = provider.get() ?: return Outcome.Failure(AppError.DATABASE_LOCKED)
        val rows = try {
            GoalContributionCsvCodec.decode(text)
        } catch (e: CsvParseException) {
            return Outcome.Failure(AppError.IMPORT_INVALID_ROW)
        }
        if (rows.isEmpty()) return Outcome.Failure(AppError.IMPORT_EMPTY)
        val skipped = mutableListOf<ImportSkip>()
        var imported = 0
        return try {
            database.withTransaction {
                val now = System.currentTimeMillis()
                val goalIds = database.goalDao().getAll().mapTo(mutableSetOf()) { it.id }
                val existing = database.goalDao().getAllContributions().associateBy { it.id }
                rows.forEach { row ->
                    if (row.goalId !in goalIds) {
                        skipped += ImportSkip(row.line, AppError.GOAL_NOT_FOUND)
                        return@forEach
                    }
                    database.goalDao().upsertContribution(
                        GoalContributionEntity(
                            id = row.id,
                            goalId = row.goalId,
                            amountMinor = row.amountMinor,
                            currency = row.currency.value,
                            date = row.date.toString(),
                            note = row.note.takeIf { it.isNotEmpty() },
                            createdAt = existing[row.id]?.createdAt ?: now,
                        ),
                    )
                    imported += 1
                }
            }
            Outcome.Success(ImportReport(imported, skipped))
        } catch (t: Throwable) {
            Outcome.Failure(AppError.UNKNOWN)
        }
    }

    private suspend fun importLabelsCsv(text: String): Outcome<ImportReport> {
        val database = provider.get() ?: return Outcome.Failure(AppError.DATABASE_LOCKED)
        val rows = try {
            LabelCsvCodec.decode(text)
        } catch (e: CsvParseException) {
            return Outcome.Failure(AppError.IMPORT_INVALID_ROW)
        }
        if (rows.isEmpty()) return Outcome.Failure(AppError.IMPORT_EMPTY)
        val skipped = mutableListOf<ImportSkip>()
        var imported = 0
        return try {
            database.withTransaction {
                val now = System.currentTimeMillis()
                val existing = database.labelDao().getAll().associateBy { it.id }
                rows.forEach { row ->
                    val normalized = row.name.trim().lowercase(Locale.ROOT)
                    if (normalized.isEmpty()) {
                        skipped += ImportSkip(row.line, AppError.NAME_REQUIRED)
                        return@forEach
                    }
                    database.labelDao().upsert(
                        LabelEntity(
                            id = row.id,
                            name = row.name.trim(),
                            nameNormalized = normalized,
                            icon = row.icon.takeIf { it.isNotEmpty() },
                            createdAt = existing[row.id]?.createdAt ?: now,
                        ),
                    )
                    imported += 1
                }
            }
            Outcome.Success(ImportReport(imported, skipped))
        } catch (t: Throwable) {
            Outcome.Failure(AppError.UNKNOWN)
        }
    }

    private suspend fun importSettingsCsv(text: String): Outcome<ImportReport> {
        val database = provider.get() ?: return Outcome.Failure(AppError.DATABASE_LOCKED)
        val rows = try {
            SettingCsvCodec.decode(text)
        } catch (e: CsvParseException) {
            return Outcome.Failure(AppError.IMPORT_INVALID_ROW)
        }
        if (rows.isEmpty()) return Outcome.Failure(AppError.IMPORT_EMPTY)
        return try {
            database.withTransaction {
                rows.forEach { database.settingsDao().put(SettingEntity(it.key, it.value)) }
            }
            Outcome.Success(ImportReport(rows.size, emptyList()))
        } catch (t: Throwable) {
            Outcome.Failure(AppError.UNKNOWN)
        }
    }

    override suspend fun importTransactionsCsv(
        text: String,
        mapping: Map<String, String>,
    ): Outcome<ImportReport> {
        val database = provider.get() ?: return Outcome.Failure(AppError.DATABASE_LOCKED)
        val rows = try {
            TransactionCsvCodec.decode(text, mapping)
        } catch (e: CsvParseException) {
            return Outcome.Failure(AppError.IMPORT_INVALID_ROW)
        }
        if (rows.isEmpty()) return Outcome.Failure(AppError.IMPORT_EMPTY)
        val units = try {
            buildUnits(rows)
        } catch (e: CsvParseException) {
            return Outcome.Failure(AppError.IMPORT_INVALID_ROW)
        }
        if (units.isEmpty()) return Outcome.Failure(AppError.IMPORT_EMPTY)

        val accounts = database.accountDao().getAll()
        val accountByName = accounts.associateBy { it.name.lowercase(Locale.ROOT) }
        val accountsById = accounts.associateBy { it.id }
        val categories = database.categoryDao().getAll()
        val existingEntries = database.entryDao().getAllWithLines()
        val seenIds = existingEntries.mapTo(mutableSetOf()) { it.entry.id }
        val seenKeys = existingContentKeys(database, accountsById, categories, existingEntries).toMutableSet()
        val skipped = mutableListOf<ImportSkip>()
        val accepted = mutableListOf<ImportUnit>()

        units.forEach { unit ->
            val problem = unit.preflight(accountByName)
            if (problem != null) {
                skipped += ImportSkip(unit.line, problem)
                return@forEach
            }
            if (unit.isDuplicate(seenIds, seenKeys)) {
                skipped += ImportSkip(unit.line, AppError.IMPORT_DUPLICATE)
                return@forEach
            }
            accepted += unit
        }
        if (accepted.isEmpty()) return Outcome.Success(ImportReport(0, skipped))

        return try {
            database.withTransaction {
                val index = buildCategoryIndex(categories)
                accepted.forEach { writeUnit(database, it, accountByName, index) }
            }
            Outcome.Success(ImportReport(accepted.size, skipped))
        } catch (t: Throwable) {
            Outcome.Failure(AppError.UNKNOWN)
        }
    }

    private suspend fun existingContentKeys(
        database: TalexDatabase,
        accountsById: Map<String, AccountEntity>,
        categories: List<CategoryEntity>,
        entries: List<EntryWithLines>,
    ): Set<String> {
        val pathById = categoryPaths(categories)
        val keys = mutableSetOf<String>()
        entries.forEach { row ->
            val entry = row.entry
            val type = runCatching { EntryType.valueOf(entry.type) }.getOrNull() ?: return@forEach
            if (type != EntryType.INCOME && type != EntryType.EXPENSE) return@forEach
            val accountName = accountsById[entry.accountId]?.name ?: return@forEach
            val currency = runCatching { CurrencyCode.of(entry.currency) }.getOrNull() ?: return@forEach
            if (row.lines.isNotEmpty()) {
                val lines = row.lines.map { (pathById[it.categoryId] ?: "") to it.amountMinor }
                keys += splitKey(type, LocalDate.parse(entry.date), entry.amountMinor, currency, accountName, entry.description, lines)
            } else {
                keys += entryKey(
                    type,
                    LocalDate.parse(entry.date),
                    entry.amountMinor,
                    currency,
                    accountName,
                    entry.description,
                    pathById[entry.categoryId] ?: "",
                )
            }
        }
        database.transferDao().getAllGroups().forEach { group ->
            val sourceName = accountsById[group.sourceAccountId]?.name ?: return@forEach
            val destName = accountsById[group.destinationAccountId]?.name ?: return@forEach
            val sourceCurrency = runCatching { CurrencyCode.of(group.sourceCurrency) }.getOrNull() ?: return@forEach
            val destCurrency = runCatching { CurrencyCode.of(group.destinationCurrency) }.getOrNull() ?: return@forEach
            keys += transferKey(
                LocalDate.parse(group.date),
                sourceName,
                group.sourceAmountMinor,
                sourceCurrency,
                destName,
                group.destinationAmountMinor,
                destCurrency,
                group.description,
            )
        }
        return keys
    }

    private fun buildUnits(rows: List<TransactionCsvCodec.Row>): List<ImportUnit> {
        val units = mutableListOf<ImportUnit>()
        val transfers = rows.filter { it.type == EntryType.TRANSFER }
        if (transfers.any { it.groupId.isEmpty() }) {
            throw CsvParseException("A transfer needs a group id")
        }
        transfers.groupBy { it.groupId }.forEach { (_, group) -> units += transferUnit(group) }

        val others = rows.filter { it.type != EntryType.TRANSFER }
        others.filter { it.id.isNotEmpty() }
            .groupBy { it.id }
            .forEach { (id, group) ->
                units += if (group.size == 1) simpleUnit(group.first()) else splitUnit(id, group)
            }
        others.filter { it.id.isEmpty() }.forEach { units += simpleUnit(it) }
        return units
    }

    private fun simpleUnit(row: TransactionCsvCodec.Row): SimpleUnit {
        val minor = minorOrThrow(row)
        if (row.type == EntryType.INCOME && minor < 0) throw CsvParseException("Income must be positive")
        if (row.type == EntryType.EXPENSE && minor > 0) throw CsvParseException("Expense must be negative")
        if (row.type == EntryType.TRANSFER) throw CsvParseException("A transfer needs a pair of rows")
        return SimpleUnit(
            line = row.line,
            id = row.id,
            type = row.type,
            date = row.date,
            amountMinor = minor,
            currency = row.currency,
            accountName = row.account,
            description = row.description,
            payee = row.payee,
            categoryPath = row.category,
            labels = row.labels,
            externalId = row.externalId,
        )
    }

    private fun splitUnit(id: String, group: List<TransactionCsvCodec.Row>): SplitUnit {
        val first = group.first()
        group.forEach { row ->
            if (!row.account.equals(first.account, ignoreCase = true) ||
                row.currency != first.currency ||
                row.date != first.date ||
                row.type != first.type ||
                row.description != first.description ||
                row.payee != first.payee
            ) {
                throw CsvParseException("Split rows do not share one entry")
            }
            if (row.category.isBlank()) throw CsvParseException("A split line needs a category")
            val minor = minorOrThrow(row)
            if (minor == 0L) throw CsvParseException("Zero split line")
            if (row.type == EntryType.INCOME && minor < 0) throw CsvParseException("Income must be positive")
            if (row.type == EntryType.EXPENSE && minor > 0) throw CsvParseException("Expense must be negative")
        }
        val lines = group.map { it.category to minorOrThrow(it) }
        if (lines.sumOf { it.second } == 0L) throw CsvParseException("Split total is zero")
        return SplitUnit(
            line = first.line,
            id = id,
            type = first.type,
            date = first.date,
            currency = first.currency,
            accountName = first.account,
            description = first.description,
            payee = first.payee,
            lines = lines,
            labels = first.labels,
            externalId = first.externalId,
        )
    }

    private fun transferUnit(group: List<TransactionCsvCodec.Row>): TransferUnit {
        if (group.size != 2) throw CsvParseException("A transfer needs exactly two rows")
        val negative = group.filter { it.amount.signum() < 0 }
        val positive = group.filter { it.amount.signum() > 0 }
        if (negative.size != 1 || positive.size != 1) {
            throw CsvParseException("A transfer needs one outgoing and one incoming amount")
        }
        val source = negative.first()
        val destination = positive.first()
        if (source.date != destination.date) throw CsvParseException("Transfer dates differ")
        if (source.account.equals(destination.account, ignoreCase = true)) {
            throw CsvParseException("Transfer accounts are the same")
        }
        val sourceMinor = minorOrThrow(source.copy(amount = -source.amount))
        val destinationMinor = minorOrThrow(destination)
        if (source.currency == destination.currency && sourceMinor != destinationMinor) {
            throw CsvParseException("Same-currency transfer amounts differ")
        }
        return TransferUnit(
            line = source.line,
            sourceId = source.id,
            destinationId = destination.id,
            groupId = source.groupId,
            date = source.date,
            sourceAccountName = source.account,
            sourceAmountMinor = sourceMinor,
            sourceCurrency = source.currency,
            destinationAccountName = destination.account,
            destinationAmountMinor = destinationMinor,
            destinationCurrency = destination.currency,
            description = source.description,
            externalId = source.externalId,
        )
    }

    private fun minorOrThrow(row: TransactionCsvCodec.Row): Long =
        runCatching {
            row.amount.movePointRight(row.currency.fractionDigits)
                .setScale(0, RoundingMode.HALF_UP)
                .longValueExact()
        }.getOrElse { throw CsvParseException("Amount out of range") }

    private suspend fun writeUnit(
        database: TalexDatabase,
        unit: ImportUnit,
        accountByName: Map<String, AccountEntity>,
        index: CategoryIndex,
    ) {
        val now = System.currentTimeMillis()
        when (unit) {
            is SimpleUnit -> {
                val account = accountByName[unit.accountName.lowercase(Locale.ROOT)] ?: return
                val kind = unitKind(unit.type)
                val entryId = unit.id.ifEmpty { UuidV7.generate() }
                database.entryDao().insert(
                    EntryEntity(
                        id = entryId,
                        accountId = account.id,
                        type = unit.type.name,
                        amountMinor = unit.amountMinor,
                        currency = unit.currency.value,
                        date = unit.date.toString(),
                        description = unit.description,
                        payee = unit.payee.ifEmpty { null },
                        categoryId = resolveCategoryId(database, unit.categoryPath, kind, index),
                        createdAt = now,
                        updatedAt = now,
                    ),
                )
                linkLabels(database, entryId, unit.labels, now)
            }

            is SplitUnit -> {
                val account = accountByName[unit.accountName.lowercase(Locale.ROOT)] ?: return
                val kind = unitKind(unit.type)
                val entryId = unit.id.ifEmpty { UuidV7.generate() }
                database.entryDao().insert(
                    EntryEntity(
                        id = entryId,
                        accountId = account.id,
                        type = unit.type.name,
                        amountMinor = unit.totalMinor,
                        currency = unit.currency.value,
                        date = unit.date.toString(),
                        description = unit.description,
                        payee = unit.payee.ifEmpty { null },
                        createdAt = now,
                        updatedAt = now,
                    ),
                )
                val inputs = unit.lines.map { (path, minor) ->
                    val categoryId = resolveCategoryId(database, path, kind, index)
                        ?: throw CsvParseException("Missing split category")
                    EntryLineInput(categoryId = categoryId, amount = Money(minor, unit.currency))
                }
                writeLines(database, entryId, inputs)
                linkLabels(database, entryId, unit.labels, now)
            }

            is TransferUnit -> {
                val source = accountByName[unit.sourceAccountName.lowercase(Locale.ROOT)] ?: return
                val destination = accountByName[unit.destinationAccountName.lowercase(Locale.ROOT)] ?: return
                val groupId = unit.groupId
                    .takeIf { it.isNotEmpty() && database.transferDao().getGroup(it) == null }
                    ?: UuidV7.generate()
                val sourceEntryId = unit.sourceId.ifEmpty { UuidV7.generate() }
                val destinationEntryId = unit.destinationId.ifEmpty { UuidV7.generate() }
                val description = unit.description.ifEmpty { TransferRepositoryImpl.DEFAULT_DESCRIPTION }
                database.entryDao().insert(
                    EntryEntity(
                        id = sourceEntryId,
                        accountId = source.id,
                        type = EntryType.TRANSFER.name,
                        amountMinor = -unit.sourceAmountMinor,
                        currency = unit.sourceCurrency.value,
                        date = unit.date.toString(),
                        description = description,
                        transferGroupId = groupId,
                        createdAt = now,
                        updatedAt = now,
                    ),
                )
                database.entryDao().insert(
                    EntryEntity(
                        id = destinationEntryId,
                        accountId = destination.id,
                        type = EntryType.TRANSFER.name,
                        amountMinor = unit.destinationAmountMinor,
                        currency = unit.destinationCurrency.value,
                        date = unit.date.toString(),
                        description = description,
                        transferGroupId = groupId,
                        createdAt = now,
                        updatedAt = now,
                    ),
                )
                database.transferDao().insertGroup(
                    TransferGroupEntity(
                        id = groupId,
                        sourceEntryId = sourceEntryId,
                        destinationEntryId = destinationEntryId,
                        sourceAccountId = source.id,
                        destinationAccountId = destination.id,
                        sourceAmountMinor = unit.sourceAmountMinor,
                        destinationAmountMinor = unit.destinationAmountMinor,
                        sourceCurrency = unit.sourceCurrency.value,
                        destinationCurrency = unit.destinationCurrency.value,
                        rate = transferRate(
                            unit.sourceAmountMinor,
                            unit.sourceCurrency,
                            unit.destinationAmountMinor,
                            unit.destinationCurrency,
                        ).toPlainString(),
                        date = unit.date.toString(),
                        rateDate = unit.date.toString(),
                        rateSource = TransferRepositoryImpl.RATE_SOURCE_MANUAL,
                        description = description,
                        createdAt = now,
                    ),
                )
            }
        }
    }

    private fun unitKind(type: EntryType): CategoryKind =
        if (type == EntryType.INCOME) CategoryKind.INCOME else CategoryKind.EXPENSE

    private fun transferRate(
        sourceMinor: Long,
        sourceCurrency: CurrencyCode,
        destinationMinor: Long,
        destinationCurrency: CurrencyCode,
    ): BigDecimal {
        if (sourceMinor == 0L) return BigDecimal.ONE
        val sourceMajor = BigDecimal(sourceMinor).movePointLeft(sourceCurrency.fractionDigits)
        val destinationMajor = BigDecimal(destinationMinor).movePointLeft(destinationCurrency.fractionDigits)
        return destinationMajor.divide(sourceMajor, 8, RoundingMode.HALF_UP).stripTrailingZeros()
    }

    private suspend fun resolveCategoryId(
        database: TalexDatabase,
        path: String,
        kind: CategoryKind,
        index: CategoryIndex,
    ): String? {
        val segments = path.split('/').map { it.trim() }.filter { it.isNotEmpty() }
        if (segments.isEmpty()) return null
        val parentName = if (segments.size >= 2) segments[segments.size - 2] else null
        val childName = segments.last()
        val parentId = parentName?.let { resolveTopLevel(database, it, kind, index) }
        val key = index.key(parentId, childName, kind)
        index.byParentAndName[key]?.let { return it }
        val id = UuidV7.generate()
        val now = System.currentTimeMillis()
        database.categoryDao().insert(
            CategoryEntity(
                id = id,
                kind = kind.name,
                name = childName,
                parentId = parentId,
                createdAt = now,
                updatedAt = now,
            ),
        )
        index.byParentAndName[key] = id
        return id
    }

    private suspend fun resolveTopLevel(
        database: TalexDatabase,
        name: String,
        kind: CategoryKind,
        index: CategoryIndex,
    ): String {
        val key = index.key(null, name, kind)
        index.byParentAndName[key]?.let { return it }
        val id = UuidV7.generate()
        val now = System.currentTimeMillis()
        database.categoryDao().insert(
            CategoryEntity(
                id = id,
                kind = kind.name,
                name = name,
                parentId = null,
                createdAt = now,
                updatedAt = now,
            ),
        )
        index.byParentAndName[key] = id
        return id
    }

    private sealed interface ImportUnit {
        val line: Int
        fun key(): String
        fun preflight(accounts: Map<String, AccountEntity>): AppError?
        fun isDuplicate(ids: MutableSet<String>, keys: MutableSet<String>): Boolean
    }

    private data class SimpleUnit(
        override val line: Int,
        val id: String,
        val type: EntryType,
        val date: LocalDate,
        val amountMinor: Long,
        val currency: CurrencyCode,
        val accountName: String,
        val description: String,
        val payee: String,
        val categoryPath: String,
        val labels: List<String>,
        val externalId: String,
    ) : ImportUnit {
        override fun key(): String =
            entryKey(type, date, amountMinor, currency, accountName, description, categoryPath)

        override fun preflight(accounts: Map<String, AccountEntity>): AppError? {
            val account = accounts[accountName.lowercase(Locale.ROOT)]
                ?: return AppError.IMPORT_UNKNOWN_ACCOUNT
            if (CurrencyCode.of(account.currency) != currency) return AppError.CURRENCY_MISMATCH
            return null
        }

        override fun isDuplicate(ids: MutableSet<String>, keys: MutableSet<String>): Boolean =
            if (id.isNotEmpty()) !ids.add(id) else !keys.add(key())
    }

    private data class SplitUnit(
        override val line: Int,
        val id: String,
        val type: EntryType,
        val date: LocalDate,
        val currency: CurrencyCode,
        val accountName: String,
        val description: String,
        val payee: String,
        val lines: List<Pair<String, Long>>,
        val labels: List<String>,
        val externalId: String,
    ) : ImportUnit {
        val totalMinor: Long = lines.sumOf { it.second }

        override fun key(): String =
            splitKey(type, date, totalMinor, currency, accountName, description, lines)

        override fun preflight(accounts: Map<String, AccountEntity>): AppError? {
            val account = accounts[accountName.lowercase(Locale.ROOT)]
                ?: return AppError.IMPORT_UNKNOWN_ACCOUNT
            if (CurrencyCode.of(account.currency) != currency) return AppError.CURRENCY_MISMATCH
            return null
        }

        override fun isDuplicate(ids: MutableSet<String>, keys: MutableSet<String>): Boolean =
            if (id.isNotEmpty()) !ids.add(id) else !keys.add(key())
    }

    private data class TransferUnit(
        override val line: Int,
        val sourceId: String,
        val destinationId: String,
        val groupId: String,
        val date: LocalDate,
        val sourceAccountName: String,
        val sourceAmountMinor: Long,
        val sourceCurrency: CurrencyCode,
        val destinationAccountName: String,
        val destinationAmountMinor: Long,
        val destinationCurrency: CurrencyCode,
        val description: String,
        val externalId: String,
    ) : ImportUnit {
        override fun key(): String =
            transferKey(
                date,
                sourceAccountName,
                sourceAmountMinor,
                sourceCurrency,
                destinationAccountName,
                destinationAmountMinor,
                destinationCurrency,
                description,
            )

        override fun preflight(accounts: Map<String, AccountEntity>): AppError? {
            val source = accounts[sourceAccountName.lowercase(Locale.ROOT)]
                ?: return AppError.IMPORT_UNKNOWN_ACCOUNT
            val destination = accounts[destinationAccountName.lowercase(Locale.ROOT)]
                ?: return AppError.IMPORT_UNKNOWN_ACCOUNT
            if (CurrencyCode.of(source.currency) != sourceCurrency) return AppError.CURRENCY_MISMATCH
            if (CurrencyCode.of(destination.currency) != destinationCurrency) return AppError.CURRENCY_MISMATCH
            return null
        }

        override fun isDuplicate(ids: MutableSet<String>, keys: MutableSet<String>): Boolean {
            if (sourceId.isNotEmpty() && destinationId.isNotEmpty()) {
                if (sourceId in ids || destinationId in ids) return true
                ids += sourceId
                ids += destinationId
                return false
            }
            return !keys.add(key())
        }
    }

    private class CategoryIndex {
        val byParentAndName = mutableMapOf<String, String>()

        fun key(parentId: String?, name: String, kind: CategoryKind): String =
            "${parentId.orEmpty()}|${name.lowercase(Locale.ROOT)}|${kind.name}"
    }

    private fun buildCategoryIndex(categories: List<CategoryEntity>): CategoryIndex {
        val index = CategoryIndex()
        categories.forEach { category ->
            val kind = runCatching { CategoryKind.valueOf(category.kind) }.getOrNull() ?: return@forEach
            index.byParentAndName[index.key(category.parentId, category.name, kind)] = category.id
        }
        return index
    }

    private fun categoryPaths(categories: List<CategoryEntity>): Map<String, String> {
        val byId = categories.associateBy { it.id }
        return categories.associate { category ->
            val parent = category.parentId?.let(byId::get)
            category.id to if (parent != null) "${parent.name}/${category.name}" else category.name
        }
    }

    private fun majorAmount(minor: Long, currency: CurrencyCode): BigDecimal =
        BigDecimal(minor).movePointLeft(currency.fractionDigits)
}

private fun entryKey(
    type: EntryType,
    date: LocalDate,
    minor: Long,
    currency: CurrencyCode,
    account: String,
    description: String,
    categoryPath: String,
): String = "E|${type.name}|$date|$minor|${currency.value}|" +
    "${account.lowercase(Locale.ROOT)}|$description|${categoryPath.lowercase(Locale.ROOT)}"

private fun splitKey(
    type: EntryType,
    date: LocalDate,
    totalMinor: Long,
    currency: CurrencyCode,
    account: String,
    description: String,
    lines: List<Pair<String, Long>>,
): String = "P|${type.name}|$date|$totalMinor|${currency.value}|" +
    "${account.lowercase(Locale.ROOT)}|$description|" +
    lines.sortedWith(compareBy({ it.first.lowercase(Locale.ROOT) }, { it.second }))
        .joinToString(";") { "${it.first.lowercase(Locale.ROOT)}=${it.second}" }

private fun transferKey(
    date: LocalDate,
    sourceAccount: String,
    sourceMinor: Long,
    sourceCurrency: CurrencyCode,
    destinationAccount: String,
    destinationMinor: Long,
    destinationCurrency: CurrencyCode,
    description: String,
): String = "T|$date|${sourceAccount.lowercase(Locale.ROOT)}|$sourceMinor|${sourceCurrency.value}|" +
    "${destinationAccount.lowercase(Locale.ROOT)}|$destinationMinor|${destinationCurrency.value}|$description"
