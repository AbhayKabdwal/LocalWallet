package com.localwallet.categories.rules

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.localwallet.data.model.Category
import com.localwallet.design.l0_system.UI
import com.localwallet.legacy.ui.component.CardLabel
import com.localwallet.legacy.ui.component.CardNote
import com.localwallet.legacy.ui.component.PlainCard
import com.localwallet.legacy.ui.component.PlainScreen
import com.localwallet.navigation.navigation
import com.localwallet.navigation.screenScopedViewModel
import com.localwallet.ui.R
import com.localwallet.wallet.ui.theme.toComposeColor
import kotlinx.collections.immutable.ImmutableList

@Composable
fun CategoryRulesScreenImpl() {
    val viewModel: CategoryRulesViewModel = screenScopedViewModel()
    val nav = navigation()
    CategoryRulesUI(state = viewModel.uiState(), onEvent = viewModel::onEvent, onBack = { nav.back() })
}

@Composable
internal fun CategoryRulesUI(
    state: CategoryRulesState?,
    onEvent: (CategoryRulesEvent) -> Unit,
    onBack: () -> Unit,
) {
    var editing by remember { mutableStateOf<RuleRow?>(null) }
    var adding by remember { mutableStateOf(false) }

    PlainScreen(title = stringResource(R.string.category_rules), onBack = onBack) {
        if (state == null) return@PlainScreen
        PlainCard {
            CardNote(stringResource(R.string.category_rules_description))
            Spacer(Modifier.height(12.dp))
            OutlinedButton(enabled = state.categories.isNotEmpty(), onClick = { adding = true }) {
                Text(stringResource(R.string.add_rule), color = UI.colors.pureInverse)
            }
        }
        if (state.rules.isNotEmpty()) {
            PlainCard {
                state.rules.forEach { rule ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { editing = rule }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            Modifier
                                .size(12.dp)
                                .background(rule.category.color.value.toComposeColor(), CircleShape)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            CardLabel(rule.text)
                            CardNote(rule.category.name.value)
                        }
                    }
                }
            }
        }
    }

    if (state != null && (adding || editing != null)) {
        RuleDialog(
            rule = editing,
            categories = state.categories,
            onDismiss = {
                adding = false
                editing = null
            },
            onEvent = {
                adding = false
                editing = null
                onEvent(it)
            },
        )
    }

    state?.pastMatches?.let { past ->
        AlertDialog(
            onDismissRequest = { onEvent(CategoryRulesEvent.LeavePast) },
            title = { Text(stringResource(R.string.rule_file_past_question)) },
            text = {
                Text(
                    pluralStringResource(
                        R.plurals.rule_file_past_description,
                        past.count,
                        past.count,
                        past.rule.text,
                        past.rule.category.name.value,
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = { onEvent(CategoryRulesEvent.FilePast(past.rule)) }) {
                    Text(stringResource(R.string.rule_file_past))
                }
            },
            dismissButton = {
                TextButton(onClick = { onEvent(CategoryRulesEvent.LeavePast) }) {
                    Text(stringResource(R.string.rule_leave_past))
                }
            },
        )
    }
}

@Composable
private fun RuleDialog(
    rule: RuleRow?,
    categories: ImmutableList<Category>,
    onDismiss: () -> Unit,
    onEvent: (CategoryRulesEvent) -> Unit,
) {
    var text by remember { mutableStateOf(rule?.text.orEmpty()) }
    var category by remember { mutableStateOf(rule?.category) }
    var choosing by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (rule == null) R.string.add_rule else R.string.edit_rule)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = text,
                    onValueChange = { text = it },
                    label = { Text(stringResource(R.string.rule_title_contains)) },
                    singleLine = true,
                )
                Box {
                    OutlinedButton(onClick = { choosing = true }) {
                        Text(category?.name?.value ?: stringResource(R.string.choose_category))
                    }
                    DropdownMenu(expanded = choosing, onDismissRequest = { choosing = false }) {
                        categories.forEach {
                            DropdownMenuItem(
                                text = { Text(it.name.value) },
                                onClick = {
                                    category = it
                                    choosing = false
                                },
                            )
                        }
                    }
                }
                if (rule != null) {
                    TextButton(onClick = { onEvent(CategoryRulesEvent.Delete(rule.id)) }) {
                        Text(stringResource(R.string.delete_rule), color = UI.colors.red)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = text.isNotBlank() && category != null,
                onClick = { category?.let { onEvent(CategoryRulesEvent.Save(rule?.id, text, it)) } },
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}
