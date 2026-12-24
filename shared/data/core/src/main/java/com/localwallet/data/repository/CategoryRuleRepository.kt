package com.localwallet.data.repository

import com.localwallet.base.threading.DispatchersProvider
import com.localwallet.data.db.dao.read.CategoryRuleDao
import com.localwallet.data.db.dao.write.WriteCategoryRuleDao
import com.localwallet.data.db.entity.CategoryRuleEntity
import com.localwallet.data.model.CategoryId
import com.localwallet.data.model.CategoryRule
import com.localwallet.data.model.categoryFor
import kotlinx.coroutines.withContext
import java.util.UUID
import javax.inject.Inject

class CategoryRuleRepository @Inject constructor(
    private val dao: CategoryRuleDao,
    private val writeDao: WriteCategoryRuleDao,
    private val dispatchersProvider: DispatchersProvider,
) {
    suspend fun findAll(): List<CategoryRule> = withContext(dispatchersProvider.io) {
        dao.findAll().map { CategoryRule(id = it.id, text = it.text, category = CategoryId(it.categoryId)) }
    }

    suspend fun categoryFor(title: String): CategoryId? = findAll().categoryFor(title)

    /** Two rules for the same text would contradict each other, so the new one replaces the old. */
    suspend fun save(rule: CategoryRule) = withContext(dispatchersProvider.io) {
        val text = rule.text.trim()
        if (text.isEmpty()) return@withContext
        dao.findAll()
            .filter { it.id != rule.id && it.text.equals(text, ignoreCase = true) }
            .forEach { writeDao.deleteById(it.id) }
        writeDao.saveMany(listOf(CategoryRuleEntity(text = text, categoryId = rule.category.value, id = rule.id)))
    }

    /** Remembers a choice the user made, unless the rules already lead to it. */
    suspend fun learn(title: String, category: CategoryId) {
        if (title.isBlank() || categoryFor(title) == category) return
        save(CategoryRule(id = UUID.randomUUID(), text = title, category = category))
    }

    suspend fun delete(id: UUID) = withContext(dispatchersProvider.io) { writeDao.deleteById(id) }
}
