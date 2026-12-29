package com.localwallet.wallet.domain.deprecated.logic.model

import com.localwallet.data.model.CategoryId
import androidx.compose.ui.graphics.Color

data class CreateCategoryData(
    val name: String,
    val color: Color,
    val icon: String?,
    val parentId: CategoryId? = null,
)
