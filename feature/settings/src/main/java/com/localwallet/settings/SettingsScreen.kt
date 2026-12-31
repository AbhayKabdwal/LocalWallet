package com.localwallet.settings

import com.localwallet.domain.RootScreen
import androidx.compose.ui.platform.LocalContext
import com.localwallet.legacy.ui.SearchInput
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.res.pluralStringResource
import com.localwallet.navigation.AutoBackupScreen
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.localwallet.base.legacy.Theme
import com.localwallet.design.l0_system.UI
import com.localwallet.design.l0_system.style
import com.localwallet.legacy.Constants
import com.localwallet.legacy.LocalWalletPreview
import com.localwallet.legacy.rootScreen
import com.localwallet.legacy.ui.component.ProtectFileDialog
import com.localwallet.legacy.ui.component.UnlockFileDialog
import com.localwallet.navigation.AppearanceScreen
import com.localwallet.navigation.AttributionsScreen
import com.localwallet.navigation.CategoryRulesScreen
import com.localwallet.navigation.SmsFormatsScreen
import com.localwallet.navigation.SmsReviewScreen
import com.localwallet.navigation.ExchangeRatesScreen
import com.localwallet.navigation.FeaturesScreen
import com.localwallet.navigation.ImportScreen
import com.localwallet.navigation.navigation
import com.localwallet.navigation.screenScopedViewModel
import com.localwallet.ui.R
import com.localwallet.wallet.domain.data.WalletCurrency
import com.localwallet.wallet.ui.theme.Gray
import com.localwallet.wallet.ui.theme.Red
import com.localwallet.wallet.ui.theme.components.WalletToolbar
import com.localwallet.wallet.ui.theme.modal.ChooseStartDateOfMonthModal
import com.localwallet.wallet.ui.theme.modal.CurrencyModal
import com.localwallet.wallet.ui.theme.modal.DeleteModal
import com.localwallet.wallet.ui.theme.modal.NameModal
import com.localwallet.wallet.ui.theme.modal.ProgressModal
import java.util.Locale

private enum class ExportedFile { Csv, Backup }

@ExperimentalFoundationApi
@Composable
fun BoxWithConstraintsScope.SettingsScreen() {
    val viewModel: SettingsViewModel = screenScopedViewModel()
    val uiState = viewModel.uiState()
    val rootScreen = rootScreen()
    var savingFile by remember { mutableStateOf<ExportedFile?>(null) }

    savingFile?.let { file ->
        ProtectFileDialog(
            title = stringResource(
                when (file) {
                    ExportedFile.Csv -> R.string.export_to_csv
                    ExportedFile.Backup -> R.string.backup_data
                }
            ),
            onDismiss = { savingFile = null },
            onSave = { password ->
                savingFile = null
                viewModel.onEvent(
                    when (file) {
                        ExportedFile.Csv -> SettingsEvent.ExportToCsv(rootScreen, password)
                        ExportedFile.Backup -> SettingsEvent.BackupData(rootScreen, password)
                    }
                )
            },
        )
    }

    uiState.unlockPrompt?.let { prompt ->
        UnlockFileDialog(
            wrongPassword = prompt.wrongPassword,
            busy = prompt.busy,
            onDismiss = { viewModel.onEvent(SettingsEvent.CancelProtectedFile) },
            onSubmit = { viewModel.onEvent(SettingsEvent.SubmitFilePassword(it)) },
        )
    }

    UI(
        currencyCode = uiState.currencyCode,
        theme = uiState.currentTheme,
        onSwitchTheme = {
            viewModel.onEvent(SettingsEvent.SwitchTheme)
        },
        lockApp = uiState.lockApp,
        showNotifications = uiState.showNotifications,
        hideCurrentBalance = uiState.hideCurrentBalance,
        hideIncome = uiState.hideIncome,
        progressState = uiState.progressState,
        treatTransfersAsIncomeExpense = uiState.treatTransfersAsIncomeExpense,
        nameLocalAccount = uiState.name,
        startDateOfMonth = uiState.startDateOfMonth.toInt(),
        languageOptionVisible = uiState.languageOptionVisible,
        onSetCurrency = {
            viewModel.onEvent(SettingsEvent.SetCurrency(it))
        },
        onSetName = {
            viewModel.onEvent(SettingsEvent.SetName(it))
        },
        onBackupData = {
            savingFile = ExportedFile.Backup
        },
        onExportToCSV = {
            savingFile = ExportedFile.Csv
        },
        autoBackup = uiState.autoBackup,
        onOpenProtectedFile = {
            viewModel.onEvent(SettingsEvent.OpenProtectedFile)
        },
        onSetLockApp = {
            viewModel.onEvent(SettingsEvent.SetLockApp(it))
        },
        onSetShowNotifications = {
            viewModel.onEvent(SettingsEvent.SetShowNotifications(it))
        },
        onSetHideCurrentBalance = {
            viewModel.onEvent(SettingsEvent.SetHideCurrentBalance(it))
        },
        onSetHideIncome = {
            viewModel.onEvent(SettingsEvent.SetHideIncome(it))
        },
        onSetStartDateOfMonth = {
            viewModel.onEvent(SettingsEvent.SetStartDateOfMonth(it))
        },
        onSetTreatTransfersAsIncExp = {
            viewModel.onEvent(SettingsEvent.SetTransfersAsIncomeExpense(it))
        },
        onDeleteAllUserData = {
            viewModel.onEvent(SettingsEvent.DeleteAllUserData)
        },
        onSwitchLanguage = {
            viewModel.onEvent(SettingsEvent.SwitchLanguage)
        }
    )
}

