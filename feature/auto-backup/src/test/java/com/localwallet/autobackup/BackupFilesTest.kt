package com.localwallet.autobackup

import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import org.junit.Test
import java.time.LocalDateTime

class BackupFilesTest {
    private fun names(count: Int) =
        (1..count).map { BackupFiles.name(LocalDateTime.of(2026, 12, it, 9, 0, 5)) }

    @Test
    fun `keeps the newest five`() {
        BackupFiles.expired(names(7).shuffled()) shouldContainExactly listOf(
            "LocalWallet-auto-2026-12-02-090005.zip.lwe",
            "LocalWallet-auto-2026-12-01-090005.zip.lwe",
        )
        BackupFiles.expired(names(5)).shouldBeEmpty()
    }

    @Test
    fun `never lists a file it didn't make`() {
        val others = listOf(
            "LocalWalletBackup_20261224-2136.zip.lwe",
            "LocalWallet-auto-2020-01-01-000000.zip.lwe.bak",
            "LocalWallet-auto-mine.zip.lwe",
            "taxes 2020.pdf",
        )
        BackupFiles.expired(names(5) + others).shouldBeEmpty()
    }
}
