package com.localwallet.legacy

import com.localwallet.base.legacy.stringRes
import com.localwallet.data.model.LoanType
import com.localwallet.legacy.datamodel.Loan
import com.localwallet.ui.R

fun Loan.humanReadableType(): String {
    return if (type == LoanType.BORROW) {
        stringRes(R.string.borrowed_uppercase)
    } else {
        stringRes(R.string.lent_uppercase)
    }
}