@ExperimentalFoundationApi
@Composable
@Suppress("LongMethod")
private fun BoxWithConstraintsScope.UI(
    currencyCode: String,
    theme: Theme,
    onSwitchTheme: () -> Unit,
    lockApp: Boolean,
    nameLocalAccount: String?,
    languageOptionVisible: Boolean,
    onSetCurrency: (String) -> Unit,
    startDateOfMonth: Int = 1,
    showNotifications: Boolean = true,
    hideCurrentBalance: Boolean = false,
    hideIncome: Boolean = false,
    progressState: Boolean = false,
    treatTransfersAsIncomeExpense: Boolean = false,
    onSetName: (String) -> Unit = {},
    onBackupData: () -> Unit = {},
    onExportToCSV: () -> Unit = {},
    onOpenProtectedFile: () -> Unit = {},
    autoBackup: AutoBackupStatus = AutoBackupStatus.Off,
    onSetLockApp: (Boolean) -> Unit = {},
    onSetShowNotifications: (Boolean) -> Unit = {},
    onSetTreatTransfersAsIncExp: (Boolean) -> Unit = {},
    onSetHideCurrentBalance: (Boolean) -> Unit = {},
    onSetHideIncome: (Boolean) -> Unit = {},
    onSetStartDateOfMonth: (Int) -> Unit = {},
    onDeleteAllUserData: () -> Unit = {},
    onSwitchLanguage: () -> Unit = {}
) {
    var currencyModalVisible by remember { mutableStateOf(false) }
    var nameModalVisible by remember { mutableStateOf(false) }
    var chooseStartDateOfMonthVisible by remember { mutableStateOf(false) }
    var deleteAllDataModalVisible by remember { mutableStateOf(false) }
    var deleteAllDataModalFinalVisible by remember { mutableStateOf(false) }
    val nav = navigation()

    val themeIcon = when (theme) {
        Theme.LIGHT -> R.drawable.home_more_menu_light_mode
        Theme.DARK -> R.drawable.home_more_menu_dark_mode
        Theme.AMOLED_DARK -> R.drawable.home_more_menu_amoled_dark_mode
        Theme.AUTO -> R.drawable.home_more_menu_auto_mode
    }
    val themeLabel = when (theme) {
        Theme.LIGHT -> stringResource(R.string.light_mode)
        Theme.DARK -> stringResource(R.string.dark_mode)
        Theme.AMOLED_DARK -> stringResource(R.string.amoled_mode)
        Theme.AUTO -> stringResource(R.string.auto_mode)
    }
    var searchQuery by remember { mutableStateOf(TextFieldValue("")) }
    val uriHandler = LocalUriHandler.current
    val groups = listOf(
        SettingsGroup(
            title = stringResource(R.string.settings_general),
            items = listOfNotNull(
                setting(
                    icon = R.drawable.ic_currency,
                    title = stringResource(R.string.set_currency),
                    value = currencyCode,
                ) { currencyModalVisible = true },
                setting(
                    icon = R.drawable.ic_local_account,
                    title = stringResource(R.string.account_uppercase),
                    value = nameLocalAccount?.takeIf { it.isNotBlank() } ?: stringResource(R.string.anonymous),
                    iconPadding = 4.dp,
                    testTag = "settings_profile_card",
                ) { nameModalVisible = true },
                setting(
                    icon = R.drawable.ic_custom_calendar_m,
                    title = stringResource(R.string.start_date_of_month),
                    value = startDateOfMonth.toString(),
                ) { chooseStartDateOfMonthVisible = true },
                setting(
                    icon = R.drawable.ic_currency,
                    title = stringResource(R.string.exchange_rates),
                ) { nav.navigateTo(ExchangeRatesScreen) },
                setting(
                    icon = R.drawable.ic_custom_category_m,
                    title = stringResource(R.string.category_rules),
                ) { nav.navigateTo(CategoryRulesScreen) },
                setting(
                    icon = R.drawable.ic_custom_transfer_m,
                    title = stringResource(R.string.transfers_as_income_expense),
                    description = stringResource(R.string.transfers_as_income_expense_description),
                    checked = treatTransfersAsIncomeExpense,
                ) { onSetTreatTransfersAsIncExp(!treatTransfersAsIncomeExpense) },
                setting(
                    icon = R.drawable.ic_notification_m,
                    title = stringResource(R.string.show_notifications),
                    checked = showNotifications,
                ) { onSetShowNotifications(!showNotifications) },
                if (languageOptionVisible) {
                    setting(
                        icon = R.drawable.ic_vue_location_global,
                        title = stringResource(R.string.language),
                        description = Locale.getDefault().displayName,
                        iconPadding = 8.dp,
                    ) { onSwitchLanguage() }
                } else {
                    null
                },
            ),
        ),
        // Someone whose bank is being ignored sees an empty review queue, which is the one place they
        // have no reason to look for the fix. So the formats are listed here too.
        SettingsGroup(
            title = stringResource(R.string.settings_bank_alerts),
            items = listOf(
                setting(
                    icon = R.drawable.ic_vue_messages_msgs,
                    title = stringResource(R.string.import_from_messages),
                    iconPadding = 6.dp,
                ) { nav.navigateTo(SmsReviewScreen) },
                setting(
                    icon = R.drawable.ic_vue_messages_msgs,
                    title = stringResource(R.string.message_formats),
                    iconPadding = 6.dp,
                ) { nav.navigateTo(SmsFormatsScreen) },
            ),
        ),
        SettingsGroup(
            title = stringResource(R.string.settings_backup),
            items = listOf(
                setting(
                    icon = R.drawable.ic_vue_security_shield,
                    title = stringResource(R.string.backup_data),
                    iconPadding = 8.dp,
                ) { onBackupData() },
                setting(
                    icon = R.drawable.ic_vue_files_folder_cloud,
                    title = stringResource(R.string.auto_backup),
                    description = autoBackup.text(),
                    iconPadding = 8.dp,
                ) { nav.navigateTo(AutoBackupScreen) },
                setting(
                    icon = R.drawable.ic_export_csv,
                    title = stringResource(R.string.import_data),
                ) { nav.navigateTo(ImportScreen(launchedFromOnboarding = false)) },
                setting(
                    icon = R.drawable.ic_vue_pc_printer,
                    title = stringResource(R.string.export_to_csv),
                    description = stringResource(R.string.do_not_use_for_backup_purposes),
                    iconPadding = 6.dp,
                ) { onExportToCSV() },
                setting(
                    icon = R.drawable.ic_vue_security_lock,
                    title = stringResource(R.string.open_protected_file),
                    description = stringResource(R.string.open_protected_file_description),
                    iconPadding = 8.dp,
                ) { onOpenProtectedFile() },
            ),
        ),
        SettingsGroup(
            title = stringResource(R.string.settings_look),
            items = listOf(
                setting(
                    icon = themeIcon,
                    title = themeLabel,
                    description = stringResource(R.string.tap_to_switch_theme),
                    iconPadding = 6.dp,
                    arrow = false,
                ) { onSwitchTheme() },
                setting(
                    icon = R.drawable.ic_vue_design_color_swatch,
                    title = stringResource(R.string.appearance),
                    iconPadding = 6.dp,
                ) { nav.navigateTo(AppearanceScreen) },
                setting(
                    icon = R.drawable.ic_custom_programming_m,
                    title = stringResource(R.string.advanced_features),
                ) { nav.navigateTo(FeaturesScreen) },
            ),
        ),
        SettingsGroup(
            title = stringResource(R.string.settings_privacy),
            items = listOf(
                setting(
                    icon = R.drawable.ic_custom_fingerprint_m,
                    title = stringResource(R.string.lock_app),
                    checked = lockApp,
                ) { onSetLockApp(!lockApp) },
                setting(
                    icon = R.drawable.ic_hide_m,
                    title = stringResource(R.string.hide_balance),
                    description = stringResource(R.string.hide_balance_description),
                    checked = hideCurrentBalance,
                ) { onSetHideCurrentBalance(!hideCurrentBalance) },
                setting(
                    icon = R.drawable.ic_hide_m,
                    title = stringResource(R.string.hide_income),
                    description = stringResource(R.string.hide_income_description),
                    checked = hideIncome,
                ) { onSetHideIncome(!hideIncome) },
            ),
        ),
        SettingsGroup(
            title = stringResource(R.string.settings_help),
            items = listOf(
                setting(
                    icon = R.drawable.ic_vue_dev_arrow,
                    title = stringResource(R.string.report_bug),
                    iconPadding = 10.dp,
                ) { uriHandler.openUri(Constants.URL_GITHUB_NEW_ISSUE) },
                setting(
                    icon = R.drawable.ic_vue_edu_note,
                    title = stringResource(R.string.credits),
                    iconPadding = 6.dp,
                ) { nav.navigateTo(AttributionsScreen) },
                setting(
                    icon = R.drawable.ic_vue_security_shield,
                    title = stringResource(R.string.privacy_policy),
                    iconPadding = 8.dp,
                ) { uriHandler.openUri(Constants.URL_PRIVACY_POLICY) },
                setting(
                    icon = R.drawable.ic_vue_edu_note,
                    title = stringResource(R.string.terms_conditions),
                    iconPadding = 6.dp,
                ) { uriHandler.openUri(Constants.URL_TC) },
            ),
        ),
        SettingsGroup(
            title = stringResource(R.string.danger_zone),
            dangerous = true,
            items = listOf(
                setting(
                    icon = R.drawable.ic_delete,
                    title = stringResource(R.string.delete_all_user_data),
                    dangerous = true,
                    arrow = false,
                ) { deleteAllDataModalVisible = true },
            ),
        ),
    )
    val found = groups.matching(searchQuery.text)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("settings_lazy_column")
    ) {
        stickyHeader {
            WalletToolbar(
                onBack = { nav.onBackPressed() },
            ) {
                Spacer(Modifier.weight(1f))

                // Previews have no activity to ask for the version.
                val rootScreen = LocalContext.current as? RootScreen
                Text(
                    text = rootScreen?.run { "$buildVersionName ($buildVersionCode)" }.orEmpty(),
                    style = UI.typo.nC.style(
                        color = UI.colors.gray,
                        fontWeight = FontWeight.Bold
                    )
                )

                Spacer(Modifier.width(32.dp))
            }
            // onboarding toolbar include paddingBottom 16.dp
        }

        item {
            Spacer(Modifier.height(8.dp))

            Text(
                modifier = Modifier.padding(start = 24.dp),
                text = stringResource(R.string.settings),
                style = UI.typo.h2.style(
                    fontWeight = FontWeight.ExtraBold
                )
            )

            Spacer(Modifier.height(16.dp))

            SearchInput(
                searchQueryTextFieldValue = searchQuery,
                hint = stringResource(R.string.search_settings),
                focus = false,
                showClearIcon = searchQuery.text.isNotEmpty(),
                onSetSearchQueryTextField = { searchQuery = it },
            )
        }

        found.forEach { group ->
            // No keys: in some languages a group and a setting share a name, and keys must differ.
            item {
                SettingsSectionDivider(text = group.title, color = if (group.dangerous) Red else Gray)
                Spacer(Modifier.height(12.dp))
                SettingsCard(group.items)
            }
        }

        if (found.isEmpty()) {
            item {
                Text(
                    modifier = Modifier.padding(horizontal = 32.dp, vertical = 32.dp),
                    text = stringResource(R.string.no_settings_found, searchQuery.text.trim()),
                    style = UI.typo.b2.style(color = Gray, fontWeight = FontWeight.Medium),
                )
            }
        }

        item {
            Spacer(modifier = Modifier.height(120.dp)) // last item spacer
        }
    }

    CurrencyModal(
        title = stringResource(R.string.set_currency),
        initialCurrency = WalletCurrency.fromCode(currencyCode),
        visible = currencyModalVisible,
        dismiss = { currencyModalVisible = false }
    ) {
        onSetCurrency(it)
    }

    NameModal(
        visible = nameModalVisible,
        name = nameLocalAccount ?: "",
        dismiss = { nameModalVisible = false }
    ) {
        onSetName(it)
    }

    ChooseStartDateOfMonthModal(
        visible = chooseStartDateOfMonthVisible,
        selectedStartDateOfMonth = startDateOfMonth,
        dismiss = { chooseStartDateOfMonthVisible = false }
    ) {
        onSetStartDateOfMonth(it)
    }

    DeleteModal(
        title = stringResource(R.string.delete_all_user_data_question),
        description = stringResource(
            R.string.delete_all_user_data_warning,
            stringResource(R.string.your_account)
        ),
        visible = deleteAllDataModalVisible,
        dismiss = { deleteAllDataModalVisible = false },
        onDelete = {
            deleteAllDataModalVisible = false
            deleteAllDataModalFinalVisible = true
        }
    )

    DeleteModal(
        title = stringResource(
            R.string.confirm_all_userd_data_deletion,
            stringResource(R.string.all_of_your_data)
        ),
        description = stringResource(R.string.final_deletion_warning),
        visible = deleteAllDataModalFinalVisible,
        dismiss = { deleteAllDataModalFinalVisible = false },
        onDelete = {
            onDeleteAllUserData()
        }
    )

    ProgressModal(
        title = stringResource(R.string.exporting_data),
        description = stringResource(R.string.exporting_data_description),
        visible = progressState
    )
}

