package com.localwallet.domain.usecase.owed

import com.localwallet.base.time.TimeProvider
import com.localwallet.data.db.entity.LoanEntity
import com.localwallet.data.model.Account
import com.localwallet.data.model.AccountId
import com.localwallet.data.model.Expense
import com.localwallet.data.model.LoanType
import com.localwallet.data.model.PositiveValue
import com.localwallet.data.model.Transaction
import com.localwallet.data.model.TransactionId
import com.localwallet.data.model.TransactionMetadata
import com.localwallet.data.model.Transfer
import com.localwallet.data.model.primitive.AssetCode
import com.localwallet.data.model.primitive.NotBlankTrimmedString
import com.localwallet.data.model.primitive.PositiveDouble
import com.localwallet.data.repository.AccountRepository
import com.localwallet.data.repository.TransactionRepository
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import java.math.BigDecimal
import java.time.Instant
import java.time.ZoneOffset
import java.util.UUID

class MoneyOwedUseCaseTest {
    private val euro = AssetCode.EUR
    private val bank = AccountId(UUID.randomUUID())
    private val paid = Instant.parse("2026-12-01T10:00:00Z")
    private val now = Instant.parse("2026-12-20T10:00:00Z")

    private val transactions = linkedMapOf<TransactionId, Transaction>()
    private val accounts = linkedMapOf<AccountId, Account>()
    private val transactionRepository = mockk<TransactionRepository>()
    private val accountRepository = mockk<AccountRepository>()
    private val timeProvider = mockk<TimeProvider>()
    private val useCase = MoneyOwedUseCase(accountRepository, transactionRepository, timeProvider)

    @Before
    fun setup() {
        every { timeProvider.utcNow() } returns now
        coEvery { transactionRepository.findAll() } answers { transactions.values.toList() }
        coEvery { transactionRepository.save(any()) } answers {
            firstArg<Transaction>().let { transactions[it.id] = it }
        }
        coEvery { transactionRepository.saveMany(any()) } answers {
            firstArg<List<Transaction>>().forEach { transactions[it.id] = it }
        }
        coEvery { accountRepository.findAll() } answers { accounts.values.toList() }
        coEvery { accountRepository.findById(any()) } answers {
            accounts.values.find { it.id.value.toString() == firstArg<Any>().toString().uuid() }
        }
        coEvery { accountRepository.findMaxOrderNum() } returns 3.0
        coEvery { accountRepository.save(any()) } answers {
            firstArg<Account>().let { accounts[it.id] = it }
        }
    }

    private fun String.uuid() = Regex("[0-9a-f-]{36}").find(this)?.value

    private fun value(amount: Double, asset: AssetCode = euro) = PositiveValue(PositiveDouble.unsafe(amount), asset)

    private fun expense(amount: Double, asset: AssetCode = euro, time: Instant = paid) = Expense(
        id = TransactionId(UUID.randomUUID()),
        title = NotBlankTrimmedString.unsafe("Dinner"),
        description = null,
        category = null,
        time = time,
        settled = true,
        metadata = TransactionMetadata(null, null, null, null),
        tags = emptyList(),
        value = value(amount, asset),
        account = bank,
    ).also { transactions[it.id] = it }

    private suspend fun setAside(expense: Expense, amount: String, received: Boolean = false) =
        useCase.setAside(expense, BigDecimal(amount), "Owed by Sam", "Owed to me", received)

    private fun spent() = transactions.values.filterIsInstance<Expense>().sumOf { it.value.amount.value }

    /** What the transactions did to the balance of the bank account. */
    private fun bankChange() = transactions.values.sumOf { trn ->
        when (trn) {
            is Expense -> -trn.value.amount.value
            is Transfer ->
                (if (trn.toAccount == bank) trn.toValue.amount.value else 0.0) -
                    (if (trn.fromAccount == bank) trn.fromValue.amount.value else 0.0)
            else -> 0.0
        }
    }

    @Test
    fun `half of a shared bill stops being spending`() = runTest {
        setAside(expense(60.0), "30")

        spent() shouldBe 30.0
        bankChange() shouldBe -60.0
        useCase.items().single().remaining.toDouble() shouldBe 30.0
        accounts.values.single().includeInBalance shouldBe false
    }

    @Test
    fun `a full refund keeps the same transaction and puts the money back today`() = runTest {
        val expense = expense(45.5)
        setAside(expense, "45.50", received = true)

        spent() shouldBe 0.0
        bankChange() shouldBe 0.0
        useCase.items().single().settled shouldBe true
        transactions.getValue(expense.id).time shouldBe paid
        transactions.values.single { it.id != expense.id }.time shouldBe now
    }

