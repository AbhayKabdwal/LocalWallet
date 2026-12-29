package com.localwallet.legacy.ui.component

import android.annotation.SuppressLint
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.localwallet.base.legacy.stringRes
import com.localwallet.navigation.navigation
import com.localwallet.ui.R
import com.localwallet.wallet.ui.theme.Transparent
import com.localwallet.wallet.ui.theme.components.CircleButton
import com.localwallet.wallet.ui.theme.components.DeleteButton
import com.localwallet.wallet.ui.theme.components.WalletOutlinedButton

@SuppressLint("ComposeModifierMissing")
@Deprecated("Old design system. Use `:wallet-design` and Material3")
@Composable
fun ItemStatisticToolbar(
    contrastColor: Color,
    onEdit: () -> Unit,
    showEditButton: Boolean = true,
    showDeleteButton: Boolean = true,
    onDelete: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically
    ) {
        Spacer(Modifier.width(20.dp))

        val nav = navigation()
        CircleButton(
            modifier = Modifier.testTag("toolbar_back"),
            icon = R.drawable.ic_back,
            contentDescription = stringRes(R.string.back),
            borderColor = contrastColor,
            tint = contrastColor,
            backgroundColor = Transparent
        ) {
            nav.back()
        }

        Spacer(Modifier.weight(1f))

        if (showEditButton) {
            WalletOutlinedButton(
                iconStart = R.drawable.ic_edit,
                text = stringRes(R.string.edit),
                borderColor = contrastColor,
                iconTint = contrastColor,
                textColor = contrastColor,
                solidBackground = false
            ) {
                onEdit()
            }
        }

        Spacer(Modifier.width(16.dp))

        if (showDeleteButton) {
            DeleteButton {
                onDelete()
            }
        }

        Spacer(Modifier.width(24.dp))
    }
}
