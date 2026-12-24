package com.localwallet.autobackup

import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.localwallet.ui.R

@Immutable
data class AutoBackupState(
    val on: On? = null,
    /** Picked but not turned on yet. */
    val picked: Destination? = null,
    val frequency: Frequency = Frequency.Daily,
    val busy: Boolean = false,
) {
    @Immutable
    data class On(
        val destination: Destination,
        val lastBackup: LastBackup?,
        val problem: BackupProblem?,
    )

    /** [daysAgo] is what matters at a glance; [time] settles any doubt. */
    @Immutable
    data class LastBackup(val daysAgo: Int, val time: String)
}

sealed interface AutoBackupEvent {
    data class PickPlace(val kind: DestinationKind, val uri: Uri) : AutoBackupEvent
    data class SetFrequency(val frequency: Frequency) : AutoBackupEvent
    data class TurnOn(val password: String) : AutoBackupEvent
    data class ChangePassword(val password: String) : AutoBackupEvent
    data object BackUpNow : AutoBackupEvent
    data object TurnOff : AutoBackupEvent
}

@get:StringRes
internal val BackupProblem.text: Int
    get() = when (this) {
        BackupProblem.PlaceGone -> R.string.auto_backup_place_gone
        BackupProblem.PasswordLost -> R.string.auto_backup_password_lost
        BackupProblem.NotSaved -> R.string.auto_backup_not_saved
    }
