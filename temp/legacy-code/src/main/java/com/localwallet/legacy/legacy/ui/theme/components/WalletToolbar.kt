package com.localwallet.wallet.ui.theme.components

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.localwallet.design.l0_system.UI
import com.localwallet.wallet.ui.theme.gradientCutBackgroundBottom

@Deprecated("Old design system. Use `:wallet-design` and Material3")
@Composable
fun WalletToolbar(
    onBack: () -> Unit,
    paddingTop: Dp = 16.dp,
    paddingBottom: Dp = 16.dp,
    Content: @Composable RowScope.() -> Unit = { }
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .gradientCutBackgroundBottom(UI.colors.pure, paddingBottom = paddingBottom)
            .padding(top = paddingTop),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Spacer(Modifier.width(20.dp))

        BackButton(modifier = Modifier.testTag("toolbar_back"), onClick = onBack)

        Content()
    }
}
