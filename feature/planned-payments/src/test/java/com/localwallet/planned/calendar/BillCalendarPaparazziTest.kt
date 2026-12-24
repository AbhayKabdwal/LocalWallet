package com.localwallet.planned.calendar

import com.google.testing.junit.testparameterinjector.TestParameter
import com.google.testing.junit.testparameterinjector.TestParameterInjector
import com.localwallet.domain.theming.AppTheme
import com.localwallet.domain.theming.ThemeMode
import com.localwallet.legacy.LocalWalletPreview
import com.localwallet.ui.testing.PaparazziScreenshotTest
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID

@RunWith(TestParameterInjector::class)
class BillCalendarPaparazziTest : PaparazziScreenshotTest() {
    @Suppress("unused")
    enum class Look(val mode: ThemeMode) { Light(ThemeMode.Light), Dark(ThemeMode.Dark) }

    private fun bill(day: Int, title: String, amount: Double, income: Boolean = false) = Bill(
        id = UUID(0, day.toLong()),
        title = title,
        category = null,
        date = LocalDate.of(2026, 12, day),
        amount = amount,
        currency = "EUR",
        inBaseCurrency = amount,
        isIncome = income,
    )

    @Test
    fun calendar(@TestParameter look: Look, @TestParameter empty: Boolean) {
        val state = BillCalendarState(
            today = LocalDate.of(2026, 12, 14),
            month = YearMonth.of(2026, 12),
            currency = "EUR",
            bills = if (empty) {
                emptyList()
            } else {
                listOf(
                    bill(10, "Electricity", 64.0),
                    bill(18, "Phone plan", 15.0),
                    bill(18, "Streaming", 12.99),
                    bill(28, "Salary", 2100.0, income = true),
                    bill(31, "Rent", 620.0),
                )
            },
        )
        paparazzi.snapshot {
            LocalWalletPreview(appTheme = AppTheme.Default.copy(mode = look.mode)) {
                BillCalendarUI(state = state, onEvent = {}, onBack = {})
            }
        }
    }
}
