package com.localwallet.autobackup

import android.net.Uri
import com.localwallet.base.legacy.SharedPrefs
import java.time.Instant
import javax.inject.Inject

enum class DestinationKind { Folder, File }

data class Destination(val kind: DestinationKind, val uri: Uri, val label: String)

enum class Frequency(val days: Long) { Daily(1), Weekly(7) }

enum class BackupProblem {
    /** The folder or file was deleted, or access to it was taken away. */
    PlaceGone,

    /** The phone's key storage was reset, so the saved password can't be read. */
    PasswordLost,
    NotSaved,
}

data class AutoBackupConfig(
    val destination: Destination,
    val frequency: Frequency,
    val lastSuccess: Instant?,
    /** Set when the latest attempt failed. */
    val problem: BackupProblem?,
)

/** Kept in the shared preferences, so deleting all data also turns backups off. */
class AutoBackupSettings @Inject constructor(private val prefs: SharedPrefs) {

    fun current(): AutoBackupConfig? {
        val uri = prefs.getString(URI, null) ?: return null
        return AutoBackupConfig(
            destination = Destination(
                kind = enumOrNull<DestinationKind>(KIND) ?: return null,
                uri = Uri.parse(uri),
                label = prefs.getString(LABEL, null).orEmpty(),
            ),
            frequency = enumOrNull<Frequency>(FREQUENCY) ?: Frequency.Daily,
            lastSuccess = prefs.getLong(LAST_SUCCESS, 0).takeIf { it > 0 }?.let(Instant::ofEpochMilli),
            problem = enumOrNull<BackupProblem>(PROBLEM),
        )
    }

    fun setDestination(destination: Destination) {
        prefs.putString(KIND, destination.kind.name)
        prefs.putString(LABEL, destination.label)
        prefs.putString(URI, destination.uri.toString())
        // What was saved elsewhere says nothing about this place.
        prefs.remove(LAST_SUCCESS)
        prefs.remove(PROBLEM)
    }

    fun setFrequency(frequency: Frequency) = prefs.putString(FREQUENCY, frequency.name)

    fun saved(at: Instant) {
        prefs.putLong(LAST_SUCCESS, at.toEpochMilli())
        prefs.remove(PROBLEM)
        prefs.putBoolean(SharedPrefs.DATA_BACKUP_COMPLETED, true)
    }

    fun failed(problem: BackupProblem) = prefs.putString(PROBLEM, problem.name)

    fun clear() = listOf(URI, KIND, LABEL, FREQUENCY, LAST_SUCCESS, PROBLEM).forEach(prefs::remove)

    private inline fun <reified T : Enum<T>> enumOrNull(key: String): T? =
        prefs.getString(key, null)?.let { name -> enumValues<T>().firstOrNull { it.name == name } }

    private companion object {
        const val URI = "auto_backup_uri"
        const val KIND = "auto_backup_kind"
        const val LABEL = "auto_backup_label"
        const val FREQUENCY = "auto_backup_frequency"
        const val LAST_SUCCESS = "auto_backup_last_success"
        const val PROBLEM = "auto_backup_problem"
    }
}
