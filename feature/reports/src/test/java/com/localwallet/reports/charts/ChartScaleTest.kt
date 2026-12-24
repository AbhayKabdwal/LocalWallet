package com.localwallet.reports.charts

import io.kotest.matchers.doubles.shouldBeGreaterThanOrEqual
import io.kotest.matchers.doubles.shouldBeLessThanOrEqual
import io.kotest.matchers.ints.shouldBeInRange
import io.kotest.matchers.shouldBe
import org.junit.Test

class ChartScaleTest {

    @Test
    fun `every range fits between round ends with a readable number of lines`() {
        val ranges = listOf(
            0.0 to 0.0, 5.0 to 5.0, 0.0 to 0.03, 0.0 to 999.0, 4100.0 to 6405.0,
            -2600.0 to 3400.0, -50.0 to -10.0, 0.0 to 12_345_678.0, 6405.0 to 6405.01,
        )
        for ((low, high) in ranges) {
            val scale = ChartScale.of(low, high)
            scale.min shouldBeLessThanOrEqual low
            scale.max shouldBeGreaterThanOrEqual high - 1e-6
            scale.ticks.size shouldBeInRange 2..7
        }
    }

    @Test
    fun `a scale from zero keeps zero at the bottom`() {
        val scale = ChartScale.of(0.0, 950.0)
        scale.min shouldBe 0.0
        scale.fraction(0.0) shouldBe 0f
        scale.fraction(scale.max) shouldBe 1f
    }

    @Test
    fun `axis labels are short`() {
        axisLabel(950.0) shouldBe "950"
        axisLabel(1_200.0) shouldBe "1.2k"
        axisLabel(-2_000.0) shouldBe "-2k"
        axisLabel(2_500_000.0) shouldBe "2.5m"
        axisLabel(0.0) shouldBe "0"
    }
}
