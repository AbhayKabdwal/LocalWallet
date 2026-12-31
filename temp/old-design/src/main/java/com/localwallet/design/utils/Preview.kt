package com.localwallet.design.utils

import androidx.compose.runtime.CompositionLocalProvider
import com.localwallet.ui.component.LocalMotion
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.localwallet.base.resource.AndroidResourceProvider
import com.localwallet.base.legacy.Theme
import com.localwallet.base.time.impl.DeviceTimeProvider
import com.localwallet.base.time.impl.StandardTimeConverter
import com.localwallet.design.WalletContext
import com.localwallet.design.api.WalletDesign
import com.localwallet.design.api.WalletUI
import com.localwallet.design.api.systems.LocalWalletDesign
import com.localwallet.design.l0_system.UI
import com.localwallet.domain.theming.AppTheme
import com.localwallet.domain.theming.ThemeMode
import com.localwallet.ui.time.impl.AndroidDevicePreferences
import com.localwallet.ui.time.impl.WalletTimeFormatter

@Deprecated("Old design system. Use `:wallet-design` and Material3")
@Composable
fun WalletComponentPreview(
    modifier: Modifier = Modifier,
    design: WalletDesign = defaultDesign(),
    theme: Theme = Theme.LIGHT,
    content: @Composable BoxScope.() -> Unit
) {
    WalletPreview(
        design = design,
        theme = theme
    ) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(UI.colors.pure),
            contentAlignment = Alignment.Center
        ) {
            content()
        }
    }
}

@Deprecated("Old design system. Use `:wallet-design` and Material3")
@Composable
fun WalletPreview(
    design: WalletDesign,
    theme: Theme = Theme.LIGHT,
    content: @Composable BoxWithConstraintsScope.() -> Unit
) {
    design.context().switchTheme(theme = theme)
    val timeProvider = DeviceTimeProvider()
    val timeConverter = StandardTimeConverter(timeProvider)
    WalletUI(
        design = design,
        // Colours now come from AppTheme, not from the legacy switchTheme call
        // above. Without this the preview fell back to AppTheme.Default, whose
        // mode is SystemAuto - so every `theme = Theme.DARK` preview and every
        // dark Paparazzi snapshot rendered in light colours.
        appTheme = AppTheme.Default.copy(mode = theme.toThemeMode()),
        content = { CompositionLocalProvider(LocalMotion provides false) { content() } },
        timeConverter = timeConverter,
        timeProvider = timeProvider,
        timeFormatter = WalletTimeFormatter(
            resourceProvider = AndroidResourceProvider(LocalContext.current),
            timeProvider = timeProvider,
            converter = timeConverter,
            devicePreferences = AndroidDevicePreferences(LocalContext.current)
        )
    )
}

/**
 * Preview variant that takes a full [AppTheme], so the palette and the Depth
 * (emphasis) can be exercised - not just the light/dark flag. Used by screenshot
 * tests that compare palettes / depth on a real legacy screen.
 */
@Deprecated("Old design system. Use `:wallet-design` and Material3")
@Composable
fun WalletPreview(
    design: WalletDesign,
    appTheme: AppTheme,
    content: @Composable BoxWithConstraintsScope.() -> Unit
) {
    design.context().switchTheme(theme = appTheme.mode.toLegacyTheme())
    val timeProvider = DeviceTimeProvider()
    val timeConverter = StandardTimeConverter(timeProvider)
    WalletUI(
        design = design,
        appTheme = appTheme,
        content = { CompositionLocalProvider(LocalMotion provides false) { content() } },
        timeConverter = timeConverter,
        timeProvider = timeProvider,
        timeFormatter = WalletTimeFormatter(
            resourceProvider = AndroidResourceProvider(LocalContext.current),
            timeProvider = timeProvider,
            converter = timeConverter,
            devicePreferences = AndroidDevicePreferences(LocalContext.current)
        )
    )
}

@Deprecated("Old design system. Use `:wallet-design` and Material3")
fun defaultDesign(): WalletDesign = object : LocalWalletDesign() {
    override fun context(): WalletContext = object : WalletContext() {
    }
}

/** Bridges the legacy preview flag onto the theme mode the app actually uses. */
private fun Theme.toThemeMode(): ThemeMode = when (this) {
    Theme.LIGHT -> ThemeMode.Light
    Theme.DARK -> ThemeMode.Dark
    Theme.AMOLED_DARK -> ThemeMode.Amoled
    Theme.AUTO -> ThemeMode.SystemAuto
}

private fun ThemeMode.toLegacyTheme(): Theme = when (this) {
    ThemeMode.Light -> Theme.LIGHT
    ThemeMode.Dark -> Theme.DARK
    ThemeMode.Amoled -> Theme.AMOLED_DARK
    ThemeMode.SystemAuto -> Theme.AUTO
}
