package com.localwallet.reports.charts

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.google.testing.junit.testparameterinjector.TestParameter
import com.google.testing.junit.testparameterinjector.TestParameterInjector
import com.localwallet.design.l0_system.UI
import com.localwallet.domain.theming.AppTheme
import com.localwallet.domain.theming.Palette
import com.localwallet.domain.theming.PalettePresets
import com.localwallet.domain.theming.ThemeMode
import com.localwallet.legacy.LocalWalletPreview
import com.localwallet.ui.testing.PaparazziScreenshotTest
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(TestParameterInjector::class)
class OverviewPaparazziTest : PaparazziScreenshotTest() {

    @Suppress("unused")
    enum class Look(val palette: Palette, val mode: ThemeMode) {
        DefaultLight(PalettePresets.Default, ThemeMode.Light),
        DefaultDark(PalettePresets.Default, ThemeMode.Dark),
        GreatWaveLight(PalettePresets.GreatWave, ThemeMode.Light),
        SolarizedDark(PalettePresets.Solarized, ThemeMode.Dark),
    }

    /** The overview is several screens long; each part is a picture of its own. */
    @Suppress("unused")
    enum class Part(val of: (OverviewState) -> OverviewState) {
        ThisMonth({ OverviewState(currency = it.currency, pace = it.pace, daily = it.daily) }),
        Habits({ OverviewState(currency = it.currency, weekdays = it.weekdays, recurring = it.recurring) }),
        Merchants({ OverviewState(currency = it.currency, merchants = it.merchants, trends = it.trends) }),
        LongRun({ OverviewState(currency = it.currency, months = it.months) }),
    }

    @Test
    fun overview(@TestParameter look: Look, @TestParameter part: Part) {
        paparazzi.snapshot {
            LocalWalletPreview(appTheme = AppTheme.Default.copy(mode = look.mode, palette = look.palette)) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(UI.colors.pure)
                        .padding(top = 48.dp),
                ) {
                    OverviewContent(state = part.of(sampleOverviewState()), onEvent = {})
                }
            }
        }
    }
}
