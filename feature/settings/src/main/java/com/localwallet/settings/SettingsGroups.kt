package com.localwallet.settings

import androidx.compose.runtime.Composable

/** One row of the settings, with the words a search finds it by. */
internal class SettingsItem(
    val title: String,
    val description: String? = null,
    val content: @Composable () -> Unit,
)

internal class SettingsGroup(
    val title: String,
    val dangerous: Boolean = false,
    val items: List<SettingsItem>,
)

/**
 * The groups with the items that match every word of [query]. The name of the
 * group counts too, so "privacy" finds all of its switches.
 */
internal fun List<SettingsGroup>.matching(query: String): List<SettingsGroup> {
    val words = query.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    if (words.isEmpty()) return this
    return mapNotNull { group ->
        val items = group.items.filter { item ->
            val text = listOfNotNull(group.title, item.title, item.description).joinToString(" ")
            words.all { text.contains(it, ignoreCase = true) }
        }
        if (items.isEmpty()) null else SettingsGroup(group.title, group.dangerous, items)
    }
}
