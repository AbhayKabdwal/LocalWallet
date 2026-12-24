package com.localwallet.wallet.domain.pure.transaction

import arrow.core.NonEmptyList
import arrow.core.nonEmptyListOf
import com.localwallet.data.model.Transaction
import com.localwallet.frp.Pure
import com.localwallet.wallet.domain.pure.util.mapIndexedNel
import com.localwallet.wallet.domain.pure.util.mapIndexedNelSuspend
import com.localwallet.wallet.domain.pure.util.nonEmptyListOfZeros
import java.math.BigDecimal

typealias ValueFunction<A> = (Transaction, A) -> BigDecimal
typealias SuspendValueFunction<A> = suspend (Transaction, A) -> BigDecimal

@Pure
fun <Arg> foldTransactions(
    transactions: List<Transaction>,
    valueFunctions: NonEmptyList<ValueFunction<Arg>>,
    arg: Arg
): NonEmptyList<BigDecimal> = sumTransactionsInternal(
    valueFunctionArgument = arg,
    transactions = transactions,
    valueFunctions = valueFunctions
)

@Pure
internal fun <A> sumTransactionsInternal(
    transactions: List<Transaction>,
    valueFunctionArgument: A,
    valueFunctions: NonEmptyList<ValueFunction<A>>,
    sum: NonEmptyList<BigDecimal> = nonEmptyListOfZeros(n = valueFunctions.size)
): NonEmptyList<BigDecimal> {
    var total = sum
    for (transaction in transactions) {
        total = total.mapIndexedNel { index, sumValue ->
            sumValue + valueFunctions[index](transaction, valueFunctionArgument)
        }
    }
    return total
}

@Pure
suspend fun <Arg> foldTransactionsSuspend(
    transactions: List<Transaction>,
    valueFunctions: NonEmptyList<SuspendValueFunction<Arg>>,
    arg: Arg
): NonEmptyList<BigDecimal> = sumTransactionsSuspendInternal(
    transactions = transactions,
    valueFunctions = valueFunctions,
    valueFunctionArgument = arg
)

@Pure
internal suspend fun <A> sumTransactionsSuspendInternal(
    transactions: List<Transaction>,
    valueFunctionArgument: A,
    valueFunctions: NonEmptyList<SuspendValueFunction<A>>,
    sum: NonEmptyList<BigDecimal> = nonEmptyListOfZeros(n = valueFunctions.size)
): NonEmptyList<BigDecimal> {
    var total = sum
    for (transaction in transactions) {
        total = total.mapIndexedNelSuspend { index, sumValue ->
            sumValue + valueFunctions[index](transaction, valueFunctionArgument)
        }
    }
    return total
}

suspend fun <A> sumTrns(
    transactions: List<Transaction>,
    valueFunction: SuspendValueFunction<A>,
    argument: A
): BigDecimal {
    return sumTransactionsSuspendInternal(
        transactions = transactions,
        valueFunctionArgument = argument,
        valueFunctions = nonEmptyListOf(valueFunction)
    ).head
}

@Deprecated("Uses legacy Transaction")
object LegacyFoldTransactions {

    @Pure
    suspend fun <Arg> foldTransactionsSuspend(
        transactions: List<com.localwallet.base.legacy.Transaction>,
        valueFunctions: NonEmptyList<suspend (com.localwallet.base.legacy.Transaction, Arg) -> BigDecimal>,
        arg: Arg
    ): NonEmptyList<BigDecimal> = sumTransactionsSuspendInternal(
        transactions = transactions,
        valueFunctions = valueFunctions,
        valueFunctionArgument = arg
    )

    @Deprecated("Kept only to stay compatible with legacy.Transaction")
    @Pure
    internal suspend fun <A> sumTransactionsSuspendInternal(
        transactions: List<com.localwallet.base.legacy.Transaction>,
        valueFunctionArgument: A,
        valueFunctions: NonEmptyList<suspend (com.localwallet.base.legacy.Transaction, A) -> BigDecimal>,
        sum: NonEmptyList<BigDecimal> = nonEmptyListOfZeros(n = valueFunctions.size)
    ): NonEmptyList<BigDecimal> {
        var total = sum
        for (transaction in transactions) {
            total = total.mapIndexedNelSuspend { index, sumValue ->
                sumValue + valueFunctions[index](transaction, valueFunctionArgument)
            }
        }
        return total
    }

    @Deprecated("Kept only to stay compatible with legacy.Transaction")
    suspend fun <A> sumTrns(
        transactions: List<com.localwallet.base.legacy.Transaction>,
        valueFunction: suspend (com.localwallet.base.legacy.Transaction, A) -> BigDecimal,
        argument: A
    ): BigDecimal {
        return sumTransactionsSuspendInternal(
            transactions = transactions,
            valueFunctionArgument = argument,
            valueFunctions = nonEmptyListOf(valueFunction)
        ).head
    }
}