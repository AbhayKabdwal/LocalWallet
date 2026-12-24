package com.localwallet.legacy.ui.component

import com.localwallet.design.system.colors.TintedFill
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.localwallet.design.l0_system.UI
import com.localwallet.design.l0_system.style
import com.localwallet.legacy.utils.format
import com.localwallet.legacy.utils.shortenAmount
import com.localwallet.legacy.utils.shouldShortAmount
import com.localwallet.wallet.ui.theme.components.WalletIcon

/**
 * One money total on a card.
 *
 * Every screen that shows income next to expenses uses this, so they all read
 * the same way. By default only the icon and the figure carry the [accent].
 * With a [fill] the whole card takes the colour, as on Home.
 */
@Composable
fun MoneyCard(
    label: String,
    @DrawableRes icon: Int,
    accent: Color,
    amount: Double,
    currency: String,
    modifier: Modifier = Modifier,
    fill: TintedFill? = null,
    caption: String? = null,
    hidden: Boolean = false,
    shortenBigNumbers: Boolean = false,
    onClick: () -> Unit = {},
    footer: (@Composable ColumnScope.() -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .clip(UI.shapes.r4)
            .background(fill?.background ?: UI.colors.medium)
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp),
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            WalletIcon(icon = icon, tint = fill?.figure ?: accent)
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = UI.typo.c.style(
                    color = if (fill != null) UI.colors.pureInverse else UI.colors.gray,
                    fontWeight = FontWeight.Bold,
                ),
            )
        }

        Spacer(Modifier.height(8.dp))

        val figure = when {
            hidden -> "****"
            shortenBigNumbers && shouldShortAmount(amount) -> shortenAmount(amount)
            else -> amount.format(currency)
        }
        Text(
            modifier = Modifier.padding(horizontal = 16.dp),
            text = buildAnnotatedString {
                append(figure)
                withStyle(SpanStyle(fontWeight = FontWeight.Normal)) { append(" $currency") }
            },
            style = UI.typo.nB1.style(color = fill?.figure ?: accent, fontWeight = FontWeight.Bold),
        )

        if (caption != null) {
            Spacer(Modifier.height(4.dp))
            Text(
                modifier = Modifier.padding(horizontal = 16.dp),
                text = caption,
                style = UI.typo.c.style(
                    color = UI.colors.gray,
                    fontWeight = FontWeight.Medium,
                ),
            )
        }

        footer?.invoke(this)
    }
}
