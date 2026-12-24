package com.localwallet.domain.usecase.owed

import com.localwallet.data.model.AccountId
import com.localwallet.data.model.TransactionId
import com.localwallet.data.model.Transfer
import com.localwallet.data.model.primitive.AssetCode
import java.math.BigDecimal
import java.util.UUID

/** Money that was paid out but is coming back, and how much of it already has. */
data class OwedMoney(
    val transfer: Transfer,
    val received: BigDecimal,
) {
    val amount: BigDecimal get() = BigDecimal.valueOf(transfer.toValue.amount.value)
    val asset: AssetCode get() = transfer.toValue.asset
    val remaining: BigDecimal get() = (amount - received).coerceAtLeast(BigDecimal.ZERO)
    val settled: Boolean get() = remaining.signum() == 0
}

/**
 * Money that is coming back is a transfer to an "Owed to me" account, and
 * getting it back is a transfer out of there. Every figure in the app already
 * leaves transfers out of spending and income, and the balance of the account
 * the money left is right on every date in between.
 *
 * The ids say what is what, so it survives backups without a table of its own.
 */
object OwedLedger {
    private const val ACCOUNT = 0x6f7765642d746f6dL

    /** One account per currency, always with the same id. */
    fun accountId(asset: AssetCode): AccountId =
        AccountId(UUID(ACCOUNT, UUID.nameUUIDFromBytes(asset.code.toByteArray()).leastSignificantBits))

    fun isOwedAccount(id: AccountId): Boolean = id.value.mostSignificantBits == ACCOUNT

    fun newRepaymentId(owed: TransactionId): TransactionId =
        TransactionId(UUID(link(owed), UUID.randomUUID().leastSignificantBits))

    private fun link(owed: TransactionId): Long =
        UUID.nameUUIDFromBytes("repays ${owed.value}".toByteArray()).mostSignificantBits

    /** Newest first. Repayments entered by hand, as plain transfers, settle the oldest first. */
    fun items(transfers: List<Transfer>): List<OwedMoney> = transfers
        .filter { it.settled && isOwedAccount(it.fromAccount) != isOwedAccount(it.toAccount) }
        .groupBy { if (isOwedAccount(it.toAccount)) it.toAccount else it.fromAccount }
        .flatMap { (account, all) ->
            val (owed, repaid) = all.partition { it.toAccount == account }
            settle(owed.sortedBy { it.time }, repaid)
        }
        .sortedByDescending { it.transfer.time }

    private fun settle(owed: List<Transfer>, repaid: List<Transfer>): List<OwedMoney> {
        val byLink = repaid.groupBy { it.id.value.mostSignificantBits }
        val links = owed.map { link(it.id) }.toSet()
        var loose = repaid.filter { it.id.value.mostSignificantBits !in links }.total()
        return owed.map { transfer ->
            val linked = OwedMoney(transfer, byLink[link(transfer.id)].orEmpty().total())
            val extra = loose.min(linked.remaining)
            loose -= extra
            linked.copy(received = linked.received + extra)
        }
    }

    private fun List<Transfer>.total(): BigDecimal =
        fold(BigDecimal.ZERO) { sum, it -> sum + BigDecimal.valueOf(it.fromValue.amount.value) }
}
