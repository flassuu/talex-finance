package io.github.flassuu.talex.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface AccountDao {

    // A valuation-based account takes the latest valuation as its balance; every
    // other account is the sum of its non-deleted entries (ADR-0023).
    @Query(
        """
        SELECT a.*, CASE
            WHEN a.type IN ('PROPERTY', 'VEHICLE', 'ASSET') THEN COALESCE(
                (SELECT v.amount_minor FROM valuations v
                 WHERE v.account_id = a.id
                 ORDER BY v.date DESC, v.created_at DESC LIMIT 1), 0)
            ELSE COALESCE(
                (SELECT SUM(e.amount_minor) FROM entries e
                 WHERE e.account_id = a.id AND e.deleted_at IS NULL), 0)
        END AS balance_minor
        FROM accounts a
        ORDER BY a.name COLLATE NOCASE ASC
        """,
    )
    fun observeAllWithBalance(): Flow<List<AccountWithBalance>>

    @Query(
        """
        SELECT a.*, CASE
            WHEN a.type IN ('PROPERTY', 'VEHICLE', 'ASSET') THEN COALESCE(
                (SELECT v.amount_minor FROM valuations v
                 WHERE v.account_id = a.id
                 ORDER BY v.date DESC, v.created_at DESC LIMIT 1), 0)
            ELSE COALESCE(
                (SELECT SUM(e.amount_minor) FROM entries e
                 WHERE e.account_id = a.id AND e.deleted_at IS NULL), 0)
        END AS balance_minor
        FROM accounts a
        WHERE a.id = :id
        LIMIT 1
        """,
    )
    fun observeByIdWithBalance(id: String): Flow<AccountWithBalance?>

    @Query("SELECT * FROM accounts WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): AccountEntity?

    @Query("SELECT * FROM accounts")
    suspend fun getAll(): List<AccountEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: AccountEntity)

    /** Import-only insert-or-update that never deletes the row (no FK cascade). */
    @Upsert
    suspend fun upsert(entity: AccountEntity)

    @Query("UPDATE accounts SET icon = :icon, updated_at = :updatedAt WHERE id = :id")
    suspend fun setIcon(id: String, icon: String?, updatedAt: Long)

    @Query("UPDATE accounts SET name = :name, type = :type, updated_at = :updatedAt WHERE id = :id")
    suspend fun updateNameAndType(id: String, name: String, type: String, updatedAt: Long)

    @Query(
        "UPDATE accounts SET include_in_total_balance = :includeInTotalBalance, " +
            "include_in_analytics = :includeInAnalytics, updated_at = :updatedAt WHERE id = :id",
    )
    suspend fun updateInclusions(
        id: String,
        includeInTotalBalance: Boolean,
        includeInAnalytics: Boolean,
        updatedAt: Long,
    )

    @Query(
        "UPDATE accounts SET role = :role, risk = :risk, " +
            "reference_cash_flow_minor = :referenceCashFlowMinor, updated_at = :updatedAt WHERE id = :id",
    )
    suspend fun updateCapitalProfile(
        id: String,
        role: String?,
        risk: String,
        referenceCashFlowMinor: Long?,
        updatedAt: Long,
    )

    @Query("UPDATE accounts SET archived = :archived, updated_at = :updatedAt WHERE id = :id")
    suspend fun setArchived(id: String, archived: Boolean, updatedAt: Long)

    @Query("SELECT COUNT(*) FROM entries WHERE account_id = :id")
    suspend fun countEntries(id: String): Int

    @Query("DELETE FROM accounts WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface EntryDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: EntryEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(entities: List<EntryEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(entity: EntryEntity): Long

    @Query("SELECT COUNT(*) FROM entries WHERE source_rule_id = :ruleId AND schedule_period = :period")
    suspend fun countForRulePeriod(ruleId: String, period: String): Int

    @Query(
        """
        SELECT * FROM entries
        WHERE account_id = :accountId AND deleted_at IS NULL
        ORDER BY date DESC, id DESC
        """,
    )
    fun observeForAccount(accountId: String): Flow<List<EntryEntity>>

    @Query("SELECT * FROM entries WHERE deleted_at IS NULL ORDER BY date DESC, id DESC")
    fun observeAll(): Flow<List<EntryEntity>>

    @Transaction
    @Query("SELECT * FROM entries WHERE deleted_at IS NULL ORDER BY date DESC, id DESC")
    fun observeAllWithLines(): Flow<List<EntryWithLines>>

    @Transaction
    @Query("SELECT * FROM entries WHERE deleted_at IS NULL ORDER BY date DESC, id DESC")
    suspend fun getAllWithLines(): List<EntryWithLines>

    @Transaction
    @Query(
        """
        SELECT * FROM entries
        WHERE deleted_at IS NULL
          AND (:beforeDate IS NULL OR date < :beforeDate OR (date = :beforeDate AND id < :beforeId))
        ORDER BY date DESC, id DESC
        LIMIT :limit
        """,
    )
    suspend fun getPageWithLinesDesc(
        beforeDate: String?,
        beforeId: String?,
        limit: Int,
    ): List<EntryWithLines>

    @Transaction
    @Query(
        """
        SELECT * FROM entries
        WHERE deleted_at IS NULL
          AND (:afterDate IS NULL OR date > :afterDate OR (date = :afterDate AND id > :afterId))
        ORDER BY date ASC, id ASC
        LIMIT :limit
        """,
    )
    suspend fun getPageWithLinesAsc(
        afterDate: String?,
        afterId: String?,
        limit: Int,
    ): List<EntryWithLines>

    @Query(
        """
        SELECT (SELECT COUNT(*) FROM entries) AS count,
               (SELECT COALESCE(MAX(updated_at), 0) FROM entries) AS updatedAt,
               (SELECT COUNT(*) FROM entry_labels) AS labelLinkCount
        """,
    )
    fun observeVersion(): Flow<EntryVersion>

    @Query("SELECT * FROM entries WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): EntryEntity?

    @Update
    suspend fun update(entity: EntryEntity)

    @Query("UPDATE entries SET deleted_at = :deletedAt, updated_at = :deletedAt WHERE id = :id")
    suspend fun softDelete(id: String, deletedAt: Long)

    @Query("DELETE FROM entries WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM entry_labels WHERE entry_id IN (SELECT id FROM entries WHERE account_id = :accountId)")
    suspend fun deleteLabelsForAccount(accountId: String)

    @Query("DELETE FROM entry_lines WHERE entry_id IN (SELECT id FROM entries WHERE account_id = :accountId)")
    suspend fun deleteLinesForAccount(accountId: String)

    @Query("DELETE FROM entries WHERE account_id = :accountId")
    suspend fun deleteForAccount(accountId: String)

    @Query("SELECT * FROM entries WHERE account_id = :accountId")
    suspend fun allForAccount(accountId: String): List<EntryEntity>

    @Query("SELECT * FROM entry_labels WHERE entry_id IN (SELECT id FROM entries WHERE account_id = :accountId)")
    suspend fun labelsForAccount(accountId: String): List<EntryLabelEntity>

    @Query("SELECT * FROM entry_lines WHERE entry_id IN (SELECT id FROM entries WHERE account_id = :accountId)")
    suspend fun linesForAccount(accountId: String): List<EntryLineEntity>

    /** Clears the tombstone so a soft-deleted entry comes back (undo). */
    @Query("UPDATE entries SET deleted_at = NULL, updated_at = :updatedAt WHERE id = :id")
    suspend fun restore(id: String, updatedAt: Long)

    @Query("SELECT COALESCE(SUM(amount_minor), 0) FROM entries WHERE account_id = :accountId AND deleted_at IS NULL")
    suspend fun sumForAccount(accountId: String): Long
}

@Dao
interface CategoryDao {

    @Query("SELECT * FROM categories ORDER BY name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): CategoryEntity?

    @Query("SELECT * FROM categories")
    suspend fun getAll(): List<CategoryEntity>

    @Query("SELECT * FROM categories WHERE stable_key = :stableKey LIMIT 1")
    suspend fun findByStableKey(stableKey: String): CategoryEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: CategoryEntity)

    @Upsert
    suspend fun upsert(entity: CategoryEntity)

    // Renaming a seeded category clears its stable key so the custom name is shown.
    @Query("UPDATE categories SET name = :name, stable_key = NULL, updated_at = :updatedAt WHERE id = :id")
    suspend fun updateName(id: String, name: String, updatedAt: Long)

    @Query("UPDATE categories SET parent_id = :parentId, updated_at = :updatedAt WHERE id = :id")
    suspend fun setParent(id: String, parentId: String?, updatedAt: Long)

    @Query("UPDATE categories SET archived = :archived, updated_at = :updatedAt WHERE id = :id")
    suspend fun setArchived(id: String, archived: Boolean, updatedAt: Long)

    @Query("UPDATE categories SET unnecessary = :unnecessary, updated_at = :updatedAt WHERE id = :id")
    suspend fun setUnnecessary(id: String, unnecessary: Boolean, updatedAt: Long)

    @Query("UPDATE categories SET icon = :icon, updated_at = :updatedAt WHERE id = :id")
    suspend fun setIcon(id: String, icon: String?, updatedAt: Long)

    @Query("DELETE FROM categories WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT COUNT(*) FROM categories WHERE parent_id = :parentId")
    suspend fun countChildren(parentId: String): Int

    @Query("SELECT COUNT(*) FROM entries WHERE category_id = :categoryId")
    suspend fun countEntries(categoryId: String): Int

    @Query("SELECT COUNT(*) FROM categories")
    suspend fun count(): Int
}

@Dao
interface LabelDao {

    @Query("SELECT * FROM labels ORDER BY name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<LabelEntity>>

    @Query("SELECT * FROM labels")
    suspend fun getAll(): List<LabelEntity>

    @Query("SELECT * FROM labels WHERE name_normalized = :normalized LIMIT 1")
    suspend fun findByNormalizedName(normalized: String): LabelEntity?

    @Query("SELECT * FROM labels WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): LabelEntity?

    @Query("UPDATE labels SET name = :name, name_normalized = :normalized WHERE id = :id")
    suspend fun updateName(id: String, name: String, normalized: String)

    @Query("UPDATE labels SET icon = :icon WHERE id = :id")
    suspend fun setIcon(id: String, icon: String?)

    @Query("DELETE FROM labels WHERE id = :id")
    suspend fun deleteById(id: String)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(entity: LabelEntity)

    @Upsert
    suspend fun upsert(entity: LabelEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertEntryLabel(entity: EntryLabelEntity)

    @Query(
        """
        SELECT t.* FROM labels t
        INNER JOIN entry_labels et ON et.label_id = t.id
        WHERE et.entry_id = :entryId
        ORDER BY t.name COLLATE NOCASE ASC
        """,
    )
    fun observeForEntry(entryId: String): Flow<List<LabelEntity>>

    @Query(
        """
        SELECT t.* FROM labels t
        INNER JOIN entry_labels et ON et.label_id = t.id
        WHERE et.entry_id = :entryId
        ORDER BY t.name COLLATE NOCASE ASC
        """,
    )
    suspend fun getForEntry(entryId: String): List<LabelEntity>

    @Query("DELETE FROM entry_labels WHERE entry_id = :entryId")
    suspend fun deleteLabelsForEntry(entryId: String)

    @Query("SELECT entry_id FROM entry_labels WHERE label_id = :labelId")
    suspend fun entryIdsForLabel(labelId: String): List<String>

    @Query("SELECT * FROM entry_labels WHERE entry_id = :entryId")
    suspend fun linksForEntry(entryId: String): List<EntryLabelEntity>

    @Query(
        """
        SELECT et.entry_id AS entry_id, t.name AS name FROM entry_labels et
        INNER JOIN labels t ON t.id = et.label_id
        """,
    )
    suspend fun allEntryLabels(): List<EntryLabelName>

    @Query(
        """
        SELECT et.entry_id AS entry_id, t.name AS name FROM entry_labels et
        INNER JOIN labels t ON t.id = et.label_id
        WHERE et.entry_id IN (:entryIds)
        """,
    )
    suspend fun entryLabelsFor(entryIds: List<String>): List<EntryLabelName>

    @Query(
        """
        SELECT et.entry_id AS entry_id, t.name AS name FROM entry_labels et
        INNER JOIN labels t ON t.id = et.label_id
        """,
    )
    fun observeAllEntryLabels(): Flow<List<EntryLabelName>>
}

@Dao
interface TransferDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertGroup(entity: TransferGroupEntity)

    @Update
    suspend fun updateGroup(entity: TransferGroupEntity)

    @Query("SELECT * FROM transfer_groups WHERE id = :id LIMIT 1")
    suspend fun getGroup(id: String): TransferGroupEntity?

    @Query("SELECT * FROM transfer_groups ORDER BY date DESC, created_at DESC")
    fun observeGroups(): Flow<List<TransferGroupEntity>>

    @Query("SELECT * FROM transfer_groups")
    suspend fun getAllGroups(): List<TransferGroupEntity>

    @Query(
        "SELECT * FROM transfer_groups WHERE source_account_id = :accountId OR destination_account_id = :accountId",
    )
    suspend fun getGroupsForAccount(accountId: String): List<TransferGroupEntity>

    @Query("DELETE FROM transfer_groups WHERE id = :id")
    suspend fun deleteGroup(id: String)
}

@Dao
interface RateDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: RateEntity)

    @Query(
        "SELECT * FROM rates WHERE base_currency = :base AND quote_currency = :quote AND date = :date LIMIT 1",
    )
    suspend fun find(base: String, quote: String, date: String): RateEntity?

    @Query("SELECT * FROM rates ORDER BY updated_at DESC")
    fun observeAll(): Flow<List<RateEntity>>

    @Query("SELECT * FROM rates")
    suspend fun getAll(): List<RateEntity>

    @Query(
        "SELECT * FROM rates WHERE base_currency = :base AND quote_currency = :quote ORDER BY date DESC LIMIT 1",
    )
    suspend fun latest(base: String, quote: String): RateEntity?

    @Query(
        "SELECT * FROM rates WHERE base_currency = :base AND quote_currency = :quote AND date <= :date ORDER BY date DESC LIMIT 1",
    )
    suspend fun latestOnOrBefore(base: String, quote: String, date: String): RateEntity?

    @Query(
        "DELETE FROM rates WHERE base_currency = :base AND quote_currency = :quote AND date = :date",
    )
    suspend fun delete(base: String, quote: String, date: String)
}

@Dao
interface EntryLineDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(entities: List<EntryLineEntity>)

    @Query("DELETE FROM entry_lines WHERE entry_id = :entryId")
    suspend fun deleteForEntry(entryId: String)

    @Query("SELECT * FROM entry_lines WHERE entry_id = :entryId ORDER BY position ASC")
    suspend fun getForEntry(entryId: String): List<EntryLineEntity>

    @Query("SELECT * FROM entry_lines WHERE entry_id = :entryId ORDER BY position ASC")
    fun observeForEntry(entryId: String): Flow<List<EntryLineEntity>>
}

@Dao
interface RecurringDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: RecurringRuleEntity)

    @Update
    suspend fun update(entity: RecurringRuleEntity)

    @Query("DELETE FROM recurring_rules WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT * FROM recurring_rules WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): RecurringRuleEntity?

    @Query("SELECT * FROM recurring_rules ORDER BY active DESC, next_due_date ASC")
    fun observeAll(): Flow<List<RecurringRuleEntity>>

    @Query("SELECT * FROM recurring_rules")
    suspend fun getAll(): List<RecurringRuleEntity>

    @Query(
        "UPDATE recurring_rules SET active = :active, next_due_date = :nextDueDate, updated_at = :updatedAt WHERE id = :id",
    )
    suspend fun setActive(id: String, active: Boolean, nextDueDate: String, updatedAt: Long)

    @Query("UPDATE recurring_rules SET next_due_date = :nextDueDate, updated_at = :updatedAt WHERE id = :id")
    suspend fun updateNextDueDate(id: String, nextDueDate: String, updatedAt: Long)
}

