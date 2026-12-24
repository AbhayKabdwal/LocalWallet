package com.localwallet.appearance

import com.localwallet.design.system.WalletMaterial3Theme
import com.localwallet.domain.theming.AppTheme
import com.localwallet.domain.theming.Emphasis
import com.localwallet.domain.theming.PalettePresets
import com.localwallet.domain.theming.ThemeMode
import com.localwallet.ui.testing.PaparazziScreenshotTest
import kotlinx.collections.immutable.toImmutableList
import org.junit.Test

class AppearancePaparazziTest : PaparazziScreenshotTest() {

    private fun render(theme: AppTheme) {
        paparazzi.snapshot {
            WalletMaterial3Theme(theme = theme) {
                AppearanceUi(
                    state = AppearanceState(
                        theme = theme,
                        presets = PalettePresets.all.toImmutableList(),
                        supportsWallpaperColors = true,
                    ),
                    onEvent = {},
                    onBack = {},
                )
            }
        }
    }

    @Test
    fun `default light`() = render(AppTheme.Default.copy(mode = ThemeMode.Light))

    @Test
    fun `default dark`() = render(AppTheme.Default.copy(mode = ThemeMode.Dark))

    @Test
    fun `nord light`() = render(
        AppTheme.Default.copy(mode = ThemeMode.Light, palette = PalettePresets.Nord),
    )

    @Test
    fun `gruvbox dark`() = render(
        AppTheme.Default.copy(mode = ThemeMode.Dark, palette = PalettePresets.Gruvbox),
    )

    @Test
    fun `black cat amoled`() = render(
        AppTheme.Default.copy(mode = ThemeMode.Amoled, palette = PalettePresets.BlackCat),
    )

    // Depth (Emphasis) variants - the "default dark" test above is the Subtle
    // middle; these are the Flat and Vivid ends of the Depth selector.
    @Test
    fun `default dark flat`() = render(
        AppTheme.Default.copy(mode = ThemeMode.Dark, emphasis = Emphasis.Flat),
    )

    @Test
    fun `default dark vivid`() = render(
        AppTheme.Default.copy(mode = ThemeMode.Dark, emphasis = Emphasis.Vivid),
    )
}
