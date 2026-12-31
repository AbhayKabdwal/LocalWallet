package com.localwallet.wallet

import com.localwallet.navigation.BillCalendarScreen
import com.localwallet.data.undo.UndoDelete
import com.localwallet.autobackup.AutoBackupScheduler
import com.localwallet.wallet.domain.deprecated.logic.notification.MoneyNotificationsScheduler
import com.localwallet.navigation.RecapScreen
import com.localwallet.navigation.BudgetScreen
import com.localwallet.navigation.AutoBackupScreen
import com.localwallet.navigation.Screen
import com.localwallet.domain.StartScreen
import android.content.Intent
import androidx.biometric.BiometricPrompt
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.localwallet.base.legacy.SharedPrefs
import com.localwallet.base.legacy.Theme
import com.localwallet.base.legacy.stringRes
import com.localwallet.base.model.TransactionType
import com.localwallet.data.db.dao.read.SettingsDao
import com.localwallet.data.repository.LegalRepository
import com.localwallet.domain.theming.AppTheme
import com.localwallet.domain.theming.ThemeRepository
import com.localwallet.frp.test.TestIdlingResource
import com.localwallet.legacy.LocalWalletCtx
import com.localwallet.legacy.utils.ioThread
import com.localwallet.legacy.utils.readOnly
import com.localwallet.navigation.DisclaimerScreen
import com.localwallet.navigation.EditTransactionScreen
import com.localwallet.navigation.MainScreen
import com.localwallet.navigation.Navigation
import com.localwallet.navigation.OnboardingScreen
import com.localwallet.ui.R
import com.localwallet.wallet.domain.deprecated.logic.notification.PlannedPaymentReminderLogic
import com.localwallet.wallet.domain.deprecated.logic.notification.TransactionReminderLogic
import com.localwallet.wallet.domain.deprecated.logic.TopUpRecurringPaymentsUseCase
import com.localwallet.wallet.migrations.MigrationsManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import timber.log.Timber
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject

