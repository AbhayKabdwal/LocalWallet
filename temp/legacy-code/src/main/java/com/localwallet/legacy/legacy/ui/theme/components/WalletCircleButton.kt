package com.localwallet.wallet.ui.theme.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.localwallet.design.l0_system.UI
import com.localwallet.design.system.colors.onColorFor
import com.localwallet.legacy.LocalWalletComponentPreview
import com.localwallet.legacy.utils.drawColoredShadow
import com.localwallet.design.utils.thenIf
import com.localwallet.ui.R
import com.localwallet.wallet.ui.theme.Gradient
import com.localwallet.wallet.ui.theme.GradientBrand
import com.localwallet.wallet.ui.theme.GradientRed

@Deprecated("Old design system. Use `:wallet-design` and Material3")
@Composable
fun WalletCircleButton(
    modifier: Modifier = Modifier,
    backgroundPadding: Dp = 0.dp,
    backgroundGradient: Gradient = GradientBrand,
    horizontalGradient: Boolean = true,
    @DrawableRes icon: Int,
    contentDescription: String?,
    tint: Color = onColorFor(backgroundGradient.startColor),
    enabled: Boolean = true,
    hasShadow: Boolean = true,
    onClick: () -> Unit
) {
    WalletIcon(
        modifier = modifier
            .thenIf(enabled && hasShadow) {
                drawColoredShadow(
                    color = backgroundGradient.startColor,
                    borderRadius = 0.dp,
                    shadowRadius = 16.dp,
                    offsetX = 0.dp,
                    offsetY = 8.dp
                )
            }
            .clip(UI.shapes.rFull)
            .background(
                brush = if (enabled) {
                    if (horizontalGradient) {
                        backgroundGradient.asHorizontalBrush()
                    } else {
                        backgroundGradient.asVerticalBrush()
                    }
                } else {
                    SolidColor(UI.colors.gray)
                },
                shape = UI.shapes.rFull
            )
            .clickable(onClick = onClick, enabled = enabled)
            .padding(all = backgroundPadding),
        icon = icon,
        tint = tint,
        contentDescription = contentDescription
    )
}

@Preview
@Composable
private fun PreviewWalletCircleButton_Enabled() {
    LocalWalletComponentPreview {
        WalletCircleButton(
            icon = R.drawable.ic_delete,
            contentDescription = null,
            backgroundGradient = GradientRed
        ) {
        }
    }
}

@Preview
@Composable
private fun PreviewWalletCircleButton_Disabled() {
    LocalWalletComponentPreview {
        WalletCircleButton(
            icon = R.drawable.ic_delete,
            contentDescription = null,
            backgroundGradient = GradientRed,
            enabled = false
        ) {
        }
    }
}
