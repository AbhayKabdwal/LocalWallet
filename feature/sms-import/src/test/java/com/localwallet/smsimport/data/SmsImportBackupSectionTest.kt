package com.localwallet.smsimport.data

import com.localwallet.base.di.KotlinxSerializationModule
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Test

class SmsImportBackupSectionTest {
    private val json = KotlinxSerializationModule.provideJson()

    private val format = SmsTemplateEntity(
        id = "1",
        label = "My bank",
        senderFragment = "MYBANK",
        template = "Paid {amount} from {account}",
        direction = "expense",
        currency = "INR",
        enabled = false,
        createdAtMillis = 5L,
    )

    private fun dao(
        formats: List<SmsTemplateEntity> = emptyList(),
        accounts: List<SmsAccountMapEntity> = emptyList(),
        blocked: List<String> = emptyList(),
    ) = mockk<SmsImportDao>(relaxed = true) {
        coEvery { allTemplates() } returns formats
        coEvery { allAccountMappings() } returns accounts
        coEvery { blockedSenders() } returns blocked
    }

    @Test
    fun `what the user taught moves to a new phone`() = runTest {
        val account = SmsAccountMapEntity("1234", "account-id")
        val data = SmsImportBackupSection(dao(listOf(format), listOf(account), listOf("SPAM")), json).export()
        val restored = dao()

        SmsImportBackupSection(restored, json).restore(data!!)

        coVerify { restored.saveTemplate(format) }
        coVerify { restored.rememberAccount(account) }
        coVerify { restored.blockSender(SmsBlockedSenderEntity("SPAM")) }
    }

    @Test
    fun `nothing taught adds nothing to the backup`() = runTest {
        SmsImportBackupSection(dao(), json).export() shouldBe null
    }
}
