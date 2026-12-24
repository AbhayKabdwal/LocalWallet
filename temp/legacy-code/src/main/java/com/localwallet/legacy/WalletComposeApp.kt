package com.localwallet.legacy

import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import com.localwallet.base.legacy.Theme
import com.localwallet.base.legacy.appContext
import com.localwallet.design.WalletContext
import com.localwallet.design.api.WalletDesign
import com.localwallet.design.api.walletContext
import com.localwallet.design.api.systems.LocalWalletDesign
import com.localwallet.design.l0_system.UI
import com.localwallet.design.utils.WalletPreview
import com.localwallet.domain.RootScreen
import com.localwallet.domain.theming.AppTheme
import com.localwallet.navigation.Navigation
import com.localwallet.navigation.NavigationRoot

@Deprecated("Old design system. Use `:wallet-design` and Material3")
@Composable
fun localWalletCtx(): LocalWalletCtx = walletContext() as LocalWalletCtx

@Deprecated("Old design system. Use `:wallet-design` and Material3")
@Composable
fun rootView(): View = LocalView.current

@Deprecated("Old design system. Use `:wallet-design` and Material3")
@Composable
fun rootActivity(): AppCompatActivity = LocalContext.current as AppCompatActivity

@Composable
fun rootScreen(): RootScreen = LocalContext.current as RootScreen

@Deprecated("Old design system. Use `:wallet-design` and Material3")
@Composable
fun LocalWalletComponentPreview(
    theme: Theme = Theme.LIGHT,
    Content: @Composable BoxScope.() -> Unit
) {
    LocalWalletPreview(
        theme = theme
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(UI.colors.pure),
            contentAlignment = Alignment.Center
        ) {
            Content()
        }
    }
}

@Deprecated("Old design system. Use `:wallet-design` and Material3")
@Composable
fun LocalWalletPreview(
    theme: Theme = Theme.LIGHT,
    content: @Composable BoxWithConstraintsScope.() -> Unit
) {
    appContext = rootView().context
    WalletPreview(
        theme = theme,
        design = appDesign(LocalWalletCtx()),
    ) {
        NavigationRoot(navigation = Navigation()) {
            content()
        }
    }
}

/**
 * Preview variant that applies a full [AppTheme] (palette + depth), so
 * screenshot tests can compare palettes and the Depth setting on a real screen.
 */
@Deprecated("Old design system. Use `:wallet-design` and Material3")
@Composable
fun LocalWalletPreview(
    appTheme: AppTheme,
    content: @Composable BoxWithConstraintsScope.() -> Unit
) {
    appContext = rootView().context
    WalletPreview(
        design = appDesign(LocalWalletCtx()),
        appTheme = appTheme,
    ) {
        NavigationRoot(navigation = Navigation()) {
            content()
        }
    }
}

@Deprecated("Old design system. Use `:wallet-design` and Material3")
fun appDesign(context: LocalWalletCtx): WalletDesign = object : LocalWalletDesign() {
    override fun context(): WalletContext = context
}
