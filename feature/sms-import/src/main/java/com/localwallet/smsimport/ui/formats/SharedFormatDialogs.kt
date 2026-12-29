package com.localwallet.smsimport.ui.formats

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.localwallet.sms.SmsTemplate
import com.localwallet.ui.R
import kotlinx.collections.immutable.ImmutableList

/**
 * Shows exactly what will be sent before it is.
 *
 * A format is made from a real message, so a name can be left in it that the
 * app has no way to recognise. The user is the last check, and can edit it here.
 */
@Composable
internal fun ShareFormatDialog(
    sharing: SharingFormat,
    onEvent: (SmsFormatsEvent) -> Unit,
) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = { onEvent(SmsFormatsEvent.StopSharing) },
        title = { Text(stringResource(R.string.share_format)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(stringResource(R.string.share_format_check))
                OutlinedTextField(
                    value = sharing.text,
                    onValueChange = { onEvent(SmsFormatsEvent.EditShared(it)) },
                    isError = sharing.message == null,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = sharing.message != null,
                onClick = {
                    val send = Intent(Intent.ACTION_SEND)
                        .setType("text/plain")
                        .putExtra(Intent.EXTRA_TEXT, sharing.message)
                    context.startActivity(Intent.createChooser(send, null))
                    onEvent(SmsFormatsEvent.StopSharing)
                },
            ) { Text(stringResource(R.string.share)) }
        },
        dismissButton = {
            TextButton(onClick = { onEvent(SmsFormatsEvent.StopSharing) }) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}

@Composable
internal fun AddSharedFormatDialog(
    received: ImmutableList<ReceivedFormat>?,
    onEvent: (SmsFormatsEvent) -> Unit,
    onClose: () -> Unit,
) {
    var pasted by remember { mutableStateOf("") }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onEvent(SmsFormatsEvent.ReceiveFile(uri))
    }
    val addable = received.orEmpty().any { !it.alreadyAdded }

    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(R.string.add_shared_format)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (received.isNullOrEmpty()) {
                    Text(stringResource(R.string.add_shared_format_description))
                    OutlinedTextField(
                        value = pasted,
                        onValueChange = { pasted = it },
                        label = { Text(stringResource(R.string.paste_shared_format)) },
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (received != null) {
                        Text(
                            text = stringResource(R.string.shared_format_unreadable),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    TextButton(onClick = { picker.launch(arrayOf("*/*")) }) {
                        Text(stringResource(R.string.open_file))
                    }
                } else {
                    Text(stringResource(R.string.shared_format_review))
                    received.forEach { ReceivedFormatRow(it) }
                }
            }
        },
        confirmButton = {
            if (received.isNullOrEmpty()) {
                TextButton(
                    enabled = pasted.isNotBlank(),
                    onClick = { onEvent(SmsFormatsEvent.Receive(pasted)) },
                ) { Text(stringResource(R.string.next)) }
            } else {
                TextButton(
                    enabled = addable,
                    onClick = {
                        onEvent(SmsFormatsEvent.AddReceived)
                        onClose()
                    },
                ) { Text(stringResource(R.string.add)) }
            }
        },
        dismissButton = {
            TextButton(onClick = onClose) { Text(stringResource(R.string.cancel)) }
        },
    )
}

@Composable
private fun ReceivedFormatRow(format: ReceivedFormat) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(format.name, fontWeight = FontWeight.Bold)
        Text(
            text = listOf(
                format.sender?.let { stringResource(R.string.format_from_sender, it) }
                    ?: stringResource(R.string.format_any_sender),
                stringResource(
                    if (format.direction == SmsTemplate.DIRECTION_INCOME) R.string.money_in else R.string.money_out,
                ),
            ).joinToString(" · "),
            style = MaterialTheme.typography.bodySmall,
        )
        Text(format.format, style = MaterialTheme.typography.bodySmall)
        if (format.alreadyAdded) {
            Text(
                text = stringResource(R.string.format_already_added),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}
