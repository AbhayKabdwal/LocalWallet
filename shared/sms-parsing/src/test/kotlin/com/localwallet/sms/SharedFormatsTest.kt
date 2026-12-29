package com.localwallet.sms

import io.kotest.assertions.withClue
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldNotContain
import io.kotest.matchers.types.shouldBeInstanceOf
import org.junit.Test
import java.math.BigDecimal

class SharedFormatsTest {
    private val template = SmsTemplate(
        id = "secret-id",
        label = "My bank",
        senderFragment = "MYBANK",
        template = "Dear Asha Rao, Rs.{amount} paid from {last4} to shop@okbank. Call 18001234 now",
        direction = "expense",
        currency = "INR",
    )

    @Test
    fun `every bank in the file reads its own example`() {
        val file = CommunityFormats::class.java.classLoader!!
            .getResourceAsStream("bank-formats.json")!!.reader().readText()
        // Catches entries that were dropped for being unusable.
        SharedFormats.read(file) shouldHaveSize Regex("\"format\"").findAll(file).count()

        val parser = TransactionSmsParser(SmsRuleSet(version = 0, rules = CommunityFormats.rules))
        CommunityFormats.formats.forEach { format ->
            withClue(format.name) {
                val result = parser.parse(
                    RawMessage(
                        sourceId = "1",
                        sender = format.sender.shouldNotBeNull(),
                        body = format.example.shouldNotBeNull(),
                        receivedAtMillis = 0L,
                    ),
                )
                result.shouldBeInstanceOf<ParseResult.Matched>()
                result.transaction.amount shouldBe BigDecimal(format.amount.shouldNotBeNull())
                result.transaction.direction.name.lowercase() shouldBe format.direction
            }
        }
    }

    @Test
    fun `personal details are taken out and markers kept`() {
        SharedFormats.withoutPersonalDetails(template.template) shouldBe
            "Dear {any}, Rs.{amount} paid from {last4} to {any}. Call 00000000 now"
    }

    @Test
    fun `a cleaned format still reads the original message`() {
        val cleaned = template.copy(template = SharedFormats.withoutPersonalDetails(template.template))
        val rule = SmsTemplateCompiler.compile(cleaned)
        rule.shouldBeInstanceOf<TemplateCompileResult.Ok>()

        Regex(rule.rule.bodyPattern, RegexOption.IGNORE_CASE)
            .find("Dear Asha Rao, Rs.20.00 paid from XX1234 to shop@okbank. Call 18001234 now")
            ?.groups?.get("amount")?.value shouldBe "20.00"
    }

    @Test
    fun `a shared format arrives as it was sent, even inside a chat message`() {
        val text = SharedFormats.write(template)
        text shouldNotContain "secret-id"

        val received = SharedFormats.read("Try this one:\n$text\nWorks for me").single()

        received.toTemplate(id = "secret-id") shouldBe template
    }

    @Test
    fun `junk and unusable formats are left out`() {
        fun file(format: String, direction: String = "expense") =
            """{"localwalletFormats":1,"formats":[{"name":"a","direction":"$direction","format":"$format"}]}"""

        SharedFormats.read("hello").shouldBeEmpty()
        SharedFormats.read("} {").shouldBeEmpty()
        SharedFormats.read("{}").shouldBeEmpty()
        SharedFormats.read(file("no amount in this one")).shouldBeEmpty()
        SharedFormats.read(file("{amount}")).shouldBeEmpty()
        SharedFormats.read(file("You have paid {amount} today", direction = "sideways")).shouldBeEmpty()
        SharedFormats.read(file("You have paid {amount} " + "{any} a ".repeat(12))).shouldBeEmpty()
        SharedFormats.read(file("You have paid {amount} today")) shouldHaveSize 1
    }
}