@HiltViewModel
@Suppress("LongParameterList", "TooManyFunctions")
class RootViewModel @Inject constructor(
    private val walletContext: LocalWalletCtx,
    private val nav: Navigation,
    private val settingsDao: SettingsDao,
    private val sharedPrefs: SharedPrefs,
    private val transactionReminderLogic: TransactionReminderLogic,
    private val plannedPaymentReminderLogic: PlannedPaymentReminderLogic,
    private val moneyNotificationsScheduler: MoneyNotificationsScheduler,
    private val autoBackupScheduler: AutoBackupScheduler,
    private val migrationsManager: MigrationsManager,
    private val topUpRecurringPayments: TopUpRecurringPaymentsUseCase,
    private val legalRepo: LegalRepository,
    themeRepository: ThemeRepository,
    private val undoDelete: UndoDelete,
) : ViewModel() {

    /**
     * The user's appearance settings, applied to both colour systems.
     *
     * Re-exposed from the repository's process-scoped flow rather than
     * collected into `viewModelScope`: see ThemeRepository.themeState.
     */
    val appTheme: StateFlow<AppTheme> = themeRepository.themeState

    companion object {
        const val EXTRA_START_SCREEN = "start_screen_extra"
        const val EXTRA_ADD_TRANSACTION_TYPE = "add_transaction_type_extra"

        const val USER_INACTIVITY_TIME_LIMIT = 60 // Time in seconds
    }

    val undoOffer = undoDelete.offer
    val restoredCount = undoDelete.restoredCount

    fun undo(offer: UndoDelete.Offer) {
        viewModelScope.launch { undoDelete.undo(offer) }
    }

    fun dismissUndo(offer: UndoDelete.Offer) {
        undoDelete.dismiss(offer)
    }

    private var appLockEnabled = false
    private var started = false

    private val _appLocked = MutableStateFlow<Boolean?>(null)
    val appLocked = _appLocked.readOnly()

    fun start(systemDarkMode: Boolean, intent: Intent) {
        viewModelScope.launch {
            TestIdlingResource.increment()

            ioThread {
                val theme = settingsDao.findAll().firstOrNull()?.theme
                    ?: if (systemDarkMode) Theme.DARK else Theme.LIGHT
                walletContext.switchTheme(theme)

                walletContext.initStartDayOfMonthInMemory(sharedPrefs = sharedPrefs)
            }

            TestIdlingResource.decrement()
        }

        // Android restarts the screen when the language, font or display size changes.
        // The user stays where they are then.
        if (started) return
        started = true

        viewModelScope.launch {
            TestIdlingResource.increment()

            ioThread {
                appLockEnabled = sharedPrefs.getBoolean(SharedPrefs.APP_LOCK_ENABLED, false)
                // initial app locked state
                _appLocked.value = appLockEnabled

                if (isOnboardingCompleted()) {
                    navigateOnboardedUser(intent)
                } else {
                    nav.navigateTo(OnboardingScreen)
                }
                if (!legalRepo.isDisclaimerAccepted()) {
                    nav.navigateTo(DisclaimerScreen)
                }
            }

            TestIdlingResource.decrement()
        }

        viewModelScope.launch {
            migrationsManager.executeMigrations()
            topUpRecurringPayments.topUp()
        }
    }

    private fun navigateOnboardedUser(intent: Intent) {
        // Screens can be left from before the app was closed: nothing goes behind the first one.
        nav.resetBackStack()
        if (!handleSpecialStart(intent)) {
            nav.navigateTo(MainScreen)
            transactionReminderLogic.scheduleReminder()
            plannedPaymentReminderLogic.scheduleReminder()
            moneyNotificationsScheduler.schedule()
            autoBackupScheduler.ensureScheduled()
            startScreen(intent)?.let(nav::navigateTo)
        }
    }

    private fun startScreen(intent: Intent): Screen? =
        when (intent.getStringExtra(EXTRA_START_SCREEN)) {
            StartScreen.AutoBackup.name -> AutoBackupScreen
            StartScreen.Budgets.name -> BudgetScreen
            StartScreen.Recap.name -> RecapScreen
            StartScreen.BillCalendar.name -> BillCalendarScreen
            else -> null
        }

    @Suppress("SwallowedException")
    private fun handleSpecialStart(intent: Intent): Boolean {
        val addTrnType: TransactionType? = try {
            intent.getSerializableExtra(EXTRA_ADD_TRANSACTION_TYPE) as? TransactionType
                ?: TransactionType.valueOf(intent.getStringExtra(EXTRA_ADD_TRANSACTION_TYPE) ?: "")
        } catch (e: IllegalArgumentException) {
            null
        }

        if (addTrnType != null) {
            nav.navigateTo(
                EditTransactionScreen(
                    initialTransactionId = null,
                    type = addTrnType
                )
            )

            return true
        }

        return false
    }

    @Suppress("EmptyFunctionBlock")
    fun handleBiometricAuthResult(
        onAuthSuccess: () -> Unit = {}
    ): BiometricPrompt.AuthenticationCallback {
        return object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                Timber.d(stringRes(R.string.authentication_succeeded))
                unlockApp()
                onAuthSuccess()
            }

            override fun onAuthenticationFailed() {
                Timber.d(stringRes(R.string.authentication_failed))
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
            }
        }
    }

    private fun isOnboardingCompleted(): Boolean {
        return sharedPrefs.getBoolean(SharedPrefs.ONBOARDING_COMPLETED, false)
    }

    // App Lock & UserInactivity --------------------------------------------------------------------
    fun isAppLockEnabled(): Boolean {
        return appLockEnabled
    }

    fun isAppLocked(): Boolean {
        // by default we assume that the app is locked
        return appLocked.value ?: true
    }

    fun lockApp() {
        _appLocked.value = true
    }

    fun unlockApp() {
        _appLocked.value = false
    }

    private val userInactiveTime = AtomicLong(0)
    private var userInactiveJob: Job? = null

    @Suppress("MagicNumber")
    fun startUserInactiveTimeCounter() {
        if (userInactiveJob != null && userInactiveJob!!.isActive) return

        userInactiveJob = viewModelScope.launch(Dispatchers.IO) {
            while (userInactiveTime.get() < USER_INACTIVITY_TIME_LIMIT &&
                userInactiveJob != null && !userInactiveJob?.isCancelled!!
            ) {
                delay(1000)
                userInactiveTime.incrementAndGet()
            }

            if (!isAppLocked()) {
                lockApp()
            }

            cancel()
        }
    }

    fun checkUserInactiveTimeStatus() {
        if (userInactiveTime.get() < USER_INACTIVITY_TIME_LIMIT) {
            if (userInactiveJob != null && userInactiveJob?.isCancelled == false) {
                userInactiveJob?.cancel()
                resetUserInactiveTimer()
            }
        }
    }

    fun resetUserInactiveTimer() {
        userInactiveTime.set(0)
    }
}
