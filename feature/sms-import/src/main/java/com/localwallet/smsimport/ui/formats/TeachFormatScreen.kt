package com.localwallet.smsimport.ui.formats

import com.localwallet.ui.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.localwallet.navigation.SmsTeachFormatScreen
import com.localwallet.navigation.navigation
import com.localwallet.navigation.screenScopedViewModel
import com.localwallet.sms.SmsTemplate
import com.localwallet.sms.TemplateToken

@Composable
fun SmsTeachFormatScreenImpl(
    screen: SmsTeachFormatScreen,
    viewModel: TeachFormatViewModel = screenScopedViewModel(),
) {
    LaunchedEffect(screen.templateId) {
        viewModel.onEvent(TeachFormatEvent.Start(screen.templateId))
    }
    TeachFormatUi(state = viewModel.uiState(), onEvent = viewModel::onEvent)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TeachFormatUi(
    state: TeachFormatState,
    onEvent: (TeachFormatEvent) -> Unit,
) {
    val nav = navigation()
    LaunchedEffect(state.saved) {
        if (state.saved) nav.onBackPressed()
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = if (state.editing) "Check the details" else "Add your bank",
                        fontWeight = FontWeight.Bold,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            if (state.editing) {
                                onEvent(TeachFormatEvent.BackToMessages)
                            } else {
                                nav.onBackPressed()
                            }
                        },
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
            )
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .imePadding()
                .padding(horizontal = 16.dp),
        ) {
            when {
                state.loading -> Loading()
                state.editing -> Editor(state = state, onEvent = onEvent)
                else -> MessagePicker(state = state, onEvent = onEvent)
            }
        }
    }
}

@Composable
private fun Loading() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}

/**
 * The starting point: paste a bank message, or pick one the app already has.
 *
 * Starting from a real message rather than an empty text field is the whole
 * difference in effort: the draft that comes back is usually already correct,
 * and the user is reviewing rather than authoring. Pasting is the main path
 * because a message that was never read also never reaches the list below it.
 */
