package com.localwallet.importdata.csvimport

import android.content.Context
import android.net.Uri
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.localwallet.frp.test.TestIdlingResource
import com.localwallet.legacy.domain.deprecated.logic.csv.CSVImporter
import com.localwallet.legacy.domain.deprecated.logic.csv.model.ImportType
import com.localwallet.data.backup.BackupDataUseCase
import com.localwallet.data.backup.PasswordProtectedFile
import com.localwallet.legacy.utils.asLiveData
import com.localwallet.legacy.utils.ioThread
import com.localwallet.legacy.utils.uiThread
import com.localwallet.base.legacy.getFileName
import com.localwallet.navigation.ImportScreen
import com.localwallet.navigation.Navigation
import com.localwallet.onboarding.viewmodel.OnboardingViewModel
import com.localwallet.wallet.domain.deprecated.logic.csv.CSVMapper
import com.localwallet.wallet.domain.deprecated.logic.csv.CSVNormalizer
import com.localwallet.data.file.FileSystem
import com.localwallet.data.backup.ImportResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.launch
import timber.log.Timber
import java.io.IOException
import java.io.InputStream
import java.nio.charset.Charset
import javax.inject.Inject
import kotlin.math.roundToInt

@HiltViewModel
class ImportViewModel @Inject constructor(
    private val walletContext: com.localwallet.legacy.LocalWalletCtx,
    private val nav: Navigation,
    private val fileReader: FileSystem,
    private val csvNormalizer: CSVNormalizer,
    private val csvMapper: CSVMapper,
    private val csvImporter: CSVImporter,
    private val backupDataUseCase: BackupDataUseCase
) : ViewModel() {
    private val _importStep = MutableLiveData<ImportStep>()
    val importStep = _importStep.asLiveData()

    private val _importType = MutableLiveData<ImportType>()
    val importType = _importType.asLiveData()

    private val _importProgressPercent = MutableLiveData<Int>()
    val importProgressPercent = _importProgressPercent.asLiveData()

    private val _importResult = MutableLiveData<ImportResult>()
    val importResult = _importResult.asLiveData()

    private val _passwordPrompt = MutableLiveData<PasswordPrompt?>()

    /** Set while a protected file waits for its password. */
    val passwordPrompt = _passwordPrompt.asLiveData()

    private var protectedFile: Uri? = null

    fun start(screen: ImportScreen) {
        nav.onBackPressed[screen] = {
            when (importStep.value) {
                ImportStep.IMPORT_FROM -> false
                ImportStep.INSTRUCTIONS -> {
                    _importStep.value = ImportStep.IMPORT_FROM
                    true
                }

                ImportStep.LOADING -> {
                    // do nothing, disable back
                    true
                }

                ImportStep.RESULT -> {
                    _importStep.value = ImportStep.IMPORT_FROM
                    true
                }

                null -> false
            }
        }
    }

    fun uploadFile(context: Context) {
        val importType = importType.value ?: return

        walletContext.openFile { fileUri ->
            viewModelScope.launch {
                if (ioThread { fileReader.isProtected(fileUri) }) {
                    protectedFile = fileUri
                    _passwordPrompt.value = PasswordPrompt(wrongPassword = false, busy = false)
                } else if (hasCSVExtension(context, fileUri)) {
                    val charset = when (importType) {
                        ImportType.LOCAL_WALLET, ImportType.IVY_WALLET -> Charsets.UTF_16
                        else -> Charsets.UTF_8
                    }
                    import { importCsv(readText(fileUri, charset), importType) }
                } else {
                    import {
                        backupDataUseCase.importBackupFile(fileUri, onProgress = ::showProgress)
                    }
                }
            }
        }
    }

    fun submitPassword(password: String) {
        val file = protectedFile ?: return
        _passwordPrompt.value = PasswordPrompt(wrongPassword = false, busy = true)
        viewModelScope.launch {
            val content = ioThread {
                fileReader.open(file).getOrNull()
                    ?.let { PasswordProtectedFile.decrypting(it, password).getOrNull() }
                    ?.buffered()
            }
            if (content == null) {
                _passwordPrompt.value = PasswordPrompt(wrongPassword = true, busy = false)
                return@launch
            }
            cancelPassword()
            // Only this app writes protected files, so the content is one of
            // its own two kinds whatever the file has been renamed to.
            import {
                ioThread {
                    content.use {
                        if (backupDataUseCase.isBackup(it)) {
                            backupDataUseCase.importBackup(it, onProgress = ::showProgress)
                        } else {
                            importCsv(it.readTextOrEmpty(), ImportType.LOCAL_WALLET)
                        }
                    }
                }
            }
        }
    }

    fun cancelPassword() {
        protectedFile = null
        _passwordPrompt.value = null
    }

    private suspend fun import(block: suspend () -> ImportResult) {
        TestIdlingResource.increment()
        _importStep.value = ImportStep.LOADING
        _importResult.value = block()
        _importStep.value = ImportStep.RESULT
        TestIdlingResource.decrement()
    }

    private suspend fun readText(uri: Uri, charset: Charset): String = ioThread {
        fileReader.readBytes(uri).getOrNull()?.toString(charset).orEmpty()
    }

    private fun InputStream.readTextOrEmpty(): String = try {
        readBytes().toString(Charsets.UTF_16)
    } catch (e: IOException) {
        Timber.e(e, "Damaged protected file")
        ""
    }

    private suspend fun showProgress(progress: Double) = uiThread {
        _importProgressPercent.value = (progress * PERCENT).roundToInt()
    }

    @OptIn(ExperimentalStdlibApi::class)
    private suspend fun importCsv(
        rawCSV: String,
        importType: ImportType,
    ): ImportResult = ioThread {
        if (rawCSV.isBlank()) return@ioThread nothingImported()

        val normalizedCSV = csvNormalizer.normalize(
            // The importer splits on "\n" alone.
            rawCSV = rawCSV.removePrefix(BYTE_ORDER_MARK).lineSequence().joinToString("\n"),
            importType = importType
        )

        val mapping = csvMapper.mapping(
            type = importType,
            headerRow = normalizedCSV.split("\n").getOrNull(0)
        )

        try {
            val result = csvImporter.import(
                csv = normalizedCSV,
                rowMapping = mapping,
                onProgress = ::showProgress,
            )

            if (result.failedRows.isNotEmpty()) {
                Timber.e("Import failed rows: ${result.failedRows}")
            }

            result
        } catch (e: Exception) {
            Timber.e(e, "CSV import failed")
            nothingImported()
        }
    }

    private fun nothingImported() = ImportResult(
        rowsFound = 0,
        transactionsImported = 0,
        accountsImported = 0,
        categoriesImported = 0,
        failedRows = persistentListOf()
    )

    fun setImportType(importType: ImportType) {
        _importType.value = importType
        _importStep.value = ImportStep.INSTRUCTIONS
    }

    fun skip(
        screen: ImportScreen,
        onboardingViewModel: OnboardingViewModel
    ) {
        if (screen.launchedFromOnboarding) {
            onboardingViewModel.importSkip()
        }

        nav.back()
        resetState()
    }

    fun finish(
        screen: ImportScreen,
        onboardingViewModel: OnboardingViewModel
    ) {
        if (screen.launchedFromOnboarding) {
            val importSuccess = importResult.value?.transactionsImported?.let { it > 0 } ?: false
            onboardingViewModel.importFinished(
                success = importSuccess
            )
        }

        nav.back()
        resetState()
    }

    private fun resetState() {
        _importStep.value = ImportStep.IMPORT_FROM
    }

    private suspend fun hasCSVExtension(
        context: Context,
        fileUri: Uri
    ): Boolean = ioThread {
        val fileName = context.getFileName(fileUri)
        fileName?.endsWith(suffix = ".csv", ignoreCase = true) ?: false
    }

    private companion object {
        const val PERCENT = 100
        const val BYTE_ORDER_MARK = "\uFEFF"
    }
}

data class PasswordPrompt(
    val wrongPassword: Boolean,
    val busy: Boolean,
)
