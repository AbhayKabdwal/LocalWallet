package com.localwallet.design.utils

import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.localwallet.design.l1_buildingBlocks.data.WalletPadding

@Deprecated("Old design system. Use `:wallet-design` and Material3")
fun Modifier.walletPadding(walletPadding: WalletPadding): Modifier {
    return this.padding(
        top = walletPadding.top ?: 0.dp,
        bottom = walletPadding.bottom ?: 0.dp,
        start = walletPadding.start ?: 0.dp,
        end = walletPadding.end ?: 0.dp
    )
}

@Deprecated("Old design system. Use `:wallet-design` and Material3")
fun padding(
    top: Dp? = null,
    start: Dp? = null,
    end: Dp? = null,
    bottom: Dp? = null
): WalletPadding {
    return WalletPadding(
        top = top,
        bottom = bottom,
        start = start,
        end = end
    )
}

@Deprecated("Old design system. Use `:wallet-design` and Material3")
fun padding(
    horizontal: Dp? = null,
    vertical: Dp? = null
): WalletPadding {
    return WalletPadding(
        top = vertical,
        bottom = vertical,
        start = horizontal,
        end = horizontal
    )
}

@Deprecated("Old design system. Use `:wallet-design` and Material3")
fun padding(
    all: Dp? = null
): WalletPadding {
    return WalletPadding(
        top = all,
        bottom = all,
        start = all,
        end = all
    )
}
