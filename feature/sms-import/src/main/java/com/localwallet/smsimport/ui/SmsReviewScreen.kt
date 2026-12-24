package com.localwallet.smsimport.ui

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = if (state.current != null) {
                            "${state.position} of ${state.total}"
                        } else {
                            "Bank alerts"
                        },
                        fontWeight = FontWeight.Bold,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { nav.onBackPressed() }) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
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
        Text("Find transactions automatically", style = MaterialTheme.typography.headlineSmall)
        Text(
            text = "Your bank already tells you about every payment. The app can " +
                "read those alerts and offer them as transactions, one at a time.",
            style = MaterialTheme.typography.bodyMedium,
        )

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Read bank notifications",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "• Reads alerts from your bank, UPI and text message apps\n" +
                        "• Everything stays on this phone. The app has no internet access\n" +
                        "• The text is deleted once you decide\n" +
                        "• One-time passwords are never read as transactions",
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    text = "It only sees alerts that arrive after you switch it on.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(
                    onClick = {
                        onEvent(SmsReviewEvent.SetNotificationSource(true))
                        context.startActivity(BankNotificationListener.settingsIntent())
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Turn on and open settings") }

                if (state.notificationSourceOn && !state.notificationAccessGranted) {
                    Text(
                        text = "Switched on here, but Android has not granted " +
                            "notification access yet - find LocalWallet in that list " +
                            "and enable it.",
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
        Text("Nothing to review", style = MaterialTheme.typography.titleMedium)
        Text(
            text = "New bank alerts show up here as they arrive.",
            style = MaterialTheme.typography.bodySmall,
        )

        // Reconciliation belongs here, after the queue has drained: the wallet
        // can only be compared with the bank once everything the bank told us
        // about has actually been entered.
        state.balanceDrifts.forEach { drift ->
            BalanceCheckCard(drift = drift, state = state, onEvent = onEvent)
        }

        TextButton(onClick = { nav.navigateTo(SmsFormatsScreen) }) {
            Text("Alerts missing? Teach the app your bank's format")
        }
        TextButton(onClick = { onEvent(SmsReviewEvent.SetNotificationSource(false)) }) {
            Text("Stop reading notifications")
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
                text = "Balance check",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "On ${drift.observed} your bank said the account ending " +
                    "${drift.accountHint} held ${drift.currency} ${drift.bankBalance}. " +
                    "${drift.accountName} holds ${drift.currency} ${drift.appBalance} " +
                    "here - a difference of ${drift.currency} ${drift.difference}.",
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
                label = "Category for the adjustment (optional)",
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
                ) { Text("Update balance") }

                TextButton(
                    onClick = { onEvent(SmsReviewEvent.DismissBalance(drift.accountHint)) },
                ) { Text("Not now") }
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

    var amount by remember(pending.sourceId) { mutableStateOf(pending.amount) }
    var title by remember(pending.sourceId) { mutableStateOf(pending.merchant.orEmpty()) }
    var accountId by remember(pending.sourceId) { mutableStateOf<UUID?>(null) }
    var categoryId by remember(pending.sourceId) { mutableStateOf<UUID?>(null) }
    var showRaw by remember(pending.sourceId) { mutableStateOf(false) }

    LaunchedEffect(state.suggestedAccountId, pending.sourceId) {
        if (accountId == null) accountId = state.suggestedAccountId
    }
    LaunchedEffect(state.suggestedCategoryId, pending.sourceId) {
        if (categoryId == null) categoryId = state.suggestedCategoryId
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
                        text = if (isIncome) "Income" else "Expense",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.fillMaxWidth(0.6f))
                    if (lowConfidence) {
                        AssistChip(onClick = {}, label = { Text("Check this one") })
                    }
                }

                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text("Amount${pending.currency?.let { " ($it)" }.orEmpty()}") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                Picker(
                    label = "Account",
                    options = state.accounts.map { it.id to it.name },
                    selectedId = accountId,
                    onSelect = { accountId = it },
                )

                Picker(
                    label = "Category (optional)",
                    options = state.categories.map { it.id to it.name },
                    selectedId = categoryId,
                    onSelect = { categoryId = it },
                )

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                pending.accountHint?.let {
                    Text(
                        text = "Message mentions account ending $it",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }

                if (pending.possibleDuplicate) {
                    Text(
                        text = "This looks like a transaction you already have. " +
                            "Check before adding it.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                // Showing the original message is what turns the parser from a
                // black box into something the user can actually verify.
                TextButton(onClick = { showRaw = !showRaw }) {
                    Text(if (showRaw) "Hide original message" else "Show original message")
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
                            accountId = id,
                            categoryId = categoryId,
                            amount = amount,
                            title = title.takeIf { it.isNotBlank() },
                        ),
                    )
                }
            },
            enabled = accountId != null && amount.toDoubleOrNull() != null,
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Add") }

        OutlinedButton(
            onClick = { onEvent(SmsReviewEvent.Skip) },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Skip") }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = { onEvent(SmsReviewEvent.IgnoreSender) }) {
                Text("Ignore this sender")
            }
            TextButton(onClick = { onEvent(SmsReviewEvent.NotATransaction) }) {
                Text("Not a transaction")
            }
        }

        if (state.remaining > 1) {
            TextButton(
                onClick = { onEvent(SmsReviewEvent.AddAllHighConfidence) },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Add all I'm confident about") }
        }

        state.error?.let {
            Text(
                text = it,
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
