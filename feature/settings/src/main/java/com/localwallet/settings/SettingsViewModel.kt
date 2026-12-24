package com.localwallet.settings

import java.time.temporal.ChronoUnit
import com.localwallet.base.time.TimeConverter
import com.localwallet.base.time.TimeProvider
import com.localwallet.autobackup.AutoBackupSettings
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.viewModelScope
import arrow.core.Either
import com.localwallet.base.legacy.SharedPrefs
import com.localwallet.base.legacy.Theme
import com.localwallet.base.legacy.getFileName
import com.localwallet.base.legacy.refreshWidget
import com.localwallet.data.backup.BackupDataUseCase
import com.localwallet.data.backup.PasswordProtectedFile
import com.localwallet.data.db.dao.read.SettingsDao
import com.localwallet.data.db.dao.write.WriteSettingsDao
import com.localwallet.data.file.FileSystem
import com.localwallet.domain.RootScreen
import com.localwallet.domain.theming.ThemeMode
import com.localwallet.domain.theming.ThemeRepository
import com.localwallet.domain.usecase.csv.ExportCsvUseCase
import com.localwallet.frp.monad.Res
import com.localwallet.legacy.LocalWalletCtx
import com.localwallet.legacy.LogoutLogic
import com.localwallet.legacy.domain.action.settings.UpdateSettingsAct
import com.localwallet.legacy.utils.getISOFormattedDateTime
import com.localwallet.legacy.utils.ioThread
import com.localwallet.legacy.utils.timeNowUTC
import com.localwallet.ui.ComposeViewModel
import com.localwallet.ui.R
import com.localwallet.wallet.domain.action.global.StartDayOfMonthAct
import com.localwallet.wallet.domain.action.global.UpdateStartDayOfMonthAct
import com.localwallet.wallet.domain.action.settings.SettingsAct
import com.localwallet.widget.balance.SpendingWidgetReceiver
import com.localwallet.widget.balance.WalletBalanceWidgetReceiver
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.launch
import java.io.IOException
import java.io.InputStream
import javax.inject.Inject