@Dao
interface SettingsDao {

    @Query("SELECT value FROM settings WHERE key = :key LIMIT 1")
    suspend fun get(key: String): String?

    @Query("SELECT value FROM settings WHERE key = :key LIMIT 1")
    fun observe(key: String): Flow<String?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(entity: SettingEntity)

    @Query("SELECT * FROM settings")
    suspend fun getAll(): List<SettingEntity>
}

@Dao
interface BudgetDao {

    @Query("SELECT * FROM budget_limits ORDER BY category_id, effective_from")
    fun observeAll(): Flow<List<BudgetEntity>>

    @Query("SELECT * FROM budget_limits")
    suspend fun getAll(): List<BudgetEntity>

    @Query("SELECT * FROM budget_limits WHERE category_id = :categoryId AND closed_at IS NULL LIMIT 1")
    suspend fun activeForCategory(categoryId: String): BudgetEntity?

    @Query("SELECT * FROM budget_limits WHERE closed_at IS NULL")
    suspend fun activeAll(): List<BudgetEntity>

    @Query("SELECT * FROM budget_limits WHERE category_id = :categoryId ORDER BY effective_from DESC")
    suspend fun historyForCategory(categoryId: String): List<BudgetEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: BudgetEntity)

    @Upsert
    suspend fun upsert(entity: BudgetEntity)

    @Query(
        "UPDATE budget_limits SET amount_minor = :amountMinor, currency = :currency, updated_at = :updatedAt WHERE id = :id",
    )
    suspend fun updateAmountAndCurrency(id: String, amountMinor: Long, currency: String, updatedAt: Long)

    @Query("UPDATE budget_limits SET closed_at = :closedAt, updated_at = :updatedAt WHERE id = :id")
    suspend fun close(id: String, closedAt: String, updatedAt: Long)
}

