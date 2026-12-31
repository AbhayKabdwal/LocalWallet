package com.localwallet.wallet

import com.localwallet.widget.balance.MoneyWidgets
import androidx.compose.runtime.CompositionLocalProvider
import com.localwallet.legacy.ui.component.transaction.LocalRoomyTransactions
import com.localwallet.domain.features.Features
import com.localwallet.ui.component.slideIn
import com.localwallet.navigation.Screen
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import kotlinx.coroutines.flow.combine
import com.localwallet.wallet.ui.UndoBar
import com.localwallet.navigation.EditTransactionScreen
import com.localwallet.navigation.EditPlannedScreen
import androidx.compose.ui.zIndex
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.key
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Box
import androidx.activity.BackEventCompat
import kotlinx.coroutines.launch
import androidx.lifecycle.lifecycleScope
import com.localwallet.wallet.domain.deprecated.logic.notification.MoneyNotifications
import android.Manifest
import android.app.StatusBarManager
import android.appwidget.AppWidgetManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.DocumentsContract
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.timepicker.MaterialTimePicker
import com.google.android.material.timepicker.TimeFormat
import com.localwallet.WalletNavGraph
import com.localwallet.base.time.TimeConverter
import com.localwallet.base.time.TimeProvider
import com.localwallet.design.api.WalletUI
import com.localwallet.design.system.WalletMaterial3Theme
import com.localwallet.domain.RootScreen
import com.localwallet.legacy.Constants
import com.localwallet.legacy.LocalWalletCtx
import com.localwallet.legacy.appDesign
import com.localwallet.legacy.utils.activityForResultLauncher
import com.localwallet.legacy.utils.simpleActivityForResultLauncher
import com.localwallet.navigation.Navigation
import com.localwallet.navigation.NavigationRoot
import com.localwallet.ui.R
import com.localwallet.ui.time.TimeFormatter
import com.localwallet.ui.time.impl.DateTimePicker
import com.localwallet.wallet.ui.applocked.AppLockedScreen
import com.localwallet.widget.transaction.AddTransactionWidget
import com.localwallet.widget.transaction.AddTransactionWidgetCompact
import dagger.hilt.android.AndroidEntryPoint
import timber.log.Timber
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject

@AndroidEntryPoint
@Suppress("TooManyFunctions")
class RootActivity : AppCompatActivity(), RootScreen {
    @Inject
    lateinit var moneyNotifications: MoneyNotifications

    @Inject
    lateinit var walletContext: LocalWalletCtx

    @Inject
    lateinit var navigation: Navigation

    @Inject
    lateinit var timeConverter: TimeConverter

    @Inject
    lateinit var timeProvider: TimeProvider

    @Inject
    lateinit var timeFormatter: TimeFormatter

    @Inject
    lateinit var features: Features

    @Inject
    lateinit var dateTimePicker: DateTimePicker

    private lateinit var createFileLauncher: ActivityResultLauncher<String>
    private lateinit var onFileCreated: (fileUri: Uri) -> Unit

    private lateinit var openFileLauncher: ActivityResultLauncher<Unit>
    private lateinit var onFileOpened: (fileUri: Uri) -> Unit

