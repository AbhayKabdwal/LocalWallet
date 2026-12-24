package com.localwallet.data.repository

import com.localwallet.base.TestDispatchersProvider
import com.localwallet.data.db.dao.fake.FakeCategoryRuleDao
import com.localwallet.data.model.CategoryId
import com.localwallet.data.model.CategoryRule
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.util.UUID

class CategoryRuleRepositoryTest {
    private val transport = CategoryId(UUID.randomUUID())
    private val food = CategoryId(UUID.randomUUID())
    private val dao = FakeCategoryRuleDao()
    private val repository = CategoryRuleRepository(dao, dao, TestDispatchersProvider)

    private suspend fun rule(text: String, category: CategoryId) =
        repository.save(CategoryRule(UUID.randomUUID(), text, category))

    @Test
    fun `matches whatever the case, from the start of a word`() = runTest {
        rule("ola", transport)

        repository.categoryFor("OLA cabs") shouldBe transport
        repository.categoryFor("Paid to Ola") shouldBe transport
        repository.categoryFor("Coca-Cola") shouldBe null
    }

    @Test
    fun `the more specific rule wins`() = runTest {
        rule("Uber", transport)
        rule("Uber Eats", food)

        repository.categoryFor("Uber Eats order") shouldBe food
        repository.categoryFor("Uber trip") shouldBe transport
    }

    @Test
    fun `a new rule for the same text replaces the old one`() = runTest {
        rule("Uber", transport)
        rule(" uber ", food)

        repository.findAll().single().category shouldBe food
    }

    @Test
    fun `learns only what the rules don't already say`() = runTest {
        rule("Uber", transport)
        repository.learn("Uber trip", transport)
        repository.findAll().size shouldBe 1

        repository.learn("Uber Eats", food)
        repository.categoryFor("Uber Eats") shouldBe food
        repository.categoryFor("Uber trip") shouldBe transport
    }

    @Test
    fun `blank text is never a rule`() = runTest {
        rule("  ", food)

        repository.findAll() shouldBe emptyList()
    }
}
