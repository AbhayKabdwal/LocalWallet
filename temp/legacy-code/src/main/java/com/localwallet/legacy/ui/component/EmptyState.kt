package com.localwallet.legacy.ui.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.localwallet.design.l0_system.UI
import com.localwallet.design.l0_system.style
import com.localwallet.ui.component.EmptyPicture
import com.localwallet.ui.component.EmptyPictureKind

/** What a screen shows while there is nothing on it: a drawing, what is missing and what to do. */
@Composable
fun EmptyState(
    kind: EmptyPictureKind,
    title: String,
    text: String,
    modifier: Modifier = Modifier,
    picture: @Composable () -> Unit = { EmptyPicture(kind) },
    actions: @Composable ColumnScope.() -> Unit = {},
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        picture()
        Spacer(Modifier.height(20.dp))
        Text(
            text = title,
            style = UI.typo.b1.style(
                color = UI.colors.pureInverse,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
            ),
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = text,
            style = UI.typo.b2.style(
                color = UI.colors.gray,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
            ),
        )
        actions()
    }
}
