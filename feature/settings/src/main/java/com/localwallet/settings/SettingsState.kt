package com.localwallet.settings

import androidx.compose.runtime.Immutable
import com.localwallet.base.legacy.Theme

data class SettingsState(
    val currencyCode: String,
    val name: String,
    val currentTheme: Theme,
    val lockApp: Boolean,
    val showNotifications: Boolean,
    val hideCurrentBalance: Boolean,
    val hideIncome: Boolean,
    val treatTransfersAsIncomeExpense: Boolean,
    val startDateOfMonth: String,
    val progressState: Boolean,
    val languageOptionVisible: Boolean,
    val autoBackup: AutoBackupStatus,
    val unlockPrompt: UnlockPrompt?,
)

/** Shown while a protected file waits for its password. */
@Immutable
data class UnlockPrompt(
    val wrongPassword: Boolean,
    val busy: Boolean,
)

sealed interface AutoBackupStatus {
    data object Off : AutoBackupStatus
    data object Failing : AutoBackupStatus

    /** Null before the first one. */
    data class On(val daysSinceLast: Int?) : AutoBackupStatus
}
