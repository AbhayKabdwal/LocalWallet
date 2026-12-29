package com.localwallet.design

import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.localwallet.base.legacy.Theme

@Deprecated("Legacy code. Don't use it, please.")
abstract class WalletContext {
    @Deprecated("Old design system. Use `:wallet-design` and Material3")
    var theme: Theme by mutableStateOf(Theme.LIGHT)
        private set

    // Observable, because the screen changes size when it is turned or shares the display.
    private var measuredWidth by mutableIntStateOf(-1)
    private var measuredHeight by mutableIntStateOf(-1)

    @Deprecated("Old design system. Use `:wallet-design` and Material3")
    var screenWidth: Int
        get() = measuredWidth.takeIf { it > 0 } ?: error("screenWidth not initialized")
        set(value) {
            measuredWidth = value
        }

    @Deprecated("Old design system. Use `:wallet-design` and Material3")
    var screenHeight: Int
        get() = measuredHeight.takeIf { it > 0 } ?: error("screenHeight not initialized")
        set(value) {
            measuredHeight = value
        }

    @Deprecated("Old design system. Use `:wallet-design` and Material3")
    fun switchTheme(theme: Theme) {
        this.theme = theme
    }
}
