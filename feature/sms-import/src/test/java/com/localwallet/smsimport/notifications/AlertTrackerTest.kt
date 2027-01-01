package com.localwallet.smsimport.notifications

import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import org.junit.Test

class AlertTrackerTest {
    private val tracker = AlertTracker()

    private fun texts(vararg texts: Pair<String, Long?>, tracker: AlertTracker = this.tracker, at: Long) =
        tracker.read(KEY, texts.map { AlertText(it.first, it.second) }, false, at, at)

    private fun lines(vararg lines: String, at: Long) =
        tracker.read(KEY, lines.map { AlertText(it) }, true, at, at).map { it.text }

    @Test
    fun `a text keeps its id when later texts join the notification`() {
        val first = texts("coffee" to 10L, at = 11)
        val second = texts("coffee" to 10L, "market" to 20L, at = 21)
        val third = texts("market" to 20L, "metro" to 30L, at = 31)

        second[0] shouldBe first[0]
        third[0] shouldBe second[1]
        (first + second + third).map { it.id }.distinct().size shouldBe 3
    }

    @Test
    fun `a text keeps its id after the app restarts`() {
        val before = texts("coffee" to 10L, at = 11)
        texts("coffee" to 10L, tracker = AlertTracker(), at = 50) shouldBe before
    }

    @Test
    fun `two equal payments stay two`() {
        texts("coffee" to 10L, "coffee" to 20L, at = 21).map { it.id }.distinct().size shouldBe 2
    }

    @Test
    fun `a text counts from when it was sent, never from the future`() {
        texts("coffee" to 10L, "market" to 99L, at = 50)
            .map { it.receivedAtMillis } shouldContainExactly listOf(10L, 50L)
    }

    @Test
    fun `stacked lines are only read once`() {
        lines("coffee", at = 1) shouldContainExactly listOf("coffee")
        lines("market", "coffee", at = 2) shouldContainExactly listOf("market")
        lines("market", "coffee", at = 3).shouldBeEmpty()
        lines("coffee", "market", "coffee", at = 4) shouldContainExactly listOf("coffee")
    }

    @Test
    fun `an equal line counts again once the notification was dismissed`() {
        lines("coffee", at = 1)
        tracker.forget(KEY)
        lines("coffee", at = 2) shouldContainExactly listOf("coffee")
    }

    @Test
    fun `a bank app reusing its notification for an equal payment is a new alert`() {
        val first = texts("coffee" to null, at = 1)
        val second = texts("coffee" to null, at = 2)
        (first[0].id == second[0].id) shouldBe false
    }

    @Test
    fun `a text without a time is still read`() {
        texts("coffee" to 0L, at = 5).single().receivedAtMillis shouldBe 5L
    }

    private companion object {
        const val KEY = "0|com.example.messages|0|thread|1"
    }
}
