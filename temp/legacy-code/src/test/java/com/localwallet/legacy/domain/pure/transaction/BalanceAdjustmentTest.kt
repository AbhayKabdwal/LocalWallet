package com.localwallet.legacy.domain.pure.transaction

import com.localwallet.wallet.domain.pure.transaction.BalanceAdjustment
import io.kotest.matchers.shouldBe
import org.junit.Test

/**
 * Balance-adjustment detection is title-based (the data carries no other
 * marker), so these cases pin down exactly what counts - the two producer
 * titles, case/whitespace-insensitively - and, just as importantly, what does
 * not, so a real "Adjusted my spending" style transaction keeps counting as
 * spending.
 */
class BalanceAdjustmentTest {

    @Test
    fun `matches the adjust-balance title`() {
        BalanceAdjustment.isBalanceAdjustmentTitle("Adjust balance") shouldBe true
    }

    @Test
    fun `matches the SMS balance-adjustment title`() {
        BalanceAdjustment.isBalanceAdjustmentTitle("Balance adjustment") shouldBe true
    }

    @Test
    fun `ignores case and surrounding whitespace`() {
        BalanceAdjustment.isBalanceAdjustmentTitle("  balance ADJUSTMENT ") shouldBe true
        BalanceAdjustment.isBalanceAdjustmentTitle("ADJUST BALANCE") shouldBe true
    }

    @Test
    fun `does not match null, blank, or ordinary titles`() {
        BalanceAdjustment.isBalanceAdjustmentTitle(null) shouldBe false
        BalanceAdjustment.isBalanceAdjustmentTitle("") shouldBe false
        BalanceAdjustment.isBalanceAdjustmentTitle("Groceries") shouldBe false
        // A title that merely contains the word must not be swept up.
        BalanceAdjustment.isBalanceAdjustmentTitle("Balance adjustment refund") shouldBe false
    }
}
