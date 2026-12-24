package com.localwallet.categories.rules

import com.google.testing.junit.testparameterinjector.TestParameter
import com.google.testing.junit.testparameterinjector.TestParameterInjector
import com.localwallet.data.model.Category
import com.localwallet.data.model.CategoryId
import com.localwallet.data.model.primitive.ColorInt
import com.localwallet.data.model.primitive.NotBlankTrimmedString
import com.localwallet.domain.theming.AppTheme
import com.localwallet.domain.theming.ThemeMode
import com.localwallet.legacy.LocalWalletPreview
import com.localwallet.ui.testing.PaparazziScreenshotTest
import kotlinx.collections.immutable.persistentListOf
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(TestParameterInjector::class)
class CategoryRulesPaparazziTest : PaparazziScreenshotTest() {
    @Suppress("unused")
    enum class Look(val mode: ThemeMode) { Light(ThemeMode.Light), Dark(ThemeMode.Dark) }

    private fun category(name: String, color: Long) = Category(
        id = CategoryId(UUID.randomUUID()),
        name = NotBlankTrimmedString.unsafe(name),
        color = ColorInt(color.toInt()),
        icon = null,
        orderNum = 0.0,
    )

    @Test
    fun rules(@TestParameter look: Look) {
        val transport = category("Transport", 0xFF3B7DD8)
        val food = category("Food", 0xFFD98A2B)
        val state = CategoryRulesState(
            rules = persistentListOf(
                RuleRow(UUID.randomUUID(), "Uber", transport),
                RuleRow(UUID.randomUUID(), "Uber Eats", food),
            ),
            categories = persistentListOf(transport, food),
        )
        paparazzi.snapshot {
            LocalWalletPreview(appTheme = AppTheme.Default.copy(mode = look.mode)) {
                CategoryRulesUI(state = state, onEvent = {}, onBack = {})
            }
        }
    }
}
