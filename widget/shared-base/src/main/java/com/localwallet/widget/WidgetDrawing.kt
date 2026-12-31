package com.localwallet.widgets

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import androidx.compose.ui.unit.Dp

/**
 * Charts for widgets, which can only show pictures. They are drawn in white and
 * tinted where they are shown, so they follow the theme and dark mode.
 */
class WidgetDrawing(private val context: Context) {
    private fun Dp.px(): Float = value * context.resources.displayMetrics.density

    private fun picture(width: Dp, height: Dp, draw: Canvas.(Float, Float) -> Unit): Bitmap {
        val w = width.px().toInt().coerceIn(1, MAX_PX)
        val h = height.px().toInt().coerceIn(1, MAX_PX)
        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also {
            Canvas(it).draw(w.toFloat(), h.toFloat())
        }
    }

    private val white get() = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }

    /** A line over [values] with the area below it filled in faintly. */
    fun line(values: List<Float>, width: Dp, height: Dp, stroke: Dp): Bitmap = picture(width, height) { w, h ->
        val most = values.maxOrNull()?.takeIf { it > 0 && values.size > 1 } ?: return@picture
        val room = stroke.px()
        val path = Path()
        values.forEachIndexed { i, value ->
            val x = room + (w - 2 * room) * i / values.lastIndex
            val y = h - room - (h - 2 * room) * value / most
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        val area = Path(path).apply {
            lineTo(w - room, h)
            lineTo(room, h)
            close()
        }
        drawPath(area, white.apply { alpha = AREA_ALPHA })
        drawPath(
            path,
            white.apply {
                style = Paint.Style.STROKE
                strokeWidth = stroke.px()
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            },
        )
    }

    /** One bar with [height] standing for 1; [share] is how much of it is filled. */
    fun column(share: Float, width: Dp, height: Dp): Bitmap = picture(width, height) { w, h ->
        // Never less than a dot, so a day without spending is still there.
        val filled = maxOf(h * share.coerceIn(0f, 1f), minOf(w, h))
        drawRoundRect(RectF(0f, h - filled, w, h), w / 2, w / 2, white)
    }

    /** A lying bar, filled up to [share]. */
    fun bar(share: Float, width: Dp, height: Dp): Bitmap = picture(width, height) { w, h ->
        if (share > 0) drawRoundRect(RectF(0f, 0f, maxOf(w * share.coerceAtMost(1f), h), h), h / 2, h / 2, white)
    }

    private companion object {
        const val AREA_ALPHA = 46
        const val MAX_PX = 1200
    }
}
