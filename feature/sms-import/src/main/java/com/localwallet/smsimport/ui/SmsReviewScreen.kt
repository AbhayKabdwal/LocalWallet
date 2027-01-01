package com.localwallet.smsimport.ui

import androidx.compose.foundation.layout.statusBarsPadding
import com.localwallet.ui.component.ScreenHeader
import com.localwallet.ui.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import com.localwallet.base.parseAmountText
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.platform.LocalLifecycleOwner
import com.localwallet.navigation.SmsFormatsScreen
import com.localwallet.navigation.navigation
import com.localwallet.navigation.screenScopedViewModel
import com.localwallet.smsimport.domain.IngestMessagesUseCase
import com.localwallet.smsimport.notifications.BankNotificationListener
import java.util.UUID

@Composable
fun SmsReviewScreenImpl(
    viewModel: SmsReviewViewModel = screenScopedViewModel(),
) {
    SmsReviewUi(
        state = viewModel.uiState(),
        onEvent = viewModel::onEvent,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SmsReviewUi(
    state: SmsReviewState,
    onEvent: (SmsReviewEvent) -> Unit,
) {
    val nav = navigation()
    Scaffold(
        topBar = {
            ScreenHeader(
                title = if (state.current != null) {
                    stringResource(R.string.alert_progress, state.position, state.total)
                } else {
                    stringResource(R.string.settings_bank_alerts)
                },
                onBack = { nav.onBackPressed() },
                modifier = Modifier.statusBarsPadding(),
            )
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(horizontal = 16.dp),
        ) {
            when {
                state.current != null -> ReviewCard(state = state, onEvent = onEvent)
                state.loading -> Loading()
                state.readsAlerts -> Empty(state = state, onEvent = onEvent)
                else -> SourceSetup(state = state, onEvent = onEvent)
            }
        }
    }
}

@Composable
private fun SourceSetup(
    state: SmsReviewState,
    onEvent: (SmsReviewEvent) -> Unit,
) {
    val context = LocalContext.current
    // Coming back from the system settings screen is the only moment the
    // grant can have changed, and there is no callback for it.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                onEvent(SmsReviewEvent.RefreshNotificationAccess)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Spacer(Modifier.height(24.dp))
        Text(stringResource(R.string.find_transactions_automatically), style = MaterialTheme.typography.headlineSmall)
        Text(
            text = stringResource(R.string.your_bank_already_tells_you_about),
            style = MaterialTheme.typography.bodyMedium,
        )

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.read_bank_notifications_2),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = stringResource(R.string.reads_alerts_from_your_bank_upi),
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    text = stringResource(R.string.it_only_sees_alerts_that_arrive),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(
                    onClick = {
                        onEvent(SmsReviewEvent.SetNotificationSource(true))
                        context.startActivity(BankNotificationListener.settingsIntent())
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(stringResource(R.string.bank_alerts_turn_on)) }

                if (state.notificationSourceOn && !state.notificationAccessGranted) {
                    Text(
                        text = stringResource(R.string.switched_on_here_but_android_has),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }

        Spacer(Modifier.height(32.dp))
    }
}

@Composable
private fun Loading() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}

@Composable
private fun Empty(
    state: SmsReviewState,
    onEvent: (SmsReviewEvent) -> Unit,
) {
    val nav = navigation()
    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(24.dp))
        Text(stringResource(R.string.nothing_to_review), style = MaterialTheme.typography.titleMedium)
        Text(
            text = stringResource(R.string.new_bank_alerts_show_up_here),
            style = MaterialTheme.typography.bodySmall,
        )

        // Reconciliation belongs here, after the queue has drained: the wallet
        // can only be compared with the bank once everything the bank told us
        // about has actually been entered.
        state.balanceDrifts.forEach { drift ->
            BalanceCheckCard(drift = drift, state = state, onEvent = onEvent)
        }

        TextButton(onClick = { nav.navigateTo(SmsFormatsScreen) }) {
            Text(stringResource(R.string.alerts_missing_teach_the_app_your))
        }
        TextButton(onClick = { onEvent(SmsReviewEvent.SetNotificationSource(false)) }) {
            Text(stringResource(R.string.stop_reading_notifications))
        }
        Spacer(Modifier.height(32.dp))
    }
}

/**
 * Offers to write the gap between the wallet and the bank off in one go.
 *
 * The figures are shown side by side, and the correction is described as the
 * transaction it will become, because the alternative - a button that silently
 * rewrites an account's balance - is the kind of thing that makes people stop
 * trusting a money app.
 */
@Composable
private fun BalanceCheckCard(
    drift: BalanceDrift,
    state: SmsReviewState,
    onEvent: (SmsReviewEvent) -> Unit,
) {
    var categoryId by remember(drift.accountHint) {
        mutableStateOf(state.suggestedAdjustmentCategoryId)
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.balance_check),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(
                    R.string.on_your_bank_said_the_account,
                    drift.observed,
                    drift.accountHint,
                    drift.currency,
                    drift.bankBalance,
                    drift.accountName,
                    drift.currency,
                    drift.appBalance,
                    drift.currency,
                    drift.difference,
                ),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = if (drift.walletIsBehind) {
                    "Updating adds income of ${drift.difference}, titled " +
                        "\"Balance adjustment\", so the two agree."
                } else {
                    "Updating adds an expense of ${drift.difference}, titled " +
                        "\"Balance adjustment\", so the two agree."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Picker(
                label = stringResource(R.string.category_for_the_adjustment_optional),
                options = state.categories.map { it.id to it.name },
                selectedId = categoryId,
                onSelect = { categoryId = it },
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        onEvent(
                            SmsReviewEvent.ApplyBalance(
                                accountHint = drift.accountHint,
                                accountId = drift.accountId,
                                categoryId = categoryId,
                            ),
                        )
                    },
                ) { Text(stringResource(R.string.update_balance)) }

                TextButton(
                    onClick = { onEvent(SmsReviewEvent.DismissBalance(drift.accountHint)) },
                ) { Text(stringResource(R.string.bank_alerts_skip)) }
            }
        }
    }
}

