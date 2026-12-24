package com.localwallet.data.db.dao.read

import androidx.room.Dao
import androidx.room.Query
import com.localwallet.data.db.entity.CategoryRuleEntity

@Dao
interface CategoryRuleDao {
    /** Leaves out rules whose category has been deleted. */
    @Query(
        "SELECT * FROM category_rules WHERE categoryId IN (SELECT id FROM categories) " +
            "ORDER BY text COLLATE NOCASE"
    )
    suspend fun findAll(): List<CategoryRuleEntity>
}
