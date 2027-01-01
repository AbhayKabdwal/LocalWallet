package com.localwallet.base

/** The dot of "Rs.500" belongs to the word, not to the number. */
private val number = Regex("[0-9][0-9.,'’\\s\u00A0\u202F]*|(?<![A-Za-z])[.,][0-9]+")
private val minus = Regex("[-−(]")
private const val GROUP = 3

/**
 * Reads an amount the way people and other apps write it: 1,234.50, 1.234,50,
 * 1 234,50, 1'234.50, 12,5 or Rs. 500. Null if there is no number.
 *
 * With both separators the last one is the decimal one. A lone comma is a
 * decimal comma unless exactly three digits follow it, as in 1,234.
 */
fun parseAmountText(text: String): Double? {
    val match = number.find(text) ?: return null
    val digits = match.value.filter { it in '0'..'9' || it == '.' || it == ',' }.trimEnd('.', ',')
    val dot = digits.lastIndexOf('.')
    val comma = digits.lastIndexOf(',')
    val decimal = when {
        dot >= 0 && comma >= 0 -> if (dot > comma) '.' else ','
        dot >= 0 -> '.'.takeIf { digits.indexOf('.') == dot }
        comma >= 0 -> ','.takeIf { digits.indexOf(',') == comma && !digits.groupsThousandsAt(comma) }
        else -> null
    }
    val plain = digits.filter { it in '0'..'9' || it == decimal }.replace(',', '.')
    val value = plain.toDoubleOrNull() ?: return null
    return if (minus.containsMatchIn(text.substring(0, match.range.first))) -value else value
}

private fun String.groupsThousandsAt(comma: Int): Boolean =
    length - comma - 1 == GROUP && comma in 1..GROUP && !startsWith('0')
