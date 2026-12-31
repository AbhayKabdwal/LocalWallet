package com.localwallet.domain.features

interface Features {
    val sortCategoriesAscending: BoolFeature
    val compactAccountsMode: BoolFeature
    val compactCategoriesMode: BoolFeature
    val showTitleSuggestions: BoolFeature
    val showCategorySearchBar: BoolFeature
    val hideTotalBalance: BoolFeature
    val standardKeypadLayout: BoolFeature
    val showAccountColorsInTransactions: BoolFeature
    val roomyTransactions: BoolFeature

    val allFeatures: List<BoolFeature>
}
