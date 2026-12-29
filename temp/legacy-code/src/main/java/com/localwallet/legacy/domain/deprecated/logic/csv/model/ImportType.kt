package com.localwallet.legacy.domain.deprecated.logic.csv.model

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.localwallet.design.l0_system.Green
import com.localwallet.design.l0_system.Brand
import com.localwallet.design.l0_system.Red
import com.localwallet.design.l0_system.RedLight
import com.localwallet.ui.R

@Immutable
enum class ImportType {
    LOCAL_WALLET,
    IVY_WALLET,
    MONEY_MANAGER,
    WALLET_BY_BUDGET_BAKERS,
    SPENDEE,
    MONEFY;

    fun color(): Color = when (this) {
        LOCAL_WALLET -> Brand
        IVY_WALLET -> Brand
        MONEY_MANAGER -> Red
        WALLET_BY_BUDGET_BAKERS -> Green
        SPENDEE -> RedLight
        MONEFY -> Green
    }

    fun appId(): String = when (this) {
        LOCAL_WALLET -> "io.github.abhaykabdwal.localwallet"
        IVY_WALLET -> "com.ivy.wallet"
        MONEY_MANAGER -> "com.realbyteapps.moneymanagerfree"
        WALLET_BY_BUDGET_BAKERS -> "com.droid4you.application.wallet"
        SPENDEE -> "com.cleevio.spendee"
        MONEFY -> "com.monefy.app.lite"
    }

    @DrawableRes
    fun logo(): Int = when (this) {
        LOCAL_WALLET -> R.drawable.localwallet_logo
        IVY_WALLET -> R.drawable.ic_vue_money_wallet_money
        MONEY_MANAGER -> R.drawable.moneymanager_logo
        WALLET_BY_BUDGET_BAKERS -> R.drawable.wallet_by_budgetbakers_logo
        SPENDEE -> R.drawable.spendee_logo
        MONEFY -> R.drawable.monefy_logo
    }

    fun listName(): String = when (this) {
        LOCAL_WALLET -> "LocalWallet"
        IVY_WALLET -> "Ivy Wallet"
        MONEY_MANAGER -> "Money Manager"
        WALLET_BY_BUDGET_BAKERS -> "Wallet by BudgetBakers"
        SPENDEE -> "Spendee"
        MONEFY -> "Monefy"
    }

    fun appName(): String = when (this) {
        LOCAL_WALLET -> "LocalWallet"
        else -> listName()
    }
}
