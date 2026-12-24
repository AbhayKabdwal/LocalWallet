package com.localwallet.home.tips

import io.kotest.matchers.shouldBe
import org.junit.Test

class TipTest {
    private fun next(
        transactions: Long,
        closed: Set<Tip> = emptySet(),
        readsMessages: Boolean = false,
        hasBackup: Boolean = false,
        sdk: Int = 34,
        off: Boolean = false,
        closedOneToday: Boolean = false,
    ) = Tip.next(
        facts = TipFacts(
            transactions = transactions,
            plannedPayments = 0,
            readsMessages = readsMessages,
            hasBackup = hasBackup,
            sdk = sdk,
        ),
        closed = closed::contains,
        off = off,
        closedOneToday = closedOneToday,
    )

    @Test
    fun `an empty wallet asks for a starting balance, even with tips off`() {
        next(transactions = 0) shouldBe Tip.StartingBalance
        next(transactions = 0, off = true, closedOneToday = true) shouldBe Tip.StartingBalance
    }

    @Test
    fun `offers one at a time, in order, as they are closed`() {
        val shown = generateSequence(next(100)) { null }.toMutableList()
        while (true) shown += next(100, closed = shown.toSet()) ?: break

        shown shouldBe Tip.entries - Tip.StartingBalance
    }

    @Test
    fun `waits until tomorrow after one is closed`() {
        next(100, closed = setOf(Tip.Messages), closedOneToday = true) shouldBe null
    }

    @Test
    fun `nothing once tips are off`() {
        next(100, off = true) shouldBe null
    }

    @Test
    fun `doesn't suggest what is already done or not possible`() {
        val closed = setOf(Tip.PlannedPayment)

        next(3, closed, readsMessages = true, sdk = 32) shouldBe null
        next(10, closed + Tip.QuickTile, readsMessages = true, hasBackup = true) shouldBe
            Tip.SpendingWidget
    }

    @Test
    fun `ids are unique`() {
        Tip.entries.map { it.id }.toSet().size shouldBe Tip.entries.size
    }
}
