package com.localwallet.design.api

import com.localwallet.base.legacy.Theme
import com.localwallet.design.WalletContext
import com.localwallet.design.l0_system.WalletColors
import com.localwallet.design.l0_system.WalletShapes
import com.localwallet.design.l0_system.WalletTypography

@Deprecated("Old design system. Use `:wallet-design` and Material3")
interface WalletDesign {
    @Deprecated("Old design system. Use `:wallet-design` and Material3")
    fun context(): WalletContext

    @Deprecated("Old design system. Use `:wallet-design` and Material3")
    fun typography(): WalletTypography

    @Deprecated("Old design system. Use `:wallet-design` and Material3")
    fun colors(theme: Theme, isDarkModeEnabled: Boolean): WalletColors

    @Deprecated("Old design system. Use `:wallet-design` and Material3")
    fun shapes(): WalletShapes
}
