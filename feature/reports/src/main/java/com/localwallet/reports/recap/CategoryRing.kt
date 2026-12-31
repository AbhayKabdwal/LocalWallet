package com.localwallet.reports.recap

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.localwallet.design.l0_system.UI
import com.localwallet.reports.charts.Muted
import com.localwallet.reports.charts.Strong
import com.localwallet.reports.charts.percent
import com.localwallet.ui.R
import com.localwallet.ui.component.filledTo
import com.localwallet.wallet.ui.theme.toComposeColor

private const val FULL_CIRCLE = 360f
private const val TOP = -90f
private const val GAP = 2f
private const val REST_ALPHA = 0.4f

/** Where the month's money went, one arc per category in the colour the user gave it. */
@Composable
internal fun CategoryRing(categories: List<RecapCategory>, modifier: Modifier = Modifier) {
    val colors = categories.map {
        it.color?.toComposeColor()
            ?: if (it.kind == RecapCategory.Kind.Rest) UI.colors.gray.copy(alpha = REST_ALPHA) else UI.colors.gray
    }
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        val shown = filledTo(1f)
        Canvas(Modifier.size(120.dp)) {
            val width = 18.dp.toPx()
            var start = TOP
            categories.forEachIndexed { i, category ->
                val sweep = (category.share * FULL_CIRCLE).toFloat()
                val gap = if (categories.size > 1) minOf(GAP, sweep / 2) else 0f
                drawArc(
                    color = colors[i],
                    startAngle = TOP + (start - TOP) * shown,
                    sweepAngle = (sweep - gap) * shown,
                    useCenter = false,
                    topLeft = Offset(width / 2, width / 2),
                    size = Size(size.width - width, size.height - width),
                    style = Stroke(width),
                )
                start += sweep
            }
        }
        Spacer(Modifier.width(20.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            categories.forEachIndexed { i, category -> Legend(category, colors[i]) }
        }
    }
}

@Composable
private fun Legend(category: RecapCategory, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(10.dp)
                .background(color, CircleShape)
        )
        Spacer(Modifier.width(8.dp))
        Strong(
            text = when (category.kind) {
                RecapCategory.Kind.Named -> category.name
                RecapCategory.Kind.Without -> stringResource(R.string.no_category)
                RecapCategory.Kind.Rest -> stringResource(R.string.recap_everything_else)
            },
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(8.dp))
        val percent = percent(category.share)
        Muted(if (percent == 0) "<1%" else "$percent%")
    }
}
