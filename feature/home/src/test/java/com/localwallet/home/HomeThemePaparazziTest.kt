package com.localwallet.home

import com.localwallet.legacy.ui.component.transaction.LocalRoomyTransactions
import androidx.compose.runtime.CompositionLocalProvider
import com.localwallet.ui.testing.PaparazziTheme
import com.localwallet.domain.theming.AppTheme
import com.localwallet.domain.theming.Emphasis
import com.localwallet.domain.theming.PalettePresets
import com.localwallet.domain.theming.ThemeMode
import com.localwallet.ui.testing.PaparazziScreenshotTest
import org.junit.Test

/**
 * Renders the real home screen under the new theme system so the palette and
 * the Depth (glow / gradient) setting can be compared on the actual screen,
 * not just the Appearance preview card.
 */
class HomeThemePaparazziTest : PaparazziScreenshotTest() {

    private fun render(theme: AppTheme) {
        paparazzi.snapshot {
            HomeUiTestThemed(theme)
        }
    }

    // Depth comparison - same theme, increasing glow / gradient intensity.
    @Test
    fun `default dark flat`() =
        render(AppTheme.Default.copy(mode = ThemeMode.Dark, emphasis = Emphasis.Flat))

    @Test
    fun `default dark subtle`() =
        render(AppTheme.Default.copy(mode = ThemeMode.Dark, emphasis = Emphasis.Subtle))

    @Test
    fun `default dark vivid`() =
        render(AppTheme.Default.copy(mode = ThemeMode.Dark, emphasis = Emphasis.Vivid))

    // Theme comparison on the real home screen.
    @Test
    fun `default light`() =
        render(AppTheme.Default.copy(mode = ThemeMode.Light))

    @Test
    fun `gruvbox dark`() = render(
        AppTheme.Default.copy(
            mode = ThemeMode.Dark,
            palette = PalettePresets.Gruvbox,
            emphasis = Emphasis.Vivid,
        ),
    )

    // Picture themes. Black Cat and Night Blossom stay dark in light mode.
    @Test
    fun `night blossom light`() = render(
        AppTheme.Default.copy(
            mode = ThemeMode.Light,
            palette = PalettePresets.NightBlossom,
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
    fun `tabby light`() = render(
        AppTheme.Default.copy(
            mode = ThemeMode.Light,
            palette = PalettePresets.Tabby,
            emphasis = Emphasis.Vivid,
        ),
    )

    @Test
    fun `great wave light`() = render(
        AppTheme.Default.copy(
            mode = ThemeMode.Light,
            palette = PalettePresets.GreatWave,
            emphasis = Emphasis.Vivid,
        ),
    )

    @Test
    fun `night blossom dark`() = render(
        AppTheme.Default.copy(mode = ThemeMode.Dark, palette = PalettePresets.NightBlossom),
    )

    @Test
    fun `black cat light`() = render(
        AppTheme.Default.copy(mode = ThemeMode.Light, palette = PalettePresets.BlackCat),
    )

    @Test
    fun `tabby dark`() = render(
        AppTheme.Default.copy(mode = ThemeMode.Dark, palette = PalettePresets.Tabby),
    )

    @Test
    fun `great wave dark`() = render(
        AppTheme.Default.copy(mode = ThemeMode.Dark, palette = PalettePresets.GreatWave),
    )

    @Test
    fun `late payments and a shortfall`() {
        snapshot(PaparazziTheme.Light) { HomeUiTestContent(busy = true) }
    }

    @Test
    fun `nothing added yet`() {
        snapshot(PaparazziTheme.Light) { HomeUiTestContent(busy = false) }
    }

    @Test
    fun `large transaction cards`() {
        snapshot(PaparazziTheme.Light) {
            CompositionLocalProvider(LocalRoomyTransactions provides true) {
                HomeUiTestThemed(AppTheme.Default.copy(mode = ThemeMode.Light))
            }
        }
    }
}
