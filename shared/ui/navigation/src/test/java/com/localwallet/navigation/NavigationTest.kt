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

    @Test
    fun `a dialog closed under a newer one does not block back`() {
        val old = Navigation.ModalBackHandler(UUID.randomUUID()) { true }
        val new = Navigation.ModalBackHandler(UUID.randomUUID()) { true }
        nav.navigateTo(MainScreen)
        nav.navigateTo(SettingsScreen)
        nav.modalBackHandling.push(old)
        nav.modalBackHandling.push(new)

        nav.modalBackHandling.remove(old)
        nav.modalBackHandling.peek() shouldBe new
        nav.modalBackHandling.remove(new)
        nav.modalBackHandling.remove(new)

        nav.onBackPressed() shouldBe true
        nav.currentScreen shouldBe MainScreen
    }
}
