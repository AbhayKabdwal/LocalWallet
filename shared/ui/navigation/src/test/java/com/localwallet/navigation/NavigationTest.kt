package com.localwallet.navigation

import io.kotest.matchers.shouldBe
import org.junit.Test
import java.util.UUID

class NavigationTest {
    private val nav = Navigation()

    @Test
    fun `leaving from the first screen is left to Android`() {
        nav.navigateTo(MainScreen)
        nav.onBackPressed[MainScreen] = { false }
        nav.leavesAppOnBack[MainScreen] = { true }

        nav.handlesBack() shouldBe false
    }

    @Test
    fun `another tab, a second screen and an open dialog are handled in the app`() {
        var onHomeTab = false
        nav.navigateTo(MainScreen)
        nav.onBackPressed[MainScreen] = { !onHomeTab }
        nav.leavesAppOnBack[MainScreen] = { onHomeTab }
        nav.handlesBack() shouldBe true

        onHomeTab = true
        nav.navigateTo(SettingsScreen)
        nav.handlesBack() shouldBe true
        nav.back() shouldBe true
        nav.currentScreen shouldBe MainScreen
        nav.handlesBack() shouldBe false

        nav.modalBackHandling.push(Navigation.ModalBackHandler(UUID.randomUUID()) { true })
        nav.handlesBack() shouldBe true
    }
}
