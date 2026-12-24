package com.localwallet.transaction.split

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.localwallet.data.model.Category
import com.localwallet.legacy.utils.format
import com.localwallet.ui.R
import kotlinx.collections.immutable.ImmutableList

private data class PartInput(val category: Category? = null, val amount: String = "")

@Composable
internal fun SplitDialog(
    total: Double,
    currency: String,
    category: Category?,
    categories: ImmutableList<Category>,
    onDismiss: () -> Unit,
    onSplit: (List<SplitPart>) -> Unit,
) {
    val parts = remember { mutableStateListOf(PartInput()) }
    val amounts = parts.map { Split.parse(it.amount) }
    val rest = Split.remainder(total, amounts.filterNotNull())

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.split_transaction)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(stringResource(R.string.split_description))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        modifier = Modifier.weight(1f),
                        text = category.label(),
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "${rest.toDouble().format(currency)} $currency",
                        fontWeight = FontWeight.Bold,
                        color = if (rest.signum() > 0) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.error
                        },
                    )
                }
                parts.forEachIndexed { index, part ->
                    Part(
                        part = part,
                        currency = currency,
                        categories = categories,
                        onChange = { parts[index] = it },
                        onRemove = if (parts.size > 1) {
                            { parts.removeAt(index) }
                        } else {
                            null
                        },
                    )
                }
                if (rest.signum() <= 0) {
                    Text(
                        text = stringResource(R.string.split_too_much),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                TextButton(onClick = { parts.add(PartInput()) }) {
                    Text(stringResource(R.string.split_add_part))
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = Split.isValid(total, amounts),
                onClick = {
                    onSplit(parts.zip(amounts).mapNotNull { (part, amount) ->
                        amount?.let { SplitPart(part.category, it) }
                    })
                },
            ) { Text(stringResource(R.string.split)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

@Composable
private fun Part(
    part: PartInput,
    currency: String,
    categories: ImmutableList<Category>,
    onChange: (PartInput) -> Unit,
    onRemove: (() -> Unit)?,
) {
    var choosing by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) {
                OutlinedButton(onClick = { choosing = true }) {
                    Text(
                        text = part.category?.name?.value ?: stringResource(R.string.choose_category),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                DropdownMenu(expanded = choosing, onDismissRequest = { choosing = false }) {
                    categories.forEach { category ->
                        DropdownMenuItem(
                            text = { Text(category.name.value) },
                            onClick = {
                                choosing = false
                                onChange(part.copy(category = category))
                            },
                        )
                    }
                }
            }
            if (onRemove != null) {
                Spacer(Modifier.width(8.dp))
                IconButton(onClick = onRemove) {
                    Icon(
                        painter = painterResource(R.drawable.ic_dismiss),
                        contentDescription = stringResource(R.string.split_remove_part),
                    )
                }
            }
        }
        OutlinedTextField(
            modifier = Modifier.fillMaxWidth(),
            value = part.amount,
            onValueChange = { onChange(part.copy(amount = it)) },
            label = { Text(stringResource(R.string.amount)) },
            suffix = { Text(currency) },
            isError = part.amount.isNotBlank() && Split.parse(part.amount) == null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
        )
    }
}

@Composable
private fun Category?.label(): String = this?.name?.value ?: stringResource(R.string.unspecified)
