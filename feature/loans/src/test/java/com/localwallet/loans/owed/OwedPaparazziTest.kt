package com.localwallet.loans.owed

import com.google.testing.junit.testparameterinjector.TestParameter
import com.google.testing.junit.testparameterinjector.TestParameterInjector
import com.localwallet.domain.theming.AppTheme
import com.localwallet.domain.theming.ThemeMode
import com.localwallet.legacy.LocalWalletPreview
import com.localwallet.ui.testing.PaparazziScreenshotTest
import kotlinx.collections.immutable.persistentListOf
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.util.UUID

@RunWith(TestParameterInjector::class)
class OwedPaparazziTest : PaparazziScreenshotTest() {
    @Suppress("unused")
    enum class Look(val mode: ThemeMode) { Light(ThemeMode.Light), Dark(ThemeMode.Dark) }

    private fun item(title: String, note: String, amount: Double, remaining: Double) = OwedItem(
        id = UUID.randomUUID(),
        title = title,
        note = note,
        date = LocalDate.of(2026, 12, 5),
        currency = "EUR",
        amount = amount,
        remaining = remaining,
        accounts = persistentListOf(OwedAccount(UUID.randomUUID(), "Bank")),
        canBeLoan = true,
    )

    @Test
    fun owed(@TestParameter look: Look, @TestParameter empty: Boolean) {
        val state = if (empty) {
            OwedState(persistentListOf(), persistentListOf())
        } else {
            OwedState(
                waiting = persistentListOf(
                    item("Dinner", "Owed by Sam", 32.5, 32.5),
                    item("Concert tickets", "Owed by Maya", 120.0, 70.0),
                ),
                settled = persistentListOf(item("Headphones", "Refund", 89.0, 0.0)),
            )
        }
        paparazzi.snapshot {
            LocalWalletPreview(appTheme = AppTheme.Default.copy(mode = look.mode)) {
                OwedUI(state = state, onEvent = {}, onBack = {})
            }
        }
    }
}
