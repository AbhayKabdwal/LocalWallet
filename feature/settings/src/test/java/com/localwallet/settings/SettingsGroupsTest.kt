package com.localwallet.settings

import io.kotest.matchers.shouldBe
import org.junit.Test

class SettingsGroupsTest {
    private val groups = listOf(
        SettingsGroup("Privacy", items = listOf(item("Lock app"), item("Hide balance", "Tap to show it"))),
        SettingsGroup("Backup and export", items = listOf(item("Import data"))),
    )

    @Test
    fun `an empty search shows everything`() {
        titles("  ") shouldBe listOf("Lock app", "Hide balance", "Import data")
    }

    @Test
    fun `finds by title, description and group`() {
        titles("LOCK") shouldBe listOf("Lock app")
        titles("tap") shouldBe listOf("Hide balance")
        titles("privacy") shouldBe listOf("Lock app", "Hide balance")
    }

    @Test
    fun `every word has to match`() {
        titles("hide balance") shouldBe listOf("Hide balance")
        titles("hide import") shouldBe emptyList()
    }

    private fun titles(query: String) = groups.matching(query).flatMap { it.items }.map { it.title }
    private fun item(title: String, description: String? = null) = SettingsItem(title, description) {}
}
