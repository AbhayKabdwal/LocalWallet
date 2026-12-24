package com.localwallet.data.model

import java.util.UUID

/** Files transactions whose title contains [text] under [category]. */
@Suppress("DataClassTypedIDs")
data class CategoryRule(
    val id: UUID,
    val text: String,
    val category: CategoryId,
) {
    /**
     * Matches from the start of a word, so a rule for "ola" leaves "Cola" alone
     * while one for "uber" covers "UBERINDIA".
     */
    fun matches(title: String): Boolean {
        if (text.isBlank()) return false
        var at = title.indexOf(text, ignoreCase = true)
        while (at >= 0) {
            if (at == 0 || !title[at - 1].isLetterOrDigit()) return true
            at = title.indexOf(text, startIndex = at + 1, ignoreCase = true)
        }
        return false
    }
}

/** The longest text wins, so "Uber Eats" can differ from "Uber". */
fun List<CategoryRule>.categoryFor(title: String): CategoryId? =
    filter { it.matches(title) }.maxByOrNull { it.text.length }?.category
