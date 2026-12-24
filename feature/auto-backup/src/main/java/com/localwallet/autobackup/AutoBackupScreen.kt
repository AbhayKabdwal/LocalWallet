package com.localwallet.autobackup

import androidx.compose.foundation.layout.PaddingValues
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.RadioButton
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.localwallet.design.l0_system.UI
import com.localwallet.design.l0_system.style
import com.localwallet.legacy.ui.component.NewPasswordDialog
import com.localwallet.navigation.navigation
import com.localwallet.navigation.screenScopedViewModel
import com.localwallet.ui.R
import com.localwallet.wallet.ui.theme.components.BackButton
import com.localwallet.wallet.ui.theme.components.WalletIcon

@Composable
fun AutoBackupScreenImpl() {
    val viewModel: AutoBackupViewModel = screenScopedViewModel()
    val nav = navigation()
    val pickFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) {
        if (it != null) viewModel.onEvent(AutoBackupEvent.PickPlace(DestinationKind.Folder, it))
    }
    val pickFile = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) {
        if (it != null) viewModel.onEvent(AutoBackupEvent.PickPlace(DestinationKind.File, it))
    }
    AutoBackupUI(
        state = viewModel.uiState(),
        onEvent = viewModel::onEvent,
        onPickFolder = { pickFolder.launch(null) },
        onPickFile = { pickFile.launch(BackupFiles.SINGLE_FILE_NAME) },
        onBack = { nav.back() },
    )
}

@Composable
internal fun AutoBackupUI(
    state: AutoBackupState,
    onEvent: (AutoBackupEvent) -> Unit,
    onPickFolder: () -> Unit,
    onPickFile: () -> Unit,
    onBack: () -> Unit,
) {
    var newPassword by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(UI.colors.pure)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding(),
    ) {
        Spacer(Modifier.height(16.dp))
        BackButton(modifier = Modifier.padding(start = 20.dp), onClick = onBack)
        Spacer(Modifier.height(16.dp))
        Text(
            modifier = Modifier.padding(horizontal = 24.dp),
            text = stringResource(R.string.auto_backup),
            style = UI.typo.h2.style(color = UI.colors.pureInverse, fontWeight = FontWeight.ExtraBold),
        )
        Spacer(Modifier.height(8.dp))
        Body(
            modifier = Modifier.padding(horizontal = 24.dp),
            text = stringResource(R.string.auto_backup_intro),
        )
        Spacer(Modifier.height(16.dp))

        if (state.on != null) {
            StatusCard(state.on, state.busy, onEvent)
            Spacer(Modifier.height(16.dp))
        }
        PlaceCard(
            destination = state.on?.destination ?: state.picked,
            enabled = !state.busy,
            onPickFolder = onPickFolder,
            onPickFile = onPickFile,
        )
        Spacer(Modifier.height(16.dp))
        FrequencyCard(state.frequency) { onEvent(AutoBackupEvent.SetFrequency(it)) }
        Spacer(Modifier.height(16.dp))
        if (state.on == null) {
            Button(
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth(),
                enabled = state.picked != null,
                onClick = { newPassword = true },
            ) { Text(stringResource(R.string.auto_backup_turn_on)) }
        } else {
            ManageCard(
                enabled = !state.busy,
                onChangePassword = { newPassword = true },
                onTurnOff = { onEvent(AutoBackupEvent.TurnOff) },
            )
        }
        Spacer(Modifier.height(16.dp))
        SyncGuide()
        Spacer(Modifier.height(32.dp))
    }

    if (newPassword) {
        NewPasswordDialog(
            title = stringResource(R.string.auto_backup_password_title),
            description = stringResource(R.string.auto_backup_password_description),
            confirm = stringResource(
                if (state.on == null) R.string.auto_backup_turn_on else R.string.save
            ),
            onDismiss = { newPassword = false },
            onSave = {
                newPassword = false
                onEvent(
                    if (state.on == null) AutoBackupEvent.TurnOn(it) else AutoBackupEvent.ChangePassword(it)
                )
            },
        )
    }
}

@Composable
private fun StatusCard(on: AutoBackupState.On, busy: Boolean, onEvent: (AutoBackupEvent) -> Unit) {
    val last = on.lastBackup
    Card {
        Text(
            text = when {
                busy -> stringResource(R.string.auto_backup_running)
                last == null -> stringResource(R.string.auto_backup_none_yet)
                last.daysAgo <= 0 -> stringResource(R.string.last_backup_today)
                else -> pluralStringResource(R.plurals.last_backup_days_ago, last.daysAgo, last.daysAgo)
            },
            style = UI.typo.b1.style(color = UI.colors.pureInverse, fontWeight = FontWeight.ExtraBold),
        )
        if (last != null && !busy) Muted(last.time)
        if (on.problem != null && !busy) {
            Spacer(Modifier.height(8.dp))
            Body(text = stringResource(on.problem.text), color = UI.colors.red)
        }
        TextButton(
            contentPadding = PaddingValues(),
            enabled = !busy,
            onClick = { onEvent(AutoBackupEvent.BackUpNow) },
        ) { Text(stringResource(R.string.back_up_now)) }
    }
}

