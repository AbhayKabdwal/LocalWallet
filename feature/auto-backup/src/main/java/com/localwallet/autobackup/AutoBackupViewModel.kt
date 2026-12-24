package com.localwallet.autobackup

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewModelScope
import com.localwallet.base.time.TimeConverter
import com.localwallet.base.time.TimeProvider
import com.localwallet.base.legacy.getFileName
import com.localwallet.ui.ComposeViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.time.Instant
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.temporal.ChronoUnit
import javax.inject.Inject

@Stable
@HiltViewModel
class AutoBackupViewModel @Inject constructor(
    private val settings: AutoBackupSettings,
    private val vault: PasswordVault,
    private val scheduler: AutoBackupScheduler,
    private val runAutoBackup: RunAutoBackup,
    private val timeProvider: TimeProvider,
    private val timeConverter: TimeConverter,
    @ApplicationContext private val context: Context,
) : ComposeViewModel<AutoBackupState, AutoBackupEvent>() {

    private var state by mutableStateOf(AutoBackupState())

    @Composable
    override fun uiState(): AutoBackupState {
        LaunchedEffect(Unit) { refresh() }
        return state
    }

    override fun onEvent(event: AutoBackupEvent) {
        viewModelScope.launch {
            when (event) {
                is AutoBackupEvent.PickPlace -> pickPlace(event.kind, event.uri)
                is AutoBackupEvent.SetFrequency -> setFrequency(event.frequency)
                is AutoBackupEvent.TurnOn -> turnOn(event.password)
                is AutoBackupEvent.ChangePassword -> changePassword(event.password)
                AutoBackupEvent.BackUpNow -> backUp()
                AutoBackupEvent.TurnOff -> turnOff()
            }
        }
    }

    private suspend fun pickPlace(kind: DestinationKind, uri: Uri) {
        val destination = withContext(Dispatchers.IO) {
            keepAccess(uri)
            Destination(kind = kind, uri = uri, label = label(kind, uri))
        }
        val previous = state.on?.destination
        if (previous == null) {
            state.picked?.let { if (it.uri != uri) giveUpAccess(it.uri) }
            state = state.copy(picked = destination)
        } else {
            settings.setDestination(destination)
            if (previous.uri != uri) giveUpAccess(previous.uri)
            backUp()
        }
    }

    private fun setFrequency(frequency: Frequency) {
        if (frequency == state.frequency) return
        state = state.copy(frequency = frequency)
        if (state.on != null) {
            settings.setFrequency(frequency)
            scheduler.schedule(frequency)
        }
    }

    private suspend fun turnOn(password: String) {
        val destination = state.picked ?: return
        if (!savePassword(password)) return
        settings.setDestination(destination)
        settings.setFrequency(state.frequency)
        scheduler.schedule(state.frequency)
        backUp()
    }

    private suspend fun changePassword(password: String) {
        if (savePassword(password)) backUp()
    }

    private suspend fun savePassword(password: String): Boolean {
        val saved = withContext(Dispatchers.IO) { vault.save(password) }
        if (!saved && state.on != null) settings.failed(BackupProblem.PasswordLost)
        if (!saved) refresh()
        return saved
    }

    private suspend fun backUp() {
        refresh()
        state = state.copy(busy = true)
        runAutoBackup.run()
        refresh()
        state = state.copy(busy = false)
    }

    private fun turnOff() {
        scheduler.cancel()
        state.on?.let { giveUpAccess(it.destination.uri) }
        settings.clear()
        vault.clear()
        state = AutoBackupState()
    }

    private fun refresh() {
        val config = settings.current()
        state = if (config == null) {
            state.copy(on = null)
        } else {
            state.copy(
                on = AutoBackupState.On(
                    destination = config.destination,
                    lastBackup = config.lastSuccess?.let(::lastBackup),
                    problem = config.problem,
                ),
                picked = null,
                frequency = config.frequency,
            )
        }
    }

    private fun lastBackup(at: Instant): AutoBackupState.LastBackup = with(timeConverter) {
        val time = at.toLocalDateTime()
        AutoBackupState.LastBackup(
            daysAgo = ChronoUnit.DAYS.between(time.toLocalDate(), timeProvider.localDateNow()).toInt(),
            time = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT).format(time),
        )
    }

    /** Without this the permission ends with the next restart of the phone. */
    private fun keepAccess(uri: Uri) = try {
        context.contentResolver.takePersistableUriPermission(uri, ACCESS)
    } catch (e: SecurityException) {
        Timber.e(e, "No lasting access to $uri")
    }

    private fun giveUpAccess(uri: Uri) = try {
        context.contentResolver.releasePersistableUriPermission(uri, ACCESS)
    } catch (e: SecurityException) {
        Timber.w(e, "Access to $uri was already gone")
    }

    @Suppress("TooGenericExceptionCaught")
    private fun label(kind: DestinationKind, uri: Uri): String = try {
        when (kind) {
            DestinationKind.File -> context.getFileName(uri)
            DestinationKind.Folder -> context.getFileName(
                DocumentsContract.buildDocumentUriUsingTree(uri, DocumentsContract.getTreeDocumentId(uri))
            )
        }
    } catch (e: Exception) {
        Timber.w(e, "No name for $uri")
        null
    } ?: uri.lastPathSegment.orEmpty()

    private companion object {
        const val ACCESS = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
    }
}
