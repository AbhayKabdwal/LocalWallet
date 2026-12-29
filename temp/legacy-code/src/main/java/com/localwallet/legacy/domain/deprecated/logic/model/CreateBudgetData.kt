package com.localwallet.wallet.domain.deprecated.logic.model

import java.time.LocalDate

data class CreateBudgetData(
    val name: String,
    val amount: Double,
    val categoryIdsSerialized: String,
    val accountIdsSerialized: String,
    val rolloverFrom: LocalDate? = null,
    val periodDays: Int? = null,
    val periodStart: LocalDate? = null,
)
