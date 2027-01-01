package com.localwallet.smsimport.domain

import arrow.core.left
import arrow.core.right
import com.localwallet.data.model.Account
import com.localwallet.data.model.AccountId
import com.localwallet.data.model.Expense
import com.localwallet.data.model.ExchangeRate
import com.localwallet.data.model.primitive.AssetCode
import com.localwallet.data.model.primitive.ColorInt
import com.localwallet.data.model.primitive.NotBlankTrimmedString
import com.localwallet.data.model.primitive.PositiveDouble
import com.localwallet.data.repository.AccountRepository
import com.localwallet.data.repository.CurrencyRepository
import com.localwallet.data.repository.ExchangeRatesRepository
import com.localwallet.data.repository.TransactionRepository
import com.localwallet.smsimport.data.SmsImportDao
import com.localwallet.smsimport.data.SmsPendingEntity
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield
import org.junit.Test
import java.util.UUID

class DecideAlertTest {
    private val queue = MutableStateFlow(listOf(alert("coffee"), alert("market")))
    private val dao = mockk<SmsImportDao>(relaxed = true) {
        every { pending() } returns queue
        coEvery { removePending(any()) } answers { queue.value = queue.value.filter { it.sourceId != firstArg() } }
    }
    private val account = Account(
        id = AccountId(UUID.randomUUID()),
        name = NotBlankTrimmedString.unsafe("Card"),
        asset = AssetCode.unsafe("USD"),
        color = ColorInt(0),
        icon = null,
        includeInBalance = true,
        orderNum = 0.0,
    )
    private val transactions = mockk<TransactionRepository>(relaxed = true)
    private val commit = CommitSmsTransactionUseCase(
        transactionRepository = transactions,
        accountRepository = mockk<AccountRepository> { coEvery { findById(account.id) } returns account },
        dao = dao,
        categoryRules = mockk(relaxed = true),
    )

    @Test
    fun `tapping twice settles an alert once and leaves the next one alone`() = runTest {
        val decide = DecideAlertUseCase(dao)
        val settled = mutableListOf<String>()

        List(3) {
            launch {
                decide.decide("coffee") {
                    yield()
                    settled += it.sourceId
                    dao.removePending(it.sourceId)
                    Unit.right()
                }
            }
        }.joinAll()

        settled shouldContainExactly listOf("coffee")
        queue.value.map { it.sourceId } shouldContainExactly listOf("market")
    }

    @Test
    fun `an alert that could not be saved can be tried again`() = runTest {
        val decide = DecideAlertUseCase(dao)
        decide.decide("coffee") { "no".left() } shouldBe "no".left()
        decide.decide("coffee") { Unit.right() } shouldBe Unit.right()
    }

    @Test
    fun `an alert in another currency is never saved with its own figure`() = runTest {
        val foreign = alert("taxi", currency = "INR")

        commit.commit(input(foreign)).isLeft() shouldBe true

        coVerify(exactly = 0) { transactions.save(any()) }
        queue.value.size shouldBe 2
    }

    @Test
    fun `the amount entered is in the currency of the account`() = runTest {
        val saved = slot<Expense>()
        coEvery { transactions.save(capture(saved)) } returns Unit

        commit.commit(input(alert("taxi", currency = "INR"), amount = "14,90")).isRight() shouldBe true

        saved.captured.value.amount.value shouldBe 14.9
        saved.captured.value.asset shouldBe account.asset
    }

    @Test
    fun `an amount that isn't a number is refused, not replaced by the alert's`() = runTest {
        commit.commit(input(alert("coffee"), amount = "abc")).isLeft() shouldBe true
    }

    @Test
    fun `amounts are converted through the main currency`() = runTest {
        val convert = AlertCurrencyUseCase(
            rates = mockk<ExchangeRatesRepository> {
                every { findAll() } returns flowOf(listOf(rate("USD", "INR", 80.0), rate("USD", "EUR", 0.5), rate("BGN", "GBP", 9.0)))
            },
            currencies = mockk<CurrencyRepository> { coEvery { getBaseCurrency() } returns AssetCode.unsafe("USD") },
        )
        convert.convert("800".toBigDecimal(), "INR", "USD") shouldBe "10.00".toBigDecimal()
        convert.convert("800".toBigDecimal(), "INR", "EUR") shouldBe "5.00".toBigDecimal()
        convert.convert("10".toBigDecimal(), "USD", "INR") shouldBe "800.00".toBigDecimal()
        convert.convert("10".toBigDecimal(), "GBP", "USD") shouldBe null
        convert.convert("10".toBigDecimal(), "CHF", "CHF") shouldBe "10".toBigDecimal()
    }

    private fun input(pending: SmsPendingEntity, amount: String? = null) = CommitSmsTransactionUseCase.Input(
        pending = pending,
        accountId = account.id.value,
        categoryId = null,
        amountOverride = amount,
    )

    private fun rate(base: String, currency: String, rate: Double) = ExchangeRate(
        baseCurrency = AssetCode.unsafe(base),
        currency = AssetCode.unsafe(currency),
        rate = PositiveDouble.unsafe(rate),
        manualOverride = true,
    )

    private fun alert(id: String, currency: String = "USD") = SmsPendingEntity(
        sourceId = id,
        sender = "HARBOR",
        body = "made up",
        amount = "1249.00",
        direction = IngestMessagesUseCase.DIRECTION_EXPENSE,
        currency = currency,
        accountHint = null,
        merchant = null,
        reference = null,
        confidence = 0.95,
        ruleId = "test",
        receivedAtMillis = 1,
        fingerprint = id,
        possibleDuplicate = false,
    )
}
