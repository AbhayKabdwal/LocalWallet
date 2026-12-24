package com.localwallet.home.tips

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.google.testing.junit.testparameterinjector.TestParameter
import com.google.testing.junit.testparameterinjector.TestParameterInjector
import com.localwallet.design.l0_system.UI
import com.localwallet.domain.theming.AppTheme
import com.localwallet.domain.theming.ThemeMode
import com.localwallet.legacy.LocalWalletPreview
import com.localwallet.legacy.ui.component.ProtectFileForm
import com.localwallet.ui.testing.PaparazziScreenshotTest
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(TestParameterInjector::class)
class TipPaparazziTest : PaparazziScreenshotTest() {
    @Suppress("unused")
    enum class Look(val mode: ThemeMode) { Light(ThemeMode.Light), Dark(ThemeMode.Dark) }

    @Test
    fun tips(@TestParameter look: Look) {
        paparazzi.snapshot {
            LocalWalletPreview(appTheme = AppTheme.Default.copy(mode = look.mode)) {
                Column(
                    Modifier.fillMaxSize().background(UI.colors.pure).padding(top = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    listOf(Tip.StartingBalance, Tip.QuickTile, Tip.Backup, Tip.SpendingWidget).forEach {
                        TipCard(it, onAction = {}, onClose = {}, onTurnOff = {})
                    }
                }
            }
        }
    }

    @Test
    fun passwordForm(@TestParameter look: Look) {
        paparazzi.snapshot {
            LocalWalletPreview(appTheme = AppTheme.Default.copy(mode = look.mode)) {
                Column(Modifier.fillMaxSize().background(UI.colors.pure).padding(24.dp)) {
                    ProtectFileForm("secret", "secre+", onPasswordChange = {}, onRepeatedChange = {})
                }
            }
        }
    }
}
