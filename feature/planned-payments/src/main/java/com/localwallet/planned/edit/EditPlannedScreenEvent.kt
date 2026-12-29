package com.localwallet.planned.edit

import com.localwallet.base.model.TransactionType
import com.localwallet.data.model.Category
import com.localwallet.data.model.IntervalType
import com.localwallet.legacy.datamodel.Account
import com.localwallet.wallet.domain.deprecated.logic.model.CreateAccountData
import com.localwallet.wallet.domain.deprecated.logic.model.CreateCategoryData
import com.localwallet.wallet.ui.theme.modal.RecurringRuleModalData
import com.localwallet.wallet.ui.theme.modal.edit.AccountModalData
import com.localwallet.wallet.ui.theme.modal.edit.CategoryModalData
import java.time.LocalDateTime

sealed interface EditPlannedScreenEvent {
    data class OnRuleChanged(
        val startDate: LocalDateTime,
        val oneTime: Boolean,
        val intervalN: Int?,
        val intervalType: IntervalType?,
        val occurrences: Int?
    ) : EditPlannedScreenEvent

    data class OnAmountChanged(val newAmount: Double) : EditPlannedScreenEvent
    data class OnTitleChanged(val newTitle: String?) : EditPlannedScreenEvent
    data class OnDescriptionChanged(val newDescription: String?) : EditPlannedScreenEvent
    data class OnCategoryChanged(val newCategory: Category?) : EditPlannedScreenEvent
    data class OnAccountChanged(val newAccount: Account) : EditPlannedScreenEvent
    data class OnToAccountChanged(val newAccount: Account) : EditPlannedScreenEvent
    data class OnSetTransactionType(val newTransactionType: TransactionType) :
        EditPlannedScreenEvent

    data class OnSave(val closeScreen: Boolean = true) : EditPlannedScreenEvent
    data object OnDelete : EditPlannedScreenEvent
    data class OnEditCategory(val updatedCategory: Category) : EditPlannedScreenEvent
    data class OnCreateCategory(val data: CreateCategoryData) : EditPlannedScreenEvent
    data class OnCreateAccount(val data: CreateAccountData) : EditPlannedScreenEvent
    data class OnCategoryModalVisible(val visible: Boolean) : EditPlannedScreenEvent
    data class OnDescriptionModalVisible(val visible: Boolean) : EditPlannedScreenEvent
    data class OnDeleteTransactionModalVisible(val visible: Boolean) : EditPlannedScreenEvent
    data class OnAmountModalVisible(val visible: Boolean) : EditPlannedScreenEvent
    data class OnTransactionTypeModalVisible(val visible: Boolean) : EditPlannedScreenEvent
    data class OnCategoryModalDataChanged(val categoryModalData: CategoryModalData?) :
        EditPlannedScreenEvent

    data class OnRecurringRuleModalDataChanged(val recurringRuleModalData: RecurringRuleModalData?) :
        EditPlannedScreenEvent

    data class OnAccountModalDataChanged(val accountModalData: AccountModalData?) :
        EditPlannedScreenEvent
}
