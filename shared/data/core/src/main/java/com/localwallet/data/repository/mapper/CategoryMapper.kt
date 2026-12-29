package com.localwallet.data.repository.mapper

import arrow.core.Either
import arrow.core.raise.either
import arrow.core.raise.ensure
import com.localwallet.data.db.entity.CategoryEntity
import com.localwallet.data.model.Category
import com.localwallet.data.model.primitive.ColorInt
import com.localwallet.data.model.primitive.IconAsset
import com.localwallet.data.model.primitive.NotBlankTrimmedString
import javax.inject.Inject

class CategoryMapper @Inject constructor() {
    fun CategoryEntity.toDomain(): Either<String, Category> = either {
        ensure(!isDeleted) { "Category is deleted" }

        Category(
            id = com.localwallet.data.model.CategoryId(id),
            name = NotBlankTrimmedString.from(name).bind(),
            color = ColorInt(color),
            icon = icon?.let(IconAsset::from)?.getOrNull(),
            orderNum = orderNum,
            parentId = parentId?.let { com.localwallet.data.model.CategoryId(it) },
        )
    }

    fun Category.toEntity(): CategoryEntity {
        return CategoryEntity(
            name = name.value,
            color = color.value,
            icon = icon?.id,
            orderNum = orderNum,
            isSynced = true,
            id = id.value,
            parentId = parentId?.value,
        )
    }
}