@Composable
private fun MessagePicker(
    state: TeachFormatState,
    onEvent: (TeachFormatEvent) -> Unit,
) {
    var pasted by remember { mutableStateOf("") }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text(
                text = stringResource(R.string.copy_one_of_your_banks_payment),
                style = MaterialTheme.typography.bodyMedium,
            )
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedTextField(
                        value = pasted,
                        onValueChange = { pasted = it },
                        label = { Text(stringResource(R.string.paste_a_bank_message)) },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Button(
                        onClick = { onEvent(TeachFormatEvent.SuggestFrom(pasted)) },
                        enabled = pasted.isNotBlank(),
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(stringResource(R.string.read_this_message)) }
                }
            }
        }

        if (state.candidates.isNotEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.or_pick_an_alert_the_app),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                )
            }

            items(state.candidates, key = { it.sourceId }) { candidate ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onEvent(TeachFormatEvent.Pick(candidate.sourceId)) },
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row {
                            Text(
                                text = candidate.sender,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = candidate.received,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(text = candidate.body, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        item {
            Column {
                if (state.candidates.isNotEmpty()) {
                    TextButton(
                        onClick = { onEvent(TeachFormatEvent.Refresh) },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(stringResource(R.string.look_again)) }
                }
                Spacer(Modifier.height(32.dp))
            }
        }
    }
}

@Suppress("LongMethod")
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Editor(
    state: TeachFormatState,
    onEvent: (TeachFormatEvent) -> Unit,
) {
    // The template field is driven by a TextFieldValue rather than a plain
    // String so the cursor position is known: a marker tapped from the legend
    // is inserted where the user is editing, not bolted onto the end.
    var templateField by remember { mutableStateOf(TextFieldValue(state.template)) }
    if (state.template != templateField.text) {
        // The view model replaced the text itself (a message was picked, or an
        // existing format loaded); follow it and park the cursor at the end.
        templateField = TextFieldValue(
            text = state.template,
            selection = TextRange(state.template.length),
        )
    }

    fun insertToken(token: String) {
        val marker = "{$token}"
        val text = templateField.text
        val start = templateField.selection.min.coerceIn(0, text.length)
        val end = templateField.selection.max.coerceIn(0, text.length)
        val updated = text.substring(0, start) + marker + text.substring(end)
        templateField = TextFieldValue(
            text = updated,
            selection = TextRange(start + marker.length),
        )
        onEvent(TeachFormatEvent.TemplateChanged(updated))
    }

    var advanced by remember { mutableStateOf(false) }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text(
                text = stringResource(R.string.here_is_what_the_app_read),
                style = MaterialTheme.typography.bodySmall,
            )
        }

        item {
            OutlinedTextField(
                value = state.example,
                onValueChange = { onEvent(TeachFormatEvent.ExampleChanged(it)) },
                label = { Text(stringResource(R.string.your_banks_message)) },
                minLines = 3,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        item { PreviewCard(state.preview) }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.is_this_money_going_out_or),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = state.direction == SmsTemplate.DIRECTION_EXPENSE,
                        onClick = {
                            onEvent(
                                TeachFormatEvent.DirectionChanged(SmsTemplate.DIRECTION_EXPENSE),
                            )
                        },
                        label = { Text(stringResource(R.string.money_out_2)) },
                    )
                    FilterChip(
                        selected = state.direction == SmsTemplate.DIRECTION_INCOME,
                        onClick = {
                            onEvent(
                                TeachFormatEvent.DirectionChanged(SmsTemplate.DIRECTION_INCOME),
                            )
                        },
                        label = { Text(stringResource(R.string.money_in_2)) },
                    )
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onEvent(TeachFormatEvent.Save) },
                    enabled = state.saveable,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(stringResource(R.string.save)) }

                if (!state.saveable) {
                    Text(
                        text = stringResource(R.string.the_app_could_not_read_a),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                OutlinedButton(
                    onClick = { onEvent(TeachFormatEvent.BackToMessages) },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(stringResource(R.string.use_a_different_message)) }

                state.error?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }

        item {
            TextButton(onClick = { advanced = !advanced }) {
                Text(if (advanced) "Hide advanced settings" else "Advanced settings")
            }
        }

        if (advanced) {
            item {
                Text(
                    text = stringResource(R.string.the_message_below_has_the_parts),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            item {
                OutlinedTextField(
                    value = templateField,
                    onValueChange = {
                        templateField = it
                        onEvent(TeachFormatEvent.TemplateChanged(it.text))
                    },
                    label = { Text(stringResource(R.string.format)) },
                    minLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            item { TokenLegend(onInsert = ::insertToken) }

            item {
                OutlinedTextField(
                    value = state.senderFragment,
                    onValueChange = { onEvent(TeachFormatEvent.SenderChanged(it)) },
                    label = { Text(stringResource(R.string.sender_contains)) },
                    singleLine = true,
                    supportingText = {
                        Text(
                            stringResource(R.string.part_of_the_senders_name_such),
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            item {
                OutlinedTextField(
                    value = state.label,
                    onValueChange = { onEvent(TeachFormatEvent.LabelChanged(it)) },
                    label = { Text(stringResource(R.string.name_this_format)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        item { Spacer(Modifier.height(32.dp)) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TokenLegend(onInsert: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = stringResource(R.string.tap_to_add_a_marker_where),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TemplateToken.entries.forEach { token ->
                AssistChip(
                    onClick = { onInsert(token.canonical) },
                    label = { Text("{${token.canonical}}") },
                )
            }
        }
        Text(
            text = TemplateToken.entries.joinToString("\n") {
                "{${it.canonical}} - ${it.description}"
            },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun PreviewCard(preview: FormatPreview) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = stringResource(R.string.what_this_reads),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
            )
            when (preview) {
                FormatPreview.NeedsExample -> Text(
                    text = stringResource(R.string.paste_one_of_the_banks_messages),
                    style = MaterialTheme.typography.bodySmall,
                )

                is FormatPreview.Problem -> Text(
                    text = preview.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )

                is FormatPreview.Reads -> Column {
                    PreviewLine("Amount", preview.amount)
                    PreviewLine("Direction", preview.direction)
                    PreviewLine("Account ending", preview.account)
                    PreviewLine("Balance afterwards", preview.balance)
                    PreviewLine("Paid to / from", preview.payee)
                    PreviewLine("Reference", preview.reference)
                }
            }
        }
    }
}

@Composable
private fun PreviewLine(label: String, value: String?) {
    if (value.isNullOrBlank()) return
    Row {
        Text(
            text = "$label: ",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold,
        )
    }
}
