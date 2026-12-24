package com.localwallet.reports.charts

import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow

/** A value axis whose ends and gridlines are round numbers. */
data class ChartScale(val min: Double, val max: Double, val step: Double) {
    val ticks: List<Double>
        get() = List(((max - min) / step).toInt().coerceAtLeast(0) + 1) { min + it * step }

    /** 0 at the bottom of the plot, 1 at the top. */
    fun fraction(value: Double): Float = ((value - min) / (max - min)).toFloat().coerceIn(0f, 1f)

    companion object {
        private const val TICKS = 4

        fun of(low: Double, high: Double): ChartScale {
            val span = (high - low).takeIf { it > 0.0 } ?: abs(high).coerceAtLeast(1.0)
            val rough = span / TICKS
            val magnitude = 10.0.pow(floor(log10(rough)))
            val step = listOf(1.0, 2.0, 2.5, 5.0, 10.0).first { it * magnitude >= rough * 0.999 } * magnitude
            val min = floor(low / step) * step
            val max = (ceil(high / step) * step).let { if (it <= min) min + step else it }
            // Rounded so adding steps up doesn't leave 0.30000000000000004.
            return ChartScale(min, min + Math.round((max - min) / step) * step, step)
        }
    }
}

/** Short enough for an axis: 950, 1.2k, 3m. */
fun axisLabel(value: Double): String {
    val size = abs(value)
    val (scaled, suffix) = when {
        size >= 1_000_000 -> value / 1_000_000 to "m"
        size >= 1_000 -> value / 1_000 to "k"
        else -> value to ""
    }
    val decimals = if (scaled % 1.0 == 0.0) 0 else if ((scaled * 10) % 1.0 == 0.0) 1 else 2
    return String.format(Locale.getDefault(), "%.${decimals}f", scaled) + suffix
}
