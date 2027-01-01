package com.localwallet.loans.owed

import com.localwallet.ui.component.EmptyPictureKind
import com.localwallet.legacy.ui.component.EmptyState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.localwallet.design.l0_system.UI
import com.localwallet.design.l0_system.style
import com.localwallet.legacy.ui.component.CardLabel
import com.localwallet.legacy.ui.component.CardNote
import com.localwallet.legacy.ui.component.PlainCard
import com.localwallet.legacy.ui.component.PlainScreen
import com.localwallet.legacy.utils.format
import com.localwallet.navigation.navigation
import com.localwallet.navigation.screenScopedViewModel
import com.localwallet.ui.R
import java.math.BigDecimal
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
fun OwedScreenImpl() {
    val viewModel: OwedViewModel = screenScopedViewModel()
    val nav = navigation()
    OwedUI(state = viewModel.uiState(), onEvent = viewModel::onEvent, onBack = { nav.back() })
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun OwedUI(state: OwedState?, onEvent: (OwedEvent) -> Unit, onBack: () -> Unit) {
    var receiving by remember { mutableStateOf<OwedItem?>(null) }
    var writingOff by remember { mutableStateOf<OwedItem?>(null) }
    var lending by remember { mutableStateOf<OwedItem?>(null) }

    PlainScreen(title = stringResource(R.string.owed_to_me), onBack = onBack) {
        if (state == null) return@PlainScreen
        if (state.waiting.isEmpty()) {
            EmptyState(
                kind = EmptyPictureKind.Lending,
                title = stringResource(R.string.owed_none),
                text = stringResource(R.string.owed_none_description),
            )
        } else {
            PlainCard {
                CardNote(stringResource(R.string.owed_total))
                state.totals.forEach { (currency, total) ->
                    Text(
                        text = money(total, currency),
                        style = UI.typo.nH2.style(color = UI.colors.pureInverse, fontWeight = FontWeight.ExtraBold),
                    )
                }
                Spacer(Modifier.height(4.dp))
                CardNote(stringResource(R.string.owed_description))
            }
        }
        state.waiting.forEach { item ->
            PlainCard {
                ItemHeader(item, amount = item.remaining, onClick = { onEvent(OwedEvent.Open(item)) })
                if (item.remaining < item.amount) {
                    CardNote(
                        stringResource(
                            R.string.owed_part_received,
                            money(item.amount - item.remaining, item.currency),
                            money(item.amount, item.currency),
                        )
                    )
                }
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        enabled = item.accounts.isNotEmpty(),
                        onClick = { receiving = item },
                    ) { Text(stringResource(R.string.got_it_back), color = UI.colors.pureInverse) }
                    TextButton(onClick = { writingOff = item }) {
                        Text(stringResource(R.string.not_coming_back), color = UI.colors.pureInverse)
                    }
                    if (item.canBeLoan) {
                        TextButton(onClick = { lending = item }) {
                            Text(stringResource(R.string.move_to_loans), color = UI.colors.pureInverse)
                        }
                    }
                }
            }
        }
        if (state.settled.isNotEmpty()) {
            PlainCard {
                CardLabel(stringResource(R.string.owed_settled))
                state.settled.forEach { item ->
                    Spacer(Modifier.height(12.dp))
                    ItemHeader(item, amount = item.amount, onClick = { onEvent(OwedEvent.Open(item)) })
                }
            }
        }
    }

    receiving?.let { item ->
        ReceivedDialog(
            item = item,
            onDismiss = { receiving = null },
            onConfirm = { amount, into ->
                receiving = null
                onEvent(OwedEvent.Received(item, amount, into.id))
            },
        )
    }
    lending?.let { item ->
        MoveToLoansDialog(
            item = item,
            onDismiss = { lending = null },
            onConfirm = { name ->
                lending = null
                onEvent(OwedEvent.MoveToLoans(item, name))
            },
        )
    }
    writingOff?.let { item ->
        AlertDialog(
            onDismissRequest = { writingOff = null },
            title = { Text(stringResource(R.string.count_as_spent_question)) },
            text = {
                Text(stringResource(R.string.count_as_spent_description, money(item.remaining, item.currency)))
            },
            confirmButton = {
                TextButton(onClick = {
                    writingOff = null
                    onEvent(OwedEvent.CountAsSpent(item))
                }) { Text(stringResource(R.string.count_as_spent)) }
            },
            dismissButton = {
                TextButton(onClick = { writingOff = null }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

@Composable
private fun ItemHeader(item: OwedItem, amount: Double, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            CardLabel(item.title ?: stringResource(R.string.untitled_payment))
            item.note?.let { CardNote(it) }
            CardNote(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).format(item.date))
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = money(amount, item.currency),
            style = UI.typo.nB2.style(color = UI.colors.pureInverse, fontWeight = FontWeight.Bold),
        )
    }
}

@Composable
private fun ReceivedDialog(
    item: OwedItem,
    onDismiss: () -> Unit,
    onConfirm: (BigDecimal, OwedAccount) -> Unit,
) {
    val remaining = BigDecimal.valueOf(item.remaining)
    var text by remember { mutableStateOf(remaining.stripTrailingZeros().toPlainString()) }
    var account by remember { mutableStateOf(item.accounts.first()) }
    var choosing by remember { mutableStateOf(false) }
    val amount = text.trim().replace(',', '.').toBigDecimalOrNull()
        ?.takeIf { it.signum() > 0 && it <= remaining }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.got_it_back)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = text,
                    onValueChange = { text = it },
                    label = { Text(stringResource(R.string.amount)) },
                    suffix = { Text(item.currency) },
                    isError = amount == null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                )
                Box {
                    OutlinedButton(onClick = { choosing = true }) {
                        Text(stringResource(R.string.into_account, account.name))
                    }
                    DropdownMenu(expanded = choosing, onDismissRequest = { choosing = false }) {
                        item.accounts.forEach {
                            DropdownMenuItem(
                                text = { Text(it.name) },
                                onClick = {
                                    account = it
                                    choosing = false
                                },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = amount != null, onClick = { amount?.let { onConfirm(it, account) } }) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

@Composable
private fun MoveToLoansDialog(item: OwedItem, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    val owedBy = stringResource(R.string.owed_by)
    var name by remember { mutableStateOf(personIn(item.note, owedBy) ?: item.title.orEmpty()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.move_to_loans_question)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.move_to_loans_description, money(item.remaining, item.currency)))
                OutlinedTextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.lent_to)) },
                    singleLine = true,
                )
            }
        },
        confirmButton = {
            TextButton(enabled = name.isNotBlank(), onClick = { onConfirm(name) }) {
                Text(stringResource(R.string.move_to_loans))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

/** Who owes it, from the "Owed by Sam" line the app puts in the note. [pattern] is that text with a %1$s. */
internal fun personIn(note: String?, pattern: String): String? {
    val before = pattern.substringBefore("%1\$s")
    val after = pattern.substringAfter("%1\$s", "")
    return note?.lines()
        ?.lastOrNull { it.startsWith(before) && it.endsWith(after) && it.length > before.length + after.length }
        ?.removePrefix(before)?.removeSuffix(after)?.trim()?.ifEmpty { null }
}

private fun money(amount: Double, currency: String) = "${amount.format(currency)} $currency"