    @Test
    fun `money comes back in parts, and never more than is owed`() = runTest {
        setAside(expense(60.0), "30")
        useCase.receive(useCase.items().single(), BigDecimal("10.10"), bank)
        useCase.items().single().remaining.compareTo(BigDecimal("19.9")) shouldBe 0

        useCase.receive(useCase.items().single(), BigDecimal("500"), bank)
        useCase.items().single().settled shouldBe true
        bankChange() shouldBe -30.0
    }

    @Test
    fun `what isn't coming back is spending again`() = runTest {
        setAside(expense(60.0), "30")
        useCase.receive(useCase.items().single(), BigDecimal("10"), bank)
        useCase.countAsSpent(useCase.items().single())

        spent() shouldBe 50.0
        bankChange() shouldBe -50.0
        useCase.items().single().settled shouldBe true
    }

    @Test
    fun `writing off all of it leaves nothing owed`() = runTest {
        setAside(expense(60.0), "60")
        useCase.countAsSpent(useCase.items().single())

        spent() shouldBe 60.0
        useCase.items() shouldBe emptyList()
    }

    private val loans = mutableListOf<LoanEntity>()
    private val toLoan = OwedToLoanUseCase(
        moneyOwed = useCase,
        loanDao = mockk { coEvery { findMaxOrderNum() } returns 2.0 },
        loanWriter = mockk { coEvery { save(any()) } answers { loans += firstArg<LoanEntity>() } },
        timeConverter = mockk {
            every { any<Instant>().toLocalDateTime() } answers { firstArg<Instant>().atZone(ZoneOffset.UTC).toLocalDateTime() }
        },
    )

    @Test
    fun `money owed becomes a loan without touching the balance`() = runTest {
        val expense = expense(60.0)
        setAside(expense, "60")
        val id = toLoan.convert(useCase.items().single(), " Sam ")

        val loan = loans.single()
        loan.id shouldBe id
        loan.name shouldBe "Sam"
        loan.note shouldBe "Dinner"
        loan.amount shouldBe 60.0
        loan.type shouldBe LoanType.LEND
        loan.accountId shouldBe bank.value
        val lent = transactions.values.single() as Expense
        lent.id shouldBe expense.id
        lent.metadata.loanId shouldBe id
        lent.title?.value shouldBe "Sam"
        lent.description?.value shouldBe "Dinner\nOwed by Sam"
        bankChange() shouldBe -60.0
        useCase.items() shouldBe emptyList()
    }

    @Test
    fun `only what is still owed becomes a loan`() = runTest {
        setAside(expense(60.0), "30")
        useCase.receive(useCase.items().single(), BigDecimal("10"), bank)
        toLoan.convert(useCase.items().single(), "Sam")

        loans.single().amount shouldBe 20.0
        bankChange() shouldBe -50.0
        useCase.items().single().settled shouldBe true
        // A second go finds nothing left.
        toLoan.convert(useCase.items().single(), "Sam") shouldBe null
        loans.size shouldBe 1
    }

    @Test
    fun `a loan needs a name`() = runTest {
        setAside(expense(60.0), "30")
        toLoan.convert(useCase.items().single(), "  ") shouldBe null
        loans.size shouldBe 0
        useCase.items().single().settled shouldBe false
    }

    @Test
    fun `a transfer entered by hand settles the oldest first`() = runTest {
        setAside(expense(20.0, time = paid), "20")
        setAside(expense(50.0, time = paid.plusSeconds(60)), "50")
        val owed = useCase.items().first().transfer
        val byHand = owed.copy(
            id = TransactionId(UUID.randomUUID()),
            fromAccount = owed.toAccount,
            toAccount = bank,
            fromValue = value(25.0),
            toValue = value(25.0),
        )
        transactions[byHand.id] = byHand

        useCase.items().map { it.remaining.toDouble() } shouldBe listOf(45.0, 0.0)
    }

    @Test
    fun `each currency has an account of its own`() = runTest {
        setAside(expense(60.0), "30")
        setAside(expense(20.0), "10")
        setAside(expense(40.0, AssetCode.USD), "10")

        accounts.values.map { it.name.value } shouldBe listOf("Owed to me", "Owed to me USD")
        useCase.items().size shouldBe 3
    }
}
