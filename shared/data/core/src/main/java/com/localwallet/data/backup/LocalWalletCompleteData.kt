package com.localwallet.data.backup

import androidx.annotation.Keep
import com.localwallet.data.db.entity.AccountEntity
import com.localwallet.data.db.entity.BudgetEntity
import com.localwallet.data.db.entity.CategoryEntity
import com.localwallet.data.db.entity.CategoryRuleEntity
import com.localwallet.data.db.entity.LoanEntity
import com.localwallet.data.db.entity.LoanRecordEntity
import com.localwallet.data.db.entity.PlannedPaymentRuleEntity
import com.localwallet.data.db.entity.SavingsGoalEntity
import com.localwallet.data.db.entity.SettingsEntity
import com.localwallet.data.db.entity.TagAssociationEntity
import com.localwallet.data.db.entity.TagEntity
import com.localwallet.data.db.entity.TransactionEntity
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Keep
@Serializable
@Suppress("DataClassDefaultValues")
data class LocalWalletCompleteData(
    @SerialName("accounts")
    val accounts: List<AccountEntity> = emptyList(),
    @SerialName("budgets")
    val budgets: List<BudgetEntity> = emptyList(),
    @SerialName("categories")
    val categories: List<CategoryEntity> = emptyList(),
    @SerialName("loanRecords")
    val loanRecords: List<LoanRecordEntity> = emptyList(),
    @SerialName("loans")
    val loans: List<LoanEntity> = emptyList(),
    @SerialName("plannedPaymentRules")
    val plannedPaymentRules: List<PlannedPaymentRuleEntity> = emptyList(),
    @SerialName("settings")
    val settings: List<SettingsEntity> = emptyList(),
    @SerialName("transactions")
    val transactions: List<TransactionEntity> = emptyList(),
    @SerialName("sharedPrefs")
    val sharedPrefs: HashMap<String, String> = HashMap(),
    @SerialName("tags")
    val tags: List<TagEntity> = emptyList(),
    @SerialName("tagAssociations")
    val tagAssociations: List<TagAssociationEntity> = emptyList(),
    @SerialName("savingsGoals")
    val savingsGoals: List<SavingsGoalEntity> = emptyList(),
    @SerialName("categoryRules")
    val categoryRules: List<CategoryRuleEntity> = emptyList(),
    /** What features outside this module save, by [BackupSection.key]. */
    @SerialName("sections")
    val sections: Map<String, JsonElement> = emptyMap(),
)
