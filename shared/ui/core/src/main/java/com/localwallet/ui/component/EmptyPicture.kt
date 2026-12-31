package com.localwallet.ui.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.dp
import com.localwallet.design.system.LocalResolvedColors
import com.localwallet.design.system.colors.ResolvedColors

enum class EmptyPictureKind { Payments, Search, Budget, Lending, Calendar, Chart }

/** A small drawing for a screen with nothing on it yet, in the colours of the chosen theme. */
@Composable
fun EmptyPicture(kind: EmptyPictureKind, modifier: Modifier = Modifier) {
    val colors = LocalResolvedColors.current
    Canvas(modifier.size(width = 160.dp, height = 120.dp)) {
        // Drawn on a field of 160 by 120, whatever the density.
        scale(size.width / FIELD_WIDTH, pivot = Offset.Zero) {
            backdrop(colors)
            when (kind) {
                EmptyPictureKind.Payments -> receipt(colors)
                EmptyPictureKind.Search -> magnifier(colors)
                EmptyPictureKind.Budget -> budget(colors)
                EmptyPictureKind.Lending -> lending(colors)
                EmptyPictureKind.Calendar -> calendar(colors)
                EmptyPictureKind.Chart -> chart(colors)
            }
        }
    }
}

private const val FIELD_WIDTH = 160f

private val ResolvedColors.accent: Color get() = primary.primary
private val ResolvedColors.coin: Color get() = warning.primary

@Suppress("MagicNumber")
private fun DrawScope.backdrop(colors: ResolvedColors) {
    drawCircle(colors.accent.copy(alpha = 0.12f), radius = 52f, center = Offset(80f, 60f))
    drawCircle(colors.accent.copy(alpha = 0.35f), radius = 4f, center = Offset(22f, 34f))
    drawCircle(colors.coin.copy(alpha = 0.5f), radius = 3f, center = Offset(140f, 26f))
    drawCircle(colors.accent.copy(alpha = 0.25f), radius = 3f, center = Offset(134f, 98f))
}

private fun DrawScope.sheet(colors: ResolvedColors, x: Float, y: Float, width: Float, height: Float) {
    val corner = CornerRadius(8f)
    drawRoundRect(colors.surface, Offset(x, y), Size(width, height), corner)
    drawRoundRect(colors.outline, Offset(x, y), Size(width, height), corner, style = Stroke(2f))
}

private fun DrawScope.line(color: Color, x1: Float, x2: Float, y: Float, width: Float = 5f) =
    drawLine(color, Offset(x1, y), Offset(x2, y), width, StrokeCap.Round)

@Suppress("MagicNumber")
private fun DrawScope.coin(colors: ResolvedColors, x: Float, y: Float, radius: Float = 14f) {
    drawCircle(colors.surface, radius + 3f, Offset(x, y))
    drawCircle(colors.coin, radius, Offset(x, y))
    drawCircle(colors.surface.copy(alpha = 0.6f), radius * 0.62f, Offset(x, y), style = Stroke(2f))
}

@Suppress("MagicNumber")
private fun DrawScope.receipt(colors: ResolvedColors) {
    val paper = Path().apply {
        moveTo(54f, 20f)
        lineTo(106f, 20f)
        lineTo(106f, 98f)
        listOf(97.3f, 88.7f, 80f, 71.3f, 62.7f, 54f).forEachIndexed { i, x -> lineTo(x, if (i % 2 == 0) 91f else 98f) }
        close()
    }
    drawPath(paper, colors.surface)
    drawPath(paper, colors.outline, style = Stroke(2f))
    line(colors.accent, 64f, 82f, 34f)
    listOf(48f, 60f, 72f).forEach {
        line(colors.outline, 64f, 82f, it, 4f)
        line(colors.outline, 92f, 97f, it, 4f)
    }
    coin(colors, 112f, 84f)
}

@Suppress("MagicNumber")
private fun DrawScope.magnifier(colors: ResolvedColors) {
    listOf(28f, 52f, 76f).forEach { y ->
        sheet(colors, 38f, y, 70f, 18f)
        drawCircle(colors.accent.copy(alpha = 0.4f), 4f, Offset(50f, y + 9f))
        line(colors.outline, 62f, 92f, y + 9f, 4f)
    }
    drawLine(colors.accent, Offset(114f, 78f), Offset(128f, 94f), 8f, StrokeCap.Round)
    drawCircle(colors.surface, 21f, Offset(100f, 62f))
    drawCircle(colors.accent, 21f, Offset(100f, 62f), style = Stroke(6f))
}

@Suppress("MagicNumber")
private fun DrawScope.budget(colors: ResolvedColors) {
    val corner = Offset(46f, 26f)
    val ring = Size(68f, 68f)
    drawCircle(colors.surface, 42f, Offset(80f, 60f))
    drawArc(colors.outline, 0f, 360f, false, corner, ring, style = Stroke(12f))
    drawArc(colors.accent, -90f, 235f, false, corner, ring, style = Stroke(12f, cap = StrokeCap.Round))
    coin(colors, 80f, 60f, radius = 15f)
}

@Suppress("MagicNumber")
private fun DrawScope.lending(colors: ResolvedColors) {
    sheet(colors, 34f, 48f, 40f, 48f)
    sheet(colors, 86f, 48f, 40f, 48f)
    listOf(54f to 74f, 106f to 74f).forEach { (x, y) ->
        drawCircle(colors.accent.copy(alpha = 0.4f), 7f, Offset(x, y - 10f))
        line(colors.outline, x - 9f, x + 9f, y + 8f)
    }
    drawArc(colors.accent, 200f, 140f, false, Offset(50f, 24f), Size(60f, 48f), style = Stroke(5f, cap = StrokeCap.Round))
    coin(colors, 80f, 24f, radius = 12f)
}

@Suppress("MagicNumber")
private fun DrawScope.calendar(colors: ResolvedColors) {
    sheet(colors, 42f, 26f, 76f, 70f)
    drawRoundRect(colors.accent, Offset(42f, 26f), Size(76f, 18f), CornerRadius(8f))
    listOf(60f, 100f).forEach { drawLine(colors.accent, Offset(it, 20f), Offset(it, 30f), 5f, StrokeCap.Round) }
    listOf(56f, 70f, 84f).forEach { y ->
        listOf(56f, 72f, 88f, 104f).forEach { x -> drawCircle(colors.outline, 3.5f, Offset(x, y)) }
    }
    coin(colors, 106f, 84f, radius = 12f)
}

@Suppress("MagicNumber")
private fun DrawScope.chart(colors: ResolvedColors) {
    sheet(colors, 38f, 22f, 84f, 74f)
    listOf(52f to 22f, 68f to 36f, 84f to 28f, 100f to 50f).forEachIndexed { i, (x, height) ->
        drawRoundRect(
            color = if (i == 3) colors.accent else colors.accent.copy(alpha = 0.35f),
            topLeft = Offset(x, 84f - height),
            size = Size(10f, height),
            cornerRadius = CornerRadius(3f),
        )
    }
    coin(colors, 48f, 28f, radius = 10f)
}
