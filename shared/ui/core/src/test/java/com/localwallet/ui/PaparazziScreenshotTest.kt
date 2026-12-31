package com.localwallet.ui

import androidx.compose.runtime.CompositionLocalProvider
import com.localwallet.ui.component.LocalMotion
import androidx.compose.runtime.Composable
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.localwallet.design.system.WalletMaterial3Theme
import org.junit.Rule

open class PaparazziScreenshotTest {
    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_6_PRO,
        showSystemUi = true,
        maxPercentDifference = 0.001
    )

    protected fun snapshot(theme: PaparazziTheme, content: @Composable () -> Unit) {
        paparazzi.snapshot {
            WalletMaterial3Theme(
                dark = when (theme) {
                    PaparazziTheme.Light -> false
                    PaparazziTheme.Dark -> true
                },
                isTrueBlack = false
            ) {
                CompositionLocalProvider(LocalMotion provides false) { content() }
            }
        }
    }
}

enum class PaparazziTheme {
    Light, Dark
}