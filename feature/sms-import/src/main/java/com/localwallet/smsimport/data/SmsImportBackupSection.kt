package com.localwallet.smsimport.data

import androidx.annotation.Keep
import com.localwallet.data.backup.BackupSection
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.encodeToJsonElement
import javax.inject.Inject

/**
 * Carries what the user taught the app about their bank to a new phone.
 *
 * Messages waiting for review stay behind on purpose: a backup must not become
 * a copy of the user's inbox.
 */
class SmsImportBackupSection @Inject constructor(
    private val dao: SmsImportDao,
    private val json: Json,
) : BackupSection {
    override val key = "bankAlerts"

    override suspend fun export(): JsonElement? {
        val data = BankAlertsBackup(
            formats = dao.allTemplates().map { it.toBackup() },
            accounts = dao.allAccountMappings().associate { it.accountHint to it.accountId },
            blockedSenders = dao.blockedSenders(),
        )
        return data.takeIf { it != BankAlertsBackup() }?.let { json.encodeToJsonElement(it) }
    }

    override suspend fun restore(data: JsonElement) {
        val backup = json.decodeFromJsonElement<BankAlertsBackup>(data)
        backup.formats.forEach { dao.saveTemplate(it.toEntity()) }
        backup.accounts.forEach { (hint, id) -> dao.rememberAccount(SmsAccountMapEntity(hint, id)) }
        backup.blockedSenders.forEach { dao.blockSender(SmsBlockedSenderEntity(it)) }
    }
}

@Keep
@Serializable
@Suppress("DataClassDefaultValues")
internal data class BankAlertsBackup(
    @SerialName("formats")
    val formats: List<FormatBackup> = emptyList(),
    /** Account ids by the masked number the bank writes. */
    @SerialName("accounts")
    val accounts: Map<String, String> = emptyMap(),
    @SerialName("blockedSenders")
    val blockedSenders: List<String> = emptyList(),
)

@Keep
@Serializable
@Suppress("DataClassDefaultValues")
internal data class FormatBackup(
    @SerialName("id")
    val id: String,
    @SerialName("label")
    val label: String,
    @SerialName("senderFragment")
    val senderFragment: String? = null,
    @SerialName("template")
    val template: String,
    @SerialName("direction")
    val direction: String,
    @SerialName("currency")
    val currency: String? = null,
    @SerialName("enabled")
    val enabled: Boolean = true,
    @SerialName("createdAtMillis")
    val createdAtMillis: Long = 0L,
)

private fun SmsTemplateEntity.toBackup() = FormatBackup(
    id = id,
    label = label,
    senderFragment = senderFragment,
    template = template,
    direction = direction,
    currency = currency,
    enabled = enabled,
    createdAtMillis = createdAtMillis,
)

private fun FormatBackup.toEntity() = SmsTemplateEntity(
    id = id,
    label = label,
    senderFragment = senderFragment,
    template = template,
    direction = direction,
    currency = currency,
    enabled = enabled,
    createdAtMillis = createdAtMillis,
)
