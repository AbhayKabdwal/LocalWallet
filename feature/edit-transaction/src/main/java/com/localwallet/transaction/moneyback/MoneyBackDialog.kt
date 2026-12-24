package com.localwallet.transaction.moneyback

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.localwallet.legacy.utils.format
import com.localwallet.transaction.split.Split
import com.localwallet.ui.R
import java.math.BigDecimal
import java.math.RoundingMode

/** The part of a payment that is coming back, or already has. */
data class MoneyBack(
    val amount: BigDecimal,
    /** Null for a refund. */
    val owedBy: String?,
    val alreadyReceived: Boolean,
) {
    companion object {
        /** A refund is usually for everything, a shared bill for half. */
        fun suggestion(total: Double, refund: Boolean): String = BigDecimal.valueOf(total)
            .let { if (refund) it else it.divide(BigDecimal(2), 2, RoundingMode.HALF_UP) }
            .let { if (it.stripTrailingZeros().scale() <= 0) it.setScale(0) else it.setScale(maxOf(2, it.scale())) }
            .toPlainString()

        fun isValid(total: Double, amount: BigDecimal?): Boolean =
            amount != null && amount <= BigDecimal.valueOf(total)
    }
}

@Composable
internal fun MoneyBackDialog(
    total: Double,
    currency: String,
    onDismiss: () -> Unit,
    onConfirm: (MoneyBack) -> Unit,
) {
    var refund by remember { mutableStateOf(true) }
    var amountText by remember(refund) { mutableStateOf(MoneyBack.suggestion(total, refund)) }
    var person by remember { mutableStateOf("") }
    var received by remember(refund) { mutableStateOf(refund) }
    val amount = Split.parse(amountText)
    val valid = MoneyBack.isValid(total, amount)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.money_back)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = refund,
                        onClick = { refund = true },
                        label = { Text(stringResource(R.string.refund)) },
                    )
                    FilterChip(
                        selected = !refund,
                        onClick = { refund = false },
                        label = { Text(stringResource(R.string.someone_owes_me)) },
                    )
                }
                if (!refund) {
                    OutlinedTextField(
                        modifier = Modifier.fillMaxWidth(),
                        value = person,
                        onValueChange = { person = it },
                        label = { Text(stringResource(R.string.who_owes_it)) },
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        singleLine = true,
                    )
                }
                OutlinedTextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text(stringResource(R.string.amount)) },
                    suffix = { Text(currency) },
                    isError = !valid,
                    supportingText = if (amount != null && !valid) {
                        { Text(stringResource(R.string.money_back_too_much)) }
                    } else {
                        null
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .toggleable(value = received, role = Role.Checkbox, onValueChange = { received = it }),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(checked = received, onCheckedChange = null)
                    Text(
                        modifier = Modifier.padding(start = 8.dp),
                        text = stringResource(R.string.already_got_it),
                    )
                }
                if (valid && amount != null) {
                    val rest = Split.remainder(total, listOf(amount)).toDouble()
                    Text(
                        stringResource(
                            if (received) R.string.money_back_received_result else R.string.money_back_result,
                            "${rest.format(currency)} $currency",
                        )
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = valid,
                onClick = {
                    amount?.let {
                        onConfirm(
                            MoneyBack(
                                amount = it,
                                owedBy = if (refund) null else person.trim(),
                                alreadyReceived = received,
                            )
                        )
                    }
                },
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}
