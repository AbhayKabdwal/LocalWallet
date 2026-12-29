package com.localwallet.wallet.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.localwallet.data.undo.UndoDelete
import com.localwallet.design.l0_system.UI
import com.localwallet.design.l0_system.style
import com.localwallet.ui.R
import kotlinx.coroutines.delay

private const val ShownForMs = 8_000L

/** "Deleted · Undo", shown for a few seconds after a delete. */
@Composable
fun UndoBar(
    offer: UndoDelete.Offer,
    onUndo: () -> Unit,
    onTimeout: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accessibility = LocalAccessibilityManager.current
    val timeout by rememberUpdatedState(onTimeout)
    LaunchedEffect(offer.id) {
        // Longer for people who asked Android for more time to act.
        val shownFor = accessibility?.calculateRecommendedTimeoutMillis(
            originalTimeoutMillis = ShownForMs,
            containsText = true,
            containsControls = true,
        ) ?: ShownForMs
        delay(shownFor)
        timeout()
    }

    Row(
        modifier = modifier
            .padding(horizontal = 16.dp)
            .widthIn(min = 240.dp)
            .clip(UI.shapes.r4)
            .background(UI.colors.pureInverse)
            .padding(start = 20.dp, end = 8.dp, top = 4.dp, bottom = 4.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            modifier = Modifier
                .weight(1f, fill = false)
                .padding(end = 24.dp),
            text = stringResource(
                when (offer.kind) {
                    UndoDelete.Kind.Deleted -> R.string.undo_deleted
                    UndoDelete.Kind.Skipped -> R.string.undo_skipped
                }
            ),
            style = UI.typo.b2.style(color = UI.colors.pure, fontWeight = FontWeight.Medium),
        )
        TextButton(modifier = Modifier.testTag("undo"), onClick = onUndo) {
            Text(
                text = stringResource(R.string.undo),
                style = UI.typo.b2.style(color = UI.colors.pure, fontWeight = FontWeight.ExtraBold),
            )
        }
    }
}