@Dao
interface GoalDao {

    @Query(
        """
        SELECT g.*, COALESCE(
            (SELECT SUM(c.amount_minor) FROM goal_contributions c WHERE c.goal_id = g.id), 0
        ) AS current_minor
        FROM goals g
        ORDER BY g.created_at DESC
        """,
    )
    fun observeAllWithTotal(): Flow<List<GoalWithTotal>>

    @Query(
        """
        SELECT g.*, COALESCE(
            (SELECT SUM(c.amount_minor) FROM goal_contributions c WHERE c.goal_id = g.id), 0
        ) AS current_minor
        FROM goals g
        WHERE g.id = :id
        LIMIT 1
        """,
    )
    suspend fun getByIdWithTotal(id: String): GoalWithTotal?

    @Query("SELECT * FROM goals")
    suspend fun getAll(): List<GoalEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: GoalEntity)

    @Upsert
    suspend fun upsert(entity: GoalEntity)

    @Update
    suspend fun update(entity: GoalEntity)

    @Query("DELETE FROM goals WHERE id = :id")
    suspend fun deleteById(id: String)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertContribution(entity: GoalContributionEntity)

    @Upsert
    suspend fun upsertContribution(entity: GoalContributionEntity)

    @Query("DELETE FROM goal_contributions WHERE id = :id")
    suspend fun deleteContribution(id: String)

    @Query("DELETE FROM goal_contributions WHERE goal_id = :goalId")
    suspend fun deleteContributionsFor(goalId: String)

    @Query("SELECT * FROM goal_contributions WHERE goal_id = :goalId ORDER BY date DESC, created_at DESC")
    suspend fun contributionsFor(goalId: String): List<GoalContributionEntity>

    @Query("SELECT * FROM goal_contributions WHERE goal_id = :goalId ORDER BY date DESC, created_at DESC")
    fun observeContributions(goalId: String): Flow<List<GoalContributionEntity>>

    @Query("SELECT * FROM goal_contributions ORDER BY date DESC, created_at DESC")
    fun observeAllContributions(): Flow<List<GoalContributionEntity>>

    @Query("SELECT * FROM goal_contributions")
    suspend fun getAllContributions(): List<GoalContributionEntity>
}

@Dao
interface ValuationDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: ValuationEntity)

    @Update
    suspend fun update(entity: ValuationEntity)

    @Query("DELETE FROM valuations WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM valuations WHERE account_id = :accountId")
    suspend fun deleteForAccount(accountId: String)

    @Query("SELECT * FROM valuations WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ValuationEntity?

    @Query("SELECT * FROM valuations WHERE account_id = :accountId ORDER BY date DESC, created_at DESC")
    suspend fun forAccount(accountId: String): List<ValuationEntity>

    @Query("SELECT * FROM valuations WHERE account_id = :accountId ORDER BY date DESC, created_at DESC LIMIT 1")
    suspend fun latestForAccount(accountId: String): ValuationEntity?

    @Query("SELECT * FROM valuations WHERE account_id = :accountId ORDER BY date DESC, created_at DESC")
    fun observeForAccount(accountId: String): Flow<List<ValuationEntity>>

    @Query("SELECT * FROM valuations ORDER BY date ASC")
    fun observeAll(): Flow<List<ValuationEntity>>
}
