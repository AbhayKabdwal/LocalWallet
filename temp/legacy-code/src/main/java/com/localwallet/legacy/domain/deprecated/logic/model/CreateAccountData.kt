package com.localwallet.wallet.domain.deprecated.logic.model

import com.localwallet.data.model.CreditCard
import androidx.compose.ui.graphics.Color

data class CreateAccountData(
    val name: String,
    val currency: String,
    val color: Color,
    val icon: String?,
    val balance: Double,
    val includeBalance: Boolean = true,
    val card: CreditCard? = null,
)
