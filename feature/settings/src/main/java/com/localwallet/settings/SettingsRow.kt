package com.localwallet.settings

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.localwallet.design.l0_system.UI
import com.localwallet.design.l0_system.style
import com.localwallet.design.l1_buildingBlocks.IconScale
import com.localwallet.design.l1_buildingBlocks.WalletIconScaled
import com.localwallet.ui.R
import com.localwallet.wallet.ui.theme.Red
import com.localwallet.wallet.ui.theme.components.WalletSwitch

/** A setting is a switch when it has a [checked] state, and otherwise opens something. */
@Suppress("LongParameterList")
internal fun setting(
    @DrawableRes icon: Int,
    title: String,
    description: String? = null,
    value: String? = null,
    checked: Boolean? = null,
    iconPadding: Dp = 0.dp,
    dangerous: Boolean = false,
    arrow: Boolean = checked == null,
    testTag: String? = null,
    onClick: () -> Unit,
) = SettingsItem(title, description) {
    val color = if (dangerous) Red else UI.colors.pureInverse
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(testTag?.let { Modifier.testTag(it) } ?: Modifier)
            .clickable(onClick = onClick)
            .heightIn(min = 60.dp)
            .padding(start = 12.dp, end = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        WalletIconScaled(icon = icon, tint = color, iconScale = IconScale.M, padding = iconPadding)
        Spacer(Modifier.width(8.dp))
        Column(
            Modifier
                .weight(1f)
                .padding(vertical = 12.dp)
        ) {
            Text(
                text = title,
                style = UI.typo.b2.style(color = color, fontWeight = FontWeight.Bold),
            )
            if (!description.isNullOrEmpty()) {
                Text(
                    text = description,
                    style = UI.typo.nB2.style(color = UI.colors.gray, fontWeight = FontWeight.Normal)
                        .copy(fontSize = 14.sp),
                )
            }
        }
        if (value != null) {
            Text(
                modifier = Modifier
                    .padding(start = 12.dp)
                    .widthIn(max = 140.dp),
                text = value,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = UI.typo.nB2.style(color = UI.colors.gray, fontWeight = FontWeight.SemiBold),
            )
        }
        if (checked != null) {
            Spacer(Modifier.width(12.dp))
            WalletSwitch(enabled = checked) { onClick() }
        }
        if (arrow) {
            WalletIconScaled(icon = R.drawable.ic_arrow_right, tint = UI.colors.gray, iconScale = IconScale.S)
        }
    }
}

/** All settings of a group on one card, with a thin line between them. */
@Composable
internal fun SettingsCard(items: List<SettingsItem>, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clip(UI.shapes.r4)
            .background(UI.colors.medium),
    ) {
        items.forEachIndexed { index, item ->
            if (index > 0) {
                HorizontalDivider(modifier = Modifier.padding(start = 68.dp), color = UI.colors.pure)
            }
            item.content()
        }
    }
}