@Suppress("LongMethod")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReviewCard(
    state: SmsReviewState,
    onEvent: (SmsReviewEvent) -> Unit,
) {
    val pending = state.current ?: return

    var title by remember(pending.sourceId) { mutableStateOf(pending.merchant.orEmpty()) }
    var accountId by remember(pending.sourceId) { mutableStateOf<UUID?>(null) }
    var categoryId by remember(pending.sourceId) { mutableStateOf<UUID?>(null) }
    var showRaw by remember(pending.sourceId) { mutableStateOf(false) }

    LaunchedEffect(state.suggestion?.accountId, pending.sourceId) {
        if (accountId == null) accountId = state.suggestion?.accountId
    }
    LaunchedEffect(state.suggestion?.categoryId, pending.sourceId) {
        if (categoryId == null) categoryId = state.suggestion?.categoryId
    }

    // The account decides the currency the payment is saved in.
    val accountCurrency = state.accounts.firstOrNull { it.id == accountId }?.currency
    val foreignTo = accountCurrency?.takeIf { pending.currency != null && it != pending.currency }
    val converted = foreignTo?.let { state.suggestion?.converted?.get(it) }
    var amount by remember(pending.sourceId, foreignTo, converted) {
        mutableStateOf(if (foreignTo == null) pending.amount else converted.orEmpty())
    }

    val isIncome = pending.direction == IngestMessagesUseCase.DIRECTION_INCOME
    val lowConfidence = pending.confidence < IngestMessagesUseCase.HIGH_CONFIDENCE

    Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(if (isIncome) R.string.income else R.string.expense),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.fillMaxWidth(0.6f))
                    if (lowConfidence) {
                        AssistChip(onClick = {}, label = { Text(stringResource(R.string.check_this_one)) })
                    }
                }

                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = {
                        val currency = accountCurrency ?: pending.currency
                        Text(stringResource(R.string.amount) + currency?.let { " ($it)" }.orEmpty())
                    },
                    supportingText = foreignTo?.let { currency ->
                        {
                            val original = "${pending.amount} ${pending.currency}"
                            Text(
                                if (converted != null) {
                                    stringResource(R.string.alert_amount_converted, original)
                                } else {
                                    stringResource(R.string.alert_enter_amount, original, currency)
                                },
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                Picker(
                    label = stringResource(R.string.account),
                    options = state.accounts.map { it.id to it.name },
                    selectedId = accountId,
                    onSelect = { accountId = it },
                )

                Picker(
                    label = stringResource(R.string.category_optional),
                    options = state.categories.map { it.id to it.name },
                    selectedId = categoryId,
                    onSelect = { categoryId = it },
                )

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(stringResource(R.string.title)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                pending.accountHint?.let {
                    Text(
                        text = stringResource(R.string.message_mentions_account_ending, it),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }

                if (pending.possibleDuplicate) {
                    Text(
                        text = stringResource(R.string.this_looks_like_a_transaction_you),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                // Showing the original message is what turns the parser from a
                // black box into something the user can actually verify.
                TextButton(onClick = { showRaw = !showRaw }) {
                    Text(stringResource(if (showRaw) R.string.hide_original_message else R.string.show_original_message))
                }
                if (showRaw) {
                    Text(
                        text = pending.body,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        Button(
            onClick = {
                accountId?.let { id ->
                    onEvent(
                        SmsReviewEvent.Add(
                            sourceId = pending.sourceId,
                            accountId = id,
                            categoryId = categoryId,
                            amount = amount,
                            title = title.takeIf { it.isNotBlank() },
                        ),
                    )
                }
            },
            enabled = accountId != null && (parseAmountText(amount) ?: 0.0) > 0.0,
            modifier = Modifier.fillMaxWidth(),
        ) { Text(stringResource(R.string.add)) }

        OutlinedButton(
            onClick = { onEvent(SmsReviewEvent.Skip(pending.sourceId)) },
            modifier = Modifier.fillMaxWidth(),
        ) { Text(stringResource(R.string.skip)) }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = { onEvent(SmsReviewEvent.IgnoreSender(pending.sourceId)) }) {
                Text(stringResource(R.string.ignore_this_sender))
            }
            TextButton(onClick = { onEvent(SmsReviewEvent.NotATransaction(pending.sourceId)) }) {
                Text(stringResource(R.string.not_a_transaction))
            }
        }

        if (state.remaining > 1) {
            TextButton(
                onClick = { onEvent(SmsReviewEvent.AddAllHighConfidence) },
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.add_all_im_confident_about)) }
        }

        if (state.error != null) {
            Text(
                text = stringResource(R.string.alert_not_saved),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
            )
        }

        Spacer(Modifier.height(32.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Picker(
    label: String,
    options: List<Pair<UUID, String>>,
    selectedId: UUID?,
    onSelect: (UUID) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedName = options.firstOrNull { it.first == selectedId }?.second.orEmpty()

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
    ) {
        OutlinedTextField(
            value = selectedName,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { (id, name) ->
                DropdownMenuItem(
                    text = { Text(name) },
                    onClick = {
                        onSelect(id)
                        expanded = false
                    },
                )
            }
        }
    }
}
