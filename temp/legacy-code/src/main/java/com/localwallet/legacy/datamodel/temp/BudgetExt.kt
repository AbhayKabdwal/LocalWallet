package com.localwallet.legacy.datamodel.temp

import java.time.LocalDate
import com.localwallet.data.db.entity.BudgetEntity
import com.localwallet.legacy.datamodel.Budget
import java.util.UUID

fun BudgetEntity.toLegacyDomain(): Budget = Budget(
    name = name,
    amount = amount,
    categoryIdsSerialized = categoryIdsSerialized,
    accountIdsSerialized = accountIdsSerialized,
    isSynced = isSynced,
    isDeleted = isDeleted,
    orderId = orderId,
    id = id,
    rolloverFrom = rolloverFrom?.let(LocalDate::ofEpochDay),
    periodDays = periodDays?.takeIf { it > 0 },
    periodStart = periodStart?.let(LocalDate::ofEpochDay),
)

fun serialize(ids: List<UUID>): String {
    return ids.joinToString(separator = ",")
}

fun budgetType(categoriesCount: Int): String {
    return when (categoriesCount) {
        0 -> "Total Budget"
        1 -> "Category Budget"
        else -> "Multi-Category ($categoriesCount) Budget"
    }
}

fun BudgetEntity.parseCategoryIds(): List<UUID> {
    return parseIdsString(categoryIdsSerialized)
}

fun BudgetEntity.parseAccountIds(): List<UUID> {
    return parseIdsString(accountIdsSerialized)
}

private fun parseIdsString(idsString: String?): List<UUID> {
    return try {
        if (idsString == null) return emptyList()

        idsString
            .split(",")
            .map { UUID.fromString(it) }
    } catch (e: Exception) {
        e.printStackTrace()
        emptyList()
    }
}

fun BudgetEntity.validate(): Boolean {
    return name.isNotEmpty() && amount > 0.0
}
