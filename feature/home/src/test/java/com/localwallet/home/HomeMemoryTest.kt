package com.localwallet.home

import com.localwallet.legacy.data.model.TimePeriod
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Test

class HomeMemoryTest {
    private val december = TimePeriod(year = 2026)
    private val home = mockk<ShownHome> { every { period } returns december }

    @Test
    fun `recalls the same period only`() {
        val memory = HomeMemory()
        memory.recall(december).shouldBeNull()

        memory.remember(home)
        memory.recall(TimePeriod(year = 2026)) shouldBe home
        memory.recall(TimePeriod(year = 2025)).shouldBeNull()
    }

    @Test
    fun `forgets everything when the user deletes all data`() = runTest {
        val memory = HomeMemory()
        memory.remember(home)
        memory.deleteAll()
        memory.recall(december).shouldBeNull()
    }
}
