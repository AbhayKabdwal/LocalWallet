package com.localwallet.data.backup

import kotlinx.serialization.json.JsonElement

/**
 * Something a feature keeps outside the wallet's database but that a backup
 * should still carry. Provide one with `@IntoSet`.
 *
 * Account and category ids inside a section are swapped for the existing ones
 * on restore, the same as everywhere else in the backup.
 */
interface BackupSection {
    /** Names the section in the backup file, so it must never change. */
    val key: String

    /** Null when there is nothing to save. */
    suspend fun export(): JsonElement?

    suspend fun restore(data: JsonElement)
}
