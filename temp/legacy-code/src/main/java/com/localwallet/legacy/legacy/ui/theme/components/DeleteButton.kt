package com.localwallet.wallet.ui.theme.components

import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.localwallet.ui.R
import com.localwallet.wallet.ui.theme.Gradient
import com.localwallet.wallet.ui.theme.Red
import com.localwallet.design.l0_system.UI

@Deprecated("Old design system. Use `:wallet-design` and Material3")
@Composable
fun DeleteButton(
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    WalletCircleButton(
        modifier = modifier
            .size(48.dp)
            .testTag("delete_button"),
        backgroundPadding = 6.dp,
        icon = R.drawable.ic_delete,
        contentDescription = stringResource(R.string.delete),
        backgroundGradient = Gradient.solid(UI.colors.medium),
        enabled = true,
        hasShadow = false,
        tint = Red,
        onClick = onClick
    )
}
