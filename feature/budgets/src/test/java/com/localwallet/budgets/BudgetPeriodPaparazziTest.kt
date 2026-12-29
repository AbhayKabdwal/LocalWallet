package com.localwallet.budgets

import com.localwallet.legacy.LocalWalletPreview
import com.localwallet.legacy.datamodel.Budget
import com.localwallet.ui.testing.PaparazziScreenshotTest
import org.junit.Test
import java.time.LocalDate

class BudgetPeriodPaparazziTest : PaparazziScreenshotTest() {
    @Test
    fun `a budget of ten days`() = paparazzi.snapshot {
        LocalWalletPreview {
            BudgetModal(
                modal = BudgetModalData(
                    budget = Budget(
                        name = "Food",
                        amount = 100.0,
                        accountIdsSerialized = null,
                        categoryIdsSerialized = null,
                        orderId = 0.0,
                        periodDays = 10,
                        periodStart = LocalDate.of(2026, 1, 5),
                    ),
                    baseCurrency = "USD",
                    categories = emptyList(),
                    accounts = emptyList(),
                    autoFocusKeyboard = false,
                ),
                onCreate = {},
                onEdit = {},
                onDelete = {},
                dismiss = {},
            )
        }
    }
}
