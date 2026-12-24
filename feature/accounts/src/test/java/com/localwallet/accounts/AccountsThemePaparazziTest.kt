package com.localwallet.accounts

import com.localwallet.domain.theming.AppTheme
import com.localwallet.domain.theming.Emphasis
import com.localwallet.domain.theming.PalettePresets
import com.localwallet.domain.theming.ThemeMode
import com.localwallet.ui.testing.PaparazziScreenshotTest
import org.junit.Test

/**
 * Renders the accounts tab under the picture themes so their header
 * can be checked on a second main screen, not just home.
 */
class AccountsThemePaparazziTest : PaparazziScreenshotTest() {

    private fun render(theme: AppTheme) {
        paparazzi.snapshot {
            AccountsTabThemedUITest(theme)
        }
    }

    @Test
    fun `tabby light`() = render(
        AppTheme.Default.copy(
            mode = ThemeMode.Light,
            palette = PalettePresets.Tabby,
            emphasis = Emphasis.Vivid,
        ),
    )

    @Test
    fun `black cat dark`() = render(
        AppTheme.Default.copy(
            mode = ThemeMode.Dark,
            palette = PalettePresets.BlackCat,
            emphasis = Emphasis.Vivid,
        ),
    )

    @Test
    fun `great wave light`() = render(
        AppTheme.Default.copy(mode = ThemeMode.Light, palette = PalettePresets.GreatWave),
    )

    @Test
    fun `night blossom dark`() = render(
        AppTheme.Default.copy(mode = ThemeMode.Dark, palette = PalettePresets.NightBlossom),
    )
}
