package com.localwallet.data.model

/**
 * Categories are two levels deep: main categories and their subcategories.
 * A subcategory whose main category is gone counts as a main one.
 */
fun Category.parentIn(categories: List<Category>): Category? =
    parentId?.let { parent -> categories.find { it.id == parent && it.id != id } }

/** The category itself and everything below it: what "spent on Food" means. */
fun List<Category>.familyOf(id: CategoryId): Set<CategoryId> =
    filter { it.parentId == id }.mapTo(mutableSetOf(id)) { it.id }

/** Subcategories right after their main category; otherwise the order stays. */
fun List<Category>.inTreeOrder(): List<Category> = inTreeOrder { it }

/** [inTreeOrder] for things that have a category. */
fun <T> List<T>.inTreeOrder(category: (T) -> Category): List<T> {
    val all = map(category)
    val children = filter { category(it).parentIn(all) != null }
        .groupBy { category(it).parentId }
    val ordered = filter { category(it).parentIn(all) == null }
        .flatMap { main -> listOf(main) + children[category(main).id].orEmpty() }
    // Never lose one, even if a damaged backup nests deeper than two levels.
    return ordered + (this - ordered.toSet())
}

/** Those that [category] can be put under. One with subcategories has to stay a main category. */
fun List<Category>.possibleParentsOf(category: Category?): List<Category> = when {
    category != null && any { it.parentId == category.id } -> emptyList()
    else -> filter { it.id != category?.id && it.parentIn(this) == null }
}

/** "Food › Groceries" for a subcategory, its name otherwise. */
fun Category.fullNameIn(categories: List<Category>): String =
    parentIn(categories)?.let { "${it.name.value} › ${name.value}" } ?: name.value
