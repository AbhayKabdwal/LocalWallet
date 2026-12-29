package com.localwallet.data.undo

import com.localwallet.base.TestDispatchersProvider
import com.localwallet.base.model.TransactionType
import com.localwallet.data.DataObserver
import com.localwallet.data.db.dao.fake.FakeAccountDao
import com.localwallet.data.db.dao.fake.FakeBudgetDao
import com.localwallet.data.db.dao.fake.FakeCategoryDao
import com.localwallet.data.db.dao.fake.FakeCategoryRuleDao
import com.localwallet.data.db.dao.fake.FakeLoanDao
import com.localwallet.data.db.dao.fake.FakeLoanRecordDao
import com.localwallet.data.db.dao.fake.FakePlannedPaymentDao
import com.localwallet.data.db.dao.fake.FakeSavingsGoalDao
import com.localwallet.data.db.dao.fake.FakeTagAssociationDao
import com.localwallet.data.db.dao.fake.FakeTagDao
import com.localwallet.data.db.dao.fake.FakeTransactionDao
import com.localwallet.data.db.dao.read.ExchangeRatesDao
import com.localwallet.data.db.entity.AccountEntity
import com.localwallet.data.db.entity.CategoryEntity
import com.localwallet.data.db.entity.TransactionEntity
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Test

class UndoDeleteTest {
    private val accounts = FakeAccountDao()
    private val categories = FakeCategoryDao()
    private val transactions = FakeTransactionDao()
    private val planned = FakePlannedPaymentDao()
    private val budgets = FakeBudgetDao()
    private val loans = FakeLoanDao()
    private val records = FakeLoanRecordDao()
    private val goals = FakeSavingsGoalDao()
    private val rules = FakeCategoryRuleDao()
    private val tags = FakeTagDao()
    private val tagLinks = FakeTagAssociationDao()
    private val rates = mockk<ExchangeRatesDao> { every { findAll() } returns flowOf(emptyList()) }

    private val undo = UndoDelete(
        tables = UndoTables(
            accounts, accounts, categories, categories, transactions, transactions, planned, planned,
            budgets, budgets, loans, loans, records, records, goals, goals, rules, rules,
            rates, mockk(), tags, tags, tagLinks, tagLinks,
        ),
        accountRepository = mockk(relaxed = true),
        categoryRepository = mockk(relaxed = true),
        tagRepository = mockk(relaxed = true),
        dataObserver = DataObserver(),
        dispatchers = TestDispatchersProvider,
    )

    private val cash = AccountEntity(name = "Cash", color = 1)
    private fun spent(amount: Double) =
        TransactionEntity(accountId = cash.id, type = TransactionType.EXPENSE, amount = amount)

    @Test
    fun `an account comes back with its transactions`() = runTest {
        val history = listOf(spent(1.0), spent(2.0))
        accounts.save(cash)
        transactions.saveMany(history)

        undo.track {
            history.forEach { transactions.deleteById(it.id) }
            accounts.deleteById(cash.id)
        }
        accounts.findAll() shouldBe emptyList()
        undo.undo(undo.offer.value.shouldNotBeNull())

        accounts.findAll() shouldBe listOf(cash)
        transactions.findAll() shouldContainExactlyInAnyOrder history
        undo.offer.value shouldBe null
        undo.restoredCount.value shouldBe 1
    }

    @Test
    fun `a subcategory gets its main category back`() = runTest {
        val food = CategoryEntity(name = "Food", color = 1)
        val snacks = CategoryEntity(name = "Snacks", color = 1, parentId = food.id)
        categories.saveMany(listOf(food, snacks))

        undo.track {
            categories.save(snacks.copy(parentId = null))
            categories.deleteById(food.id)
        }
        undo.undo(undo.offer.value.shouldNotBeNull())

        categories.findAll() shouldContainExactlyInAnyOrder listOf(food, snacks)
    }

    @Test
    fun `what was added since the delete stays`() = runTest {
        val old = spent(1.0)
        val new = spent(2.0)
        transactions.save(old)

        undo.track { transactions.deleteById(old.id) }
        transactions.save(new)
        undo.undo(undo.offer.value.shouldNotBeNull())

        transactions.findAll() shouldContainExactlyInAnyOrder listOf(old, new)
    }

    @Test
    fun `only the last delete can be undone, and only once`() = runTest {
        val first = spent(1.0)
        val second = spent(2.0)
        transactions.saveMany(listOf(first, second))

        undo.track { transactions.deleteById(first.id) }
        val expired = undo.offer.value.shouldNotBeNull()
        undo.track(kind = UndoDelete.Kind.Skipped) { transactions.deleteById(second.id) }
        val current = undo.offer.value.shouldNotBeNull()

        undo.undo(expired)
        transactions.findAll() shouldBe emptyList()
        undo.undo(current)
        undo.undo(current)
        transactions.findAll() shouldBe listOf(second)
        undo.restoredCount.value shouldBe 1
    }

    @Test
    fun `nothing deleted, nothing offered`() = runTest {
        transactions.save(spent(1.0))
        undo.track { }
        undo.offer.value shouldBe null
    }

    @Test
    fun `is still offered when deleting closed the screen`() = runTest {
        val item = spent(1.0)
        transactions.save(item)

        launch {
            undo.track {
                transactions.deleteById(item.id)
                this@launch.cancel()
            }
        }.join()

        undo.offer.value.shouldNotBeNull()
    }
}
