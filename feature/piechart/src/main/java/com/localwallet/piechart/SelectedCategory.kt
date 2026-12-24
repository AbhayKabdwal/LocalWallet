package com.localwallet.piechart

import androidx.compose.runtime.Immutable
import com.localwallet.data.model.Category

@Immutable
data class SelectedCategory(
    val category: Category // null - Unspecified
)
