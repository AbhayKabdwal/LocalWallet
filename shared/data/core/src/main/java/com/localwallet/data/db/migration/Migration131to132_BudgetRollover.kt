package com.localwallet.data.db.migration

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** Lets a budget carry unspent money into the next month. Existing budgets keep starting over. */
class Migration131to132_BudgetRollover : Migration(131, 132) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `budgets` ADD COLUMN `rolloverFrom` INTEGER")
    }
}
