package com.localwallet.design.l1_buildingBlocks

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import com.localwallet.design.l1_buildingBlocks.data.WalletPadding
import com.localwallet.design.utils.walletPadding
import com.localwallet.design.utils.thenIf

@Deprecated("Old design system. Use `:wallet-design` and Material3")
@Composable
fun WalletText(
    modifier: Modifier = Modifier,
    text: String,
    typo: TextStyle,
    padding: WalletPadding? = null
) {
    Text(
        modifier = Modifier
            .thenIf(padding != null) {
                walletPadding(walletPadding = padding!!)
            }
            .then(modifier),
        text = text,
        style = typo,
    )
}
