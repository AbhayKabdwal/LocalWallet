package com.localwallet.home.tips

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.localwallet.base.model.TransactionType
import com.localwallet.design.l0_system.UI
import com.localwallet.design.l0_system.style
import com.localwallet.domain.RootScreen
import com.localwallet.legacy.LocalWalletCtx
import com.localwallet.legacy.data.model.MainTab
import com.localwallet.navigation.AppearanceScreen
import com.localwallet.navigation.EditPlannedScreen
import com.localwallet.navigation.Navigation
import com.localwallet.navigation.ReportScreen
import com.localwallet.navigation.SettingsScreen
import com.localwallet.navigation.SmsReviewScreen
import com.localwallet.ui.R
import com.localwallet.wallet.ui.theme.components.WalletIcon
import com.localwallet.widget.balance.SpendingWidgetReceiver

@Composable
internal fun TipCard(
    tip: Tip,
    onAction: () -> Unit,
    onClose: () -> Unit,
    onTurnOff: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clip(UI.shapes.r4)
            .background(UI.colors.medium)
            .padding(start = 16.dp, top = 4.dp, end = 4.dp, bottom = 4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                modifier = Modifier.weight(1f).padding(vertical = 12.dp),
                text = stringResource(tip.title),
                style = UI.typo.b2.style(
                    color = UI.colors.pureInverse,
                    fontWeight = FontWeight.ExtraBold,
                ),
            )
            if (tip.closable) {
                IconButton(onClick = onClose) {
                    WalletIcon(
                        icon = R.drawable.ic_dismiss,
                        tint = UI.colors.gray,
                        contentDescription = stringResource(R.string.close_tip),
                    )
                }
            }
        }
        Text(
            modifier = Modifier.padding(end = 12.dp),
            text = stringResource(tip.text),
            style = UI.typo.nB2.style(
                color = UI.colors.pureInverse,
                fontWeight = FontWeight.Normal,
            ),
        )
        Spacer(Modifier.height(4.dp))
        // Shifted so the text of the button lines up with the text above it.
        Row(Modifier.fillMaxWidth()) {
            TextButton(
                modifier = Modifier.offset(x = (-12).dp).testTag("tip_${tip.id}"),
                onClick = onAction,
            ) { Text(stringResource(tip.action)) }
            Spacer(Modifier.weight(1f))
            if (tip.closable) {
                TextButton(onClick = onTurnOff) {
                    Text(
                        text = stringResource(R.string.turn_off_tips),
                        color = UI.colors.gray,
                    )
                }
            }
        }
    }
}

internal fun Tip.follow(nav: Navigation, walletContext: LocalWalletCtx, rootScreen: RootScreen) {
    when (this) {
        Tip.StartingBalance -> walletContext.selectMainTab(MainTab.ACCOUNTS)
        Tip.Messages -> nav.navigateTo(SmsReviewScreen)
        Tip.PlannedPayment -> nav.navigateTo(
            EditPlannedScreen(plannedPaymentRuleId = null, type = TransactionType.EXPENSE)
        )

        Tip.QuickTile -> rootScreen.addQuickSettingsTile()
        Tip.Backup -> nav.navigateTo(SettingsScreen)
        Tip.SpendingWidget -> rootScreen.pinWidget(SpendingWidgetReceiver::class.java)
        Tip.Theme -> nav.navigateTo(AppearanceScreen)
        Tip.Reports -> nav.navigateTo(ReportScreen)
    }
}
