package com.localwallet.design.l0_system

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.localwallet.design.api.WalletDesign
import com.localwallet.design.system.WalletMaterial3Theme
import com.localwallet.design.system.ThemeAccents
import com.localwallet.design.system.colors.PaletteResolver
import com.localwallet.domain.theming.AppTheme
import com.localwallet.domain.theming.ThemeMode

@Deprecated("Old design system. Use `:wallet-design` and Material3")
val LocalWalletColors = compositionLocalOf<WalletColors> { error("No WalletColors") }

@Deprecated("Old design system. Use `:wallet-design` and Material3")
val LocalWalletTypography = compositionLocalOf<WalletTypography> { error("No WalletTypography") }

@Deprecated("Old design system. Use `:wallet-design` and Material3")
val LocalWalletShapes = compositionLocalOf<WalletShapes> { error("No WalletShapes") }

@Deprecated("Old design system. Use `:wallet-design` and Material3")
object UI {
    val colors: WalletColors
        @Composable
        @ReadOnlyComposable
        get() = LocalWalletColors.current

    val typo: WalletTypography
        @Composable
        @ReadOnlyComposable
        get() = LocalWalletTypography.current

    val shapes: WalletShapes
        @Composable
        @ReadOnlyComposable
        get() = LocalWalletShapes.current
}

/**
 * Provides both colour systems from a single [AppTheme].
 *
 * The legacy `UI.colors` and the Material3 scheme are derived from the same
 * resolved palette, which is what keeps a user-chosen accent consistent across
 * old and new screens.
 */
@Composable
fun WalletTheme(
    appTheme: AppTheme,
    design: WalletDesign,
    isDarkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    // When "Use wallpaper colours" is on (Android 12+), the chrome is resolved
    // from the live wallpaper scheme so every screen - not just the Material3
    // ones - follows Material You. Otherwise the chosen palette is used.
    val context = LocalContext.current
    val dynamic = appTheme.useWallpaperColors && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val resolved = remember(appTheme, isDarkTheme, dynamic, context) {
        if (dynamic) {
            val dark = when (appTheme.mode) {
                ThemeMode.Light -> false
                ThemeMode.Dark, ThemeMode.Amoled -> true
                ThemeMode.SystemAuto -> isDarkTheme
            }
            val scheme = if (dark) {
                dynamicDarkColorScheme(context)
            } else {
                dynamicLightColorScheme(context)
            }
            PaletteResolver.resolveDynamic(scheme, appTheme, isDarkTheme)
        } else {
            PaletteResolver.resolve(appTheme, isDarkTheme)
        }
    }
    val colors = remember(resolved) { resolved.asLegacyWalletColors() }

    // Legacy screens read top-level colour constants directly rather than
    // UI.colors; this is what makes those follow the user's palette too.
    //
    // It has to be a SideEffect, not a write during composition: updating
    // snapshot state mid-composition is a backwards write, so readers that had
    // already composed kept the old colours until the app was restarted.
    // Running it after composition settles invalidates them properly.
    SideEffect {
        ThemeAccents.update(resolved)
    }
    val typography = design.typography()
    val shapes = design.shapes()

    CompositionLocalProvider(
        LocalWalletColors provides colors,
        LocalWalletTypography provides typography,
        LocalWalletShapes provides shapes
    ) {
        val view = LocalView.current
        if (!view.isInEditMode && view.context is Activity) {
            SideEffect {
                val window = (view.context as Activity).window
                window.statusBarColor = Color.Transparent.toArgb()
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars =
                    colors.isLight
            }
        }

        WalletMaterial3Theme(
            theme = appTheme,
            colors = resolved,
            content = content,
        )
    }
}
