package com.localwallet.streaks

import com.google.testing.junit.testparameterinjector.TestParameter
import com.google.testing.junit.testparameterinjector.TestParameterInjector
import com.localwallet.domain.theming.AppTheme
import com.localwallet.domain.theming.Palette
import com.localwallet.domain.theming.PalettePresets
import com.localwallet.domain.theming.ThemeMode
import com.localwallet.domain.usecase.streak.RecordedDays
import com.localwallet.legacy.LocalWalletPreview
import com.localwallet.ui.testing.PaparazziScreenshotTest
import org.junit.Test
import org.junit.runner.RunWith
import java.time.DayOfWeek
import java.time.LocalDate

@RunWith(TestParameterInjector::class)
class StreaksPaparazziTest : PaparazziScreenshotTest() {

    @Suppress("unused")
    enum class Look(val palette: Palette, val mode: ThemeMode) {
        DefaultLight(PalettePresets.Default, ThemeMode.Light),
        DefaultDark(PalettePresets.Default, ThemeMode.Dark),
        GruvboxDark(PalettePresets.Gruvbox, ThemeMode.Dark),
    }

    @Suppress("unused")
    enum class Case(val daysAgo: List<Int>) {
        Going((1..14).toList() - 6 + (20..27)),
        New(emptyList()),
    }

    @Test
    fun streaks(@TestParameter look: Look, @TestParameter case: Case) {
        val today = LocalDate.of(2026, 12, 24)
        val days = case.daysAgo.map { today.minusDays(it.toLong()) }
        val state = StreaksCalculator.calculate(
            recorded = RecordedDays(
                transactions = days + days,
                spending = days.filter { it.dayOfMonth % 3 != 0 }.toSet(),
                confirmedNoSpend = emptySet(),
            ),
            goalsReached = 0,
            today = today,
            firstDayOfWeek = DayOfWeek.MONDAY,
        )
        paparazzi.snapshot {
            LocalWalletPreview(appTheme = AppTheme.Default.copy(mode = look.mode, palette = look.palette)) {
                StreaksUI(state = state, onEvent = {}, onBack = {})
            }
        }
    }
}
