package com.localwallet.settings

import com.localwallet.domain.RootScreen
import androidx.compose.ui.platform.LocalContext
import com.localwallet.legacy.ui.SearchInput
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.res.pluralStringResource
import com.localwallet.navigation.AutoBackupScreen
import androidx.annotation.DrawableRes
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.localwallet.base.legacy.Theme
import com.localwallet.design.l0_system.UI
import com.localwallet.design.l0_system.style
import com.localwallet.design.l1_buildingBlocks.IconScale
import com.localwallet.design.l1_buildingBlocks.WalletIconScaled
import com.localwallet.design.utils.thenIf
import com.localwallet.legacy.Constants
import com.localwallet.legacy.LocalWalletPreview
import com.localwallet.legacy.rootScreen
import com.localwallet.legacy.ui.component.ProtectFileDialog
import com.localwallet.legacy.ui.component.UnlockFileDialog
import com.localwallet.legacy.utils.drawColoredShadow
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
import com.localwallet.wallet.ui.theme.Gradient
import com.localwallet.wallet.ui.theme.Gray
import com.localwallet.wallet.ui.theme.Red
import com.localwallet.wallet.ui.theme.White
import com.localwallet.wallet.ui.theme.components.WalletSwitch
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
    val groups = listOf(
        SettingsGroup(
            title = stringResource(R.string.settings_general),
            items = listOfNotNull(
                SettingsItem(stringResource(R.string.set_currency)) {
                    CurrencyButton(currency = currencyCode) { currencyModalVisible = true }
                },
                SettingsItem(stringResource(R.string.account_uppercase)) {
                    AccountCard(nameLocalAccount = nameLocalAccount) { nameModalVisible = true }
                },
                SettingsItem(stringResource(R.string.start_date_of_month)) {
                    StartDateOfMonth(startDateOfMonth) { chooseStartDateOfMonthVisible = true }
                },
                SettingsItem(stringResource(R.string.exchange_rates)) {
                    SettingsDefaultButton(
                        icon = R.drawable.ic_currency,
                        text = stringResource(R.string.exchange_rates),
                    ) { nav.navigateTo(ExchangeRatesScreen) }
                },
                SettingsItem(stringResource(R.string.category_rules)) {
                    CategoryRules()
                },
                SettingsItem(
                    title = stringResource(R.string.transfers_as_income_expense),
                    description = stringResource(R.string.transfers_as_income_expense_description),
                ) {
                    AppSwitch(
                        lockApp = treatTransfersAsIncomeExpense,
                        onSetLockApp = onSetTreatTransfersAsIncExp,
                        text = stringResource(R.string.transfers_as_income_expense),
                        description = stringResource(R.string.transfers_as_income_expense_description),
                        icon = R.drawable.ic_custom_transfer_m,
                    )
                },
                SettingsItem(stringResource(R.string.show_notifications)) {
                    AppSwitch(
                        lockApp = showNotifications,
                        onSetLockApp = onSetShowNotifications,
                        text = stringResource(R.string.show_notifications),
                        icon = R.drawable.ic_notification_m,
                    )
                },
                if (languageOptionVisible) {
                    SettingsItem(stringResource(R.string.language), Locale.getDefault().displayName) {
                        SettingsDefaultButton(
                            icon = R.drawable.ic_vue_location_global,
                            text = stringResource(R.string.language),
                            iconPadding = 6.dp,
                            description = Locale.getDefault().displayName,
                        ) { onSwitchLanguage() }
                    }
                } else {
                    null
                },
            ),
        ),
        SettingsGroup(
            title = stringResource(R.string.settings_bank_alerts),
            items = listOfNotNull(
                SettingsItem(stringResource(R.string.import_from_messages)) {
                    MessageImport()
                },
                SettingsItem(stringResource(R.string.message_formats)) {
                    MessageFormats()
                },
            ),
        ),
        SettingsGroup(
            title = stringResource(R.string.settings_backup),
            items = listOfNotNull(
                SettingsItem(stringResource(R.string.backup_data)) {
                    SettingsDefaultButton(
                        icon = R.drawable.ic_vue_security_shield,
                        text = stringResource(R.string.backup_data),
                        iconPadding = 8.dp,
                    ) { onBackupData() }
                },
                SettingsItem(stringResource(R.string.auto_backup), autoBackup.text()) {
                    SettingsDefaultButton(
                        icon = R.drawable.ic_vue_files_folder_cloud,
                        text = stringResource(R.string.auto_backup),
                        iconPadding = 8.dp,
                        description = autoBackup.text(),
                    ) { nav.navigateTo(AutoBackupScreen) }
                },
                SettingsItem(stringResource(R.string.import_data)) {
                    SettingsDefaultButton(
                        icon = R.drawable.ic_export_csv,
                        text = stringResource(R.string.import_data),
                    ) { nav.navigateTo(ImportScreen(launchedFromOnboarding = false)) }
                },
                SettingsItem(stringResource(R.string.export_to_csv)) {
                    ExportCSV { onExportToCSV() }
                },
                SettingsItem(
                    title = stringResource(R.string.open_protected_file),
                    description = stringResource(R.string.open_protected_file_description),
                ) {
                    SettingsDefaultButton(
                        icon = R.drawable.ic_vue_security_lock,
                        text = stringResource(R.string.open_protected_file),
                        iconPadding = 8.dp,
                        description = stringResource(R.string.open_protected_file_description),
                    ) { onOpenProtectedFile() }
                },
            ),
        ),
        SettingsGroup(
            title = stringResource(R.string.settings_look),
            items = listOfNotNull(
                SettingsItem(themeLabel, stringResource(R.string.tap_to_switch_theme)) {
                    AppThemeButton(icon = themeIcon, label = themeLabel, onClick = onSwitchTheme)
                },
                SettingsItem(stringResource(R.string.appearance)) {
                    Appearance()
                },
                SettingsItem(stringResource(R.string.advanced_features)) {
                    CustomFeatures(onClick = { nav.navigateTo(FeaturesScreen) })
                },
            ),
        ),
        SettingsGroup(
            title = stringResource(R.string.settings_privacy),
            items = listOfNotNull(
                SettingsItem(stringResource(R.string.lock_app)) {
                    AppSwitch(
                        lockApp = lockApp,
                        onSetLockApp = onSetLockApp,
                        text = stringResource(R.string.lock_app),
                        icon = R.drawable.ic_custom_fingerprint_m,
                    )
                },
                SettingsItem(
                    title = stringResource(R.string.hide_balance),
                    description = stringResource(R.string.hide_balance_description),
                ) {
                    AppSwitch(
                        lockApp = hideCurrentBalance,
                        onSetLockApp = onSetHideCurrentBalance,
                        text = stringResource(R.string.hide_balance),
                        description = stringResource(R.string.hide_balance_description),
                        icon = R.drawable.ic_hide_m,
                    )
                },
                SettingsItem(
                    title = stringResource(R.string.hide_income),
                    description = stringResource(R.string.hide_income_description),
                ) {
                    AppSwitch(
                        lockApp = hideIncome,
                        onSetLockApp = onSetHideIncome,
                        text = stringResource(R.string.hide_income),
                        description = stringResource(R.string.hide_income_description),
                        icon = R.drawable.ic_hide_m,
                    )
                },
            ),
        ),
        SettingsGroup(
            title = stringResource(R.string.settings_help),
            items = listOfNotNull(
                SettingsItem(stringResource(R.string.report_bug)) {
                    ReportBug()
                },
                SettingsItem(stringResource(R.string.credits)) {
                    Credits()
                },
                SettingsItem(stringResource(R.string.privacy_policy)) {
                    TCAndPrivacyPolicy()
                },
            ),
        ),
        SettingsGroup(
            title = stringResource(R.string.danger_zone),
            dangerous = true,
            items = listOfNotNull(
                SettingsItem(stringResource(R.string.delete_all_user_data)) {
                    SettingsPrimaryButton(
                        icon = R.drawable.ic_delete,
                        text = stringResource(R.string.delete_all_user_data),
                        backgroundGradient = Gradient.solid(Red),
                    ) { deleteAllDataModalVisible = true }
                },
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
                modifier = Modifier.padding(start = 32.dp),
                text = stringResource(R.string.settings),
                style = UI.typo.h2.style(
                    fontWeight = FontWeight.Black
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
                Spacer(Modifier.height(4.dp))
            }
            items(group.items) { item ->
                Spacer(Modifier.height(12.dp))
                item.content()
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
private fun StartDateOfMonth(
    startDateOfMonth: Int,
    onClick: () -> Unit
) {
    SettingsButtonRow(
        onClick = onClick
    ) {
        Spacer(Modifier.width(12.dp))

        WalletIconScaled(
            icon = R.drawable.ic_custom_calendar_m,
            tint = UI.colors.pureInverse,
            iconScale = IconScale.M,
            padding = 2.dp
        )

        Spacer(Modifier.width(8.dp))

        Text(
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 20.dp),
            text = stringResource(R.string.start_date_of_month),
            style = UI.typo.b2.style(
                color = UI.colors.pureInverse,
                fontWeight = FontWeight.Bold
            )
        )

        Spacer(Modifier.width(12.dp))

        Text(
            text = startDateOfMonth.toString(),
            style = UI.typo.nB2.style(
                fontWeight = FontWeight.ExtraBold,
                color = UI.colors.pureInverse
            )
        )

        Spacer(Modifier.width(32.dp))
    }
}

@Composable
private fun CustomFeatures(
    onClick: () -> Unit
) {
    SettingsButtonRow(
        onClick = onClick
    ) {
        Spacer(Modifier.width(12.dp))

        WalletIconScaled(
            icon = R.drawable.ic_custom_programming_m,
            tint = UI.colors.pureInverse,
            iconScale = IconScale.M,
            padding = 0.dp
        )

        Spacer(modifier = Modifier.width(8.dp))

        Text(
            modifier = Modifier.padding(vertical = 20.dp),
            text = stringResource(R.string.advanced_features),
            style = UI.typo.b2.style(
                color = UI.colors.pureInverse,
                fontWeight = FontWeight.Bold
            )
        )
    }
}

@Composable
private fun ReportBug() {
    val uriHandler = LocalUriHandler.current
    SettingsDefaultButton(
        icon = R.drawable.ic_vue_dev_arrow,
        text = stringResource(R.string.report_bug),
        iconPadding = 10.dp,
    ) {
        uriHandler.openUri(Constants.URL_GITHUB_NEW_ISSUE)
    }
}

@Composable
private fun CategoryRules() {
    val nav = navigation()
    SettingsDefaultButton(
        icon = R.drawable.ic_custom_category_m,
        text = stringResource(R.string.category_rules)
    ) {
        nav.navigateTo(CategoryRulesScreen)
    }
}

@Composable
private fun Credits() {
    val nav = navigation()
    SettingsDefaultButton(
        icon = R.drawable.ic_vue_edu_note,
        text = stringResource(R.string.credits),
        iconPadding = 6.dp,
    ) {
        nav.navigateTo(AttributionsScreen)
    }
}

@Composable
private fun MessageImport() {
    val nav = navigation()

    SettingsDefaultButton(
        icon = R.drawable.ic_vue_messages_msgs,
        text = stringResource(R.string.import_from_messages),
        iconPadding = 6.dp
    ) {
        nav.navigateTo(SmsReviewScreen)
    }
}

/**
 * Reachable from settings as well as from the review screen: someone whose
 * bank is being ignored sees an empty review queue, which is the one place
 * they have no reason to look for the fix.
 */
@Composable
private fun MessageFormats() {
    val nav = navigation()

    SettingsDefaultButton(
        icon = R.drawable.ic_vue_messages_msgs,
        text = stringResource(R.string.message_formats),
        iconPadding = 6.dp
    ) {
        nav.navigateTo(SmsFormatsScreen)
    }
}

@Composable
private fun Appearance() {
    val nav = navigation()

    SettingsDefaultButton(
        icon = R.drawable.ic_vue_design_color_swatch,
        text = stringResource(R.string.appearance),
        iconPadding = 6.dp
    ) {
        nav.navigateTo(AppearanceScreen)
    }
}

@Composable
private fun AppThemeButton(
    @DrawableRes icon: Int,
    label: String,
    onClick: () -> Unit
) {
    SettingsPrimaryButton(
        icon = icon,
        text = label,
        backgroundGradient = Gradient.solid(UI.colors.medium),
        textColor = UI.colors.pureInverse,
        iconPadding = 6.dp,
        description = stringResource(R.string.tap_to_switch_theme),
        onClick = onClick
    )
}

@Composable
private fun AppSwitch(
    lockApp: Boolean,
    onSetLockApp: (Boolean) -> Unit,
    text: String,
    icon: Int,
    description: String = "",
) {
    SettingsButtonRow(
        onClick = {
            onSetLockApp(!lockApp)
        }
    ) {
        Spacer(Modifier.width(12.dp))

        WalletIconScaled(
            icon = icon,
            tint = UI.colors.pureInverse,
            iconScale = IconScale.M,
            padding = 0.dp
        )

        Spacer(Modifier.width(8.dp))

        Column(
            Modifier
                .weight(1f)
                .padding(top = 20.dp, bottom = 20.dp, end = 8.dp)
        ) {
            Text(
                text = text,
                style = UI.typo.b2.style(
                    color = UI.colors.pureInverse,
                    fontWeight = FontWeight.Bold
                )
            )
            if (description.isNotEmpty()) {
                Text(
                    modifier = Modifier.padding(end = 8.dp),
                    text = description,
                    style = UI.typo.nB2.style(
                        color = Gray,
                        fontWeight = FontWeight.Normal
                    ).copy(fontSize = 14.sp)
                )
            }
        }

        // Spacer(Modifier.weight(1f))

        WalletSwitch(enabled = lockApp) {
            onSetLockApp(it)
        }

        Spacer(Modifier.width(16.dp))
    }
}

@Composable
private fun AccountCard(
    nameLocalAccount: String?,
    onCardClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clip(UI.shapes.r2)
            .background(UI.colors.medium, UI.shapes.r2)
            .clickable {
                onCardClick()
            }
    ) {
        Spacer(Modifier.height(16.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_profile_card"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Spacer(Modifier.width(24.dp))

            Text(
                text = stringResource(R.string.account_uppercase),
                style = UI.typo.c.style(
                    fontWeight = FontWeight.Black,
                    color = UI.colors.gray
                )
            )
        }

        Spacer(Modifier.height(4.dp))

        AccountCardLocalAccount(
            name = nameLocalAccount,
        )

        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun AccountCardLocalAccount(
    name: String?
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Spacer(Modifier.width(20.dp))
        WalletIconScaled(
            icon = R.drawable.ic_local_account,
            iconScale = IconScale.M
        )

        Spacer(Modifier.width(12.dp))

        Text(
            modifier = Modifier
                .weight(1f)
                .testTag("local_account_name"),
            text = if (!name.isNullOrBlank()) name else stringResource(R.string.anonymous),
            style = UI.typo.b2.style(
                fontWeight = FontWeight.Bold
            )
        )

        Spacer(Modifier.width(12.dp))
    }
}

@Composable
private fun ExportCSV(
    onExportToCSV: () -> Unit
) {
    SettingsDefaultButton(
        icon = R.drawable.ic_vue_pc_printer,
        text = stringResource(R.string.export_to_csv),
        iconPadding = 6.dp,
        description = stringResource(R.string.do_not_use_for_backup_purposes)
    ) {
        onExportToCSV()
    }
}

@Composable
private fun TCAndPrivacyPolicy() {
    Row(
        modifier = Modifier
            .fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Spacer(Modifier.width(16.dp))

        val uriHandler = LocalUriHandler.current

        Text(
            modifier = Modifier
                .weight(1f)
                .clip(UI.shapes.rFull)
                .border(2.dp, UI.colors.medium, UI.shapes.rFull)
                .clickable {
                    uriHandler.openUri(Constants.URL_TC)
                }
                .padding(vertical = 14.dp),
            text = stringResource(R.string.terms_conditions),
            style = UI.typo.c.style(
                fontWeight = FontWeight.ExtraBold,
                color = UI.colors.pureInverse,
                textAlign = TextAlign.Center
            )
        )

        Spacer(Modifier.width(12.dp))

        Text(
            modifier = Modifier
                .weight(1f)
                .clip(UI.shapes.rFull)
                .border(2.dp, UI.colors.medium, UI.shapes.rFull)
                .clickable {
                    uriHandler.openUri(Constants.URL_PRIVACY_POLICY)
                }
                .padding(vertical = 14.dp),
            text = stringResource(R.string.privacy_policy),
            style = UI.typo.c.style(
                fontWeight = FontWeight.ExtraBold,
                color = UI.colors.pureInverse,
                textAlign = TextAlign.Center
            )
        )

        Spacer(Modifier.width(16.dp))
    }
}

@Composable
private fun SettingsPrimaryButton(
    @DrawableRes icon: Int,
    text: String,
    hasShadow: Boolean = false,
    backgroundGradient: Gradient = Gradient.solid(UI.colors.medium),
    textColor: Color = White,
    iconPadding: Dp = 0.dp,
    description: String? = null,
    onClick: () -> Unit
) {
    SettingsButtonRow(
        hasShadow = hasShadow,
        backgroundGradient = backgroundGradient,
        onClick = onClick
    ) {
        Spacer(Modifier.width(12.dp))

        WalletIconScaled(
            icon = icon,
            tint = textColor,
            iconScale = IconScale.M,
            padding = iconPadding
        )

        Spacer(Modifier.width(8.dp))

        Column(
            Modifier
                .weight(1f)
                .padding(top = 20.dp, bottom = 20.dp, end = 8.dp)
        ) {
            Text(
                text = text,
                style = UI.typo.b2.style(
                    color = textColor,
                    fontWeight = FontWeight.Bold,
                )
            )
            if (!description.isNullOrEmpty()) {
                Text(
                    modifier = Modifier.padding(end = 8.dp),
                    text = description,
                    style = UI.typo.nB2.style(
                        color = Gray,
                        fontWeight = FontWeight.Normal
                    ).copy(fontSize = 14.sp)
                )
            }
        }
    }
}

@Composable
private fun SettingsButtonRow(
    onClick: (() -> Unit)?,
    hasShadow: Boolean = false,
    backgroundGradient: Gradient = Gradient.solid(UI.colors.medium),
    content: @Composable RowScope.() -> Unit
) {
    Row(
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .thenIf(hasShadow) {
                drawColoredShadow(color = backgroundGradient.startColor)
            }
            .fillMaxWidth()
            .clip(UI.shapes.r4)
            .background(backgroundGradient.asHorizontalBrush(), UI.shapes.r4)
            .thenIf(onClick != null) {
                clickable {
                    onClick?.invoke()
                }
            },
        verticalAlignment = Alignment.CenterVertically
    ) {
        content()
    }
}

@Composable
private fun AccountCardButton(
    @DrawableRes icon: Int,
    text: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(UI.shapes.rFull)
            .background(UI.colors.pure, UI.shapes.rFull)
            .clickable {
                onClick()
            },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Spacer(Modifier.width(12.dp))

        WalletIconScaled(
            icon = icon,
            iconScale = IconScale.M
        )

        Spacer(Modifier.width(4.dp))

        Text(
            modifier = Modifier
                .padding(vertical = 10.dp),
            text = text,
            style = UI.typo.b2.style(
                fontWeight = FontWeight.Bold,
                color = UI.colors.pureInverse
            )
        )

        Spacer(Modifier.width(24.dp))
    }
}

@Composable
private fun CurrencyButton(
    currency: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(UI.shapes.r4)
            .border(2.dp, UI.colors.medium, UI.shapes.r4)
            .clickable {
                onClick()
            },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Spacer(Modifier.width(12.dp))

        WalletIconScaled(
            icon = R.drawable.ic_currency,
            iconScale = IconScale.M,
            padding = 0.dp
        )

        Spacer(Modifier.width(8.dp))

        Text(
            modifier = Modifier.padding(vertical = 20.dp),
            text = stringResource(R.string.set_currency),
            style = UI.typo.b2.style(
                color = UI.colors.pureInverse,
                fontWeight = FontWeight.Bold
            )
        )

        Spacer(Modifier.weight(1f))

        Text(
            text = currency,
            style = UI.typo.b1.style(
                color = UI.colors.pureInverse,
                fontWeight = FontWeight.ExtraBold
            )
        )

        Spacer(Modifier.height(4.dp))

        WalletIconScaled(
            icon = R.drawable.ic_arrow_right,
            iconScale = IconScale.M
        )

        Spacer(Modifier.width(24.dp))
    }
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

@Composable
private fun SettingsDefaultButton(
    @DrawableRes icon: Int,
    text: String,
    iconPadding: Dp = 0.dp,
    description: String? = null,
    onClick: () -> Unit,
) {
    SettingsPrimaryButton(
        icon = icon,
        text = text,
        backgroundGradient = Gradient.solid(UI.colors.medium),
        textColor = UI.colors.pureInverse,
        iconPadding = iconPadding,
        description = description
    ) {
        onClick()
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