package com.localwallet.autobackup

import android.content.Context
import com.localwallet.base.time.TimeProvider
import com.localwallet.data.backup.BackupDataUseCase
import com.localwallet.data.backup.PasswordProtectedFile
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import javax.inject.Inject

class RunAutoBackup @Inject constructor(
    private val settings: AutoBackupSettings,
    private val vault: PasswordVault,
    private val backup: BackupDataUseCase,
    private val place: BackupPlace,
    private val timeProvider: TimeProvider,
    @ApplicationContext private val context: Context,
) {
    /** The problem, or null when a backup was saved or none was due. */
    suspend fun run(): BackupProblem? = withContext(Dispatchers.IO) {
        lock.withLock {
            val config = settings.current() ?: return@withLock null
            // Never replace a good backup with one of an empty wallet.
            if (!backup.hasData()) return@withLock null

            val problem = attempt(config)
            if (problem == null) settings.saved(timeProvider.utcNow()) else settings.failed(problem)
            problem
        }
    }

    @Suppress("TooGenericExceptionCaught")
    private suspend fun attempt(config: AutoBackupConfig): BackupProblem? {
        val password = vault.load() ?: return BackupProblem.PasswordLost
        // Finished and checked here first (it's encrypted already), so that a
        // failure half way doesn't cost the copy in the user's folder.
        val file = File(context.cacheDir, "auto-backup.tmp")
        return try {
            backup.export(file.outputStream(), password)
            checkOpens(file, password)
            place.save(file, config.destination, BackupFiles.name(timeProvider.localNow()))
            null
        } catch (e: CancellationException) {
            throw e
        } catch (e: SecurityException) {
            Timber.e(e, "Automatic backup failed")
            BackupProblem.PlaceGone
        } catch (e: FileNotFoundException) {
            Timber.e(e, "Automatic backup failed")
            BackupProblem.PlaceGone
        } catch (e: Exception) {
            Timber.e(e, "Automatic backup failed")
            // Android reports a deleted folder as an illegal argument.
            if (e is IllegalArgumentException) BackupProblem.PlaceGone else BackupProblem.NotSaved
        } finally {
            file.delete()
        }
    }

    private fun checkOpens(file: File, password: String) {
        val content = PasswordProtectedFile.decrypting(file.inputStream(), password).getOrNull()
            ?: throw IOException("The new backup doesn't open.")
        content.use {
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            while (it.read(buffer) != -1) Unit
        }
    }

    private companion object {
        /** "Back up now" while a scheduled one runs must not write the same file. */
        val lock = Mutex()
    }
}
