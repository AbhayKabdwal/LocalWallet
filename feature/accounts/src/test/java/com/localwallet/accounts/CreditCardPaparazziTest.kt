package com.localwallet.accounts

import com.localwallet.data.model.CreditCard
import com.localwallet.legacy.LocalWalletPreview
import com.localwallet.legacy.datamodel.Account
import com.localwallet.ui.testing.PaparazziScreenshotTest
import com.localwallet.wallet.ui.theme.modal.edit.AccountModal
import com.localwallet.wallet.ui.theme.modal.edit.AccountModalData
import org.junit.Test

class CreditCardPaparazziTest : PaparazziScreenshotTest() {
    @Test
    fun `in the accounts list`() = paparazzi.snapshot { AccountsTabCreditCardUITest() }

    @Test
    fun `in the account form`() = paparazzi.snapshot {
        LocalWalletPreview {
            AccountModal(
                modal = AccountModalData(
                    account = Account(
                        name = "Travel card",
                        color = 0,
                        card = CreditCard(limit = 2000.0, statementDay = 5, dueDay = 25),
                    ),
                    baseCurrency = "USD",
                    balance = -740.0,
                ),
                onCreateAccount = {},
                onEditAccount = { _, _ -> },
                dismiss = {},
            )
        }
    }
}
