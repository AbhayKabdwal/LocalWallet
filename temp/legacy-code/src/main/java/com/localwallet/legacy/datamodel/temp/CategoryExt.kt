package com.localwallet.legacy.datamodel.temp

import com.localwallet.data.db.entity.CategoryEntity
import com.localwallet.legacy.datamodel.Category

fun CategoryEntity.toLegacyDomain(): Category = Category(
    name = name,
    color = color,
    icon = icon,
    orderNum = orderNum,
    isSynced = isSynced,
    isDeleted = isDeleted,
    id = id,
    parentId = parentId,
)
