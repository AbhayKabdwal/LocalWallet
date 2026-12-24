package com.localwallet.autobackup

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Names of automatic backups, and which of them have been kept long enough. */
object BackupFiles {
    const val KEEP = 5
    const val SINGLE_FILE_NAME = "LocalWallet-backup.zip.lwe"

    private val Stamp = DateTimeFormatter.ofPattern("yyyy-MM-dd-HHmmss", Locale.ROOT)
    private val Ours = Regex("LocalWallet-auto-\\d{4}-\\d{2}-\\d{2}-\\d{6}\\.zip\\.lwe")

    fun name(time: LocalDateTime): String = "LocalWallet-auto-${Stamp.format(time)}.zip.lwe"

    /**
     * All but the newest [KEEP] of our own backups. Anything else in the folder
     * is the user's, including backups they saved by hand, and is never listed.
     */
    fun expired(names: List<String>): List<String> =
        names.filter(Ours::matches).sortedDescending().drop(KEEP)
}
