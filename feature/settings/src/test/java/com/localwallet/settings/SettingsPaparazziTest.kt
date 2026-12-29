package com.localwallet.settings

import com.google.testing.junit.testparameterinjector.TestParameter
import com.google.testing.junit.testparameterinjector.TestParameterInjector
import com.localwallet.ui.testing.PaparazziScreenshotTest
import com.localwallet.ui.testing.PaparazziTheme
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(TestParameterInjector::class)
class SettingsPaparazziTest(
    @TestParameter
    private val theme: PaparazziTheme,
) : PaparazziScreenshotTest() {
    @Test
    fun `settings`() {
        snapshot(theme) {
            SettingsUiTest(theme == PaparazziTheme.Dark)
        }
    }
}
