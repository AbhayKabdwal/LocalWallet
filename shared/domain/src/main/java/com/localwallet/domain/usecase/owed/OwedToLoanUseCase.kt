package com.localwallet.domain.usecase.owed

import com.localwallet.base.time.TimeConverter
import com.localwallet.data.db.dao.read.LoanDao
import com.localwallet.data.db.dao.write.WriteLoanDao
import com.localwallet.data.db.entity.LoanEntity
import com.localwallet.data.model.LoanType
import com.localwallet.data.model.primitive.NotBlankTrimmedString
import java.util.UUID
import javax.inject.Inject

/** Moves what is still owed to the Loans section, as money the user lent. */
class OwedToLoanUseCase @Inject constructor(
    private val moneyOwed: MoneyOwedUseCase,
    private val loanDao: LoanDao,
    private val loanWriter: WriteLoanDao,
    private val timeConverter: TimeConverter,
) {
    /** The id of the new loan, or null if there is nothing left to lend or [name] is blank. */
    suspend fun convert(owed: OwedMoney, name: String): UUID? {
        val loanName = NotBlankTrimmedString.from(name).getOrNull()
        if (loanName == null || owed.settled) return null
        val transfer = owed.transfer
        val loan = LoanEntity(
            name = loanName.value,
            amount = owed.remaining.toDouble(),
            type = LoanType.LEND,
            color = COLOR,
            icon = "people",
            orderNum = (loanDao.findMaxOrderNum() ?: 0.0) + 1,
            accountId = transfer.fromAccount.value,
            note = transfer.title?.value?.takeIf { it != loanName.value },
            dateTime = with(timeConverter) { transfer.time.toLocalDateTime() },
        )
        loanWriter.save(loan)
        moneyOwed.countAsLent(owed, loan.id, loanName)
        return loan.id
    }

    private companion object {
        const val COLOR = 0xFF5B7C99.toInt()
    }
}
