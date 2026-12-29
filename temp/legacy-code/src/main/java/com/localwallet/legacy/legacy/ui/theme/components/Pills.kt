package com.localwallet.wallet.ui.theme.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.localwallet.design.l0_system.UI
import com.localwallet.design.l0_system.style
import com.localwallet.legacy.utils.selectEndTextFieldValue

/** One of a few choices next to each other. */
@Composable
fun ChoicePill(
    text: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val shape = UI.shapes.rFull
    Text(
        modifier = modifier
            .clip(shape)
            .then(
                if (selected) {
                    Modifier.background(UI.colors.pureInverse, shape)
                } else {
                    Modifier.border(2.dp, UI.colors.medium, shape)
                }
            )
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        text = text,
        style = UI.typo.b2.style(
            color = if (selected) UI.colors.pure else UI.colors.pureInverse,
            fontWeight = FontWeight.Bold,
        ),
    )
}

/**
 * A small whole number with its [label]. An empty or out-of-range field keeps
 * the last good number, so [onChange] only ever gets one that can be used.
 */
@Composable
fun NumberPill(
    value: Int,
    label: String,
    modifier: Modifier = Modifier,
    range: IntRange = 1..MAX_NUMBER,
    onChange: (Int) -> Unit,
) {
    var field by remember { mutableStateOf(selectEndTextFieldValue(value.toString())) }
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        WalletNumberTextField(
            modifier = Modifier
                .width(96.dp)
                .background(UI.colors.medium, UI.shapes.rFull)
                .padding(vertical = 12.dp)
                .semantics { contentDescription = label },
            value = field,
            hint = value.toString(),
        ) { new ->
            val digits = new.text.filter { it in '0'..'9' }.take(range.last.toString().length)
            field = new.copy(text = digits)
            digits.toIntOrNull()?.takeIf { it in range }?.let(onChange)
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = label,
            style = UI.typo.b2.style(
                color = UI.colors.pureInverse,
                fontWeight = FontWeight.Medium,
            ),
        )
    }
}

private const val MAX_NUMBER = 999
