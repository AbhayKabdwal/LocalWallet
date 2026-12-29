package com.localwallet.importdata.csvimport.flow

import androidx.compose.runtime.Composable
import com.localwallet.importdata.csvimport.flow.instructions.IvyWalletSteps
import com.localwallet.importdata.csvimport.flow.instructions.LocalWalletSteps
import com.localwallet.importdata.csvimport.flow.instructions.MonefySteps
import com.localwallet.importdata.csvimport.flow.instructions.MoneyManagerPraseSteps
import com.localwallet.importdata.csvimport.flow.instructions.SpendeeSteps
import com.localwallet.importdata.csvimport.flow.instructions.WalletByBudgetBakersSteps
import com.localwallet.legacy.domain.deprecated.logic.csv.model.ImportType

@Composable
fun ImportType.ImportSteps(
    onUploadClick: () -> Unit
) {
    when (this) {
        ImportType.LOCAL_WALLET -> {
            LocalWalletSteps(
                onUploadClick = onUploadClick
            )
        }

        ImportType.IVY_WALLET -> IvyWalletSteps(
            onUploadClick = onUploadClick
        )

        ImportType.MONEY_MANAGER -> {
            MoneyManagerPraseSteps(
                onUploadClick = onUploadClick
            )
        }

        ImportType.WALLET_BY_BUDGET_BAKERS -> {
            WalletByBudgetBakersSteps(
                onUploadClick = onUploadClick
            )
        }

        ImportType.SPENDEE -> SpendeeSteps(
            onUploadClick = onUploadClick
        )

        ImportType.MONEFY -> MonefySteps(
            onUploadClick = onUploadClick
        )
    }
}
