package com.localwallet.onboarding.steps

import androidx.compose.runtime.Composable
import com.localwallet.ui.testing.PaparazziScreenshotTest
import com.localwallet.ui.testing.PaparazziTheme
import org.junit.Test

class BankAlertsPaparazziTest : PaparazziScreenshotTest() {
    @Test
    fun `before access, light`() = snapshot(PaparazziTheme.Light) { Step(granted = false) }

    @Test
    fun `before access, dark`() = snapshot(PaparazziTheme.Dark) { Step(granted = false) }

    @Test
    fun `with access`() = snapshot(PaparazziTheme.Light) { Step(granted = true) }

    @Composable
    private fun Step(granted: Boolean) = BankAlertsStep(granted, onTurnOn = {}, onDone = {}, onSkip = {})
}
