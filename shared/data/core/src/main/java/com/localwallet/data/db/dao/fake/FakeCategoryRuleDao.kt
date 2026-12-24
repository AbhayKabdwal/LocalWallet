package com.localwallet.data.db.dao.fake

import com.localwallet.data.db.dao.read.CategoryRuleDao
import com.localwallet.data.db.dao.write.WriteCategoryRuleDao
import com.localwallet.data.db.entity.CategoryRuleEntity
import org.jetbrains.annotations.VisibleForTesting
import java.util.UUID

@VisibleForTesting
class FakeCategoryRuleDao : CategoryRuleDao, WriteCategoryRuleDao {
    private val items = mutableMapOf<UUID, CategoryRuleEntity>()

    override suspend fun findAll() = items.values.sortedBy { it.text.lowercase() }

    override suspend fun saveMany(value: List<CategoryRuleEntity>) =
        items.putAll(value.associateBy { it.id })

    override suspend fun deleteById(id: UUID) {
        items.remove(id)
    }

    override suspend fun deleteAll() = items.clear()
}
