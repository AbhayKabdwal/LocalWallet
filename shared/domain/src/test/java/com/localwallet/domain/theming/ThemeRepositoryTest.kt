package com.localwallet.domain.theming

import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import com.localwallet.data.datastore.WalletDataStore
import kotlinx.coroutines.flow.emptyFlow
import org.junit.Test

class ThemeRepositoryTest {

    private val dataStore = mockk<WalletDataStore> { every { data } returns emptyFlow() }
    private val repository = ThemeRepository(dataStore)

    /** As saved by version 1.6.0, including a field that no longer exists. */
    private fun saved(id: String, name: String) = """
        {"id":"$id","name":"$name","primary":4293426856,"secondary":4290223341,"income":4287551136,
        "expense":4293092231,"warning":4294361463,"playful":true}
    """.trimIndent()

    @Test
    fun `a replaced theme becomes its successor`() {
        repository.importPalette(saved("sakura", "Sakura")) shouldBe PalettePresets.NightBlossom
        repository.importPalette(saved("neon_tokyo", "Neon Tokyo")) shouldBe PalettePresets.BlackCat
        repository.importPalette(saved("shiba", "Shiba")) shouldBe PalettePresets.Tabby
        repository.importPalette(saved("ocean", "Ocean")) shouldBe PalettePresets.GreatWave
    }

    @Test
    fun `a retired theme without a successor keeps its own colours`() {
        val palette = repository.importPalette(saved("matcha", "Matcha"))

        palette?.id shouldBe "matcha"
        palette?.primary shouldBe ColorHex(4293426856)
    }
}
