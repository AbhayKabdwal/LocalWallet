package com.localwallet.onboarding

import androidx.compose.runtime.Immutable
import com.localwallet.data.model.Category
import com.localwallet.legacy.data.model.AccountBalance
import com.localwallet.wallet.domain.data.WalletCurrency
import com.localwallet.wallet.domain.deprecated.logic.model.CreateAccountData
import com.localwallet.wallet.domain.deprecated.logic.model.CreateCategoryData
import kotlinx.collections.immutable.ImmutableList

@Immutable
data class OnboardingDetailState(
    val currency: WalletCurrency,
    val accounts: ImmutableList<AccountBalance>,
    val accountSuggestions: ImmutableList<CreateAccountData>,
    val categories: ImmutableList<Category>,
    val categorySuggestions: ImmutableList<CreateCategoryData>
)
