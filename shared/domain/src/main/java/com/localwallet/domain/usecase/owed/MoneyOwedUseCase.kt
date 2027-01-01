package com.localwallet.domain.usecase.owed

import com.localwallet.base.time.TimeProvider
import com.localwallet.data.model.Account
import com.localwallet.data.model.AccountId
import com.localwallet.data.model.Expense
import com.localwallet.data.model.PositiveValue
import com.localwallet.data.model.TransactionId
import com.localwallet.data.model.TransactionMetadata
import com.localwallet.data.model.Transfer
import com.localwallet.data.model.primitive.AssetCode
import com.localwallet.data.model.primitive.ColorInt
import com.localwallet.data.model.primitive.IconAsset
import com.localwallet.data.model.primitive.NotBlankTrimmedString
import com.localwallet.data.model.primitive.PositiveDouble
import com.localwallet.data.repository.AccountRepository
import com.localwallet.data.repository.TransactionRepository
import java.math.BigDecimal
import java.util.UUID
import javax.inject.Inject

/** Refunds, and money someone owes the user. See [OwedLedger] for how they are kept. */
class MoneyOwedUseCase @Inject constructor(
    private val accountRepository: AccountRepository,
    private val transactionRepository: TransactionRepository,
    private val timeProvider: TimeProvider,
) {
    suspend fun items(): List<OwedMoney> = OwedLedger.items(
        transactionRepository.findAll().filterIsInstance<Transfer>()
    )

    /**
     * Takes [amount] out of what [expense] counts as spending. What is left of it
     * stays an expense. [note] says who owes the money, or that it is a refund.
     */
    suspend fun setAside(
        expense: Expense,
        amount: BigDecimal,
        note: String?,
        accountName: String,
        alreadyReceived: Boolean,
    ) {
        val total = BigDecimal.valueOf(expense.value.amount.value)
        val asset = expense.value.asset
        val aside = positive(amount.min(total), asset) ?: return
        val rest = positive(total - amount, asset)
        val transfer = Transfer(
            // With nothing left to be an expense, it is the same transaction, receipt and all.
            id = if (rest == null) expense.id else TransactionId(UUID.randomUUID()),
            title = expense.title,
            description = listOfNotNull(expense.description?.value, note).joinToString("\n")
                .let { NotBlankTrimmedString.from(it).getOrNull() },
            category = expense.category,
            time = expense.time,
            settled = true,
            metadata = if (rest == null) expense.metadata else NoMetadata,
            tags = emptyList(),
            fromAccount = expense.account,
            fromValue = aside,
            toAccount = owedAccount(asset, accountName),
            toValue = aside,
        )
        val remainder = rest?.let { expense.copy(value = it) }
        transactionRepository.saveMany(listOfNotNull(transfer, remainder))
        if (alreadyReceived) {
            receive(OwedMoney(transfer, received = BigDecimal.ZERO), amount, into = expense.account)
        }
    }

    /** [into] has to be an account in the same currency. */
    suspend fun receive(owed: OwedMoney, amount: BigDecimal, into: AccountId) {
        val value = positive(amount.min(owed.remaining), owed.asset) ?: return
        transactionRepository.save(
            owed.transfer.copy(
                id = OwedLedger.newRepaymentId(owed.transfer.id),
                time = timeProvider.utcNow(),
                metadata = NoMetadata,
                fromAccount = owed.transfer.toAccount,
                fromValue = value,
                toAccount = into,
                toValue = value,
            )
        )
    }

    /** The rest isn't coming back, so it was spent after all, on the day it was paid. */
    suspend fun countAsSpent(owed: OwedMoney) = spend(owed) { it }

    /**
     * The rest is the loan [loanId] from now on. Loans are kept as an expense when
     * the money is lent and an income when it comes back.
     */
    internal suspend fun countAsLent(owed: OwedMoney, loanId: UUID, name: NotBlankTrimmedString) = spend(owed) {
        it.copy(
            // A loan and its transaction share their name.
            title = name,
            description = listOfNotNull(it.title?.takeIf { title -> title != name }?.value, it.description?.value)
                .joinToString("\n")
                .let { text -> NotBlankTrimmedString.from(text).getOrNull() },
            metadata = it.metadata.copy(loanId = loanId),
        )
    }

    private suspend fun spend(owed: OwedMoney, change: (Expense) -> Expense) {
        val spent = positive(owed.remaining, owed.asset) ?: return
        val received = positive(owed.received, owed.asset)
        val transfer = owed.transfer
        val expense = Expense(
            id = if (received == null) transfer.id else TransactionId(UUID.randomUUID()),
            title = transfer.title,
            description = transfer.description,
            category = transfer.category,
            time = transfer.time,
            settled = true,
            metadata = if (received == null) transfer.metadata else NoMetadata,
            tags = transfer.tags,
            value = spent,
            account = transfer.fromAccount,
        )
        val settled = received?.let { transfer.copy(fromValue = it, toValue = it) }
        transactionRepository.saveMany(listOfNotNull(change(expense), settled))
    }

    private suspend fun owedAccount(asset: AssetCode, name: String): AccountId {
        val id = OwedLedger.accountId(asset)
        if (accountRepository.findById(id) != null) return id
        // Accounts are matched by name when restoring, so two can't share one.
        val taken = accountRepository.findAll().any { it.name.value == name }
        accountRepository.save(
            Account(
                id = id,
                name = NotBlankTrimmedString.unsafe(if (taken) "$name ${asset.code}" else name),
                asset = asset,
                color = ColorInt(COLOR),
                icon = IconAsset.from("people").getOrNull(),
                // It isn't money to spend until it is back.
                includeInBalance = false,
                orderNum = accountRepository.findMaxOrderNum() + 1,
            )
        )
        return id
    }

    private fun positive(amount: BigDecimal, asset: AssetCode): PositiveValue? =
        PositiveDouble.from(amount.toDouble()).getOrNull()?.let { PositiveValue(it, asset) }

    private companion object {
        val NoMetadata = TransactionMetadata(
            recurringRuleId = null,
            paidForDateTime = null,
            loanRecordId = null,
        )
        const val COLOR = 0xFF5B7C99.toInt()
    }
}
