package com.localwallet.legacy.domain.pure.transaction

import com.localwallet.data.model.AccountId
import com.localwallet.data.model.CategoryId
import com.localwallet.data.model.Expense
import com.localwallet.data.model.Income
import com.localwallet.data.model.PositiveValue
import com.localwallet.data.model.TransactionId
import com.localwallet.data.model.TransactionMetadata
import com.localwallet.data.model.primitive.AssetCode
import com.localwallet.data.model.primitive.NotBlankTrimmedString
import com.localwallet.data.model.primitive.PositiveDouble
import io.kotest.matchers.shouldBe
import org.junit.Test
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

/**
 * The opening balance a user types when they add a bank account is stored as an
 * "Adjust balance" income so that it moves the account balance - but it is not
 * money they earned, so it must not swell the Income total on the home card,
 * reports or the account itself. (The SMS balance check writes the same kind of
 * entry under "Balance adjustment".)
 *
 * These pin the income/expense value functions - the ones every income total in
 * the app folds over - so a future change cannot quietly let the opening balance
 * start counting as income again.
 */
class OpeningBalanceNotIncomeTest {

    private val account = AccountId(UUID.randomUUID())

    private fun income(title: String?) = Income(
        id = TransactionId(UUID.randomUUID()),
        title = title?.let { NotBlankTrimmedString.from(it).getOrNull() },
        description = null,
        category = null as CategoryId?,
        time = Instant.now(),
        settled = true,
        metadata = TransactionMetadata(null, null, null, null),
        tags = emptyList(),
        value = PositiveValue(
            amount = PositiveDouble.from(5000.0).getOrNull()!!,
            asset = AssetCode.from("INR").getOrNull()!!,
        ),
        account = account,
    )

    private fun expense(title: String?) = Expense(
        id = TransactionId(UUID.randomUUID()),
        title = title?.let { NotBlankTrimmedString.from(it).getOrNull() },
        description = null,
        category = null as CategoryId?,
        time = Instant.now(),
        settled = true,
        metadata = TransactionMetadata(null, null, null, null),
        tags = emptyList(),
        value = PositiveValue(
            amount = PositiveDouble.from(5000.0).getOrNull()!!,
            asset = AssetCode.from("INR").getOrNull()!!,
        ),
        account = account,
    )

    @Test
    fun `opening-balance 'Adjust balance' income is not counted as income`() {
        AccountValueFunctions.income(income("Adjust balance"), account.value) shouldBe BigDecimal.ZERO
    }

    @Test
    fun `SMS 'Balance adjustment' income is not counted as income`() {
        AccountValueFunctions.income(income("Balance adjustment"), account.value) shouldBe BigDecimal.ZERO
    }

    @Test
    fun `a real income still counts`() {
        AccountValueFunctions.income(income("Salary"), account.value) shouldBe BigDecimal("5000.0")
    }

    @Test
    fun `a balance-adjustment expense is not counted as expense`() {
        AccountValueFunctions.expense(expense("Adjust balance"), account.value) shouldBe BigDecimal.ZERO
    }

    @Test
    fun `a real expense still counts`() {
        AccountValueFunctions.expense(expense("Groceries"), account.value) shouldBe BigDecimal("5000.0")
    }
}
