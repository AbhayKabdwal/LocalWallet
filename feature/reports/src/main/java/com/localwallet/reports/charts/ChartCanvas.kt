package com.localwallet.reports.charts

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.localwallet.design.l0_system.UI
import com.localwallet.design.l0_system.style
import com.localwallet.design.system.LocalResolvedColors

/** The plot area, with everything a chart needs to place its marks. */
internal class Plot(
    val area: Rect,
    private val slots: Int,
    private val scale: ChartScale,
) {
    val slotWidth: Float get() = area.width / slots
    fun x(slot: Int): Float = area.left + slotWidth * (slot + 0.5f)
    fun y(value: Double): Float = area.bottom - scale.fraction(value) * area.height
}

/**
 * Draws the value axis, its gridlines and the labels under each slot, then
 * hands over to [marks]. Tapping anywhere above a label selects that slot, so
 * the target is far larger than the mark itself.
 */
@Composable
internal fun ChartCanvas(
    scale: ChartScale,
    labels: List<String>,
    selected: Int?,
    onSelect: (Int) -> Unit,
    description: String,
    modifier: Modifier = Modifier,
    height: Dp = 180.dp,
    marks: DrawScope.(Plot) -> Unit,
) {
    val measurer = rememberTextMeasurer()
    val textStyle = UI.typo.nC.style(color = UI.colors.gray, fontWeight = FontWeight.Normal)
    val selectedStyle = textStyle.copy(color = UI.colors.pureInverse, fontWeight = FontWeight.Bold)
    val lineColor = LocalResolvedColors.current.outline
    val tickLabels = scale.ticks.map(::axisLabel)
    val gutter = tickLabels.maxOf { measurer.measure(it, textStyle).size.width }
    val select by rememberUpdatedState(onSelect)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .semantics { contentDescription = description }
            .pointerInput(labels.size, gutter) {
                detectTapGestures { tap ->
                    val left = gutter + AXIS_GAP.toPx()
                    val slot = (tap.x - left) / ((size.width - left) / labels.size)
                    select(slot.toInt().coerceIn(labels.indices))
                }
            },
    ) {
        val labelHeight = measurer.measure("0", textStyle).size.height
        val area = Rect(
            left = gutter + AXIS_GAP.toPx(),
            top = labelHeight / 2f,
            right = size.width,
            bottom = size.height - labelHeight - 6.dp.toPx(),
        )
        val plot = Plot(area, labels.size, scale)

        scale.ticks.forEachIndexed { i, tick ->
            val y = plot.y(tick)
            drawLine(lineColor, Offset(area.left, y), Offset(area.right, y), 1.dp.toPx())
            val text = measurer.measure(tickLabels[i], textStyle)
            drawText(text, topLeft = Offset(gutter - text.size.width.toFloat(), y - text.size.height / 2f))
        }
        if (selected != null) {
            val x = plot.x(selected)
            drawLine(textStyle.color.copy(alpha = 0.5f), Offset(x, area.top), Offset(x, area.bottom), 1.dp.toPx())
        }
        marks(plot)
        drawSlotLabels(measurer, plot, labels, selected, textStyle, selectedStyle)
    }
}

private fun DrawScope.drawSlotLabels(
    measurer: TextMeasurer,
    plot: Plot,
    labels: List<String>,
    selected: Int?,
    style: TextStyle,
    selectedStyle: TextStyle,
) {
    fun place(slot: Int, textStyle: TextStyle): Pair<Rect, () -> Unit>? {
        if (labels[slot].isEmpty()) return null
        val text = measurer.measure(labels[slot], textStyle)
        val left = (plot.x(slot) - text.size.width / 2f)
            .coerceIn(plot.area.left, (size.width - text.size.width).coerceAtLeast(plot.area.left))
        val topLeft = Offset(left, size.height - text.size.height)
        val box = Rect(topLeft, Size(text.size.width.toFloat(), text.size.height.toFloat()))
        return box to { drawText(text, topLeft = topLeft) }
    }

    // The selected label always shows; the others give way instead of overlapping.
    val taken = mutableListOf<Rect>()
    val order = listOfNotNull(selected) + labels.indices.reversed().filter { it != selected }
    order.forEach { slot ->
        val (box, draw) = place(slot, if (slot == selected) selectedStyle else style) ?: return@forEach
        val padded = box.inflate(2.dp.toPx())
        if (taken.none { it.overlaps(padded) }) {
            draw()
            taken += box
        }
    }
}

/** A 2dp line through [values], from slot [from] on. */
internal fun DrawScope.drawSeries(
    plot: Plot,
    values: List<Double>,
    color: Color,
    from: Int = 0,
    projection: Boolean = false,
) {
    if (values.isEmpty()) return
    val path = Path()
    values.forEachIndexed { i, value ->
        val x = plot.x(from + i)
        if (i == 0) path.moveTo(x, plot.y(value)) else path.lineTo(x, plot.y(value))
    }
    drawPath(
        path = path,
        color = color,
        style = Stroke(
            width = 2.dp.toPx(),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
            // Dashes are kept for what hasn't happened yet.
            pathEffect = if (projection) {
                PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 5.dp.toPx()))
            } else {
                null
            },
        ),
    )
}

/** A dot with a ring in the card's colour, so it stays clear of the line. */
internal fun DrawScope.drawMarker(center: Offset, color: Color, ring: Color) {
    drawCircle(ring, radius = 6.dp.toPx(), center = center)
    drawCircle(color, radius = 4.dp.toPx(), center = center)
}

/** A bar from the zero line to [value], rounded at the end that carries the value. */
internal fun DrawScope.drawBar(plot: Plot, slot: Int, value: Double, color: Color) {
    if (value == 0.0) return
    val width = (plot.slotWidth * 0.55f).coerceAtMost(24.dp.toPx())
    // A hair of card colour between bars that meet at the zero line.
    val gap = 1.dp.toPx()
    val zero = plot.y(0.0) + if (value > 0) -gap else gap
    val end = plot.y(value).let { if (value > 0) minOf(it, zero) else maxOf(it, zero) }
    val radius = CornerRadius(minOf(4.dp.toPx(), kotlin.math.abs(zero - end), width / 2f))
    val rect = Rect(plot.x(slot) - width / 2f, minOf(zero, end), plot.x(slot) + width / 2f, maxOf(zero, end))
    val shape = if (value > 0) {
        RoundRect(rect, topLeft = radius, topRight = radius)
    } else {
        RoundRect(rect, bottomLeft = radius, bottomRight = radius)
    }
    drawPath(Path().apply { addRoundRect(shape) }, color)
}

private val AXIS_GAP = 8.dp
