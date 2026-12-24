package com.localwallet.data.db.migration

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** Adds the rules that file transactions by their title. */
class Migration132to133_CategoryRules : Migration(132, 133) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `category_rules` (" +
                "`text` TEXT NOT NULL, " +
                "`categoryId` TEXT NOT NULL, " +
                "`id` TEXT NOT NULL, " +
                "PRIMARY KEY(`id`))",
        )
    }
}
