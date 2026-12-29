package com.localwallet.planned.edit

import com.localwallet.data.model.IntervalType
import com.localwallet.legacy.LocalWalletPreview
import com.localwallet.ui.testing.PaparazziScreenshotTest
import com.localwallet.wallet.ui.theme.modal.RecurringRuleModal
import com.localwallet.wallet.ui.theme.modal.RecurringRuleModalData
import org.junit.Test
import java.time.LocalDateTime

class InstalmentsPaparazziTest : PaparazziScreenshotTest() {
    @Test
    fun `twelve monthly payments`() = paparazzi.snapshot {
        LocalWalletPreview {
            RecurringRuleModal(
                modal = RecurringRuleModalData(
                    initialStartDate = LocalDateTime.of(2026, 1, 5, 12, 0),
                    initialIntervalN = 1,
                    initialIntervalType = IntervalType.MONTH,
                    initialOccurrences = 12,
                ),
                dismiss = {},
                onRuleChanged = { _, _, _, _, _ -> },
            )
        }
    }
}
