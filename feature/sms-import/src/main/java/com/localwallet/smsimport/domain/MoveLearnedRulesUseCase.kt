package com.localwallet.smsimport.domain

import com.localwallet.data.model.CategoryId
import com.localwallet.data.repository.CategoryRuleRepository
import com.localwallet.smsimport.data.SmsImportDao
import java.util.UUID
import javax.inject.Inject

/** Turns what older versions learned from bank messages into rules the user can see. */
class MoveLearnedRulesUseCase @Inject constructor(
    private val dao: SmsImportDao,
    private val categoryRules: CategoryRuleRepository,
) {
    suspend fun move() {
        val learned = dao.categoryRules().ifEmpty { return }
        learned.forEach { rule ->
            runCatching { UUID.fromString(rule.categoryId) }.getOrNull()?.let {
                categoryRules.learn(rule.merchantKey, CategoryId(it))
            }
        }
        dao.clearCategoryRules()
    }
}
