package com.localwallet.data.db.dao.write

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.localwallet.data.db.entity.CategoryRuleEntity
import java.util.UUID

@Dao
interface WriteCategoryRuleDao {
    @Upsert
    suspend fun saveMany(value: List<CategoryRuleEntity>)

    @Query("DELETE FROM category_rules WHERE id = :id")
    suspend fun deleteById(id: UUID)

    @Query("DELETE FROM category_rules")
    suspend fun deleteAll()
}
