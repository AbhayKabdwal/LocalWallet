package com.localwallet.home.savings

import com.localwallet.ui.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.localwallet.design.l0_system.UI
import com.localwallet.design.l0_system.style
import com.localwallet.legacy.utils.format
import com.localwallet.wallet.ui.theme.Gray
import com.localwallet.wallet.ui.theme.Green
import com.localwallet.wallet.ui.theme.Brand

/**
 * The savings goals block in the home menu.
 *
 * This replaces the single "savings goal" figure, which could only express one
 * number for the whole wallet. Someone saving for a phone and a monitor at the
 * same time could not tell from it how far along either was - the two were
 * added together into a total that described neither.
 */
@Composable
fun ColumnScope.SavingsGoalsSection(
    state: SavingsGoalsState,
    onEvent: (SavingsGoalEvent) -> Unit,
) {
    var editing by remember { mutableStateOf<SavingsGoalUi?>(null) }
    var adding by remember { mutableStateOf(false) }
    var contributingTo by remember { mutableStateOf<SavingsGoalUi?>(null) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .testTag("savings_goals_header"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.savings_goals),
            style = UI.typo.b1.style(
                color = UI.colors.pureInverse,
                fontWeight = FontWeight.ExtraBold,
            ),
        )
        Spacer(Modifier.weight(1f))
        TextButton(onClick = { adding = true }) { Text(stringResource(R.string.add)) }
    }

    if (state.goals.isEmpty()) {
        Text(
            modifier = Modifier.padding(horizontal = 24.dp),
            text = stringResource(R.string.nothing_yet_add_what_you_are),
            style = UI.typo.c.style(color = Gray),
        )
    }

    state.goals.forEach { goal ->
        GoalRow(
            goal = goal,
            onTopUp = { contributingTo = goal },
            onEdit = { editing = goal },
        )
    }

    if (adding) {
        GoalDialog(
            title = stringResource(R.string.new_savings_goal),
            initialName = "",
            initialTarget = "",
            initialSaved = "",
            confirmLabel = "Create",
            onDismiss = { adding = false },
            onConfirm = { name, target, saved ->
                onEvent(SavingsGoalEvent.Add(name, target, saved))
                adding = false
            },
        )
    }

    editing?.let { goal ->
        GoalDialog(
            title = stringResource(R.string.edit_goal),
            initialName = goal.name,
            initialTarget = goal.target.toString(),
            initialSaved = goal.saved.toString(),
            confirmLabel = "Save",
            onDelete = {
                onEvent(SavingsGoalEvent.Delete(goal.id))
                editing = null
            },
            onDismiss = { editing = null },
            onConfirm = { name, target, saved ->
                onEvent(SavingsGoalEvent.Edit(goal.id, name, target, saved))
                editing = null
            },
        )
    }

    contributingTo?.let { goal ->
        ContributeDialog(
            goal = goal,
            onDismiss = { contributingTo = null },
            onConfirm = { amount ->
                onEvent(SavingsGoalEvent.Contribute(goal.id, amount))
                contributingTo = null
            },
        )
    }
}

@Composable
private fun GoalRow(
    goal: SavingsGoalUi,
    onTopUp: () -> Unit,
    onEdit: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(UI.colors.medium)
            .clickable(onClick = onEdit)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = goal.name,
                style = UI.typo.b2.style(
                    color = UI.colors.pureInverse,
                    fontWeight = FontWeight.Bold,
                ),
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "${goal.percent}%",
                style = UI.typo.b2.style(
                    color = if (goal.reached) Green else UI.colors.pureInverse,
                    fontWeight = FontWeight.ExtraBold,
                ),
            )
        }

        LinearProgressIndicator(
            progress = { goal.progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp)),
            // The theme's own accent, like the rest of the app - a bar in
            // flat black would be the one element ignoring the palette.
            color = if (goal.reached) Green else Brand,
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(
                    R.string.of,
                    goal.saved.format(goal.currency),
                    goal.target.format(goal.currency),
                    goal.currency,
                ),
                style = UI.typo.c.style(color = Gray),
                modifier = Modifier.weight(1f),
            )
            Text(
                text = if (goal.reached) {
                    "Reached"
                } else {
                    "${goal.remaining.format(goal.currency)} ${goal.currency} to go"
                },
                style = UI.typo.c.style(color = Gray),
            )
        }

        Row {
            TextButton(onClick = onTopUp) { Text(stringResource(R.string.put_money_aside)) }
            Spacer(Modifier.width(4.dp))
            TextButton(onClick = onEdit) { Text(stringResource(R.string.edit)) }
        }
    }
}

@Suppress("LongParameterList")
@Composable
private fun GoalDialog(
    title: String,
    initialName: String,
    initialTarget: String,
    initialSaved: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (name: String, target: Double, saved: Double) -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    var name by remember { mutableStateOf(initialName) }
    var target by remember { mutableStateOf(initialTarget) }
    var saved by remember { mutableStateOf(initialSaved) }

    val targetValue = target.toDoubleOrNull()
    val savedValue = saved.toDoubleOrNull() ?: 0.0
    val valid = name.isNotBlank() && targetValue != null && targetValue > 0.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.what_are_you_saving_for)) },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = target,
                    onValueChange = { target = it },
                    label = { Text(stringResource(R.string.target_amount)) },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = saved,
                    onValueChange = { saved = it },
                    label = { Text(stringResource(R.string.already_put_aside)) },
                    singleLine = true,
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = valid,
                onClick = { onConfirm(name, targetValue ?: 0.0, savedValue) },
            ) { Text(confirmLabel) }
        },
        dismissButton = {
            Row {
                onDelete?.let {
                    TextButton(onClick = it) { Text(stringResource(R.string.delete)) }
                }
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
            }
        },
    )
}

@Composable
private fun ContributeDialog(
    goal: SavingsGoalUi,
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit,
) {
    var amount by remember { mutableStateOf("") }
    val value = amount.toDoubleOrNull()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.put_money_aside_for, goal.name)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(
                        R.string.of_so_far,
                        goal.saved.format(goal.currency),
                        goal.target.format(goal.currency),
                        goal.currency,
                    ),
                    style = UI.typo.c.style(color = Gray),
                )
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text(stringResource(R.string.amount_to_add)) },
                    singleLine = true,
                )
                Text(
                    text = stringResource(R.string.this_records_what_you_have_set),
                    style = UI.typo.c.style(color = Gray),
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = value != null && value != 0.0,
                onClick = { onConfirm(value ?: 0.0) },
            ) { Text(stringResource(R.string.add)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

