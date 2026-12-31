package com.localwallet.reports.charts

import com.localwallet.ui.component.filledTo
import com.localwallet.ui.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.localwallet.design.l0_system.UI
import com.localwallet.design.l0_system.style
import com.localwallet.legacy.utils.format
import kotlin.math.roundToInt

/** The one container every reading in Reports sits in: a title and what it says. */
@Composable
internal fun ReportCard(
    title: String,
    modifier: Modifier = Modifier,
    summary: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(UI.shapes.r4)
            .background(UI.colors.medium)
            .padding(16.dp),
    ) {
        Text(
            text = title,
            style = UI.typo.b2.style(
                color = UI.colors.pureInverse,
                fontWeight = FontWeight.ExtraBold,
            ),
        )
        if (summary != null) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = summary,
                style = UI.typo.nB2.style(
                    color = UI.colors.pureInverse,
                    fontWeight = FontWeight.Normal,
                ),
            )
        }
        Spacer(Modifier.height(12.dp))
        content()
    }
}

@Composable
internal fun Muted(text: String, modifier: Modifier = Modifier) {
    Text(
        modifier = modifier,
        text = text,
        style = UI.typo.nC.style(color = UI.colors.gray, fontWeight = FontWeight.Normal),
    )
}

@Composable
internal fun Strong(text: String, modifier: Modifier = Modifier, color: Color = UI.colors.pureInverse) {
    Text(
        modifier = modifier,
        text = text,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        style = UI.typo.nC.style(color = color, fontWeight = FontWeight.Bold),
    )
}

@Composable
internal fun LegendKey(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(8.dp)
                .background(color, CircleShape),
        )
        Spacer(Modifier.width(6.dp))
        Muted(label)
    }
}

/** A name, an amount, its share of the total and a bar as long as that share. */
@Composable
internal fun ShareBar(
    name: String,
    amount: Double,
    share: Double,
    currency: String,
    color: Color,
    detail: String? = null,
) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Strong(name, Modifier.weight(1f))
            Spacer(Modifier.width(8.dp))
            Strong("${amount.format(currency)} $currency")
            Spacer(Modifier.width(8.dp))
            Muted("${percent(share)}%")
        }
        if (detail != null) Muted(detail)
        Spacer(Modifier.height(4.dp))
        // No minimum width, so a 1% share never looks like a 5% one.
        Box(
            Modifier
                .fillMaxWidth()
                .height(6.dp)
                .background(UI.colors.pure, RoundedCornerShape(3.dp)),
        ) {
            Box(
                Modifier
                    .fillMaxWidth(filledTo(share.toFloat()).coerceIn(0f, 1f))
                    .height(6.dp)
                    .background(color, RoundedCornerShape(3.dp)),
            )
        }
    }
}

private const val PERCENT = 100

internal fun percent(fraction: Double): Int = (fraction * PERCENT).roundToInt()

internal fun money(amount: Double, currency: String): String = "${amount.format(currency)} $currency"

@Composable
internal fun MissingRatesNote(currencies: Set<String>, modifier: Modifier = Modifier) {
    Muted(
        modifier = modifier.padding(horizontal = 24.dp),
        text = stringResource(R.string.not_counted_add_an_exchange_rate, currencies.joinToString()),
    )
}
