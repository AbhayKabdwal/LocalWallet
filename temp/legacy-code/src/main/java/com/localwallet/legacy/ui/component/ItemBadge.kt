package com.localwallet.legacy.ui.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.localwallet.wallet.ui.theme.components.ItemIconSDefaultIcon
import com.localwallet.wallet.ui.theme.findContrastTextColor

/**
 * The colour and icon the user picked for an account, category or loan, kept to
 * a badge so it identifies the item without tinting the numbers next to it.
 */
@Composable
fun ItemBadge(
    color: Color,
    iconName: String?,
    @DrawableRes defaultIcon: Int,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(40.dp)
            .background(color, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        ItemIconSDefaultIcon(
            iconName = iconName,
            defaultIcon = defaultIcon,
            tint = findContrastTextColor(color),
        )
    }
}
