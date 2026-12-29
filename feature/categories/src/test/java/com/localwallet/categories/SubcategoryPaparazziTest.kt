package com.localwallet.categories

import com.localwallet.data.model.Category
import com.localwallet.data.model.CategoryId
import com.localwallet.data.model.primitive.ColorInt
import com.localwallet.data.model.primitive.NotBlankTrimmedString
import com.localwallet.legacy.LocalWalletPreview
import com.localwallet.ui.testing.PaparazziScreenshotTest
import com.localwallet.wallet.ui.theme.modal.edit.CategoryModal
import com.localwallet.wallet.ui.theme.modal.edit.CategoryModalData
import org.junit.Test
import java.util.UUID

class SubcategoryPaparazziTest : PaparazziScreenshotTest() {
    private fun category(name: String, parent: Category? = null) = Category(
        name = NotBlankTrimmedString.unsafe(name),
        color = ColorInt(0xFF5C3DF5.toInt()),
        icon = null,
        id = CategoryId(UUID.randomUUID()),
        orderNum = 0.0,
        parentId = parent?.id,
    )

    @Test
    fun `choosing the main category`() {
        val food = category("Food")
        val snacks = category("Snacks", parent = food)
        paparazzi.snapshot {
            LocalWalletPreview {
                CategoryModal(
                    modal = CategoryModalData(snacks, autoFocusKeyboard = false),
                    onCreateCategory = {},
                    onEditCategory = {},
                    categories = listOf(food, snacks, category("Travel")),
                    dismiss = {},
                )
            }
        }
    }
}
