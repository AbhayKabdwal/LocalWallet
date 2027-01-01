package com.localwallet.loans.owed

import io.kotest.matchers.shouldBe
import org.junit.Test

class PersonInNoteTest {
    @Test
    fun `the person is found in the note in any language`() {
        personIn("Owed by Sam", "Owed by %1\$s") shouldBe "Sam"
        personIn("With friends\nOwed by Sam Lee", "Owed by %1\$s") shouldBe "Sam Lee"
        personIn("Sam से लेने हैं", "%1\$s से लेने हैं") shouldBe "Sam"
        personIn("Refund", "Owed by %1\$s") shouldBe null
        personIn("Owed by ", "Owed by %1\$s") shouldBe null
        personIn(null, "Owed by %1\$s") shouldBe null
    }
}