@Composable
private fun SettingsSectionDivider(
    text: String,
    color: Color = Gray
) {
    Column {
        Spacer(Modifier.height(32.dp))

        Text(
            modifier = Modifier.padding(start = 32.dp),
            text = text,
            style = UI.typo.b2.style(
                color = color,
                fontWeight = FontWeight.Bold
            )
        )
    }
}

@Composable
private fun AutoBackupStatus.text(): String = when (this) {
    AutoBackupStatus.Off -> stringResource(R.string.auto_backup_off)
    AutoBackupStatus.Failing -> stringResource(R.string.auto_backup_failed)
    is AutoBackupStatus.On -> when {
        daysSinceLast == null -> stringResource(R.string.auto_backup_none_yet)
        daysSinceLast <= 0 -> stringResource(R.string.last_backup_today)
        else -> pluralStringResource(R.plurals.last_backup_days_ago, daysSinceLast, daysSinceLast)
    }
}

@ExperimentalFoundationApi
@Preview
@Composable
private fun Preview(theme: Theme = Theme.LIGHT) {
    LocalWalletPreview(theme) {
        UI(
            nameLocalAccount = null,
            theme = Theme.AUTO,
            onSwitchTheme = {},
            lockApp = false,
            currencyCode = "BGN",
            onSetCurrency = {},
            languageOptionVisible = true
        )
    }
}

/** For screenshot testing */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SettingsUiTest(isDark: Boolean) {
    val theme = when (isDark) {
        true -> Theme.DARK
        false -> Theme.LIGHT
    }
    Preview(theme)
}