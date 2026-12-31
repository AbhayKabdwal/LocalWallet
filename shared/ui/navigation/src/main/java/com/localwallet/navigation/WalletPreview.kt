package com.localwallet.navigation

import androidx.compose.runtime.CompositionLocalProvider
import com.localwallet.ui.component.LocalMotion
import androidx.compose.runtime.Composable
import com.localwallet.design.system.WalletMaterial3Theme

@Composable
fun WalletPreview(
    dark: Boolean = false,
    content: @Composable () -> Unit,
) {
    NavigationRoot(navigation = Navigation()) {
        WalletMaterial3Theme(dark = dark, isTrueBlack = false, content = { CompositionLocalProvider(LocalMotion provides false) { content() } })
    }
}
