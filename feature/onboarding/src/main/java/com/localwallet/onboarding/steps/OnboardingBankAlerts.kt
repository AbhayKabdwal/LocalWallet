package com.localwallet.onboarding.steps

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.platform.LocalLifecycleOwner
import com.localwallet.smsimport.notifications.BankNotificationListener
import com.localwallet.ui.R

@Composable
fun OnboardingBankAlerts(
    onTurnOn: () -> Unit,
    onDone: () -> Unit,
    onSkip: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var granted by remember { mutableStateOf(BankNotificationListener.isGranted(context)) }
    // Android doesn't say when access changes, only that the user came back.
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) granted = BankNotificationListener.isGranted(context)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    BankAlertsStep(
        granted = granted,
        onTurnOn = {
            onTurnOn()
            context.startActivity(BankNotificationListener.settingsIntent())
        },
        onDone = {
            onTurnOn()
            onDone()
        },
        onSkip = onSkip,
    )
}

/** Shows what the user gets before Android's own warning asks them to decide. */
@Composable
internal fun BankAlertsStep(
    granted: Boolean,
    onTurnOn: () -> Unit,
    onDone: () -> Unit,
    onSkip: () -> Unit,
) {
    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp),
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Spacer(Modifier.height(32.dp))
                Text(
                    text = stringResource(R.string.bank_alerts_title),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Black,
                )
                Text(stringResource(R.string.bank_alerts_description))
                Example()
                Text(
                    text = stringResource(R.string.bank_alerts_privacy),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = stringResource(
                        if (granted) R.string.bank_alerts_granted else R.string.bank_alerts_warning,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = if (granted) onDone else onTurnOn,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(if (granted) R.string.finish else R.string.bank_alerts_turn_on))
            }
            TextButton(onClick = onSkip, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.bank_alerts_skip))
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun Example() {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.bank_alerts_example),
            style = MaterialTheme.typography.labelLarge,
        )
        Card(modifier = Modifier.fillMaxWidth()) {
            Text(
                modifier = Modifier.padding(16.dp),
                text = stringResource(R.string.bank_alerts_example_message),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        Text(
            text = stringResource(R.string.bank_alerts_becomes),
            style = MaterialTheme.typography.labelLarge,
        )
        Card(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    modifier = Modifier.weight(1f, fill = false),
                    text = stringResource(R.string.bank_alerts_example_shop),
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = stringResource(R.string.bank_alerts_example_amount),
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}