    // Registered unconditionally (the contract must be wired before the
    // activity is STARTED); whether it is actually launched is decided in
    // maybeRequestNotificationPermission().
    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* The reminder worker re-checks the grant each run, so nothing to do here. */ }

    private val viewModel: RootViewModel by viewModels()

    private var backProgress by mutableFloatStateOf(0f)

    @OptIn(ExperimentalFoundationApi::class, ExperimentalAnimationApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setupApp()
        setContent {
            val viewModel: RootViewModel = viewModel()
            val isSystemInDarkTheme = isSystemInDarkTheme()
            val appTheme by viewModel.appTheme.collectAsState()

            // Keyed on the ViewModel as well as the theme: `start()` is what
            // resolves the app-lock state out of `null`, and `null` renders as
            // an empty screen. If this instance is ever replaced, starting the
            // replacement is the difference between the app drawing and the
            // app showing nothing.
            LaunchedEffect(viewModel, isSystemInDarkTheme) {
                viewModel.start(isSystemInDarkTheme, intent)
            }

            val appLocked by viewModel.appLocked.collectAsState()
            when (appLocked) {
                null -> { // display nothing
                }
                true -> {
                    WalletUI(
                        design = appDesign(walletContext),
                        appTheme = appTheme,
                        timeConverter = timeConverter,
                        timeProvider = timeProvider,
                        timeFormatter = timeFormatter,
                    ) {
                        AppLockedScreen(
                            onShowOSBiometricsModal = {
                                authenticateWithOSBiometricsModal(
                                    biometricPromptCallback = viewModel.handleBiometricAuthResult()
                                )
                            },
                            onContinueWithoutAuthentication = {
                                viewModel.unlockApp()
                            }
                        )
                    }
                }

                false -> {
                    NavigationRoot(navigation = navigation) { screen ->
                        WalletUI(
                            design = appDesign(walletContext),
                            appTheme = appTheme,
                            includeSurface = screen?.isLegacy ?: true,
                            timeConverter = timeConverter,
                            timeProvider = timeProvider,
                            timeFormatter = timeFormatter,
                        ) {
                            ScreenWithUndo(screen, viewModel)
                        }
                    }
                }
            }

            WalletMaterial3Theme(theme = appTheme) {
                dateTimePicker.Content()
            }
        }
    }

    @Composable
    @OptIn(ExperimentalFoundationApi::class, ExperimentalAnimationApi::class)
    private fun BoxWithConstraintsScope.ScreenWithUndo(screen: Screen?, viewModel: RootViewModel) {
        val restoredCount by viewModel.restoredCount.collectAsState()
        // Shows what came back. A form keeps what was typed into it.
        val isForm = screen is EditTransactionScreen || screen is EditPlannedScreen
        Box(
            Modifier
                .fillMaxSize()
                .previewBack(backProgress)
                .slideIn(key = screen, fromLeft = navigation.wentBack)
        ) {
            CompositionLocalProvider(
                LocalRoomyTransactions provides features.roomyTransactions.asEnabledState(),
            ) {
                key(if (isForm) 0 else restoredCount) {
                    this@ScreenWithUndo.WalletNavGraph(screen)
                }
            }
        }
        val undoOffer by viewModel.undoOffer.collectAsState()
        undoOffer?.let { offer ->
            UndoBar(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 96.dp)
                    .zIndex(UNDO_Z_INDEX),
                offer = offer,
                onUndo = { viewModel.undo(offer) },
                onTimeout = { viewModel.dismissUndo(offer) },
            )
        }
    }

    private fun setupApp() {
        setupActivityForResultLaunchers()
        setupBackNavigation()
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setupDatePicker()
        setupTimePicker()
        maybeRequestNotificationPermission()
        AddTransactionWidget.updateBroadcast(this)
        AddTransactionWidgetCompact.updateBroadcast(this)
        MoneyWidgets.refresh(this)
    }

    // Leaving the app is when the home screen is next seen, and it catches every
    // way a transaction can have changed: edited, imported, paid or deleted.
    override fun onStop() {
        super.onStop()
        MoneyWidgets.refresh(this)
        lifecycleScope.launch { moneyNotifications.check() }
    }

    /**
     * From Android 13 the POST_NOTIFICATIONS permission is a runtime grant, not
     * just a manifest line. Without this the planned-payment and daily-record
     * reminders are scheduled and fire but post nothing - the whole reminder
     * feature silently does nothing on any modern device.
     *
     * Only asked on 13+ and only while the permission is still missing; once
     * granted or hard-denied Android stops showing the prompt, so a launch here
     * on every start costs nothing.
     */
    private fun maybeRequestNotificationPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return

        val granted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED

        if (!granted) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // Since targetSdk 36 the system no longer calls Activity.onBackPressed(),
    // so back must go through the OnBackPressedDispatcher.
    private fun setupBackNavigation() {
        val callback = object : OnBackPressedCallback(true) {
                override fun handleOnBackProgressed(backEvent: BackEventCompat) {
                    // A dialog closes on its own, the screen under it stays.
                    if (navigation.modalBackHandling.isEmpty()) backProgress = backEvent.progress
                }

                override fun handleOnBackCancelled() {
                    backProgress = 0f
                }

                override fun handleOnBackPressed() {
                    backProgress = 0f
                    val handledInApp = !viewModel.isAppLocked() && navigation.onBackPressed()
                    if (!handledInApp) {
                        delegateBackToSystem()
                    }
                }

                private fun delegateBackToSystem() {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                    isEnabled = true
                }
        }
        onBackPressedDispatcher.addCallback(this, callback)

        // Off when "back" would leave the app: only then Android shows the home screen behind it.
        lifecycleScope.launch {
            combine(snapshotFlow { navigation.handlesBack() }, viewModel.appLocked) { handles, locked ->
                handles && locked == false
            }.collect { callback.isEnabled = it }
        }
    }

    /** The screen shrinks a little under the finger, to show that letting go closes it. */
    private fun Modifier.previewBack(progress: Float): Modifier = if (progress == 0f) {
        this
    } else {
        graphicsLayer {
            val scale = 1f - BACK_PREVIEW_SHRINK * progress
            scaleX = scale
            scaleY = scale
            shape = RoundedCornerShape(32.dp)
            clip = true
        }
    }

    private companion object {
        private const val UNDO_Z_INDEX = 1000f
        private const val BACK_PREVIEW_SHRINK = 0.1f
        private const val MILLISECONDS_IN_DAY = 24 * 60 * 60 * 1000
    }

    private fun setupDatePicker() {
        walletContext.onShowDatePicker = { minDate,
                                        maxDate,
                                        initialDate,
                                        onDatePicked ->
            val datePicker =
                MaterialDatePicker.Builder.datePicker()
                    .setSelection(
                        if (initialDate != null) {
                            initialDate.toEpochDay() * MILLISECONDS_IN_DAY
                        } else {
                            MaterialDatePicker.todayInUtcMilliseconds()
                        }
                    )
                    .build()
            datePicker.show(supportFragmentManager, "datePicker")
            datePicker.addOnPositiveButtonClickListener {
                onDatePicked(LocalDate.ofEpochDay(it / MILLISECONDS_IN_DAY))
            }

            if (minDate != null) {
                datePicker.addOnCancelListener {
                    onDatePicked(minDate)
                }
            }

            if (maxDate != null) {
                datePicker.addOnCancelListener {
                    onDatePicked(maxDate)
                }
            }

            if (initialDate != null) {
                datePicker.addOnCancelListener {
                    onDatePicked(initialDate)
                }
            }
        }
    }

    private fun setupTimePicker() {
        walletContext.onShowTimePicker = { initialTime,
                                        onTimePicked ->
            val nowLocal = initialTime ?: timeProvider.localTimeNow()
            val is24Hour = android.text.format.DateFormat.is24HourFormat(this)
            val timeFormat = if (is24Hour) TimeFormat.CLOCK_24H else TimeFormat.CLOCK_12H

            val picker =
                MaterialTimePicker.Builder()
                    .setTimeFormat(timeFormat)
                    .setHour(nowLocal.hour)
                    .setMinute(nowLocal.minute)
                    .build()
            picker.show(supportFragmentManager, "timePicker")
            picker.addOnPositiveButtonClickListener {
                onTimePicked(
                    LocalTime.of(picker.hour, picker.minute).withSecond(0)
                )
            }
        }
    }

    private fun setupActivityForResultLaunchers() {
        createFileLauncher()

        openFileLauncher()
    }

    private fun createFileLauncher() {
        createFileLauncher = activityForResultLauncher(
            createIntent = { _, fileName ->
                Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = "application/csv"
                    putExtra(Intent.EXTRA_TITLE, fileName)

                    // Optionally, specify a URI for the directory that should be opened in
                    // the system file picker before your app creates the document.
                    putExtra(
                        DocumentsContract.EXTRA_INITIAL_URI,
                        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                            .toURI()
                    )
                }
            }
        ) { _, intent ->
            intent?.data?.also {
                onFileCreated(it)
            }
        }

        walletContext.createNewFile = { fileName, onFileCreatedCallback ->
            onFileCreated = onFileCreatedCallback

            createFileLauncher.launch(fileName)
        }
    }

    private fun openFileLauncher() {
        openFileLauncher = simpleActivityForResultLauncher(
            intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "*/*"
            }
        ) { _, intent ->
            intent?.data?.also {
                onFileOpened(it)
            }
        }

        walletContext.openFile = { onFileOpenedCallback ->
            onFileOpened = onFileOpenedCallback

            openFileLauncher.launch(Unit)
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (viewModel.isAppLockEnabled() && !hasFocus) {
            window.setFlags(
                WindowManager.LayoutParams.FLAG_SECURE,
                WindowManager.LayoutParams.FLAG_SECURE
            )
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    override fun onResume() {
        super.onResume()
        if (viewModel.isAppLockEnabled()) {
            viewModel.checkUserInactiveTimeStatus()
        }
    }

    override fun onPause() {
        super.onPause()
        if (viewModel.isAppLockEnabled()) {
            viewModel.startUserInactiveTimeCounter()
        }
    }

    private fun authenticateWithOSBiometricsModal(
        biometricPromptCallback: BiometricPrompt.AuthenticationCallback
    ) {
        val executor = ContextCompat.getMainExecutor(this)
        val biometricPrompt = BiometricPrompt(
            this,
            executor,
            biometricPromptCallback
        )

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(
                getString(R.string.authentication_required)
            )
            .setSubtitle(
                getString(R.string.authentication_required_description)
            )
            .setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_WEAK or
                        BiometricManager.Authenticators.DEVICE_CREDENTIAL
            )
            .setConfirmationRequired(false)
            .build()

        biometricPrompt.authenticate(promptInfo)
    }

    @Suppress("TooGenericExceptionCaught", "PrintStackTrace")
    override fun openUrlInBrowser(url: String) {
        try {
            val browserIntent = Intent(Intent.ACTION_VIEW)
            browserIntent.data = Uri.parse(url)
            startActivity(browserIntent)
        } catch (e: Exception) {
            Timber.e(e, "Cannot open URL in browser, intent not supported.")
            Toast.makeText(
                this,
                "No browser app found. Visit manually: $url",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    override fun shareLocalWallet() {
        val share = Intent.createChooser(
            Intent().apply {
                action = Intent.ACTION_SEND
                putExtra(Intent.EXTRA_TEXT, Constants.URL_LOCAL_WALLET_GOOGLE_PLAY)
                type = "text/plain"
            },
            null
        )
        startActivity(share)
    }

    @Suppress("SwallowedException")
    override fun openGooglePlayAppPage(appId: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$appId")))
        } catch (e: ActivityNotFoundException) {
            startActivity(
                Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://play.google.com/store/apps/details?id=$appId")
                )
            )
        }
    }

    override fun shareCSVFile(fileUri: Uri) {
        val intent = Intent.createChooser(
            Intent().apply {
                action = Intent.ACTION_SEND
                putExtra(Intent.EXTRA_STREAM, fileUri)
                type = "text/csv"
            },
            null
        )
        startActivity(intent)
    }

    override fun shareZipFile(fileUri: Uri) {
        val intent = Intent.createChooser(
            Intent().apply {
                action = Intent.ACTION_SEND
                putExtra(Intent.EXTRA_STREAM, fileUri)
                type = "application/zip"
            },
            null
        )
        startActivity(intent)
    }

    override fun shareProtectedFile(fileUri: Uri) {
        val intent = Intent.createChooser(
            Intent().apply {
                action = Intent.ACTION_SEND
                putExtra(Intent.EXTRA_STREAM, fileUri)
                type = "application/octet-stream"
            },
            null
        )
        startActivity(intent)
    }

    override val isDebug: Boolean
        get() = BuildConfig.DEBUG
    override val buildVersionName: String
        get() = BuildConfig.VERSION_NAME
    override val buildVersionCode: Int
        get() = BuildConfig.VERSION_CODE

    override fun addQuickSettingsTile() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        getSystemService(StatusBarManager::class.java).requestAddTileService(
            ComponentName(this, PaymentTileService::class.java),
            getString(R.string.add_expense),
            Icon.createWithResource(this, R.drawable.ic_expense),
            mainExecutor,
        ) { /* The system shows its own confirmation. */ }
    }

    override fun <T> pinWidget(widget: Class<T>) {
        val appWidgetManager: AppWidgetManager = this.getSystemService(AppWidgetManager::class.java)
        val addTransactionWidget = ComponentName(this, widget)
        appWidgetManager.requestPinAppWidget(addTransactionWidget, null, null)
    }
}
