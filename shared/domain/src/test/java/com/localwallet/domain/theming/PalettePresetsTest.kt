package com.localwallet.domain.theming

import io.kotest.matchers.collections.shouldBeUnique
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import org.junit.Test

class PalettePresetsTest {

    @Test
    fun `preset ids are unique`() {
        PalettePresets.all.map { it.id }.shouldBeUnique()
    }

    @Test
    fun `only the default uses the neutral tones`() {
        PalettePresets.Default.tones shouldBe ThemeToneTable.Neutral
        (PalettePresets.all - PalettePresets.Default).forEach {
            it.tones shouldNotBe ThemeToneTable.Neutral
        }
    }

    @Test
    fun `a retired palette falls back to neutral tones`() {
        Palette.Default.copy(id = "retired").tones shouldBe ThemeToneTable.Neutral
    }
}