@Stable
@SuppressLint("StaticFieldLeak")
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsDao: SettingsDao,
    private val walletContext: LocalWalletCtx,
    private val logoutLogic: LogoutLogic,
    private val sharedPrefs: SharedPrefs,
    private val backupDataUseCase: BackupDataUseCase,
    private val startDayOfMonthAct: StartDayOfMonthAct,
    private val updateStartDayOfMonthAct: UpdateStartDayOfMonthAct,
    private val settingsAct: SettingsAct,
    private val updateSettingsAct: UpdateSettingsAct,
    private val settingsWriter: WriteSettingsDao,
    private val exportCsvUseCase: ExportCsvUseCase,
    private val themeRepository: ThemeRepository,
    private val fileSystem: FileSystem,
    private val autoBackupSettings: AutoBackupSettings,
    private val timeProvider: TimeProvider,
    private val timeConverter: TimeConverter,
    @ApplicationContext private val context: Context
) : ComposeViewModel<SettingsState, SettingsEvent>() {

    private val currencyCode = mutableStateOf("")
    private val name = mutableStateOf("")
    private val currentTheme = mutableStateOf<Theme>(Theme.AUTO)
    private val lockApp = mutableStateOf(false)
    private val showNotifications = mutableStateOf(true)
    private val hideCurrentBalance = mutableStateOf(false)
    private val hideIncome = mutableStateOf(false)
    private val treatTransfersAsIncomeExpense = mutableStateOf(false)
    private val startDateOfMonth = mutableIntStateOf(1)
    private val progressState = mutableStateOf(false)
    private val autoBackup = mutableStateOf<AutoBackupStatus>(AutoBackupStatus.Off)
    private val unlockPrompt = mutableStateOf<UnlockPrompt?>(null)
    private var protectedFile: ProtectedFile? = null

    @Composable
    override fun uiState(): SettingsState {
        LaunchedEffect(Unit) {
            onStart()
        }

        return SettingsState(
            currencyCode = getCurrencyCode(),
            name = getName(),
            currentTheme = getCurrentTheme(),
            lockApp = getLockApp(),
            showNotifications = getShowNotifications(),
            hideCurrentBalance = getHideCurrentBalance(),
            treatTransfersAsIncomeExpense = getTreatTransfersAsIncomeExpense(),
            startDateOfMonth = getStartDateOfMonth(),
            progressState = getProgressState(),
            hideIncome = getHideIncome(),
            languageOptionVisible = isLanguageOptionVisible(),
            autoBackup = autoBackup.value,
            unlockPrompt = unlockPrompt.value,
        )
    }

    private suspend fun onStart() {
        autoBackup.value = autoBackupStatus()
        initializeCurrency()
        initializeName()
        initializeCurrentTheme()
        initializeLockApp()
        initializeShowNotifications()
        initializeHideCurrentBalance()
        initializeHideIncome()
        initializeTransfersAsIncomeExpense()
        initializeStartDateOfMonth()
    }

    private fun autoBackupStatus(): AutoBackupStatus {
        val config = autoBackupSettings.current() ?: return AutoBackupStatus.Off
        if (config.problem != null) return AutoBackupStatus.Failing
        val last = config.lastSuccess?.let { with(timeConverter) { it.toLocalDate() } }
        return AutoBackupStatus.On(
            last?.let { ChronoUnit.DAYS.between(it, timeProvider.localDateNow()).toInt() }
        )
    }

    private suspend fun initializeCurrency() {
        val settings = ioThread {
            settingsDao.findFirst()
        }

        currencyCode.value = settings.currency
    }

    private suspend fun initializeName() {
        val settings = ioThread {
            settingsDao.findFirst()
        }

        name.value = settings.name
    }

    private suspend fun initializeCurrentTheme() {
        // The applied mode lives in the new theming system; mirror it onto the
        // legacy enum the button renders with.
        currentTheme.value = themeRepository.current().mode.toLegacyTheme()
    }

    private fun initializeLockApp() {
        lockApp.value = sharedPrefs.getBoolean(SharedPrefs.APP_LOCK_ENABLED, false)
    }

    private fun initializeShowNotifications() {
        showNotifications.value = sharedPrefs.getBoolean(
            SharedPrefs.SHOW_NOTIFICATIONS, true
        )
    }

    private fun initializeHideCurrentBalance() {
        hideCurrentBalance.value =
            sharedPrefs.getBoolean(SharedPrefs.HIDE_CURRENT_BALANCE, false)
    }

    private fun initializeHideIncome() {
        hideIncome.value =
            sharedPrefs.getBoolean(SharedPrefs.HIDE_INCOME, false)
    }

    private fun initializeTransfersAsIncomeExpense() {
        treatTransfersAsIncomeExpense.value =
            sharedPrefs.getBoolean(SharedPrefs.TRANSFERS_AS_INCOME_EXPENSE, false)
    }

    private suspend fun initializeStartDateOfMonth() {
        startDateOfMonth.intValue = startDayOfMonthAct(Unit)
    }

    @Composable
    private fun getCurrencyCode(): String {
        return currencyCode.value
    }

    @Composable
    private fun getName(): String {
        return name.value
    }

    @Composable
    private fun getCurrentTheme(): Theme {
        return currentTheme.value
    }

    @Composable
    private fun getLockApp(): Boolean {
        return lockApp.value
    }

    @Composable
    private fun getShowNotifications(): Boolean {
        return showNotifications.value
    }

    @Composable
    private fun getHideCurrentBalance(): Boolean {
        return hideCurrentBalance.value
    }

    @Composable
    private fun getHideIncome(): Boolean {
        return hideIncome.value
    }

    @Composable
    private fun getTreatTransfersAsIncomeExpense(): Boolean {
        return treatTransfersAsIncomeExpense.value
    }

    @Composable
    private fun getStartDateOfMonth(): String {
        return startDateOfMonth.intValue.toString()
    }

    @Composable
    private fun getProgressState(): Boolean {
        return progressState.value
    }

    private fun isLanguageOptionVisible(): Boolean {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    }

    override fun onEvent(event: SettingsEvent) {
        when (event) {
            is SettingsEvent.SetCurrency -> setCurrency(event.newCurrency)
            is SettingsEvent.SetName -> setName(event.newName)
            is SettingsEvent.ExportToCsv -> exportToCSV(event.rootScreen, event.password)
            is SettingsEvent.BackupData -> exportToZip(event.rootScreen, event.password)
            SettingsEvent.OpenProtectedFile -> openProtectedFile()
            is SettingsEvent.SubmitFilePassword -> unlockProtectedFile(event.password)
            SettingsEvent.CancelProtectedFile -> closeProtectedFile()
            SettingsEvent.SwitchTheme -> switchTheme()
            is SettingsEvent.SetLockApp -> setLockApp(event.lockApp)
            is SettingsEvent.SetShowNotifications -> setShowNotifications(event.showNotifications)
            is SettingsEvent.SetHideCurrentBalance -> setHideCurrentBalance(
                event.hideCurrentBalance
            )

            is SettingsEvent.SetHideIncome -> setHideIncome(
                event.hideIncome
            )

            is SettingsEvent.SetTransfersAsIncomeExpense -> setTransfersAsIncomeExpense(
                event.treatTransfersAsIncomeExpense
            )

            is SettingsEvent.SetStartDateOfMonth -> setStartDateOfMonth(event.startDate)

            SettingsEvent.DeleteAllUserData -> deleteAllUserData()
            SettingsEvent.SwitchLanguage -> switchLanguage()
        }
    }

    private fun setCurrency(newCurrency: String) {
        currencyCode.value = newCurrency

        viewModelScope.launch {
            ioThread {
                settingsWriter.save(
                    settingsDao.findFirst().copy(
                        currency = newCurrency
                    )
                )
            }
        }
    }

    private fun setName(newName: String) {
        name.value = newName

        viewModelScope.launch {
            ioThread {
                settingsWriter.save(
                    settingsDao.findFirst().copy(
                        name = newName
                    )
                )
            }
        }
    }

    private fun exportToCSV(rootScreen: RootScreen, password: String?) {
        export(
            fileName = "LocalWalletExport_${timeNowUTC().getISOFormattedDateTime()}.csv",
            password = password,
            save = { uri -> exportCsvUseCase.exportToFile(outputFile = uri, password = password) },
            onSaved = { uri ->
                if (password == null) {
                    rootScreen.shareCSVFile(uri)
                } else {
                    rootScreen.shareProtectedFile(uri)
                }
            },
        )
    }

    private fun exportToZip(rootScreen: RootScreen, password: String?) {
        export(
            fileName = "LocalWalletBackup_${timeNowUTC().getISOFormattedDateTime()}.zip",
            password = password,
            save = { uri -> backupDataUseCase.exportToFile(zipFileUri = uri, password = password) },
            onSaved = { uri ->
                sharedPrefs.putBoolean(SharedPrefs.DATA_BACKUP_COMPLETED, true)
                walletContext.dataBackupCompleted = true
                if (password == null) {
                    rootScreen.shareZipFile(uri)
                } else {
                    rootScreen.shareProtectedFile(uri)
                }
            },
        )
    }

    private fun export(
        fileName: String,
        password: String?,
        save: suspend (Uri) -> Either<FileSystem.Failure, Unit>,
        onSaved: (Uri) -> Unit,
    ) {
        val extension = if (password != null) PasswordProtectedFile.EXTENSION else ""
        walletContext.createNewFile(fileName + extension) { uri ->
            viewModelScope.launch {
                progressState.value = true
                val result = try {
                    save(uri)
                } finally {
                    progressState.value = false
                }
                result.fold(
                    ifLeft = { toast(R.string.file_not_saved) },
                    ifRight = { onSaved(uri) },
                )
            }
        }
    }

    private class ProtectedFile(val name: String?, val uri: Uri)

    private fun openProtectedFile() {
        walletContext.openFile { uri ->
            viewModelScope.launch {
                val file = ioThread {
                    ProtectedFile(name = context.getFileName(uri), uri = uri)
                }
                when {
                    ioThread { fileSystem.open(uri).onRight { it.close() }.isLeft() } ->
                        toast(R.string.file_not_read)

                    !ioThread { fileSystem.isProtected(uri) } ->
                        toast(R.string.file_not_protected)

                    else -> {
                        protectedFile = file
                        unlockPrompt.value = UnlockPrompt(wrongPassword = false, busy = false)
                    }
                }
            }
        }
    }

    private fun unlockProtectedFile(password: String) {
        val file = protectedFile ?: return
        unlockPrompt.value = UnlockPrompt(wrongPassword = false, busy = true)
        viewModelScope.launch {
            val opened = ioThread { decrypting(file.uri, password)?.close() != null }
            if (opened) {
                closeProtectedFile()
                saveUnlocked(file, password)
            } else {
                unlockPrompt.value = UnlockPrompt(wrongPassword = true, busy = false)
            }
        }
    }

    private fun decrypting(uri: Uri, password: String): InputStream? = fileSystem.open(uri).getOrNull()
        ?.let { PasswordProtectedFile.decrypting(it, password).getOrNull() }

    private fun saveUnlocked(file: ProtectedFile, password: String) {
        val name = file.name?.removeSuffix(PasswordProtectedFile.EXTENSION) ?: "LocalWallet"
        walletContext.createNewFile(name) { uri ->
            viewModelScope.launch {
                val saved = ioThread {
                    fileSystem.write(uri) { out ->
                        val content = decrypting(file.uri, password) ?: throw IOException("Can't open it again.")
                        content.use { it.copyTo(out) }
                    }
                }
                toast(
                    if (saved.isRight()) R.string.unlocked_file_saved else R.string.file_not_saved
                )
            }
        }
    }

    private fun closeProtectedFile() {
        protectedFile = null
        unlockPrompt.value = null
    }

    private fun toast(@StringRes text: Int) {
        Toast.makeText(context, text, Toast.LENGTH_LONG).show()
    }

    private fun switchTheme() {
        viewModelScope.launch {
            // Drive the new theming system that actually paints the app; keep the
            // legacy Settings copy in step for backups and the old design layer.
            val next = themeRepository.current().mode.next()
            themeRepository.update { it.copy(mode = next) }

            val legacy = next.toLegacyTheme()
            updateSettingsAct(settingsAct.getSettings().copy(theme = legacy))
            walletContext.switchTheme(legacy)
            currentTheme.value = legacy
        }
    }

    private fun ThemeMode.next(): ThemeMode = when (this) {
        ThemeMode.Light -> ThemeMode.Dark
        ThemeMode.Dark -> ThemeMode.Amoled
        ThemeMode.Amoled -> ThemeMode.SystemAuto
        ThemeMode.SystemAuto -> ThemeMode.Light
    }

    private fun ThemeMode.toLegacyTheme(): Theme = when (this) {
        ThemeMode.Light -> Theme.LIGHT
        ThemeMode.Dark -> Theme.DARK
        ThemeMode.Amoled -> Theme.AMOLED_DARK
        ThemeMode.SystemAuto -> Theme.AUTO
    }

    private fun setLockApp(lock: Boolean) {
        lockApp.value = lock

        viewModelScope.launch {
            sharedPrefs.putBoolean(SharedPrefs.APP_LOCK_ENABLED, lock)
            refreshWidget(WalletBalanceWidgetReceiver::class.java)
            refreshWidget(SpendingWidgetReceiver::class.java)
        }
    }

    private fun setShowNotifications(notificationsShow: Boolean) {
        showNotifications.value = notificationsShow

        viewModelScope.launch {
            sharedPrefs.putBoolean(SharedPrefs.SHOW_NOTIFICATIONS, notificationsShow)
        }
    }

    private fun setHideCurrentBalance(hideBalance: Boolean) {
        hideCurrentBalance.value = hideBalance

        viewModelScope.launch {
            sharedPrefs.putBoolean(SharedPrefs.HIDE_CURRENT_BALANCE, hideBalance)
        }
    }

    private fun setHideIncome(isHideIncome: Boolean) {
        hideIncome.value = isHideIncome

        viewModelScope.launch {
            sharedPrefs.putBoolean(SharedPrefs.HIDE_INCOME, isHideIncome)
        }
    }

    private fun setTransfersAsIncomeExpense(setTransfersAsIncomeExpense: Boolean) {
        treatTransfersAsIncomeExpense.value = setTransfersAsIncomeExpense

        viewModelScope.launch {
            sharedPrefs.putBoolean(
                SharedPrefs.TRANSFERS_AS_INCOME_EXPENSE,
                treatTransfersAsIncomeExpense.value
            )
        }
    }

    private fun setStartDateOfMonth(startDate: Int) {
        viewModelScope.launch {
            when (val res = updateStartDayOfMonthAct(startDate)) {
                is Res.Err -> {}
                is Res.Ok -> {
                    startDateOfMonth.intValue = res.data
                }
            }
        }
    }

    private fun deleteAllUserData() {
        viewModelScope.launch {
            logout()
        }
    }

    private fun logout() {
        viewModelScope.launch {
            logoutLogic.logout()
        }
    }

    private fun switchLanguage() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val intent = Intent(Settings.ACTION_APP_LOCALE_SETTINGS)
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            intent.data = Uri.fromParts("package", context.packageName, null)
            context.applicationContext.startActivity(intent)
        }
    }
}
