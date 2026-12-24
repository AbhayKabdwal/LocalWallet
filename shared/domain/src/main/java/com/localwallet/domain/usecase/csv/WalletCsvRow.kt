package com.localwallet.domain.usecase.csv

import com.localwallet.base.model.TransactionType
import com.localwallet.data.model.AccountId
import com.localwallet.data.model.CategoryId
import com.localwallet.data.model.TransactionId
import com.localwallet.data.model.primitive.AssetCode
import com.localwallet.data.model.primitive.NonNegativeDouble
import com.localwallet.data.model.primitive.NotBlankTrimmedString
import com.localwallet.data.model.primitive.PositiveDouble
import java.time.Instant

// TODO: Fix Brand Explicit detekt false-positives
@SuppressWarnings("DataClassTypedIDs")
data class WalletCsvRow(
    val date: Instant?,
    val title: NotBlankTrimmedString?,
    val category: CategoryId?,
    val account: AccountId,
    val amount: NonNegativeDouble,
    val currency: AssetCode,
    val type: TransactionType,
    val transferAmount: PositiveDouble?,
    val transferCurrency: AssetCode?,
    val toAccountId: AccountId?,
    val receiveAmount: PositiveDouble?,
    val receiveCurrency: AssetCode?,
    val description: NotBlankTrimmedString?,
    val dueData: Instant?,
    val id: TransactionId
) {
    companion object {
        val Columns = listOf(
            "Date",
            "Title",
            "Category",
            "Account",
            "Amount",
            "Currency",
            "Type",
            "Transfer Amount",
            "Transfer Currency",
            "To Account",
            "Receive Amount",
            "Receive Currency",
            "Description",
            "Due Date",
            "ID",
        )
    }
}