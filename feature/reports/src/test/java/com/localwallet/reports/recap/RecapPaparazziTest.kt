package com.localwallet.reports.recap

import com.google.testing.junit.testparameterinjector.TestParameter
import com.google.testing.junit.testparameterinjector.TestParameterInjector
import com.localwallet.domain.theming.AppTheme
import com.localwallet.domain.theming.ThemeMode
import com.localwallet.legacy.LocalWalletPreview
import com.localwallet.reports.analysis.CategoryTrend
import com.localwallet.reports.analysis.MerchantSpend
import com.localwallet.reports.analysis.SpendRow
import com.localwallet.ui.testing.PaparazziScreenshotTest
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(TestParameterInjector::class)
class RecapPaparazziTest : PaparazziScreenshotTest() {
    @Suppress("unused")
    enum class Look(val mode: ThemeMode) { Light(ThemeMode.Light), Dark(ThemeMode.Dark) }

    enum class Case { Full, None }

    @Test
    fun recap(@TestParameter look: Look, @TestParameter case: Case) {
        val state = when (case) {
            Case.None -> RecapState(loading = false, currency = "EUR")
            Case.Full -> RecapState(
                loading = false,
                currency = "EUR",
                hasPrevious = true,
                goals = listOf(GoalProgress("New phone", 180.0, 650.0, "EUR")),
                recap = MonthRecap(
                    start = LocalDate.of(2026, 11, 1),
                    lastDay = LocalDate.of(2026, 11, 30),
                    spent = 1420.5,
                    income = 2100.0,
                    spentBefore = 1310.0,
                    biggestChange = CategoryTrend("Groceries", 412.0, 268.5),
                    topShop = MerchantSpend("Lidl", 286.4, 9, 0.2),
                    largestExpense = SpendRow(620.0, true, "Rent", "Rent", LocalDate.of(2026, 11, 1)),
                    categories = listOf(
                        RecapCategory("Rent", 0.44, color = 0xFF5C3DF5.toInt()),
                        RecapCategory("Groceries", 0.29, color = 0xFF12B880.toInt()),
                        RecapCategory("Eating out", 0.12, color = 0xFFF57A3D.toInt()),
                        RecapCategory("", 0.1, RecapCategory.Kind.Without),
                        RecapCategory("", 0.05, RecapCategory.Kind.Rest),
                    ),
                ),
            )
        }
        paparazzi.snapshot {
            LocalWalletPreview(appTheme = AppTheme.Default.copy(mode = look.mode)) {
                RecapUI(state = state, onEvent = {}, onBack = {})
            }
        }
    }
}
