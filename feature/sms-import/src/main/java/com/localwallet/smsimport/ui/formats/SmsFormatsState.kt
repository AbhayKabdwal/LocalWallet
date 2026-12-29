package com.localwallet.smsimport.ui.formats

import android.net.Uri
import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList

@Immutable
data class FormatRow(
    val id: String,
    val label: String,
    val sender: String?,
    val direction: String,
    val enabled: Boolean,
    /** Why this format cannot be used, if it cannot - shown rather than hidden. */
    val problem: String?,
    val preview: String,
)

@Immutable
data class SmsFormatsState(
    val formats: ImmutableList<FormatRow>,
    val unrecognisedCount: Int,
    val counting: Boolean,
    /** The format being shared, as others will see it; null when the user isn't sharing. */
    val sharing: SharingFormat?,
    /** What the user opened or pasted; null until they do. */
    val received: ImmutableList<ReceivedFormat>?,
)

@Immutable
data class SharingFormat(
    val id: String,
    val text: String,
    /** The finished message to send; null while [text] isn't a working format. */
    val message: String?,
)

@Immutable
data class ReceivedFormat(
    val name: String,
    val sender: String?,
    val direction: String,
    val format: String,
    val alreadyAdded: Boolean,
)

sealed interface SmsFormatsEvent {
    data class SetEnabled(val id: String, val enabled: Boolean) : SmsFormatsEvent
    data class Delete(val id: String) : SmsFormatsEvent
    data class Share(val id: String) : SmsFormatsEvent
    data class EditShared(val text: String) : SmsFormatsEvent
    data object StopSharing : SmsFormatsEvent
    data class Receive(val text: String) : SmsFormatsEvent
    data class ReceiveFile(val uri: Uri) : SmsFormatsEvent
    data object AddReceived : SmsFormatsEvent
    data object DiscardReceived : SmsFormatsEvent
    data object Refresh : SmsFormatsEvent
}
