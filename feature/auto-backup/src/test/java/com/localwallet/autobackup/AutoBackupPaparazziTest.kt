package com.localwallet.autobackup

import android.net.Uri
import com.google.testing.junit.testparameterinjector.TestParameter
import com.google.testing.junit.testparameterinjector.TestParameterInjector
import com.localwallet.domain.theming.AppTheme
import com.localwallet.domain.theming.ThemeMode
import com.localwallet.legacy.LocalWalletPreview
import com.localwallet.ui.testing.PaparazziScreenshotTest
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(TestParameterInjector::class)
class AutoBackupPaparazziTest : PaparazziScreenshotTest() {
    @Suppress("unused")
    enum class Look(val mode: ThemeMode) { Light(ThemeMode.Light), Dark(ThemeMode.Dark) }

    enum class Case { Off, On, Failing }

    @Test
    fun screen(@TestParameter look: Look, @TestParameter case: Case) {
        val folder = Destination(DestinationKind.Folder, Uri.EMPTY, "Wallet backups")
        val state = when (case) {
            Case.Off -> AutoBackupState()
            Case.On -> AutoBackupState(
                on = AutoBackupState.On(folder, AutoBackupState.LastBackup(0, "24 Dec 2026, 09:00"), null),
            )
            Case.Failing -> AutoBackupState(
                on = AutoBackupState.On(
                    folder,
                    AutoBackupState.LastBackup(4, "20 Dec 2026, 09:00"),
                    BackupProblem.PlaceGone,
                ),
            )
        }
        paparazzi.snapshot {
            LocalWalletPreview(appTheme = AppTheme.Default.copy(mode = look.mode)) {
                AutoBackupUI(state = state, onEvent = {}, onPickFolder = {}, onPickFile = {}, onBack = {})
            }
        }
    }
}
