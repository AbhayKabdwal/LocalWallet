package com.localwallet.data.db.migration

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Credit cards, subcategories, budget periods other than a month, planned
 * transfers and instalments. All optional, so existing data keeps its meaning.
 */
class Migration133to134_CardsSubcategoriesPeriods : Migration(133, 134) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `accounts` ADD COLUMN `creditLimit` REAL")
        db.execSQL("ALTER TABLE `accounts` ADD COLUMN `statementDay` INTEGER")
        db.execSQL("ALTER TABLE `accounts` ADD COLUMN `dueDay` INTEGER")
        db.execSQL("ALTER TABLE `categories` ADD COLUMN `parentId` TEXT")
        db.execSQL("ALTER TABLE `budgets` ADD COLUMN `periodDays` INTEGER")
        db.execSQL("ALTER TABLE `budgets` ADD COLUMN `periodStart` INTEGER")
        db.execSQL("ALTER TABLE `planned_payment_rules` ADD COLUMN `toAccountId` TEXT")
        db.execSQL("ALTER TABLE `planned_payment_rules` ADD COLUMN `occurrences` INTEGER")
    }
}
