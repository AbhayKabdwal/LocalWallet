package com.localwallet.accounts

sealed interface AccountsEvent {
    data class OnReorder(val reorderedList: List<com.localwallet.legacy.data.model.AccountData>) :
        AccountsEvent
    data class OnReorderModalVisible(val reorderVisible: Boolean) : AccountsEvent
}