@Composable
private fun PlaceCard(
    destination: Destination?,
    enabled: Boolean,
    onPickFolder: () -> Unit,
    onPickFile: () -> Unit,
) {
    Card {
        Heading(stringResource(R.string.auto_backup_where))
        Spacer(Modifier.height(8.dp))
        PlaceRow(
            icon = R.drawable.ic_vue_files_folder,
            title = stringResource(R.string.auto_backup_folder),
            detail = stringResource(R.string.auto_backup_folder_description, BackupFiles.KEEP),
            chosen = destination?.takeIf { it.kind == DestinationKind.Folder }?.label,
            enabled = enabled,
            onClick = onPickFolder,
        )
        PlaceRow(
            icon = R.drawable.ic_vue_weather_cloud,
            title = stringResource(R.string.auto_backup_file),
            detail = stringResource(R.string.auto_backup_file_description),
            chosen = destination?.takeIf { it.kind == DestinationKind.File }?.label,
            enabled = enabled,
            onClick = onPickFile,
        )
    }
}

@Composable
private fun PlaceRow(
    @DrawableRes icon: Int,
    title: String,
    detail: String,
    chosen: String?,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(UI.shapes.r4)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        WalletIcon(modifier = Modifier.size(24.dp), icon = icon, tint = UI.colors.pureInverse)
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Body(text = title, weight = FontWeight.Bold)
            Muted(detail)
            if (chosen != null) {
                Body(
                    text = stringResource(R.string.auto_backup_chosen, chosen),
                    color = UI.colors.primary,
                    weight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun FrequencyCard(frequency: Frequency, onSet: (Frequency) -> Unit) {
    Card {
        Heading(stringResource(R.string.auto_backup_how_often))
        Frequency.entries.forEach { option ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectable(
                        selected = option == frequency,
                        role = Role.RadioButton,
                        onClick = { onSet(option) },
                    )
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(selected = option == frequency, onClick = null)
                Spacer(Modifier.width(12.dp))
                Body(
                    stringResource(
                        when (option) {
                            Frequency.Daily -> R.string.every_day
                            Frequency.Weekly -> R.string.every_week
                        }
                    )
                )
            }
        }
    }
}

@Composable
private fun ManageCard(enabled: Boolean, onChangePassword: () -> Unit, onTurnOff: () -> Unit) {
    Card {
        Heading(stringResource(R.string.password))
        Muted(stringResource(R.string.auto_backup_password_note))
        TextButton(contentPadding = PaddingValues(), enabled = enabled, onClick = onChangePassword) {
            Text(stringResource(R.string.auto_backup_change_password))
        }
        TextButton(contentPadding = PaddingValues(), enabled = enabled, onClick = onTurnOff) {
            Text(stringResource(R.string.auto_backup_turn_off))
        }
    }
}

/** The app has no internet access, so another app has to carry the copies off the phone. */
@Composable
private fun SyncGuide() {
    Card {
        Heading(stringResource(R.string.sync_guide))
        Spacer(Modifier.height(4.dp))
        Body(stringResource(R.string.sync_guide_intro))
        Spacer(Modifier.height(8.dp))
        Guide(stringResource(R.string.sync_guide_drive), stringArrayResource(R.array.sync_guide_drive_steps))
        Guide(stringResource(R.string.sync_guide_github), stringArrayResource(R.array.sync_guide_github_steps))
        Guide(stringResource(R.string.sync_guide_other), stringArrayResource(R.array.sync_guide_other_steps))
        Guide(stringResource(R.string.sync_guide_restore), stringArrayResource(R.array.sync_guide_restore_steps))
        Spacer(Modifier.height(8.dp))
        Muted(stringResource(R.string.sync_guide_note))
    }
}

@Composable
private fun Guide(title: String, steps: Array<String>) {
    var open by remember { mutableStateOf(false) }
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button) { open = !open }
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Body(modifier = Modifier.weight(1f), text = title, weight = FontWeight.Bold)
            WalletIcon(
                modifier = Modifier.rotate(if (open) HALF_TURN else 0f),
                icon = R.drawable.ic_expandarrow,
                tint = UI.colors.pureInverse,
            )
        }
        if (open) {
            steps.forEachIndexed { index, step ->
                Row(Modifier.padding(bottom = 8.dp)) {
                    Body(modifier = Modifier.width(24.dp), text = "${index + 1}.")
                    Body(step)
                }
            }
        }
    }
}

@Composable
private fun Card(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clip(UI.shapes.r4)
            .background(UI.colors.medium)
            .padding(16.dp),
        content = content,
    )
}

@Composable
private fun Heading(text: String) {
    Text(
        text = text,
        style = UI.typo.b2.style(color = UI.colors.pureInverse, fontWeight = FontWeight.ExtraBold),
    )
}

@Composable
private fun Body(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = UI.colors.pureInverse,
    weight: FontWeight = FontWeight.Normal,
) {
    Text(modifier = modifier, text = text, style = UI.typo.nB2.style(color = color, fontWeight = weight))
}

@Composable
private fun Muted(text: String) {
    Text(
        text = text,
        style = UI.typo.nC.style(color = UI.colors.gray, fontWeight = FontWeight.Normal),
    )
}

private const val HALF_TURN = 180f
