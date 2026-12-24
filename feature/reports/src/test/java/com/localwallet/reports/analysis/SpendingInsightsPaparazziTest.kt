package com.localwallet.reports.analysis

import java.time.LocalDate
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import com.google.testing.junit.testparameterinjector.TestParameter
import com.google.testing.junit.testparameterinjector.TestParameterInjector
import com.localwallet.base.legacy.Theme
import com.localwallet.design.l0_system.UI
import com.localwallet.legacy.LocalWalletPreview
import com.localwallet.ui.testing.PaparazziScreenshotTest
import com.localwallet.ui.testing.PaparazziTheme
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(TestParameterInjector::class)
class SpendingInsightsPaparazziTest(
    @TestParameter
    private val theme: PaparazziTheme,
) : PaparazziScreenshotTest() {

    private val kept = SpendingInsightsCalculator.calculate(
        rows = listOf(
            SpendRow(45_000.0, isExpense = false, categoryName = null, title = "Salary", date = LocalDate.ofEpochDay(1)),
            SpendRow(9_800.0, isExpense = true, categoryName = "Food", title = "Groceries", date = LocalDate.ofEpochDay(2)),
            SpendRow(6_400.0, isExpense = true, categoryName = "Rent", title = "Rent", date = LocalDate.ofEpochDay(3)),
            SpendRow(3_100.0, isExpense = true, categoryName = "Transport", title = "Fuel", date = LocalDate.ofEpochDay(4)),
            SpendRow(2_000.0, isExpense = true, categoryName = null, title = "ATM", date = LocalDate.ofEpochDay(5)),
        ),
        days = 30,
    )

    private val overspent = SpendingInsightsCalculator.calculate(
        rows = listOf(
            SpendRow(10_000.0, isExpense = false, categoryName = null, title = "Salary", date = LocalDate.ofEpochDay(1)),
            SpendRow(14_500.0, isExpense = true, categoryName = "Travel", title = "Flight", date = LocalDate.ofEpochDay(2)),
        ),
        days = 30,
    )

    @Test
    fun `snapshot insights when money was kept`() {
        snapshotCard(kept)
    }

    @Test
    fun `snapshot insights when overspent`() {
        snapshotCard(overspent)
    }

    private fun snapshotCard(insights: SpendingInsights) {
        snapshot(theme) {
            LocalWalletPreview(
                theme = when (theme) {
                    PaparazziTheme.Light -> Theme.LIGHT
                    PaparazziTheme.Dark -> Theme.DARK
                },
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(UI.colors.pure),
                ) {
                    SpendingInsightsCard(insights = insights, currency = "INR")
                }
            }
        }
    }
}
