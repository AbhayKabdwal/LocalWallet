package com.localwallet.data.model

import com.localwallet.data.model.primitive.ColorInt
import com.localwallet.data.model.primitive.NotBlankTrimmedString
import io.kotest.matchers.shouldBe
import org.junit.Test
import java.util.UUID

class CategoryTreeTest {
    private fun category(name: String, parent: Category? = null) = Category(
        id = CategoryId(UUID.randomUUID()),
        name = NotBlankTrimmedString.unsafe(name),
        color = ColorInt(0),
        icon = null,
        orderNum = 0.0,
        parentId = parent?.id,
    )

    private val food = category("Food")
    private val groceries = category("Groceries", food)
    private val travel = category("Travel")
    private val eatingOut = category("Eating out", food)
    private val all = listOf(groceries, travel, eatingOut, food)

    @Test
    fun `subcategories follow their main category`() {
        all.inTreeOrder() shouldBe listOf(travel, food, groceries, eatingOut)
    }

    @Test
    fun `a family is the category and what is below it`() {
        all.familyOf(food.id) shouldBe setOf(food.id, groceries.id, eatingOut.id)
        all.familyOf(groceries.id) shouldBe setOf(groceries.id)
    }

    @Test
    fun `without its main category a subcategory is a main one`() {
        val rest = all - food
        groceries.parentIn(rest) shouldBe null
        rest.inTreeOrder() shouldBe rest
        groceries.fullNameIn(rest) shouldBe "Groceries"
        groceries.fullNameIn(all) shouldBe "Food › Groceries"
    }

    @Test
    fun `nothing gets lost when nested too deep`() {
        val apples = category("Apples", groceries)
        (all + apples).inTreeOrder().toSet() shouldBe (all + apples).toSet()
    }

    @Test
    fun `two levels at most`() {
        all.possibleParentsOf(null) shouldBe listOf(travel, food)
        all.possibleParentsOf(travel) shouldBe listOf(food)
        all.possibleParentsOf(food) shouldBe emptyList()
        all.possibleParentsOf(groceries) shouldBe listOf(travel, food)
    }
}
