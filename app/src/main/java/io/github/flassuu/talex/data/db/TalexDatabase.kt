package io.github.flassuu.talex.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

/**
 * Schema version 7 renames tags to labels, adds an assignable icon to labels and
 * accounts, and keeps the category icon. See ADR-0021 for the migration policy.
 */
@Database(
    entities = [
        AccountEntity::class,
        EntryEntity::class,
        CategoryEntity::class,
        LabelEntity::class,
        EntryLabelEntity::class,
        SettingEntity::class,
        TransferGroupEntity::class,
        RateEntity::class,
        EntryLineEntity::class,
        RecurringRuleEntity::class,
        ValuationEntity::class,
        BudgetEntity::class,
        GoalEntity::class,
        GoalContributionEntity::class,
    ],
    version = 7,
    exportSchema = true,
)
abstract class TalexDatabase : RoomDatabase() {
    abstract fun accountDao(): AccountDao
    abstract fun entryDao(): EntryDao
    abstract fun categoryDao(): CategoryDao
    abstract fun labelDao(): LabelDao
    abstract fun settingsDao(): SettingsDao
    abstract fun transferDao(): TransferDao
    abstract fun rateDao(): RateDao
    abstract fun entryLineDao(): EntryLineDao
    abstract fun recurringDao(): RecurringDao
    abstract fun valuationDao(): ValuationDao
    abstract fun budgetDao(): BudgetDao
    abstract fun goalDao(): GoalDao
}
